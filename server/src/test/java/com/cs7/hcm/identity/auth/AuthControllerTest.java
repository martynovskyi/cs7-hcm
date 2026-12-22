package com.cs7.hcm.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.http.HttpMethod.POST;

import com.cs7.hcm.ApiTest;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(AuthController.class)
class AuthControllerTest extends ApiTest {

    @MockitoBean
    AuthService service;

    @Test
    void loginReturnsTokensEvenWithAStaleAuthorizationHeader() {
        given(service.login("master", "secret", "127.0.0.1")).willReturn(Optional.of(new Tokens("a", "r")));

        assertThat(send(POST, "/api/v1/auth/login", "expired", "{\"login\":\"master\",\"password\":\"secret\"}"))
                .hasStatusOk().bodyJson().isStrictlyEqualTo("{\"accessToken\":\"a\",\"refreshToken\":\"r\"}");
    }

    @Test
    void failedLoginAndRefreshAre401() {
        given(service.login("master", "bad", "127.0.0.1")).willReturn(Optional.empty());
        given(service.refresh("old")).willReturn(Optional.empty());

        assertThat(send(POST, "/api/v1/auth/login", null, "{\"login\":\"master\",\"password\":\"bad\"}"))
                .hasStatus(401).bodyJson().isStrictlyEqualTo("{\"error\":\"Невірний логін або пароль\"}");
        assertThat(send(POST, "/api/v1/auth/refresh", null, "{\"refreshToken\":\"old\"}"))
                .hasStatus(401).bodyJson().isStrictlyEqualTo("{\"error\":\"Недійсний токен оновлення\"}");
    }

    @Test
    void throttledLoginIs429() {
        given(service.login("master", "bad", "127.0.0.1"))
                .willThrow(new AppException(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.TOO_MANY_LOGIN_ATTEMPTS));

        assertThat(send(POST, "/api/v1/auth/login", null, "{\"login\":\"master\",\"password\":\"bad\"}"))
                .hasStatus(429).bodyJson()
                .isStrictlyEqualTo("{\"error\":\"Забагато спроб входу. Спробуйте за 15 хвилин\"}");
    }

    @Test
    void oversizedOrNulInputIs400() {
        for (String body : new String[] {
            "{\"login\":\"a\\u0000b\",\"password\":\"x\"}",
            "{\"login\":\"" + "a".repeat(33) + "\",\"password\":\"x\"}",
            "{\"login\":\"master\",\"password\":\"" + "x".repeat(257) + "\"}"
        }) {
            assertThat(send(POST, "/api/v1/auth/login", null, body)).hasStatus(400);
        }
        String token = "{\"refreshToken\":\"" + "x".repeat(4097) + "\"}";
        assertThat(send(POST, "/api/v1/auth/refresh", null, token)).hasStatus(400);
        assertThat(send(POST, "/api/v1/auth/logout", null, token)).hasStatus(400);
        verifyNoInteractions(service);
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
