package com.cs7.hcm.shared;

import java.util.List;
import java.util.Optional;

/** Current access rights of an account, read on every API request instead of trusting the token's copy. */
public interface AccountAccess {

    /**
     * Authorities as in {@code Grant.authority()} (none while the account must change its password), or empty when the account
     * is disabled or no longer exists.
     */
    Optional<List<String>> permissions(int accountId);
}
