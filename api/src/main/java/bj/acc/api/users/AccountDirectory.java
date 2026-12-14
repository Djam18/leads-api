package bj.acc.api.users;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AccountDirectory {

    private static final String STATUS = """
            CASE WHEN u.activated_at IS NULL THEN 'INVITED' WHEN NOT u.is_active THEN 'DISABLED'
                 WHEN u.locked_until > now() THEN 'LOCKED' ELSE 'ACTIVE' END
            """;
    private static final String DIRECTORY = """
            SELECT u.id, u.email, u.full_name, u.role, %s AS account_status,
                   delivery.purpose, delivery.state
            FROM users u
            LEFT JOIN LATERAL (
                SELECT l.purpose, CASE WHEN l.expires_at <= now() AND l.used_at IS NULL
                                       AND l.revoked_at IS NULL THEN 'expired' ELSE m.state END AS state
                FROM account_links l JOIN account_mail m ON m.link_id = l.id
                WHERE l.user_id = u.id
                ORDER BY m.created_at DESC, l.id DESC LIMIT 1
            ) delivery ON true
            WHERE u.deleted_at IS NULL
            """.formatted(STATUS);
    private static final String FILTER = """
             AND (:q = '' OR strpos(lower(u.email), lower(:q)) > 0 OR strpos(lower(u.full_name), lower(:q)) > 0)
             AND (:status = '' OR (%s) = :status)
            """.formatted(STATUS);

    private final JdbcClient jdbc;

    AccountDirectory(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Page search(String query, AccountView.Status status, int page, int size) {
        String filter = status == null ? "" : status.name();
        long total = jdbc.sql("SELECT count(*) FROM users u WHERE u.deleted_at IS NULL" + FILTER)
                .param("q", query).param("status", filter).query(Long.class).single();
        var items = jdbc.sql(DIRECTORY + FILTER + " ORDER BY lower(u.full_name), u.id LIMIT :size OFFSET :offset")
                .param("q", query).param("status", filter).param("size", size).param("offset", (long) (page - 1) * size)
                .query(AccountDirectory::view).list();
        return new Page(items, total, page, size);
    }

    AccountView view(UUID id) {
        return jdbc.sql(DIRECTORY + " AND u.id = :id").param("id", id).query(AccountDirectory::view).single();
    }

    void serializeMutations() {
        jdbc.sql("SELECT pg_advisory_xact_lock(72641191)").query((row, index) -> true).single();
    }

    Optional<Account> lock(UUID id) {
        return jdbc.sql("""
                SELECT id, email, full_name, role, is_active, activated_at IS NOT NULL AS activated, auth_version
                FROM users WHERE id = :id AND deleted_at IS NULL FOR UPDATE
                """).param("id", id).query((row, index) -> new Account(row.getObject("id", UUID.class),
                row.getString("email"), UserRole.fromCode(row.getString("role")), row.getBoolean("is_active"),
                row.getBoolean("activated"), row.getLong("auth_version"))).optional();
    }

    boolean invite(UUID id, String email, String name, UserRole role) {
        return jdbc.sql("""
                INSERT INTO users (id, email, full_name, role, is_active, activated_at)
                VALUES (:id, :email, :name, :role, false, NULL)
                ON CONFLICT (email) DO NOTHING
                """).param("id", id).param("email", email).param("name", name).param("role", role.code()).update() == 1;
    }

    long activeAdmins() {
        return jdbc.sql("""
                SELECT count(*) FROM users WHERE role = 'admin' AND is_active AND deleted_at IS NULL
                """).query(Long.class).single();
    }

    void update(UUID id, String name, UserRole role) {
        jdbc.sql("UPDATE users SET full_name = :name, role = :role, updated_at = now() WHERE id = :id")
                .param("id", id).param("name", name).param("role", role.code()).update();
    }

    void changeState(UUID id, boolean active) {
        jdbc.sql("UPDATE users SET is_active = :active, updated_at = now() WHERE id = :id")
                .param("id", id).param("active", active).update();
    }

    void unlock(UUID id) {
        jdbc.sql("UPDATE users SET locked_until = NULL, failed_attempts = 0, updated_at = now() WHERE id = :id")
                .param("id", id).update();
    }

    void changePassword(UUID id, String hash) {
        jdbc.sql("""
                UPDATE users SET password_hash = :hash, activated_at = coalesce(activated_at, now()),
                  is_active = true, locked_until = NULL, failed_attempts = 0, updated_at = now() WHERE id = :id
                """).param("id", id).param("hash", hash).update();
    }

    void audit(UUID actor, UUID target, String action) {
        jdbc.sql("INSERT INTO audit_log (actor_id, target_id, target_type, action) VALUES (:actor, :target, 'user', :action)")
                .param("actor", actor).param("target", target).param("action", action).update();
    }

    private static AccountView view(ResultSet row, int index) throws SQLException {
        String purpose = row.getString("purpose");
        var delivery = purpose == null ? null : new AccountView.Delivery(purpose, row.getString("state"));
        return new AccountView(row.getObject("id", UUID.class), row.getString("email"), row.getString("full_name"),
                UserRole.fromCode(row.getString("role")), AccountView.Status.valueOf(row.getString("account_status")), delivery);
    }

    record Account(UUID id, String email, UserRole role, boolean active, boolean activated, long authVersion) {}
    record Page(List<AccountView> items, long total, int page, int perPage) {}
}
