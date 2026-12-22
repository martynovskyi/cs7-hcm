package com.cs7.hcm.shared;

import com.cs7.hcm.config.AppProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.security.crypto.bcrypt.BCrypt;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Service;

/** Password hashing and JWT signing. */
@Service
public class SignService {

    public static final Duration REFRESH_TOKEN_TTL = Duration.ofDays(7);
    private static final Duration ACCESS_TOKEN_TTL = Duration.ofMinutes(15);
    private static final int BCRYPT_COST = 10;
    private static final int BCRYPT_MAX_BYTES = 72;

    private final JwtEncoder accessEncoder;
    private final JwtEncoder refreshEncoder;
    private final JwtDecoder refreshDecoder;
    private final String dummyHash = bcrypt(UUID.randomUUID().toString());

    public SignService(AppProperties properties) {
        accessEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(key(properties.jwtSecret())));
        refreshEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(key(properties.refreshSecret())));
        refreshDecoder = decoder(properties.refreshSecret());
    }

    public static JwtDecoder decoder(String secret) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key(secret)).macAlgorithm(MacAlgorithm.HS256).build();
        decoder.setJwtValidator(new JwtTimestampValidator(Duration.ZERO));
        return decoder;
    }

    public boolean comparePassword(String password, String hash) {
        return BCrypt.checkpw(password, hash);
    }

    /** Takes as long as a real comparison, so response time does not reveal whether a login exists. */
    public void compareWithDummy(String password) {
        comparePassword(password, dummyHash);
    }

    public String hashPassword(String password) {
        return bcrypt(password);
    }

    private static String bcrypt(String password) {
        // bcrypt only reads the first 72 bytes and Spring rejects anything longer, but a valid
        // 64-character Cyrillic password takes 128 bytes, so cut it the way bcrypt would.
        byte[] bytes = password.getBytes(StandardCharsets.UTF_8);
        byte[] used = bytes.length > BCRYPT_MAX_BYTES ? Arrays.copyOf(bytes, BCRYPT_MAX_BYTES) : bytes;
        return BCrypt.hashpw(used, BCrypt.gensalt("$2b", BCRYPT_COST));
    }

    public String signAccessToken(
            int accountId, String login, List<String> roles, List<String> permissions, boolean mustChangePassword) {
        return sign(accessEncoder, claims(accountId, login, ACCESS_TOKEN_TTL)
                .claim("roles", roles)
                .claim("permissions", permissions)
                .claim("mustChangePassword", mustChangePassword));
    }

    public String signRefreshToken(int accountId, String login) {
        // The token is the primary key of identity.refresh_token, and iat/exp only have one-second
        // resolution, so a jti is needed to keep tokens signed within the same second distinct.
        return sign(refreshEncoder, claims(accountId, login, REFRESH_TOKEN_TTL).id(UUID.randomUUID().toString()));
    }

    /** @throws org.springframework.security.oauth2.jwt.JwtException if the token is forged or expired */
    public Jwt verifyRefreshToken(String token) {
        return refreshDecoder.decode(token);
    }

    private static JwtClaimsSet.Builder claims(int accountId, String login, Duration ttl) {
        Instant now = Instant.now();
        return JwtClaimsSet.builder()
                .subject(String.valueOf(accountId))
                .claim("login", login)
                .issuedAt(now)
                .expiresAt(now.plus(ttl));
    }

    private static String sign(JwtEncoder encoder, JwtClaimsSet.Builder claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("JWT").build();
        return encoder.encode(JwtEncoderParameters.from(header, claims.build())).getTokenValue();
    }

    private static SecretKey key(String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
}
