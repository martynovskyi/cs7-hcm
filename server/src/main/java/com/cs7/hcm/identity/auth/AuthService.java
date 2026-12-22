package com.cs7.hcm.identity.auth;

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
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AuthService {

    private final AccountService accounts;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final SignService signService;
    private final RefreshTokenService refreshTokens;

    AuthService(
            AccountService accounts,
            RoleRepository roles,
            PermissionRepository permissions,
            SignService signService,
            RefreshTokenService refreshTokens) {
        this.accounts = accounts;
        this.roles = roles;
        this.permissions = permissions;
        this.signService = signService;
        this.refreshTokens = refreshTokens;
    }

    /** Empty when the credentials are wrong or the account is disabled. */
    Optional<Tokens> login(String login, String password) {
        Account account = accounts.findByLogin(login).orElse(null);
        if (account == null
                || !signService.comparePassword(password, account.getPasswordHash())
                || account.getStatus() == AccountStatus.DISABLED) {
            return Optional.empty();
        }

        if (account.getStatus() == AccountStatus.NEW) accounts.activate(account.getId());

        return Optional.of(issueTokens(account));
    }

    /** Swaps a refresh token for a new pair. Empty when it is unknown, expired or the account is disabled. */
    Optional<Tokens> refresh(String refreshToken) {
        if (!refreshTokens.isValid(refreshToken)) return Optional.empty();

        String login;
        try {
            login = signService.verifyRefreshToken(refreshToken).getClaimAsString("login");
        } catch (JwtException e) {
            refreshTokens.revoke(refreshToken);
            return Optional.empty();
        }

        Account account = accounts.findByLogin(login).orElse(null);
        if (account == null) return Optional.empty();

        refreshTokens.revoke(refreshToken);
        if (account.getStatus() == AccountStatus.DISABLED) return Optional.empty();

        return Optional.of(issueTokens(account));
    }

    void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    private Tokens issueTokens(Account account) {
        int id = account.getId();
        List<String> roleNames = roles.listByAccount(id).stream().map(Role::getName).toList();
        String accessToken =
                signService.signAccessToken(id, account.getLogin(), roleNames, permissions.namesByAccount(id));
        String refreshToken = signService.signRefreshToken(id, account.getLogin());
        refreshTokens.store(refreshToken, id);
        return new Tokens(accessToken, refreshToken);
    }
}
