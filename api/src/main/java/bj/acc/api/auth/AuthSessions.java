package bj.acc.api.auth;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuthSessions {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LOCK_TTL = Duration.ofMinutes(15);
    private static final Duration SESSION_TTL = Duration.ofHours(12);

    private final AuthStore store;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final String dummyHash;

    AuthSessions(AuthStore store, PasswordEncoder passwords, Clock clock) {
        this.store = store;
        this.passwords = passwords;
        this.clock = clock;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    Optional<Login> login(String email, String password) {
        var account = store.lockAccount(normalizeEmail(email)).orElse(null);
        Instant now = clock.instant();
        if (account == null || !account.active() || account.lockedAt(now)) {
            passwords.matches(password, dummyHash);
            return Optional.empty();
        }
        if (!matches(password, account.passwordHash())) {
            int attempts = account.lockedUntil() == null ? account.failedAttempts() + 1 : 1;
            store.recordAttempts(account.id(), attempts, attempts >= MAX_ATTEMPTS ? now.plus(LOCK_TTL) : null, now);
            return Optional.empty();
        }

        store.recordAttempts(account.id(), 0, null, now);
        long version = account.authVersion();
        if (passwords.upgradeEncoding(account.passwordHash())) {
            version = store.upgradePassword(account.id(), passwords.encode(password));
        }

        store.recordLogin(account.id(), now);
        return Optional.of(new Login(new AccountSession(account.id(), version, now.plus(SESSION_TTL)),
                SessionUser.from(account)));
    }

    Optional<SessionUser> activeUser(AccountSession session) {
        if (!clock.instant().isBefore(session.expiresAt())) {
            return Optional.empty();
        }
        return store.activeUser(session.id(), session.version());
    }

    static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private boolean matches(String password, String hash) {
        if ((hash.startsWith("$2") || hash.startsWith("{bcrypt}"))
                && password.getBytes(StandardCharsets.UTF_8).length > 72) {
            passwords.matches(password, dummyHash);
            return false;
        }
        return passwords.matches(password, hash);
    }

    record Login(AccountSession principal, SessionUser user) {}

    record AccountSession(UUID id, long version, Instant expiresAt) implements Principal, Serializable {
        @Override
        public String getName() {
            return id.toString();
        }
    }
}
