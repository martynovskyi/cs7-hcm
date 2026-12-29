package com.cs7.hcm.iam.account;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.iam.permission.GrantGuard;
import com.cs7.hcm.iam.role.Role;
import com.cs7.hcm.iam.role.RoleRepository;
import com.cs7.hcm.iam.token.RefreshTokenService;
import com.cs7.hcm.shared.SignService;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final SignService signService;
    private final RefreshTokenService refreshTokens;
    private final GrantGuard guard;

    AccountService(
            AccountRepository accounts,
            RoleRepository roles,
            SignService signService,
            RefreshTokenService refreshTokens,
            GrantGuard guard) {
        this.accounts = accounts;
        this.roles = roles;
        this.signService = signService;
        this.refreshTokens = refreshTokens;
        this.guard = guard;
    }

    /** @param page 1-based */
    @Transactional(readOnly = true)
    AccountResponses.PageOf list(int page, int limit, String search) {
        PageRequest pageable = PageRequest.of(page - 1, limit, Sort.by("id"));
        Page<Account> found =
                search == null ? accounts.findAll(pageable) : accounts.search("%" + search + "%", pageable);
        return new AccountResponses.PageOf(
                found.map(AccountResponses.Summary::of).getContent(), found.getTotalElements(), page, limit);
    }

    @Transactional(readOnly = true)
    public Optional<Account> findByLogin(String login) {
        return accounts.findByLogin(login);
    }

    @Transactional(readOnly = true)
    public Optional<Account> findEnabled(int id) {
        return accounts.findById(id).filter(a -> a.getStatus() != AccountStatus.DISABLED);
    }

    @Transactional(readOnly = true)
    AccountResponses.Detail findById(int id) {
        Account account = require(id);
        return AccountResponses.Detail.of(account, roleNames(id));
    }

    public void activate(int id) {
        require(id).changeStatus(AccountStatus.ACTIVE, id);
    }

    AccountResponses.Status updateStatus(int id, AccountStatus status, int updatedBy) {
        if (id == updatedBy) throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_STATUS);

        Account account = require(id);
        guard.requireCoversAccount(updatedBy, id);
        account.changeStatus(status, updatedBy);
        if (status == AccountStatus.DISABLED) refreshTokens.revokeAllForAccount(id);

        log.atInfo()
                .addKeyValue("accountId", id)
                .addKeyValue("status", status.value())
                .addKeyValue("updatedBy", updatedBy)
                .log("Account status changed by manager");
        return new AccountResponses.Status(status);
    }

    void changePassword(int id, String password, int updatedBy) {
        Account account = require(id);
        guard.requireCoversAccount(updatedBy, id);
        account.changePasswordHash(signService.hashPassword(password), updatedBy);
        refreshTokens.revokeAllForAccount(id);

        log.atInfo()
                .addKeyValue("accountId", id)
                .addKeyValue("updatedBy", updatedBy)
                .log("Account password reset by manager");
    }

    void changeMyPassword(int id, String currentPassword, String newPassword) {
        Account account = accounts.findById(id)
                .filter(a -> signService.comparePassword(currentPassword, a.getPasswordHash()))
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, ErrorCode.CURRENT_PASSWORD_INCORRECT));
        if (currentPassword.equals(newPassword)) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.NEW_PASSWORD_SAME);
        }

        account.changePasswordHash(signService.hashPassword(newPassword), id);
        refreshTokens.revokeAllForAccount(id);

        log.atInfo().addKeyValue("accountId", id).log("Account password changed by owner");
    }

    /** The account starts without roles: access is given separately, by someone who may assign them. */
    AccountResponses.Saved create(AccountRequests.Create input, int createdBy) {
        if (accounts.existsByLogin(input.login())) {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_LOGIN_EXISTS);
        }
        if (input.email() != null && accounts.existsByEmail(input.email())) {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_EMAIL_EXISTS);
        }

        Account account = accounts.save(new Account(
                input.login(),
                signService.hashPassword(input.password()),
                input.email(),
                input.name(),
                input.surname(),
                createdBy));
        return AccountResponses.Saved.of(account);
    }

    AccountResponses.Saved update(int id, AccountRequests.Edit input, int updatedBy) {
        Account account = require(id);

        String email = input.email();
        if (email != null && !email.equals(account.getEmail()) && accounts.existsByEmailAndIdNot(email, id)) {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_EMAIL_EXISTS);
        }

        account.changeProfile(email, input.name(), input.surname(), updatedBy);
        return AccountResponses.Saved.of(account);
    }

    List<String> updateRoles(int id, List<Integer> roleIds, int updatedBy) {
        require(id);
        // Also keeps the last administrator from locking everyone out.
        if (id == updatedBy) throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_ROLES);

        Set<Integer> wanted = new HashSet<>(roleIds);
        if (roles.findAllById(wanted).size() != wanted.size()) {
            throw new AppException(HttpStatus.NOT_FOUND, ErrorCode.ROLE_NOT_FOUND);
        }

        Set<Integer> current = roles.listByAccount(id).stream().map(Role::getId).collect(Collectors.toSet());
        List<Integer> added = wanted.stream().filter(r -> !current.contains(r)).toList();
        guard.requireCoversAccount(updatedBy, id);
        added.forEach(r -> guard.requireCoversRole(updatedBy, r));

        added.forEach(r -> roles.assignToAccount(id, r, updatedBy));
        current.stream().filter(r -> !wanted.contains(r)).forEach(r -> roles.unassignFromAccount(id, r));

        log.atInfo()
                .addKeyValue("accountId", id)
                .addKeyValue("roleIds", wanted)
                .addKeyValue("updatedBy", updatedBy)
                .log("Account roles changed by manager");
        return roleNames(id);
    }

    private Account require(int id) {
        return accounts.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND));
    }

    private List<String> roleNames(int id) {
        return roles.listByAccount(id).stream().map(Role::getName).toList();
    }
}
