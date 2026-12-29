package com.cs7.hcm.employment.position;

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

@WebMvcTest(PositionController.class)
class PositionControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/positions";
    private static final String BODY = "{\"name\":\" Юрист \"}";
    private static final String JSON = "{\"id\":4,\"name\":\"Юрист\",\"status\":\"active\"}";
    private static final PositionRequests.Save INPUT = new PositionRequests.Save("Юрист");
    private static final PositionResponses.Summary POSITION = new PositionResponses.Summary(4, "Юрист", ActiveStatus.ACTIVE);

    @MockitoBean
    PositionService service;

    @ParameterizedTest
    @CsvSource({"GET,'',read", "POST,'',create", "PATCH,/4,update", "PATCH,/4/status,update", "DELETE,/4,delete"})
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path, String operation) {
        HttpMethod verb = HttpMethod.valueOf(method);
        String[] others = List.of("read", "create", "update", "delete").stream()
                .filter(o -> !o.equals(operation)).map(o -> "position:" + o).toArray(String[]::new);

        assertThat(send(verb, BASE + path, null, "{}")).hasStatus(401);
        assertThat(send(verb, BASE + path, token(others), "{}")).hasStatus(403);
        assertThat(send(verb, BASE + path, token("position:" + operation + ":own"), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void readsCreatesUpdatesAndDeletes() {
        given(service.list()).willReturn(List.of(POSITION));
        given(service.create(INPUT, USER_ID)).willReturn(POSITION);
        given(service.update(4, INPUT, USER_ID)).willReturn(POSITION);

        // Hiring needs the list too.
        for (String permission : List.of(Permissions.POSITION_READ, Permissions.EMPLOYMENT_READ)) {
            assertThat(send(GET, BASE, token(permission), null))
                    .hasStatusOk().bodyJson().isStrictlyEqualTo("[" + JSON + "]");
        }
        assertThat(send(POST, BASE, token(Permissions.POSITION_CREATE), BODY))
                .hasStatus(201).bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(PATCH, BASE + "/4", token(Permissions.POSITION_UPDATE), BODY))
                .hasStatusOk().bodyJson().isStrictlyEqualTo(JSON);
        assertThat(send(DELETE, BASE + "/4", token(Permissions.POSITION_DELETE), null)).hasStatus(204);
        verify(service).delete(4, USER_ID);
    }

    @Test
    void changesTheStatus() {
        given(service.updateStatus(4, ActiveStatus.INACTIVE, USER_ID))
                .willReturn(new PositionResponses.Summary(4, "Юрист", ActiveStatus.INACTIVE));
        String token = token(Permissions.POSITION_UPDATE);
        assertThat(send(PATCH, BASE + "/4/status", token, "{\"status\":\"inactive\"}")).hasStatusOk()
                .bodyJson().extractingPath("$.status").isEqualTo("inactive");

        for (String body : List.of("{}", "{\"status\":\"deleted\"}")) {
            assertThat(send(PATCH, BASE + "/4/status", token, body)).hasStatus(400)
                    .bodyJson().extractingPath("$.error").isEqualTo("Некоректний запит");
        }
        verify(service, times(1)).updateStatus(anyInt(), any(), anyInt());
    }

    @Test
    void rejectsMissingBlankAndLongNames() {
        for (String body : List.of("{}", "{\"name\":\" \"}", "{\"name\":\"" + "a".repeat(256) + "\"}")) {
            assertThat(send(POST, BASE, token(Permissions.POSITION_CREATE), body)).hasStatus(400)
                    .bodyJson().extractingPath("$.error").isEqualTo("Назва має містити від 1 до 255 символів");
        }
        verifyNoInteractions(service);
    }
}
