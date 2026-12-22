package com.cs7.hcm;

import static org.mockito.BDDMockito.given;

import com.cs7.hcm.config.JacksonConfig;
import com.cs7.hcm.config.SecurityConfig;
import com.cs7.hcm.shared.AccountAccess;
import com.cs7.hcm.shared.SignService;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/** Base for controller tests: real security, validation and JSON; services are mocked. */
@Import({SecurityConfig.class, JacksonConfig.class, SignService.class})
public abstract class ApiTest {

    protected static final int USER_ID = 2000;

    @Autowired
    protected MockMvcTester mvc;

    @Autowired
    protected SignService signService;

    @MockitoBean
    protected AccountAccess access;

    /** Signs in USER_ID with these permissions; replaces those of an earlier call. */
    protected String token(String... permissions) {
        given(access.permissions(USER_ID)).willReturn(Optional.of(List.of(permissions)));
        return signService.signAccessToken(USER_ID, "test-user", List.of("Role"), List.of(permissions), false);
    }

    /** Sends a request; {@code token} and {@code body} may be null. */
    protected MvcTestResult send(HttpMethod method, String uri, String token, String body) {
        var request = mvc.method(method).uri(URI.create(uri));
        if (token != null) request = request.header("Authorization", "Bearer " + token);
        if (body != null) request = request.contentType(MediaType.APPLICATION_JSON).content(body);
        return request.exchange();
    }
}
