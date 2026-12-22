package com.cs7.hcm.shared;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RefreshTokenService {

    private final RefreshTokenRepository tokens;

    RefreshTokenService(RefreshTokenRepository tokens) {
        this.tokens = tokens;
    }

    public void store(String token, int accountId) {
        tokens.save(new RefreshToken(token, accountId, Instant.now().plus(SignService.REFRESH_TOKEN_TTL)));
    }

    @Transactional(readOnly = true)
    public boolean isValid(String token) {
        return tokens.existsByTokenAndExpiresAtAfter(token, Instant.now());
    }

    public void revoke(String token) {
        tokens.deleteToken(token);
    }

    public void revokeAllForAccount(int accountId) {
        tokens.deleteAllForUser(accountId);
    }
}
