package com.cs7.hcm.shared;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(schema = "identity", name = "refresh_token")
public class RefreshToken {

    /** SHA-256 of the token, never the token itself. */
    @Id
    private String token;
    private Integer userId;
    private Instant expiresAt;

    protected RefreshToken() {}

    RefreshToken(String token, Integer userId, Instant expiresAt) {
        this.token = token;
        this.userId = userId;
        this.expiresAt = expiresAt;
    }

    public String getToken() {
        return token;
    }

    public Integer getUserId() {
        return userId;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
