package com.cs7.hcm.identity.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.cs7.hcm.identity.account.Account;
import com.cs7.hcm.identity.account.AccountService;
import com.cs7.hcm.identity.permission.PermissionRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AccountAccessServiceTest {

    private final AccountService accounts = mock();
    private final PermissionRepository permissions = mock();
    private final AccountAccessService service = new AccountAccessService(accounts, permissions);

    @Test
    void returnsPermissionsOnlyForEnabledAccounts() {
        given(permissions.namesByAccount(1)).willReturn(List.of("identity:read"));

        assertThat(service.permissions(1)).isEmpty();

        Account account = new Account("test-user", "hash", null, null, null, 1);
        given(accounts.findEnabled(1)).willReturn(Optional.of(account));
        assertThat(service.permissions(1)).contains(List.of("identity:read"));

        ReflectionTestUtils.setField(account, "mustChangePassword", true);
        assertThat(service.permissions(1)).contains(List.of());
    }
}
