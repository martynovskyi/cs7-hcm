package com.cs7.hcm.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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

    @Mock AccountService accounts;
    @Mock RoleRepository roles;
    @Mock PermissionRepository permissions;
    @Mock SignService signService;
    @Mock RefreshTokenService refreshTokens;
    @InjectMocks AuthService service;

    private final Account account = new Account("test-user", "hash", null, null, null, 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(account, "id", 1);
        status(AccountStatus.ACTIVE);
        given(accounts.findByLogin("test-user")).willReturn(Optional.of(account));
        given(roles.listByAccount(1)).willReturn(List.of(new Role("Admin", 1)));
        given(permissions.namesByAccount(1)).willReturn(List.of("identity:read"));
        given(signService.comparePassword("right", "hash")).willReturn(true);
        given(signService.signAccessToken(1, "test-user", List.of("Admin"), List.of("identity:read")))
                .willReturn("access");
        given(signService.signRefreshToken(1, "test-user")).willReturn("new-refresh");
        given(refreshTokens.isValid("refresh")).willReturn(true);
        Jwt jwt = Jwt.withTokenValue("refresh").header("alg", "HS256").claim("login", "test-user").build();
        given(signService.verifyRefreshToken("refresh")).willReturn(jwt);
    }

    private void status(AccountStatus status) {
        ReflectionTestUtils.setField(account, "status", status);
    }

    @Test
    void loginIssuesAndStoresTokens() {
        assertThat(service.login("test-user", "right")).contains(new Tokens("access", "new-refresh"));
        verify(refreshTokens).store("new-refresh", 1);
        verify(accounts, never()).activate(anyInt());
    }

    @Test
    void firstLoginActivatesTheAccount() {
        status(AccountStatus.NEW);
        assertThat(service.login("test-user", "right")).isPresent();
        verify(accounts).activate(1);
    }

    @Test
    void loginFailsForUnknownUserWrongPasswordOrDisabledAccount() {
        assertThat(service.login("nobody", "right")).isEmpty();
        assertThat(service.login("test-user", "wrong")).isEmpty();
        status(AccountStatus.DISABLED);
        assertThat(service.login("test-user", "right")).isEmpty();
        verify(refreshTokens, never()).store(any(), anyInt());
    }

    @Test
    void refreshReplacesTheToken() {
        assertThat(service.refresh("refresh")).contains(new Tokens("access", "new-refresh"));
        verify(refreshTokens).revoke("refresh");
        verify(refreshTokens).store("new-refresh", 1);
    }

    @Test
    void refreshRejectsUnknownTokens() {
        assertThat(service.refresh("unknown")).isEmpty();
        verify(refreshTokens, never()).store(any(), anyInt());
    }

    @Test
    void refreshRevokesTokensThatDoNotVerify() {
        given(signService.verifyRefreshToken("refresh")).willThrow(new BadJwtException("bad"));
        assertThat(service.refresh("refresh")).isEmpty();
        verify(refreshTokens).revoke("refresh");
    }

    @Test
    void refreshRevokesTheTokenOfADisabledAccount() {
        status(AccountStatus.DISABLED);
        assertThat(service.refresh("refresh")).isEmpty();
        verify(refreshTokens).revoke("refresh");
        verify(refreshTokens, never()).store(any(), anyInt());
    }

    @Test
    void logoutRevokes() {
        service.logout("refresh");
        verify(refreshTokens).revoke("refresh");
    }
}
