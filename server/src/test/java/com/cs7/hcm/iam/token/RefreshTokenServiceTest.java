package com.cs7.hcm.iam.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class RefreshTokenServiceTest {

    // SHA-256 of "t".
    private static final String HASH_OF_T = "e3b98a4da31a127d4bde6e43033f66ba274cab0eb7eb1c70ec41402bf6273dd8";

    private final RefreshTokenRepository repository = mock();
    private final RefreshTokenService service = new RefreshTokenService(repository);

    @Test
    void storesTokensForSevenDays() {
        service.store("t", 1000);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.captor();
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getToken()).isEqualTo(HASH_OF_T);
        assertThat(saved.getValue().getUserId()).isEqualTo(1000);
        assertThat(Duration.between(Instant.now(), saved.getValue().getExpiresAt()))
                .isBetween(Duration.ofDays(7).minusMinutes(1), Duration.ofDays(7));
    }

    @Test
    void aTokenCanBeConsumedOnce() {
        given(repository.deleteValidToken(eq(HASH_OF_T), any())).willReturn(1, 0);

        assertThat(service.consume("t")).isTrue();
        assertThat(service.consume("t")).isFalse();
    }

    @Test
    void revokesAndCleansUp() {
        service.revoke("t");
        service.revokeAllForAccount(1000);
        service.deleteExpired();

        verify(repository).deleteToken(HASH_OF_T);
        verify(repository).deleteAllForUser(1000);
        verify(repository).deleteExpired(any());
    }
}
