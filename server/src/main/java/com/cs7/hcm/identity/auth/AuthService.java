package com.cs7.hcm.identity.auth;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AccountService accounts;
    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final SignService signService;
    private final RefreshTokenService refreshTokens;
    private final LoginThrottle throttle;

    AuthService(
            AccountService accounts,
            RoleRepository roles,
            PermissionRepository permissions,
            SignService signService,
            RefreshTokenService refreshTokens,
            LoginThrottle throttle) {
        this.accounts = accounts;
        this.roles = roles;
        this.permissions = permissions;
        this.signService = signService;
        this.refreshTokens = refreshTokens;
        this.throttle = throttle;
    }

    /**
     * Empty when the credentials are wrong or the account is disabled.
     *
     * @throws AppException 429 after too many failed attempts
     */
    Optional<Tokens> login(String login, String password, String remoteAddress) {
        if (!throttle.tryAcquire(login, remoteAddress)) {
            log.atWarn().addKeyValue("remoteAddress", remoteAddress).log("Login throttled");
            throw new AppException(HttpStatus.TOO_MANY_REQUESTS, ErrorCode.TOO_MANY_LOGIN_ATTEMPTS);
        }

        Account account = accounts.findByLogin(login).orElse(null);
        if (account == null) {
            signService.compareWithDummy(password);
            return loginFailed("unknown login", null, remoteAddress);
        }
        if (!signService.comparePassword(password, account.getPasswordHash())) {
            return loginFailed("wrong password", account.getId(), remoteAddress);
        }
        if (account.getStatus() == AccountStatus.DISABLED) {
            return loginFailed("account disabled", account.getId(), remoteAddress);
        }

        throttle.succeeded(login, remoteAddress);
        log.atInfo()
                .addKeyValue("accountId", account.getId())
                .addKeyValue("remoteAddress", remoteAddress)
                .log("Login succeeded");
        if (account.getStatus() == AccountStatus.NEW) accounts.activate(account.getId());

        return Optional.of(issueTokens(account));
    }

    /** Swaps a refresh token for a new pair. Empty when it is unknown, expired or the account is disabled. */
    Optional<Tokens> refresh(String refreshToken) {
        // Used up before anything else, so that one token can never be swapped twice.
        if (!refreshTokens.consume(refreshToken)) return Optional.empty();

        String login;
        try {
            login = signService.verifyRefreshToken(refreshToken).getClaimAsString("login");
        } catch (JwtException e) {
            return Optional.empty();
        }

        Account account = accounts.findByLogin(login).orElse(null);
        if (account == null || account.getStatus() == AccountStatus.DISABLED) return Optional.empty();

        return Optional.of(issueTokens(account));
    }

    void logout(String refreshToken) {
        refreshTokens.revoke(refreshToken);
    }

    // The login itself is not logged: people sometimes type their password into that field.
    private static Optional<Tokens> loginFailed(String reason, Integer accountId, String remoteAddress) {
        log.atWarn()
                .addKeyValue("reason", reason)
                .addKeyValue("accountId", accountId)
                .addKeyValue("remoteAddress", remoteAddress)
                .log("Login failed");
        return Optional.empty();
    }

    private Tokens issueTokens(Account account) {
        int id = account.getId();
        List<String> roleNames = roles.listByAccount(id).stream().map(Role::getName).toList();
        boolean mustChangePassword = account.isMustChangePassword();
        List<String> permissionNames = mustChangePassword ? List.of() : permissions.namesByAccount(id);
        String accessToken =
                signService.signAccessToken(id, account.getLogin(), roleNames, permissionNames, mustChangePassword);
        String refreshToken = signService.signRefreshToken(id, account.getLogin());
        refreshTokens.store(refreshToken, id);
        return new Tokens(accessToken, refreshToken);
    }
}
