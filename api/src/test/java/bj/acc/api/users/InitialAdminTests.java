package bj.acc.api.users;

import bj.acc.api.AbstractIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class InitialAdminTests extends AbstractIntegrationTest {

    private static final String EMAIL = "admin@acc.test";
    private static final String PASSWORD = "Mot de passe local ACC";

    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired PasswordEncoder passwords;

    @Test
    void emptyDatabaseGetsOneActiveAdminWithAHashedPassword() {
        seed(" ADMIN@ACC.TEST ", PASSWORD);

        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Long.class)).isEqualTo(1);
        var admin = jdbc.queryForMap("SELECT email, role, is_active, password_hash FROM users");
        assertThat(admin).containsEntry("email", EMAIL).containsEntry("role", "admin").containsEntry("is_active", true);
        String hash = (String) admin.get("password_hash");
        assertThat(hash).startsWith("{argon2id}$argon2id$").isNotEqualTo(PASSWORD);
        assertThat(passwords.matches(PASSWORD, hash)).isTrue();
    }

    @Test
    void changingBootstrapSettingsDoesNotResetAnExistingAdmin() {
        seed(EMAIL, PASSWORD);
        String original = jdbc.queryForObject("SELECT password_hash FROM users WHERE email = ?", String.class, EMAIL);

        seed(EMAIL, "Un autre mot de passe");
        seed("autre-admin@acc.test", "Un autre mot de passe");

        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT password_hash FROM users WHERE email = ?", String.class, EMAIL))
                .isEqualTo(original);
    }

    @Test
    void existingNonAdminAccountAlsoPreventsBootstrap() {
        jdbc.update("INSERT INTO users (id, email, full_name, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                UUID.randomUUID(), "agent@acc.test", "Agent", passwords.encode(PASSWORD), "assistant");

        seed(EMAIL, PASSWORD);

        assertThat(jdbc.queryForList("SELECT email FROM users", String.class)).containsExactly("agent@acc.test");
    }

    @Test
    void bootstrapMayBeOmitted() {
        seed("", "");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Long.class)).isZero();
    }

    @ParameterizedTest
    @CsvSource({
            "'', 'Mot de passe local ACC'",
            "'admin@acc.test', ''",
            "'adresse-invalide', 'Mot de passe local ACC'",
            "'admin@acc.test', 'tropcourt'"
    })
    void invalidOrPartialConfigurationCannotSeedAnAccount(String email, String password) {
        assertThatThrownBy(() -> seed(email, password))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Vérifiez les paramètres du premier compte administrateur.");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Long.class)).isZero();
    }

    private void seed(String email, String password) {
        new InitialAdmin(jdbc, transactions, passwords, email, password).run(null);
    }
}
