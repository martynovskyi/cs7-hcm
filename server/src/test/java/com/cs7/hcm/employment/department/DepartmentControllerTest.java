package com.cs7.hcm.employment.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.shared.ActiveStatus;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(DepartmentController.class)
class DepartmentControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/departments";
    private static final String BODY = "{\"name\":\" Канцелярія \",\"short_name\":\" КАНЦ \"}";
    private static final String JSON = "{\"id\":4,\"name\":\"Канцелярія\",\"short_name\":\"КАНЦ\",\"status\":\"active\"}";
    private static final DepartmentRequests.Save INPUT = new DepartmentRequests.Save("Канцелярія", "КАНЦ");
    private static final DepartmentResponses.Summary DEPARTMENT = new DepartmentResponses.Summary(4, "Канцелярія", "КАНЦ", ActiveStatus.ACTIVE);

    @MockitoBean
    DepartmentService service;

    @ParameterizedTest
    @CsvSource({"GET,'',read", "POST,'',create", "PATCH,/4,update", "PATCH,/4/status,update", "DELETE,/4,delete"})
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path, String operation) {
        HttpMethod verb = HttpMethod.valueOf(method);
        String[] others = List.of("read", "create", "update", "delete").stream()
                .filter(o -> !o.equals(operation)).map(o -> "department:" + o).toArray(String[]::new);

        assertThat(send(verb, BASE + path, null, "{}")).hasStatus(401);
        assertThat(send(verb, BASE + path, token(others), "{}")).hasStatus(403);
        assertThat(send(verb, BASE + path, token("department:" + operation + ":own"), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void readsCreatesUpdatesAndDeletes() {
        given(service.list()).willReturn(List.of(DEPARTMENT));
        given(service.create(INPUT, USER_ID)).willReturn(DEPARTMENT);
        given(service.update(4, INPUT, USER_ID)).willReturn(DEPARTMENT);

        // Hiring needs the list too.
        for (String permission : List.of(Permissions.DEPARTMENT_READ, Permissions.EMPLOYMENT_READ)) {
            assertThat(send(GET, BASE, token(permission), null))
                    .hasStatusOk().bodyJson().isStrictlyEqualTo("[" + JSON + "]");
        }
        assertThat(send(POST, BASE, token(Permissions.DEPARTMENT_CREATE), BODY))
                .hasStatus(201).bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(PATCH, BASE + "/4", token(Permissions.DEPARTMENT_UPDATE), BODY))
                .hasStatusOk().bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(DELETE, BASE + "/4", token(Permissions.DEPARTMENT_DELETE), null)).hasStatus(204);
        verify(service).delete(4, USER_ID);
    }

    @Test
    void changesTheStatus() {
        given(service.updateStatus(4, ActiveStatus.INACTIVE, USER_ID))
                .willReturn(new DepartmentResponses.Summary(4, "Канцелярія", null, ActiveStatus.INACTIVE));
        String token = token(Permissions.DEPARTMENT_UPDATE);
        assertThat(send(PATCH, BASE + "/4/status", token, "{\"status\":\"inactive\"}")).hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("inactive");

        for (String body : List.of("{}", "{\"status\":\"deleted\"}")) {
            assertThat(send(PATCH, BASE + "/4/status", token, body)).hasStatus(400)
                    .bodyJson().extractingPath("$.error").isEqualTo("Некоректний запит");
        }
        verify(service, times(1)).updateStatus(anyInt(), any(), anyInt());
    }

    @Test
    void theShortNameIsOptionalAndLimited() {
        var withoutIt = new DepartmentRequests.Save("Канцелярія", null);
        for (String body : List.of("{\"name\":\"Канцелярія\"}", "{\"name\":\"Канцелярія\",\"short_name\":\" \"}")) {
            assertThat(send(PATCH, BASE + "/4", token(Permissions.DEPARTMENT_UPDATE), body)).hasStatusOk();
        }
        verify(service, times(2)).update(4, withoutIt, USER_ID);

        String tooLong = "{\"name\":\"Канцелярія\",\"short_name\":\"" + "a".repeat(51) + "\"}";
        assertThat(send(POST, BASE, token(Permissions.DEPARTMENT_CREATE), tooLong)).hasStatus(400)
                .bodyJson().extractingPath("$.error").isEqualTo("Скорочення має містити до 50 символів");
    }

    @Test
    void rejectsMissingBlankAndLongNames() {
        for (String body : List.of("{}", "{\"name\":\" \"}", "{\"name\":\"" + "a".repeat(256) + "\"}")) {
            assertThat(send(POST, BASE, token(Permissions.DEPARTMENT_CREATE), body)).hasStatus(400)
                    .bodyJson().extractingPath("$.error").isEqualTo("Назва має містити від 1 до 255 символів");
        }
        verifyNoInteractions(service);
    }
}
