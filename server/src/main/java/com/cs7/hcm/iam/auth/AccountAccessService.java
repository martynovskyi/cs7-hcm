package com.cs7.hcm.iam.auth;

import com.cs7.hcm.iam.account.AccountService;
import com.cs7.hcm.iam.permission.PermissionRepository;
import com.cs7.hcm.shared.AccountAccess;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AccountAccessService implements AccountAccess {

    private final AccountService accounts;
    private final PermissionRepository permissions;

    AccountAccessService(AccountService accounts, PermissionRepository permissions) {
        this.accounts = accounts;
        this.permissions = permissions;
    }

    @Override
    public Optional<List<String>> permissions(int accountId) {
        return accounts.findEnabled(accountId)
                .map(a -> a.isMustChangePassword() ? List.of() : permissions.authoritiesByAccount(accountId));
    }
}
