package bj.acc.api.auth;

import bj.acc.api.users.UserRole;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AuthStore {

    private final JdbcClient jdbc;

    AuthStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Optional<AuthAccount> lockAccount(String email) {
        return jdbc.sql("""
                SELECT id, email, full_name, role, password_hash, is_active, failed_attempts, locked_until
                FROM users WHERE email = :email AND deleted_at IS NULL FOR UPDATE
                """)
                .param("email", email)
                .query(AuthStore::account)
                .optional();
    }

    void recordAttempts(UUID id, int attempts, Instant lockedUntil, Instant now) {
        jdbc.sql("""
                UPDATE users SET failed_attempts = :attempts, locked_until = :lockedUntil, updated_at = :now
                WHERE id = :id
                """)
                .param("attempts", attempts)
                .param("lockedUntil", lockedUntil == null ? null : utc(lockedUntil))
                .param("now", utc(now))
                .param("id", id)
                .update();
    }

    void createSession(UUID id, UUID userId, String hash, Instant expiresAt, Instant now) {
        jdbc.sql("""
                INSERT INTO auth_sessions (id, user_id, refresh_hash, expires_at, created_at)
                VALUES (:id, :userId, :hash, :expiresAt, :now)
                """)
                .param("id", id)
                .param("userId", userId)
                .param("hash", hash)
                .param("expiresAt", utc(expiresAt))
                .param("now", utc(now))
                .update();
    }

    Optional<ActiveSession> rotate(String currentHash, String newHash, Instant now, Instant expiresAt) {
        return jdbc.sql("""
                UPDATE auth_sessions s SET refresh_hash = :newHash, expires_at = :expiresAt
                FROM users u
                WHERE s.user_id = u.id AND u.is_active AND u.deleted_at IS NULL
                  AND s.refresh_hash = :currentHash AND s.revoked_at IS NULL AND s.expires_at > :now
                RETURNING s.id AS session_id, u.id, u.email, u.full_name, u.role
                """)
                .param("newHash", newHash)
                .param("expiresAt", utc(expiresAt))
                .param("currentHash", currentHash)
                .param("now", utc(now))
                .query((row, rowNumber) -> new ActiveSession(row.getObject("session_id", UUID.class), user(row)))
                .optional();
    }

    Optional<SessionUser> touch(UUID id, UUID userId, Instant now, Instant expiresAt) {
        return jdbc.sql("""
                UPDATE auth_sessions s SET expires_at = greatest(s.expires_at, :expiresAt)
                FROM users u
                WHERE s.id = :id AND s.user_id = :userId AND u.id = s.user_id
                  AND u.is_active AND u.deleted_at IS NULL AND s.revoked_at IS NULL AND s.expires_at > :now
                RETURNING u.id, u.email, u.full_name, u.role
                """)
                .param("expiresAt", utc(expiresAt))
                .param("id", id)
                .param("userId", userId)
                .param("now", utc(now))
                .query((row, rowNumber) -> user(row))
                .optional();
    }

    void revoke(UUID sessionId, String refreshHash, Instant now) {
        jdbc.sql("""
                UPDATE auth_sessions SET revoked_at = :now
                WHERE revoked_at IS NULL AND (id = :sessionId OR refresh_hash = :refreshHash)
                """)
                .param("now", utc(now))
                .param("sessionId", sessionId)
                .param("refreshHash", refreshHash)
                .update();
    }

    void recordLogin(UUID userId, Instant now) {
        jdbc.sql("""
                INSERT INTO audit_log (actor_id, action, target_type, target_id, created_at)
                VALUES (:userId, 'auth.login', 'user', :userId, :now)
                """)
                .param("userId", userId)
                .param("now", utc(now))
                .update();
    }

    private static AuthAccount account(ResultSet row, int rowNumber) throws SQLException {
        SessionUser user = user(row);
        OffsetDateTime lockedUntil = row.getObject("locked_until", OffsetDateTime.class);
        return new AuthAccount(user.id(), user.email(), user.fullName(), user.role(), row.getString("password_hash"),
                row.getBoolean("is_active"), row.getInt("failed_attempts"),
                lockedUntil == null ? null : lockedUntil.toInstant());
    }

    private static SessionUser user(ResultSet row) throws SQLException {
        return new SessionUser(row.getObject("id", UUID.class), row.getString("email"),
                row.getString("full_name"), UserRole.fromCode(row.getString("role")));
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }

    record ActiveSession(UUID id, SessionUser user) {}
}
