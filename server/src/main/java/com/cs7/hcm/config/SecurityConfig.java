package com.cs7.hcm.config;

import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.errors.ErrorResponse;
import com.cs7.hcm.shared.AccountAccess;
import com.cs7.hcm.shared.SignService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

/**
 * Access rules live here rather than in {@code @PreAuthorize}, so that a caller without the
 * permission gets a 403 before the request body is validated. Paths outside /api (the client app)
 * match no chain and are public.
 *
 * <p>An account whose permission is limited to a scope has e.g. {@code person:read:own} instead of
 * {@code person:read}. Name that authority here only for routes whose service filters by scope.
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    private final JsonMapper jsonMapper;

    public SecurityConfig(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    // Separate from the API chain so a stale Authorization header cannot block login or refresh.
    @Bean
    @Order(1)
    SecurityFilterChain authChain(HttpSecurity http) throws Exception {
        return stateless(http.securityMatcher("/api/v1/auth/**"))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiChain(HttpSecurity http, AccountAccess access) throws Exception {
        return stateless(http.securityMatcher("/api/**"))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/api/v1/accounts/me", "/api/v1/accounts/me/password", "/api/v1/accounts/me/permissions")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/accounts", "/api/v1/accounts/*")
                        .hasAuthority(Permissions.ACCOUNT_READ)
                        .requestMatchers(HttpMethod.POST, "/api/v1/accounts")
                        .hasAuthority(Permissions.ACCOUNT_CREATE)
                        .requestMatchers(
                                HttpMethod.PATCH,
                                "/api/v1/accounts/*", "/api/v1/accounts/*/password",
                                "/api/v1/accounts/*/roles", "/api/v1/accounts/*/status")
                        .hasAuthority(Permissions.ACCOUNT_UPDATE)
                        .requestMatchers(HttpMethod.GET, "/api/v1/roles", "/api/v1/roles/*", "/api/v1/permissions")
                        .hasAuthority(Permissions.ROLE_READ)
                        .requestMatchers(HttpMethod.POST, "/api/v1/roles").hasAuthority(Permissions.ROLE_CREATE)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/roles/*").hasAuthority(Permissions.ROLE_UPDATE)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/roles/*").hasAuthority(Permissions.ROLE_DELETE)
                        .requestMatchers(HttpMethod.GET, "/api/v1/people", "/api/v1/people/*")
                        .hasAuthority(Permissions.PERSON_READ)
                        .requestMatchers(HttpMethod.POST, "/api/v1/people").hasAuthority(Permissions.PERSON_CREATE)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/people/*").hasAuthority(Permissions.PERSON_UPDATE)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/people/*").hasAuthority(Permissions.PERSON_DELETE)
                        // An import shows existing people and may both add and change them.
                        .requestMatchers(HttpMethod.POST, "/api/v1/people/import", "/api/v1/people/import/preview")
                        .hasAllAuthorities(
                                Permissions.PERSON_READ, Permissions.PERSON_CREATE, Permissions.PERSON_UPDATE)
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/v1/employments", "/api/v1/employments/*", "/api/v1/people/*/employments")
                        .hasAuthority(Permissions.EMPLOYMENT_READ)
                        .requestMatchers(HttpMethod.POST, "/api/v1/people/*/employments")
                        .hasAuthority(Permissions.EMPLOYMENT_CREATE)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/employments/*")
                        .hasAuthority(Permissions.EMPLOYMENT_UPDATE)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/employments/*")
                        .hasAuthority(Permissions.EMPLOYMENT_DELETE)
                        // Employments show their position, and it is chosen from this list when hiring.
                        .requestMatchers(HttpMethod.GET, "/api/v1/positions")
                        .hasAnyAuthority(Permissions.POSITION_READ, Permissions.EMPLOYMENT_READ)
                        .requestMatchers(HttpMethod.POST, "/api/v1/positions")
                        .hasAuthority(Permissions.POSITION_CREATE)
                        // An import shows existing positions and only adds new ones.
                        .requestMatchers(
                                HttpMethod.POST, "/api/v1/positions/import", "/api/v1/positions/import/preview")
                        .hasAllAuthorities(Permissions.POSITION_READ, Permissions.POSITION_CREATE)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/positions/*", "/api/v1/positions/*/status")
                        .hasAuthority(Permissions.POSITION_UPDATE)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/positions/*")
                        .hasAuthority(Permissions.POSITION_DELETE)
                        // Employments show their department, and it is chosen from this list when hiring.
                        .requestMatchers(HttpMethod.GET, "/api/v1/departments")
                        .hasAnyAuthority(Permissions.DEPARTMENT_READ, Permissions.EMPLOYMENT_READ)
                        .requestMatchers(HttpMethod.POST, "/api/v1/departments")
                        .hasAuthority(Permissions.DEPARTMENT_CREATE)
                        // An import shows existing departments and only adds new ones.
                        .requestMatchers(
                                HttpMethod.POST, "/api/v1/departments/import", "/api/v1/departments/import/preview")
                        .hasAllAuthorities(Permissions.DEPARTMENT_READ, Permissions.DEPARTMENT_CREATE)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/departments/*", "/api/v1/departments/*/status")
                        .hasAuthority(Permissions.DEPARTMENT_UPDATE)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/departments/*")
                        .hasAuthority(Permissions.DEPARTMENT_DELETE)
                        .requestMatchers(HttpMethod.GET, "/api/v1/employments/*/absences")
                        .hasAuthority(Permissions.ABSENCE_READ)
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/v1/employments/*/absences", "/api/v1/employments/*/vacation-balances")
                        .hasAuthority(Permissions.ABSENCE_CREATE)
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/absences/*", "/api/v1/vacation-balances/*")
                        .hasAuthority(Permissions.ABSENCE_UPDATE)
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/absences/*", "/api/v1/vacation-balances/*")
                        .hasAuthority(Permissions.ABSENCE_DELETE)
                        // The report names employees next to their vacation balances.
                        .requestMatchers(HttpMethod.GET, "/api/v1/reports/vacation-balances")
                        .hasAllAuthorities(Permissions.EMPLOYMENT_READ, Permissions.ABSENCE_READ)
                        // A new route is closed to everyone until it gets a rule above.
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(accountConverter(access)))
                        .authenticationEntryPoint((req, res, ex) -> write(res, HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, ex) -> write(res, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN)))
                .build();
    }

    @Bean
    JwtDecoder accessTokenDecoder(AppProperties properties) {
        return SignService.decoder(properties.jwtSecret());
    }

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(List.of("*"));
        cors.setAllowedMethods(List.of("GET", "HEAD", "PUT", "PATCH", "POST", "DELETE"));
        cors.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    // Tokens travel in the Authorization header, never in cookies, so CSRF does not apply.
    private static HttpSecurity stateless(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> {})
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }

    // The token only identifies the account. Its status and permissions are read on each request, so
    // disabling an account or changing its roles works at once, not when the token expires.
    private static Converter<Jwt, JwtAuthenticationToken> accountConverter(AccountAccess access) {
        return jwt -> {
            List<String> permissions = access.permissions(Integer.parseInt(jwt.getSubject()))
                    .orElseThrow(() -> new InvalidBearerTokenException("Account is disabled or missing"));
            return new JwtAuthenticationToken(jwt, AuthorityUtils.createAuthorityList(permissions));
        };
    }

    private void write(HttpServletResponse response, HttpStatus status, ErrorCode code) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getOutputStream().write(jsonMapper.writeValueAsBytes(new ErrorResponse(code.message())));
    }
}
