package com.cs7.hcm.shared;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

// Deletes are bulk queries so that removing an already removed token is a no-op, not an error.
interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    boolean existsByTokenAndExpiresAtAfter(String token, Instant now);

    @Modifying
    @Query("delete from RefreshToken t where t.token = :token")
    void deleteToken(String token);

    @Modifying
    @Query("delete from RefreshToken t where t.userId = :userId")
    void deleteAllForUser(int userId);
}
