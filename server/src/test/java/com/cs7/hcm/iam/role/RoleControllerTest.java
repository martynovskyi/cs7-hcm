package com.cs7.hcm.iam.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.Scope;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

@WebMvcTest(RoleController.class)
class RoleControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/roles";
    private static final String BODY = """
            {"name":" Editor ","permissions":[{"name":"account:read","scope":"all"}]}""";
    private static final RoleRequests.Save INPUT =
            new RoleRequests.Save("Editor", List.of(new RoleRequests.RolePermission("account:read", "all")));
    private static final RoleResponses.Detail DETAIL = new RoleResponses.Detail(
            5, "Editor", LocalDateTime.of(2026, 1, 1, 0, 0), 7,
            List.of(new RoleResponses.RolePermission("account:read", Scope.ALL)));
    private static final String DETAIL_JSON = """
            {"id":5,"name":"Editor","created_at":"2026-01-01T00:00:00.000Z","created_by":7,
             "permissions":[{"name":"account:read","scope":"all"}]}""";

    @MockitoBean
    RoleService service;

    private static final Map<HttpMethod, String> NEEDED = Map.of(
            GET, Permissions.ROLE_READ, POST, Permissions.ROLE_CREATE,
            PATCH, Permissions.ROLE_UPDATE, DELETE, Permissions.ROLE_DELETE);

    private String allowed(HttpMethod method) {
        return token(NEEDED.get(method));
    }

    @Test
    void listsRoles() {
        Role role = new Role("Admin", 1000);
        ReflectionTestUtils.setField(role, "id", 1);
        ReflectionTestUtils.setField(role, "createdAt", LocalDateTime.of(2026, 1, 1, 0, 0, 0, 123_456_000));
        given(service.list()).willReturn(List.of(role));

        assertThat(send(GET, BASE, allowed(GET), null))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("""
                [{"id":1,"name":"Admin","created_at":"2026-01-01T00:00:00.123Z","created_by":1000}]""");
    }

    @ParameterizedTest
    @CsvSource({"GET,''", "GET,/5", "POST,''", "PATCH,/5", "DELETE,/5"})
    void everyRouteNeedsASignedInUserWithItsPermission(String method, String path) {
        HttpMethod verb = HttpMethod.valueOf(method);
        String[] others = NEEDED.values().stream().filter(p -> !p.equals(NEEDED.get(verb))).toArray(String[]::new);

        assertThat(send(verb, BASE + path, null, "{}")).hasStatus(401);
        assertThat(send(verb, BASE + path, token(others), "{}")).hasStatus(403);
        verifyNoInteractions(service);
    }

    @Test
    void readsCreatesUpdatesAndDeletes() {
        given(service.findById(5)).willReturn(DETAIL);
        given(service.create(INPUT, USER_ID)).willReturn(DETAIL);
        given(service.update(5, INPUT, USER_ID)).willReturn(DETAIL);

        assertThat(send(GET, BASE + "/5", allowed(GET), null)).hasStatusOk().bodyJson().isStrictlyEqualTo(DETAIL_JSON);
        assertThat(send(POST, BASE, allowed(POST), BODY)).hasStatus(201).bodyJson().isStrictlyEqualTo(DETAIL_JSON);
        assertThat(send(PATCH, BASE + "/5", allowed(PATCH), BODY)).hasStatusOk().bodyJson().isStrictlyEqualTo(DETAIL_JSON);
        assertThat(send(DELETE, BASE + "/5", allowed(DELETE), null)).hasStatus(204).body().isEmpty();
        verify(service).delete(5, USER_ID);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"name\":\" \",\"permissions\":[]}                                         | Назва має містити від 1 до 100 символів",
        "{\"permissions\":[]}                                                        | Назва має містити від 1 до 100 символів",
        "{\"name\":\"x\"}                                                            | Некоректний запит",
        "{\"name\":\"x\",\"permissions\":[null]}                                     | Некоректний запит",
        "{\"name\":\"x\",\"permissions\":[{\"name\":\"account:read\"}]}                  | Некоректний запит",
        "{\"name\":\"x\",\"permissions\":[{\"name\":\"account:read\",\"scope\":\"x\"}]}  | Некоректний запит",
        "{\"name\":\"x\",\"permissions\":[{\"scope\":\"all\"}]}                      | Некоректний запит",
    })
    void rejectsInvalidBodies(String body, String message) {
        assertThat(send(POST, BASE, allowed(POST), body))
                .hasStatus(400).bodyJson().extractingPath("$.error").isEqualTo(message);
        verifyNoInteractions(service);
    }

    @Test
    void reportsServiceErrors() {
        willThrow(new AppException(HttpStatus.CONFLICT, ErrorCode.ROLE_IN_USE)).given(service).delete(5, USER_ID);
        assertThat(send(DELETE, BASE + "/5", allowed(DELETE), null)).hasStatus(409);
    }

    @Test
    void servesTheClientAppOutsideTheApi() {
        assertThat(send(GET, "/main.js", null, null)).hasStatusOk().bodyText().contains("asset");
        assertThat(send(GET, "/accounts/5", null, null)).hasStatusOk().bodyText().contains("client app");
        assertThat(send(GET, "/", null, null)).hasStatusOk().hasForwardedUrl("/index.html");
    }

    @Test
    void apiRoutesWithoutARuleAreClosedEvenToAdmins() {
        String everything = token(NEEDED.values().toArray(String[]::new));
        assertThat(send(GET, "/api/v1/nope", everything, null)).hasStatus(403);
        assertThat(send(GET, "/api/v1/nope", null, null)).hasStatus(401);
    }

    @Test
    void aNarrowScopeDoesNotOpenARouteThatDoesNotSupportIt() {
        assertThat(send(GET, BASE, token("role:read:own"), null)).hasStatus(403);
    }
}
