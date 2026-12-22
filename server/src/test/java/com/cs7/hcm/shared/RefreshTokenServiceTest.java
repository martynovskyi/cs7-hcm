package com.cs7.hcm.shared;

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

    private final RefreshTokenRepository repository = mock();
    private final RefreshTokenService service = new RefreshTokenService(repository);

    @Test
    void storesTokensForSevenDays() {
        service.store("t", 1000);

        ArgumentCaptor<RefreshToken> saved = ArgumentCaptor.captor();
        verify(repository).save(saved.capture());
        assertThat(saved.getValue().getUserId()).isEqualTo(1000);
        assertThat(Duration.between(Instant.now(), saved.getValue().getExpiresAt()))
                .isBetween(Duration.ofDays(7).minusMinutes(1), Duration.ofDays(7));
    }

    @Test
    void checksAndRevokes() {
        given(repository.existsByTokenAndExpiresAtAfter(eq("t"), any())).willReturn(true);
        assertThat(service.isValid("t")).isTrue();

        service.revoke("t");
        service.revokeAllForAccount(1000);
        verify(repository).deleteToken("t");
        verify(repository).deleteAllForUser(1000);
    }
}
