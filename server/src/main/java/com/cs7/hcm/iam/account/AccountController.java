package com.cs7.hcm.iam.account;

import com.cs7.hcm.shared.AccountAccess;
import com.cs7.hcm.shared.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/accounts")
class AccountController {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private final AccountService accountService;
    private final AccountAccess access;

    AccountController(AccountService accountService, AccountAccess access) {
        this.accountService = accountService;
        this.access = access;
    }

    @GetMapping
    AccountResponses.PageOf list(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String limit,
            @RequestParam(required = false) String search) {
        String term = search == null || search.isBlank() ? null : search.strip();
        return accountService.list(
                Math.max(1, parseOr(page, 1)), Math.clamp(parseOr(limit, DEFAULT_LIMIT), 1, MAX_LIMIT), term);
    }

    @GetMapping("/me")
    AccountResponses.Detail getMe(@CurrentUserId int userId) {
        return accountService.findById(userId);
    }

    /** Tells the client what to offer. The server never relies on the client's copy. */
    @GetMapping("/me/permissions")
    AccountResponses.Permissions getMyPermissions(@CurrentUserId int userId) {
        return new AccountResponses.Permissions(access.permissions(userId).orElse(List.of()));
    }

    @GetMapping("/{id}")
    AccountResponses.Detail getById(@PathVariable int id) {
        return accountService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AccountResponses.Saved create(@Valid @RequestBody AccountRequests.Create body, @CurrentUserId int userId) {
        return accountService.create(body, userId);
    }

    @PatchMapping("/me")
    AccountResponses.Saved updateMe(@Valid @RequestBody AccountRequests.Edit body, @CurrentUserId int userId) {
        return accountService.update(userId, body, userId);
    }

    @PatchMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changeMyPassword(@Valid @RequestBody AccountRequests.ChangeMyPassword body, @CurrentUserId int userId) {
        accountService.changeMyPassword(userId, body.currentPassword(), body.password());
    }

    @PatchMapping("/{id}")
    AccountResponses.Saved update(
            @PathVariable int id, @Valid @RequestBody AccountRequests.Edit body, @CurrentUserId int userId) {
        return accountService.update(id, body, userId);
    }

    @PatchMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void changePassword(
            @PathVariable int id, @Valid @RequestBody AccountRequests.ChangePassword body, @CurrentUserId int userId) {
        accountService.changePassword(id, body.password(), userId);
    }

    @PatchMapping("/{id}/roles")
    AccountResponses.Roles updateRoles(
            @PathVariable int id, @Valid @RequestBody AccountRequests.UpdateRoles body, @CurrentUserId int userId) {
        return new AccountResponses.Roles(accountService.updateRoles(id, body.roleIds(), userId));
    }

    @PatchMapping("/{id}/status")
    AccountResponses.Status updateStatus(
            @PathVariable int id, @Valid @RequestBody AccountRequests.UpdateStatus body, @CurrentUserId int userId) {
        return accountService.updateStatus(id, AccountStatus.of(body.status()), userId);
    }

    // Bad paging values fall back to the default instead of failing the request.
    private static int parseOr(String value, int fallback) {
        try {
            int parsed = value == null ? 0 : Integer.parseInt(value.strip());
            return parsed == 0 ? fallback : parsed;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
