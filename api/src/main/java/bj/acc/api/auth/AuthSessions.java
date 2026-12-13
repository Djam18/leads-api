package bj.acc.api.auth;

import java.nio.charset.StandardCharsets;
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
    private final AuthStore store;
    private final AuthTokens tokens;
    private final PasswordEncoder passwords;
    private final Clock clock;
    private final String dummyHash;

    AuthSessions(AuthStore store, AuthTokens tokens, PasswordEncoder passwords, Clock clock) {
        this.store = store;
        this.tokens = tokens;
        this.passwords = passwords;
        this.clock = clock;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Transactional
    LoginResult login(String email, String password) {
        var account = store.lockAccount(normalizeEmail(email)).orElse(null);
        Instant now = clock.instant();
        if (account == null || !account.active() || account.lockedAt(now)) {
            matches(password, dummyHash);
            return LoginResult.denied();
        }
        if (!matches(password, account.passwordHash())) {
            int attempts = account.lockedUntil() == null ? account.failedAttempts() + 1 : 1;
            store.recordAttempts(account.id(), attempts, attempts >= MAX_ATTEMPTS ? now.plus(LOCK_TTL) : null, now);
            return LoginResult.denied();
        }
        store.recordAttempts(account.id(), 0, null, now);
        var sessionId = UUID.randomUUID();
        var refresh = tokens.refresh();
        store.createSession(sessionId, account.id(), AuthTokens.hash(refresh), now.plus(AuthTokens.IDLE_TTL), now);
        store.recordLogin(account.id(), now);
        return new LoginResult(issue(sessionId, SessionUser.from(account), refresh, now));
    }

    Optional<IssuedSession> refresh(String current) {
        if (!AuthTokens.validRefresh(current)) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        String next = tokens.refresh();
        return store.rotate(AuthTokens.hash(current), AuthTokens.hash(next), now, now.plus(AuthTokens.IDLE_TTL))
                .map(session -> issue(session.id(), session.user(), next, now));
    }

    Optional<SessionPrincipal> authenticate(String bearer) {
        Instant now = clock.instant();
        return tokens.parse(bearer).flatMap(claims ->
                store.touch(claims.sessionId(), claims.userId(), now, now.plus(AuthTokens.IDLE_TTL))
                        .map(user -> new SessionPrincipal(claims.sessionId(), user)));
    }

    void logout(SessionPrincipal principal, String refresh) {
        if (principal != null || AuthTokens.validRefresh(refresh)) {
            store.revoke(principal == null ? null : principal.sessionId(),
                    AuthTokens.validRefresh(refresh) ? AuthTokens.hash(refresh) : null, clock.instant());
        }
    }

    static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private IssuedSession issue(UUID sessionId, SessionUser user, String refresh, Instant now) {
        return new IssuedSession(tokens.access(sessionId, user.id(), now), refresh, user);
    }

    private boolean matches(String password, String hash) {
        return password.getBytes(StandardCharsets.UTF_8).length <= 72 && passwords.matches(password, hash);
    }

    record LoginResult(IssuedSession session) {
        static LoginResult denied() {
            return new LoginResult(null);
        }
    }

    record IssuedSession(String accessToken, String refreshToken, SessionUser user) {}
    record SessionPrincipal(UUID sessionId, SessionUser user) {}
}
