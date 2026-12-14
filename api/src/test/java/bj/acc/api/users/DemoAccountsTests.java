package bj.acc.api.users;

import bj.acc.api.AbstractIntegrationTest;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class DemoAccountsTests extends AbstractIntegrationTest {

    private static final String DEMO_PASSWORD = "Mot de passe des comptes de test";

    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;
    @Autowired PasswordEncoder passwords;
    @Autowired AccountDirectory accounts;

    @Test
    void demoSeedsThreeDistinctPagesAndPreservesChangesWhenRunAgain() {
        new InitialAdmin(jdbc, transactions, passwords, "admin@acc.test", DEMO_PASSWORD).run(null);
        var seed = new DemoAccounts(jdbc, passwords, DEMO_PASSWORD);
        seed.run(null);
        seed.run(null);

        var ids = new HashSet<>();
        for (int page = 1; page <= 3; page++) {
            var result = accounts.search("", null, page, 20);
            assertThat(result.total()).isEqualTo(55);
            assertThat(result.items()).hasSize(page == 3 ? 15 : 20);
            for (var account : result.items()) {
                assertThat(ids.add(account.id())).isTrue();
            }
        }
        assertThat(List.of(AccountView.Status.values()).stream()
                .map(status -> accounts.search("@acc.test", status, 1, 20).total()).toList())
                .containsExactly(37L, 6L, 6L, 6L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users WHERE role = 'admin'", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM account_mail", Long.class)).isZero();

        jdbc.update("UPDATE users SET full_name = 'Nom modifié' WHERE email = 'demo-01@acc.test'");
        seed.run(null);
        assertThat(jdbc.queryForObject("SELECT full_name FROM users WHERE email = 'demo-01@acc.test'", String.class))
                .isEqualTo("Nom modifié");
        assertThat(passwords.matches(DEMO_PASSWORD, jdbc.queryForObject(
                "SELECT password_hash FROM users WHERE email = 'demo-01@acc.test'", String.class))).isTrue();
    }

    @Test
    void demoRequiresAnExistingActiveAdministrator() {
        assertThatThrownBy(() -> new DemoAccounts(jdbc, passwords, DEMO_PASSWORD).run(null))
                .isInstanceOf(IllegalStateException.class);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users", Long.class)).isZero();
    }
}
