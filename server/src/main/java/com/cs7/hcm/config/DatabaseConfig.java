package com.cs7.hcm.config;

import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class DatabaseConfig {

    @Bean
    JdbcConnectionDetails jdbcConnectionDetails(AppProperties properties) {
        DatabaseUrl url = DatabaseUrl.parse(properties.databaseUrl());
        return new JdbcConnectionDetails() {
            @Override
            public String getJdbcUrl() {
                return url.jdbcUrl();
            }

            @Override
            public String getUsername() {
                return url.username();
            }

            @Override
            public String getPassword() {
                return url.password();
            }
        };
    }
}
