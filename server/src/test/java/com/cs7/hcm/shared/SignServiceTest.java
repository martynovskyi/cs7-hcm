package com.cs7.hcm.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cs7.hcm.config.AppProperties;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

class SignServiceTest {

    private static final String JWT_SECRET = "jwt-secret-0123456789-0123456789-01";

    private final SignService service = new SignService(
            new AppProperties("unused", JWT_SECRET, "refresh-secret-0123456789-0123456789", "."));

    @Test
    void hashesAndComparesPasswords() {
        String hash = service.hashPassword("correct-horse1");

        assertThat(hash).startsWith("$2b$10$");
        assertThat(service.comparePassword("correct-horse1", hash)).isTrue();
        assertThat(service.comparePassword("wrong-password", hash)).isFalse();
    }

    @Test
    void acceptsPasswordsLongerThan72Bytes() {
        String password = "пароль12".repeat(8); // 64 characters, 112 bytes

        assertThat(service.comparePassword(password, service.hashPassword(password))).isTrue();
    }

    @Test
    void accessTokenCarriesIdentityAndIsNotARefreshToken() {
        String token = service.signAccessToken(1, "test-user", List.of("admin"), List.of("read"), true);

        var jwt = SignService.decoder(JWT_SECRET).decode(token);
        assertThat(jwt.getSubject()).isEqualTo("1");
        assertThat(jwt.getClaimAsStringList("permissions")).containsExactly("read");
        assertThat(jwt.getClaimAsBoolean("mustChangePassword")).isTrue();
        assertThatThrownBy(() -> service.verifyRefreshToken(token)).isInstanceOf(JwtException.class);
    }

    @Test
    void refreshTokensVerifyAndAreAlwaysDistinct() {
        String token = service.signRefreshToken(42, "test-user");

        assertThat(service.verifyRefreshToken(token).getSubject()).isEqualTo("42");
        assertThat(service.verifyRefreshToken(token).getClaimAsString("login")).isEqualTo("test-user");
        assertThat(service.signRefreshToken(42, "test-user")).isNotEqualTo(token);
    }

    @Test
    void rejectsATamperedToken() {
        String token = service.signRefreshToken(1, "test-user");
        int payload = token.indexOf('.') + 5;
        String tampered = token.substring(0, payload) + (token.charAt(payload) == 'a' ? 'b' : 'a')
                + token.substring(payload + 1);

        assertThatThrownBy(() -> service.verifyRefreshToken(tampered)).isInstanceOf(JwtException.class);
    }
}
