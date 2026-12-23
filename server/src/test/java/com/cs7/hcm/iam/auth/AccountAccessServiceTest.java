package com.cs7.hcm.iam.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.cs7.hcm.iam.account.Account;
import com.cs7.hcm.iam.account.AccountService;
import com.cs7.hcm.iam.permission.PermissionRepository;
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
        given(permissions.authoritiesByAccount(1)).willReturn(List.of("account:read"));

        assertThat(service.permissions(1)).isEmpty();

        Account account = new Account("test-user", "hash", null, null, null, 1);
        given(accounts.findEnabled(1)).willReturn(Optional.of(account));
        assertThat(service.permissions(1)).contains(List.of("account:read"));

        ReflectionTestUtils.setField(account, "mustChangePassword", true);
        assertThat(service.permissions(1)).contains(List.of());
    }
}
