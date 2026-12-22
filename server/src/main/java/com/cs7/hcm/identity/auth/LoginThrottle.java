package com.cs7.hcm.identity.auth;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Limits failed logins per login name and per client address. Attempts are counted before the
 * password is checked, so parallel guesses cannot slip through; a successful one is given back.
 * Kept in memory: counters are per server instance and reset on restart.
 */
@Component
class LoginThrottle {

    static final int MAX_PER_LOGIN = 10;
    // High, because a whole office can share one address.
    static final int MAX_PER_ADDRESS = 100;
    static final Duration WINDOW = Duration.ofMinutes(15);
    private static final int MAX_KEYS = 50_000;

    private static final class Attempts {
        final Instant expiresAt;
        int count;

        Attempts(Instant expiresAt) {
            this.expiresAt = expiresAt;
        }
    }

    private final Clock clock;
    // Entries are never re-inserted, so insertion order is also expiry order.
    private final Map<String, Attempts> attempts = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Attempts> eldest) {
            return size() > MAX_KEYS;
        }
    };

    @Autowired
    LoginThrottle() {
        this(Clock.systemUTC());
    }

    LoginThrottle(Clock clock) {
        this.clock = clock;
    }

    /** Counts an attempt, or returns false when the login or the address has used up its attempts. */
    synchronized boolean tryAcquire(String login, String address) {
        Instant now = clock.instant();
        var oldest = attempts.values().iterator();
        while (oldest.hasNext() && !oldest.next().expiresAt.isAfter(now)) oldest.remove();

        if (count(loginKey(login)) >= MAX_PER_LOGIN || count(addressKey(address)) >= MAX_PER_ADDRESS) return false;
        attempts.computeIfAbsent(loginKey(login), k -> new Attempts(now.plus(WINDOW))).count++;
        attempts.computeIfAbsent(addressKey(address), k -> new Attempts(now.plus(WINDOW))).count++;
        return true;
    }

    synchronized void succeeded(String login, String address) {
        attempts.remove(loginKey(login));
        Attempts byAddress = attempts.get(addressKey(address));
        if (byAddress != null && byAddress.count > 0) byAddress.count--;
    }

    private int count(String key) {
        Attempts found = attempts.get(key);
        return found == null ? 0 : found.count;
    }

    private static String loginKey(String login) {
        return "login:" + login;
    }

    private static String addressKey(String address) {
        return "address:" + address;
    }
}
