package com.cs7.hcm.config;

import static com.cs7.hcm.config.Permissions.*;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;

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
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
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
                .authorizeHttpRequests(SecurityConfig::apiRules)
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(accountConverter(access)))
                        .authenticationEntryPoint((req, res, ex) -> write(res, HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED))
                        .accessDeniedHandler((req, res, ex) -> write(res, HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN)))
                .build();
    }

    // The first matching rule wins, so /accounts/me has to come before /accounts/*.
    private static void apiRules(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry auth) {
        // Own account
        auth.requestMatchers("/api/v1/accounts/me").authenticated();
        auth.requestMatchers("/api/v1/accounts/me/password").authenticated();
        auth.requestMatchers("/api/v1/accounts/me/permissions").authenticated();

        // Accounts
        auth.requestMatchers(GET, "/api/v1/accounts").hasAuthority(ACCOUNT_READ);
        auth.requestMatchers(GET, "/api/v1/accounts/*").hasAuthority(ACCOUNT_READ);
        auth.requestMatchers(POST, "/api/v1/accounts").hasAuthority(ACCOUNT_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/accounts/*").hasAuthority(ACCOUNT_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/accounts/*/password").hasAuthority(ACCOUNT_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/accounts/*/roles").hasAuthority(ACCOUNT_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/accounts/*/status").hasAuthority(ACCOUNT_UPDATE);

        // Roles and permissions
        auth.requestMatchers(GET, "/api/v1/permissions").hasAuthority(ROLE_READ);
        auth.requestMatchers(GET, "/api/v1/roles").hasAuthority(ROLE_READ);
        auth.requestMatchers(GET, "/api/v1/roles/*").hasAuthority(ROLE_READ);
        auth.requestMatchers(POST, "/api/v1/roles").hasAuthority(ROLE_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/roles/*").hasAuthority(ROLE_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/roles/*").hasAuthority(ROLE_DELETE);

        // People. An import shows existing people and may both add and change them.
        auth.requestMatchers(GET, "/api/v1/people").hasAuthority(PERSON_READ);
        auth.requestMatchers(GET, "/api/v1/people/*").hasAuthority(PERSON_READ);
        auth.requestMatchers(POST, "/api/v1/people").hasAuthority(PERSON_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/people/*").hasAuthority(PERSON_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/people/*").hasAuthority(PERSON_DELETE);
        auth.requestMatchers(POST, "/api/v1/people/import", "/api/v1/people/import/preview")
                .hasAllAuthorities(PERSON_READ, PERSON_CREATE, PERSON_UPDATE);

        // Contacts are part of the data about a person, so any change to them is an update of the person.
        auth.requestMatchers(GET, "/api/v1/people/*/contacts").hasAuthority(PERSON_READ);
        auth.requestMatchers(POST, "/api/v1/people/*/contacts").hasAuthority(PERSON_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/contacts/*").hasAuthority(PERSON_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/contacts/*").hasAuthority(PERSON_UPDATE);

        // Employments
        auth.requestMatchers(GET, "/api/v1/employments").hasAuthority(EMPLOYMENT_READ);
        auth.requestMatchers(GET, "/api/v1/employments/*").hasAuthority(EMPLOYMENT_READ);
        auth.requestMatchers(GET, "/api/v1/people/*/employments").hasAuthority(EMPLOYMENT_READ);
        auth.requestMatchers(POST, "/api/v1/people/*/employments").hasAuthority(EMPLOYMENT_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/employments/*").hasAuthority(EMPLOYMENT_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/employments/*").hasAuthority(EMPLOYMENT_DELETE);

        // Positions. Employments show their position, and it is chosen from this list when hiring.
        // An import shows existing positions and only adds new ones.
        auth.requestMatchers(GET, "/api/v1/positions").hasAnyAuthority(POSITION_READ, EMPLOYMENT_READ);
        auth.requestMatchers(POST, "/api/v1/positions").hasAuthority(POSITION_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/positions/*").hasAuthority(POSITION_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/positions/*/status").hasAuthority(POSITION_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/positions/*").hasAuthority(POSITION_DELETE);
        auth.requestMatchers(POST, "/api/v1/positions/import", "/api/v1/positions/import/preview")
                .hasAllAuthorities(POSITION_READ, POSITION_CREATE);

        // Departments. Employments show their department, and it is chosen from this list when hiring.
        // An import shows existing departments and only adds new ones.
        auth.requestMatchers(GET, "/api/v1/departments").hasAnyAuthority(DEPARTMENT_READ, EMPLOYMENT_READ);
        auth.requestMatchers(POST, "/api/v1/departments").hasAuthority(DEPARTMENT_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/departments/*").hasAuthority(DEPARTMENT_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/departments/*/status").hasAuthority(DEPARTMENT_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/departments/*").hasAuthority(DEPARTMENT_DELETE);
        auth.requestMatchers(POST, "/api/v1/departments/import", "/api/v1/departments/import/preview")
                .hasAllAuthorities(DEPARTMENT_READ, DEPARTMENT_CREATE);

        // Absences and vacation balances
        auth.requestMatchers(GET, "/api/v1/employments/*/absences").hasAuthority(ABSENCE_READ);
        auth.requestMatchers(POST, "/api/v1/employments/*/absences").hasAuthority(ABSENCE_CREATE);
        auth.requestMatchers(POST, "/api/v1/employments/*/vacation-balances").hasAuthority(ABSENCE_CREATE);
        auth.requestMatchers(PATCH, "/api/v1/absences/*").hasAuthority(ABSENCE_UPDATE);
        auth.requestMatchers(PATCH, "/api/v1/vacation-balances/*").hasAuthority(ABSENCE_UPDATE);
        auth.requestMatchers(DELETE, "/api/v1/absences/*").hasAuthority(ABSENCE_DELETE);
        auth.requestMatchers(DELETE, "/api/v1/vacation-balances/*").hasAuthority(ABSENCE_DELETE);

        // Reports. This one names employees next to their vacation balances.
        auth.requestMatchers(GET, "/api/v1/reports/vacation-balances")
                .hasAllAuthorities(EMPLOYMENT_READ, ABSENCE_READ);

        // A new route is closed to everyone until it gets a rule above.
        auth.anyRequest().denyAll();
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
