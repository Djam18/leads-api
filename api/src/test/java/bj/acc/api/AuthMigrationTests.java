package bj.acc.api;

import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class AuthMigrationTests extends AbstractIntegrationTest {

    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    @Test
    void migrationPreservesTheLegacyAccountButRevokesTheJwtSession() {
        String schema = "migration_" + UUID.randomUUID().toString().replace("-", "");
        UUID accountId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        String hash = new BCryptPasswordEncoder().encode("Mot de passe de la migration");

        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).target("1").load().migrate();
            jdbc.update("INSERT INTO " + schema + ".users (id, email, full_name, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                    accountId, "historique@acc.test", "Compte historique", hash, "admin");
            jdbc.update("""
                    INSERT INTO %s.auth_sessions (id, user_id, refresh_hash, expires_at)
                    VALUES (?, ?, ?, now() + interval '1 hour')
                    """.formatted(schema), sessionId, accountId, "legacy-refresh-digest");

            Flyway.configure().dataSource(dataSource).schemas(schema).load().migrate();

            var account = jdbc.queryForMap("SELECT email, password_hash, auth_version FROM " + schema + ".users WHERE id = ?",
                    accountId);
            assertThat(account).containsEntry("email", "historique@acc.test")
                    .containsEntry("password_hash", hash).containsEntry("auth_version", 0L);
            assertThat(jdbc.queryForObject("SELECT revoked_at IS NOT NULL FROM " + schema + ".auth_sessions WHERE id = ?",
                    Boolean.class, sessionId)).isTrue();
            assertThat(jdbc.queryForObject("SELECT count(*) FROM " + schema + ".spring_session", Long.class)).isZero();
        } finally {
            jdbc.execute("DROP SCHEMA IF EXISTS " + schema + " CASCADE");
        }
    }
}
