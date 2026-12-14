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
                SELECT id, email, full_name, role, password_hash, is_active, failed_attempts, locked_until, auth_version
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

    Optional<SessionUser> activeUser(UUID id, long authVersion) {
        return jdbc.sql("""
                SELECT id, email, full_name, role FROM users
                WHERE id = :id AND auth_version = :authVersion AND is_active AND deleted_at IS NULL
                """)
                .param("id", id)
                .param("authVersion", authVersion)
                .query((row, rowNumber) -> user(row))
                .optional();
    }

    long upgradePassword(UUID id, String hash) {
        return jdbc.sql("""
                UPDATE users SET password_hash = :hash WHERE id = :id RETURNING auth_version
                """)
                .param("id", id)
                .param("hash", hash)
                .query(Long.class)
                .single();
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
                lockedUntil == null ? null : lockedUntil.toInstant(), row.getLong("auth_version"));
    }

    private static SessionUser user(ResultSet row) throws SQLException {
        return new SessionUser(row.getObject("id", UUID.class), row.getString("email"),
                row.getString("full_name"), UserRole.fromCode(row.getString("role")));
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
