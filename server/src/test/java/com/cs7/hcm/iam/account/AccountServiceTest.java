package com.cs7.hcm.iam.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.iam.permission.GrantGuard;
import com.cs7.hcm.iam.role.Role;
import com.cs7.hcm.iam.role.RoleRepository;
import com.cs7.hcm.iam.token.RefreshTokenService;
import com.cs7.hcm.shared.SignService;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AccountServiceTest {

    @Mock AccountRepository accounts;
    @Mock RoleRepository roles;
    @Mock SignService signService;
    @Mock RefreshTokenService refreshTokens;
    @Mock GrantGuard guard;
    @InjectMocks AccountService service;

    private final Account account = new Account("test-user", "old-hash", "test@example.com", "Test", "User", 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(account, "id", 1000);
        given(accounts.findById(1000)).willReturn(Optional.of(account));
        given(signService.hashPassword(anyString())).willReturn("new-hash");
    }

    private static Role role(int id, String name) {
        Role role = new Role(name, 1);
        ReflectionTestUtils.setField(role, "id", id);
        return role;
    }

    private static void assertFails(HttpStatus status, ErrorCode code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(status);
            assertThat(e.code()).isEqualTo(code);
        });
    }

    @Test
    void unknownAccountsAre404() {
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND, () -> service.findById(9));
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND, () -> service.changePassword(9, "p", 1));
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND,
                () -> service.updateStatus(9, AccountStatus.ACTIVE, 1));
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND, () -> service.updateRoles(9, List.of(), 1));
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ACCOUNT_NOT_FOUND,
                () -> service.update(9, new AccountRequests.Edit(null, null, null), 1));
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void findByIdAddsRoleNames() {
        given(roles.listByAccount(1000)).willReturn(List.of(role(1, "Admin"), role(2, "ReadOnly")));

        assertThat(service.findById(1000)).isEqualTo(AccountResponses.Detail.of(account, List.of("Admin", "ReadOnly")));
    }

    @Test
    void listUsesZeroBasedPagesOrderedByIdAndWrapsTheSearchTerm() {
        PageRequest second = PageRequest.of(1, 10, Sort.by("id"));
        given(accounts.findAll(second)).willReturn(new PageImpl<>(List.of(account), second, 11));
        given(accounts.search("%ann%", second)).willReturn(new PageImpl<>(List.of(), second, 0));

        var all = service.list(2, 10, null);
        assertThat(all.total()).isEqualTo(11);
        assertThat(all.page()).isEqualTo(2);
        assertThat(all.data()).containsExactly(AccountResponses.Summary.of(account));
        assertThat(service.list(2, 10, "ann").data()).isEmpty();
    }

    private final AccountRequests.Create input =
            new AccountRequests.Create("new-user", "letmein1", "new@example.com", "New", "User");

    private void allowCreate() {
        given(accounts.save(any())).willAnswer(call -> {
            Account saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 2000);
            return saved;
        });
    }

    @Test
    void createHashesThePasswordAndAssignsNoRoles() {
        allowCreate();

        var saved = service.create(input, 1000);

        assertThat(saved.id()).isEqualTo(2000);
        assertThat(saved.login()).isEqualTo("new-user");
        verify(signService).hashPassword("letmein1");
        verify(accounts).save(argThat(
                a -> a.getPasswordHash().equals("new-hash") && a.getStatus() == AccountStatus.NEW && a.getCreatedBy() == 1000));
        verifyNoInteractions(roles);
    }

    @Test
    void createRejectsTakenLoginOrEmail() {
        given(accounts.existsByEmail("new@example.com")).willReturn(true);
        assertFails(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_EMAIL_EXISTS, () -> service.create(input, 1));
        given(accounts.existsByLogin("new-user")).willReturn(true);
        assertFails(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_LOGIN_EXISTS, () -> service.create(input, 1));
        verify(accounts, never()).save(any());
    }

    @Test
    void createWithoutEmailSkipsTheEmailCheck() {
        allowCreate();
        service.create(new AccountRequests.Create("new-user", "letmein1", null, null, null), 1);
        verify(accounts, never()).existsByEmail(any());
    }

    @Test
    void updateReplacesTheProfileAndClearsOmittedFields() {
        service.update(1000, new AccountRequests.Edit("new@example.com", null, "Name"), 2000);

        verify(accounts).existsByEmailAndIdNot("new@example.com", 1000);
        assertThat(account.getEmail()).isEqualTo("new@example.com");
        assertThat(account.getName()).isNull();
        assertThat(account.getSurname()).isEqualTo("Name");
        assertThat(account.getUpdatedBy()).isEqualTo(2000);
    }

    @Test
    void updateChecksTheEmailOnlyWhenItChanges() {
        service.update(1000, new AccountRequests.Edit("test@example.com", null, null), 1);
        verify(accounts, never()).existsByEmailAndIdNot(any(), anyInt());

        given(accounts.existsByEmailAndIdNot("taken@example.com", 1000)).willReturn(true);
        assertFails(HttpStatus.CONFLICT, ErrorCode.ACCOUNT_EMAIL_EXISTS,
                () -> service.update(1000, new AccountRequests.Edit("taken@example.com", null, null), 1));
        assertThat(account.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    void changePasswordStoresTheHashAndRevokesSessions() {
        service.changePassword(1000, "newpass1", 2000);

        assertThat(account.getPasswordHash()).isEqualTo("new-hash");
        assertThat(account.getUpdatedBy()).isEqualTo(2000);
        verify(refreshTokens).revokeAllForAccount(1000);
    }

    @Test
    void changeMyPasswordChecksTheCurrentOne() {
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.CURRENT_PASSWORD_INCORRECT,
                () -> service.changeMyPassword(1000, "wrong", "newpass1"));
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.CURRENT_PASSWORD_INCORRECT,
                () -> service.changeMyPassword(9, "any", "newpass1"));
        assertThat(account.getPasswordHash()).isEqualTo("old-hash");
        verifyNoInteractions(refreshTokens);

        given(signService.comparePassword("current", "old-hash")).willReturn(true);
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.NEW_PASSWORD_SAME,
                () -> service.changeMyPassword(1000, "current", "current"));
        ReflectionTestUtils.setField(account, "mustChangePassword", true);
        service.changeMyPassword(1000, "current", "newpass1");
        assertThat(account.getPasswordHash()).isEqualTo("new-hash");
        assertThat(account.isMustChangePassword()).isFalse();
        verify(refreshTokens).revokeAllForAccount(1000);
    }

    @Test
    void findEnabledSkipsDisabledAccounts() {
        assertThat(service.findEnabled(1000)).contains(account);
        ReflectionTestUtils.setField(account, "status", AccountStatus.DISABLED);
        assertThat(service.findEnabled(1000)).isEmpty();
        assertThat(service.findEnabled(9)).isEmpty();
    }

    @Test
    void updateStatusRevokesSessionsOnlyWhenDisabling() {
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_STATUS,
                () -> service.updateStatus(1000, AccountStatus.DISABLED, 1000));

        assertThat(service.updateStatus(1000, AccountStatus.ACTIVE, 2000).status()).isEqualTo(AccountStatus.ACTIVE);
        verifyNoInteractions(refreshTokens);

        service.updateStatus(1000, AccountStatus.DISABLED, 2000);
        assertThat(account.getStatus()).isEqualTo(AccountStatus.DISABLED);
        verify(refreshTokens).revokeAllForAccount(1000);
    }

    @Test
    void activateMarksTheAccountActiveByItself() {
        service.activate(1000);
        assertThat(account.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(account.getUpdatedBy()).isEqualTo(1000);
    }

    @Test
    void updateRolesAssignsNewAndUnassignsDeselected() {
        Role admin = role(1, "Admin");
        Role readOnly = role(2, "ReadOnly");
        Role editor = role(3, "Editor");
        given(roles.findAllById(Set.of(1, 3))).willReturn(List.of(admin, editor));
        given(roles.listByAccount(1000)).willReturn(List.of(admin, readOnly)).willReturn(List.of(admin, editor));

        assertThat(service.updateRoles(1000, List.of(1, 3, 3), 2000)).containsExactly("Admin", "Editor");

        verify(roles).assignToAccount(1000, 3, 2000);
        verify(roles).unassignFromAccount(1000, 2);
        verify(roles, never()).assignToAccount(1000, 1, 2000);
        verify(roles, never()).unassignFromAccount(1000, 1);
    }

    @Test
    void nobodyCanChangeTheirOwnRoles() {
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_ROLES,
                () -> service.updateRoles(1000, List.of(), 1000));
        verifyNoInteractions(roles);
    }

    @Test
    void nobodyCanAssignARoleStrongerThanTheirs() {
        given(roles.findAllById(Set.of(1))).willReturn(List.of(role(1, "Admin")));
        willThrow(new AppException(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS))
                .given(guard).requireCoversRole(2000, 1);

        assertFails(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS,
                () -> service.updateRoles(1000, List.of(1), 2000));
        verify(roles, never()).assignToAccount(anyInt(), anyInt(), anyInt());
    }

    @Test
    void nobodyCanTakeOverAnAccountStrongerThanTheirs() {
        given(roles.listByAccount(1000)).willReturn(List.of(role(1, "Admin")));
        willThrow(new AppException(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS))
                .given(guard).requireCoversAccount(2000, 1000);

        for (ThrowingCallable call : List.<ThrowingCallable>of(
                () -> service.changePassword(1000, "newpass1", 2000),
                () -> service.updateStatus(1000, AccountStatus.DISABLED, 2000),
                () -> service.updateRoles(1000, List.of(), 2000))) {
            assertFails(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS, call);
        }
        assertThat(account.getPasswordHash()).isEqualTo("old-hash");
        assertThat(account.getStatus()).isEqualTo(AccountStatus.NEW);
        verify(roles, never()).unassignFromAccount(anyInt(), anyInt());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void updateRolesRejectsAnUnknownRoleWithoutChangingAnything() {
        given(roles.findAllById(Set.of(1, 99))).willReturn(List.of(role(1, "Admin")));

        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ROLE_NOT_FOUND, () -> service.updateRoles(1000, List.of(1, 99), 1));
        verify(roles, never()).assignToAccount(anyInt(), anyInt(), anyInt());
        verify(roles, never()).unassignFromAccount(anyInt(), anyInt());
    }
}
