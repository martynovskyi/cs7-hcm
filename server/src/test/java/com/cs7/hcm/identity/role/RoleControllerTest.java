package com.cs7.hcm.identity.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.http.HttpMethod.GET;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;

@WebMvcTest(RoleController.class)
class RoleControllerTest extends ApiTest {

    @MockitoBean
    RoleService service;

    @Test
    void listsRoles() {
        Role role = new Role("Admin", 1000);
        ReflectionTestUtils.setField(role, "id", 1);
        ReflectionTestUtils.setField(role, "createdAt", LocalDateTime.of(2026, 1, 1, 0, 0, 0, 123_456_000));
        given(service.list()).willReturn(List.of(role));

        assertThat(send(GET, "/api/v1/roles", token(Permissions.IDENTITY_WRITE), null))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("""
                [{"id":1,"name":"Admin","created_at":"2026-01-01T00:00:00.123Z","created_by":1000}]""");
    }

    @Test
    void needsTheWritePermission() {
        assertThat(send(GET, "/api/v1/roles", null, null)).hasStatus(401);
        assertThat(send(GET, "/api/v1/roles", token(Permissions.IDENTITY_READ), null)).hasStatus(403);
    }

    @Test
    void servesTheClientAppOutsideTheApi() {
        assertThat(send(GET, "/main.js", null, null)).hasStatusOk().bodyText().contains("asset");
        assertThat(send(GET, "/accounts/5", null, null)).hasStatusOk().bodyText().contains("client app");
        assertThat(send(GET, "/", null, null)).hasStatusOk().hasForwardedUrl("/index.html");
        assertThat(send(GET, "/api/v1/nope", token(), null)).hasStatus(404);
        assertThat(send(GET, "/api/v1/nope", null, null)).hasStatus(401);
    }
}
