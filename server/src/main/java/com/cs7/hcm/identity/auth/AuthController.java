package com.cs7.hcm.identity.auth;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private final AuthService authService;

    AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    Tokens login(@Valid @RequestBody AuthRequests.Login body, HttpServletRequest request) {
        return authService.login(body.login(), body.password(), request.getRemoteAddr())
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_CREDENTIALS));
    }

    @PostMapping("/refresh")
    Tokens refresh(@Valid @RequestBody AuthRequests.Refresh body) {
        return authService.refresh(body.refreshToken())
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, ErrorCode.INVALID_REFRESH_TOKEN));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(@Valid @RequestBody AuthRequests.Logout body) {
        if (body.refreshToken() != null) authService.logout(body.refreshToken());
    }
}
