package com.cs7.hcm.identity.account;

import com.cs7.hcm.shared.SignService;
import com.cs7.hcm.shared.UtcTime;
import java.security.SecureRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gives the seeded account a random password before the server accepts requests. The password is
 * printed once and must be changed at the first login; this is the only place that logs one.
 */
@Component
class InitialPasswordSetup implements SmartInitializingSingleton {

    private static final Logger log = LoggerFactory.getLogger(InitialPasswordSetup.class);

    /** What docker/initdb seeds. */
    static final String NOT_SET = "!";

    // No characters that are easily confused, as people may type it from the log.
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";
    private static final int LENGTH = 20;

    private final AccountRepository accounts;
    private final SignService signService;

    InitialPasswordSetup(AccountRepository accounts, SignService signService) {
        this.accounts = accounts;
        this.signService = signService;
    }

    @Override
    @Transactional
    public void afterSingletonsInstantiated() {
        for (Account account : accounts.findByPasswordHash(NOT_SET)) {
            String password = generate();
            int replaced = accounts.replacePasswordHash(
                    account.getId(), NOT_SET, signService.hashPassword(password), UtcTime.now());
            if (replaced == 0) continue;

            log.warn("Generated a one-time password for account '{}': {} - sign in and change it now",
                    account.getLogin(), password);
        }
    }

    private static String generate() {
        return new SecureRandom().ints(LENGTH, 0, ALPHABET.length())
                .collect(StringBuilder::new, (sb, i) -> sb.append(ALPHABET.charAt(i)), StringBuilder::append)
                .toString();
    }
}
