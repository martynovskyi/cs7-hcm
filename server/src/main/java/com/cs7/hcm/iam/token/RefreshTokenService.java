package com.cs7.hcm.iam.token;

import com.cs7.hcm.shared.SignService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Scheduled;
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
        tokens.save(new RefreshToken(hash(token), accountId, Instant.now().plus(SignService.REFRESH_TOKEN_TTL)));
    }

    /** Uses the token up. False when it is unknown, expired or already used, also by a concurrent request. */
    public boolean consume(String token) {
        return tokens.deleteValidToken(hash(token), Instant.now()) == 1;
    }

    public void revoke(String token) {
        tokens.deleteToken(hash(token));
    }

    public void revokeAllForAccount(int accountId) {
        tokens.deleteAllForUser(accountId);
    }

    @Scheduled(initialDelay = 1, fixedDelay = 60 * 24, timeUnit = TimeUnit.MINUTES)
    public void deleteExpired() {
        tokens.deleteExpired(Instant.now());
    }

    // The tokens are long and signed, so a fast unsalted hash is enough.
    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
