package com.cs7.hcm.iam.token;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

// Deletes are bulk queries so that removing an already removed token is a no-op, not an error.
interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    /** Returns 1 for exactly one of any concurrent callers, 0 for the others. */
    @Modifying
    @Query("delete from RefreshToken t where t.token = :token and t.expiresAt > :now")
    int deleteValidToken(String token, Instant now);

    @Modifying
    @Query("delete from RefreshToken t where t.expiresAt <= :now")
    int deleteExpired(Instant now);

    @Modifying
    @Query("delete from RefreshToken t where t.token = :token")
    void deleteToken(String token);

    @Modifying
    @Query("delete from RefreshToken t where t.userId = :userId")
    void deleteAllForUser(int userId);
}
