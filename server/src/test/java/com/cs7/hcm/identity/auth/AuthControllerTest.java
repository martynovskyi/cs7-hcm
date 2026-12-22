package com.cs7.hcm.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AuthController.class)
class AuthControllerTest extends ApiTest {

    @MockitoBean
    AuthService service;

    @Test
    void loginReturnsTokensEvenWithAStaleAuthorizationHeader() {
        given(service.login("master", "secret")).willReturn(Optional.of(new Tokens("a", "r")));

        assertThat(send(POST, "/api/v1/auth/login", "expired", "{\"login\":\"master\",\"password\":\"secret\"}"))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"accessToken\":\"a\",\"refreshToken\":\"r\"}");
    }

    @Test
    void failedLoginAndRefreshAre401() {
        given(service.login("master", "bad")).willReturn(Optional.empty());
        given(service.refresh("old")).willReturn(Optional.empty());

        assertThat(send(POST, "/api/v1/auth/login", null, "{\"login\":\"master\",\"password\":\"bad\"}"))
                .hasStatus(401).bodyJson().isStrictlyEqualTo("{\"error\":\"Невірний логін або пароль\"}");
        assertThat(send(POST, "/api/v1/auth/refresh", null, "{\"refreshToken\":\"old\"}"))
                .hasStatus(401).bodyJson().isStrictlyEqualTo("{\"error\":\"Недійсний токен оновлення\"}");
    }

    @Test
    void missingFieldsAre400() {
        assertThat(send(POST, "/api/v1/auth/login", null, "{\"login\":\"\"}")).hasStatus(400);
        assertThat(send(POST, "/api/v1/auth/refresh", null, "{}")).hasStatus(400);
        verifyNoInteractions(service);
    }

    @Test
    void logoutRevokesTheTokenWhenGiven() {
        assertThat(send(POST, "/api/v1/auth/logout", null, "{}")).hasStatus(204);
        verifyNoInteractions(service);

        assertThat(send(POST, "/api/v1/auth/logout", null, "{\"refreshToken\":\"t\"}")).hasStatus(204);
        verify(service).logout("t");
    }
}
