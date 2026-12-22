package com.cs7.hcm.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app")
public record AppProperties(
        @NotBlank String databaseUrl,
        @NotNull @Size(min = 32, message = "JWT_SECRET must be at least 32 characters (HS256)") String jwtSecret,
        @NotNull @Size(min = 32, message = "REFRESH_SECRET must be at least 32 characters (HS256)") String refreshSecret,
        @NotBlank String clientDist) {

    // Keeps secrets out of logs.
    @Override
    public String toString() {
        return "AppProperties[clientDist=" + clientDist + "]";
    }
}
