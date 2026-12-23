package com.cs7.hcm.iam.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.springframework.http.HttpMethod.GET;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.config.Permissions;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(PermissionController.class)
class PermissionControllerTest extends ApiTest {

    private static final String BASE = "/api/v1/permissions";

    @MockitoBean
    PermissionService service;

    @Test
    void listsPermissionsWithTheirScopes() {
        given(service.list()).willReturn(List.of(new Permission(Permissions.ACCOUNT_READ, 1)));

        assertThat(send(GET, BASE, token(Permissions.ROLE_READ), null))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("[{\"name\":\"account:read\",\"scopes\":[\"all\"]}]");
    }

    @Test
    void needsTheReadPermission() {
        assertThat(send(GET, BASE, null, null)).hasStatus(401);
        assertThat(send(GET, BASE, token(Permissions.ROLE_UPDATE), null)).hasStatus(403);
    }
}
