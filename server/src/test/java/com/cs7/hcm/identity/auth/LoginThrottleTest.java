package com.cs7.hcm.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LoginThrottleTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    private final Clock clock = mock();
    private final LoginThrottle throttle = new LoginThrottle(clock);

    @BeforeEach
    void setUp() {
        given(clock.instant()).willReturn(START);
    }

    private void exhaustLogin(String login) {
        for (int i = 0; i < LoginThrottle.MAX_PER_LOGIN; i++) {
            assertThat(throttle.tryAcquire(login, "ip-" + i)).isTrue();
        }
    }

    @Test
    void blocksOneLoginAcrossAddressesUntilTheWindowEnds() {
        exhaustLogin("master");

        assertThat(throttle.tryAcquire("master", "other")).isFalse();
        assertThat(throttle.tryAcquire("someone", "other")).isTrue();

        given(clock.instant()).willReturn(START.plus(LoginThrottle.WINDOW));
        assertThat(throttle.tryAcquire("master", "other")).isTrue();
    }

    @Test
    void blocksOneAddressAcrossLogins() {
        for (int i = 0; i < LoginThrottle.MAX_PER_ADDRESS; i++) {
            assertThat(throttle.tryAcquire("login-" + i, "ip")).isTrue();
        }
        assertThat(throttle.tryAcquire("another", "ip")).isFalse();
        assertThat(throttle.tryAcquire("another", "other-ip")).isTrue();
    }

    @Test
    void successfulLoginsAreNotCounted() {
        for (int i = 0; i < LoginThrottle.MAX_PER_ADDRESS * 2; i++) {
            assertThat(throttle.tryAcquire("master", "ip")).isTrue();
            throttle.succeeded("master", "ip");
        }
    }
}
