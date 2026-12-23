package com.cs7.hcm.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.identity.account.Account;
import com.cs7.hcm.identity.account.AccountService;
import com.cs7.hcm.identity.account.AccountStatus;
import com.cs7.hcm.identity.permission.PermissionRepository;
import com.cs7.hcm.identity.role.Role;
import com.cs7.hcm.identity.role.RoleRepository;
import com.cs7.hcm.shared.RefreshTokenService;
import com.cs7.hcm.shared.SignService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AuthServiceTest {

    private static final String IP = "10.0.0.1";

    @Mock AccountService accounts;
    @Mock RoleRepository roles;
    @Mock PermissionRepository permissions;
    @Mock SignService signService;
    @Mock RefreshTokenService refreshTokens;
    @Mock LoginThrottle throttle;
    @InjectMocks AuthService service;

    private final Account account = new Account("test-user", "hash", null, null, null, 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(account, "id", 1);
        status(AccountStatus.ACTIVE);
        given(throttle.tryAcquire(any(), any())).willReturn(true);
        given(accounts.findByLogin("test-user")).willReturn(Optional.of(account));
        given(roles.listByAccount(1)).willReturn(List.of(new Role("Admin", 1)));
        given(permissions.namesByAccount(1)).willReturn(List.of("identity:read"));
        given(signService.comparePassword("right", "hash")).willReturn(true);
        given(signService.signAccessToken(1, "test-user", List.of("Admin"), List.of("identity:read"), false))
                .willReturn("access");
        given(signService.signRefreshToken(1, "test-user")).willReturn("new-refresh");
        given(refreshTokens.consume("refresh")).willReturn(true);
        Jwt jwt = Jwt.withTokenValue("refresh").header("alg", "HS256").claim("login", "test-user").build();
        given(signService.verifyRefreshToken("refresh")).willReturn(jwt);
    }

    private void status(AccountStatus status) {
        ReflectionTestUtils.setField(account, "status", status);
    }

    @Test
    void loginIssuesAndStoresTokens() {
        assertThat(service.login("test-user", "right", IP)).contains(new Tokens("access", "new-refresh"));
        verify(refreshTokens).store("new-refresh", 1);
        verify(accounts, never()).activate(anyInt());
    }

    @Test
    void firstLoginActivatesTheAccount() {
        status(AccountStatus.NEW);
        assertThat(service.login("test-user", "right", IP)).isPresent();
        verify(accounts).activate(1);
    }

    @Test
    void loginFailsForUnknownUserWrongPasswordOrDisabledAccount() {
        assertThat(service.login("nobody", "right", IP)).isEmpty();
        assertThat(service.login("test-user", "wrong", IP)).isEmpty();
        status(AccountStatus.DISABLED);
        assertThat(service.login("test-user", "right", IP)).isEmpty();
        verify(refreshTokens, never()).store(any(), anyInt());
    }

    @Test
    void throttledLoginDoesNotCheckThePassword() {
        given(throttle.tryAcquire("test-user", IP)).willReturn(false);

        assertThatThrownBy(() -> service.login("test-user", "right", IP))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.status().value()).isEqualTo(429));
        verifyNoInteractions(accounts, signService);
    }

    @Test
    void onlyASuccessfulLoginResetsTheThrottle() {
        service.login("test-user", "wrong", IP);
        verify(throttle, never()).succeeded(any(), any());

        service.login("test-user", "right", IP);
        verify(throttle).succeeded("test-user", IP);
    }

    @Test
    void oneTimePasswordGivesATokenWithoutPermissions() {
        ReflectionTestUtils.setField(account, "mustChangePassword", true);
        given(signService.signAccessToken(1, "test-user", List.of("Admin"), List.of(), true)).willReturn("limited");

        assertThat(service.login("test-user", "right", IP)).contains(new Tokens("limited", "new-refresh"));
    }

    @Test
    void unknownLoginStillSpendsTimeOnAPasswordCheck() {
        service.login("nobody", "right", IP);
        verify(signService).compareWithDummy("right");
    }

    @Test
    void refreshReplacesTheToken() {
        assertThat(service.refresh("refresh")).contains(new Tokens("access", "new-refresh"));
        verify(refreshTokens).consume("refresh");
        verify(refreshTokens).store("new-refresh", 1);
    }

    @Test
    void refreshRejectsUnknownTokens() {
        assertThat(service.refresh("unknown")).isEmpty();
        verify(refreshTokens, never()).store(any(), anyInt());
    }

    @Test
    void refreshRejectsTokensThatDoNotVerify() {
        given(signService.verifyRefreshToken("refresh")).willThrow(new BadJwtException("bad"));
        assertThat(service.refresh("refresh")).isEmpty();
        verify(refreshTokens).consume("refresh");
    }

    @Test
    void refreshUsesUpTheTokenOfADisabledAccount() {
        status(AccountStatus.DISABLED);
        assertThat(service.refresh("refresh")).isEmpty();
        verify(refreshTokens).consume("refresh");
        verify(refreshTokens, never()).store(any(), anyInt());
    }

    @Test
    void logoutRevokes() {
        service.logout("refresh");
        verify(refreshTokens).revoke("refresh");
    }
}
