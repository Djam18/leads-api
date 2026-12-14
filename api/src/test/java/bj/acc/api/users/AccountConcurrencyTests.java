package bj.acc.api.users;

import bj.acc.api.AbstractIntegrationTest;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class AccountConcurrencyTests extends AbstractIntegrationTest {

    @Autowired DataSource source;
    @Autowired JdbcClient root;
    @Autowired PasswordEncoder passwords;
    @Autowired AccountLinkKey key;

    @Test
    void simultaneousMutationsPreserveAnAdminAndConsumeTheInvitationOnce() throws Exception {
        String schema = "account_race_" + UUID.randomUUID().toString().replace("-", "");
        try {
            Flyway.configure().dataSource(source).schemas(schema).load().migrate();
            var transactions = new TransactionTemplate(new DataSourceTransactionManager(source));
            var service = new AccountAdministration(new AccountDirectory(root), new AccountLinks(root, key), passwords, Clock.systemUTC());
            UUID first = inSchema(transactions, schema, this::seedAdmin);
            UUID second = inSchema(transactions, schema, this::seedAdmin);

            assertThat(race(
                    () -> outcome(transactions, schema, () -> service.action(first, first, AccountAdministration.Action.DISABLE)),
                    () -> outcome(transactions, schema, () -> service.action(second, second, AccountAdministration.Action.DISABLE))))
                    .containsExactlyInAnyOrder("OK", "ACCOUNT_LAST_ADMIN");

            UUID active = inSchema(transactions, schema, () ->
                    root.sql("SELECT id FROM users WHERE is_active AND role = 'admin'").query(UUID.class).single());
            var account = inSchema(transactions, schema, () ->
                    service.invite(active, "race@acc.test", "Compte test", UserRole.ASSISTANT));
            UUID link = inSchema(transactions, schema, () -> root.sql("SELECT id FROM account_links WHERE user_id = :id")
                    .param("id", account.id()).query(UUID.class).single());
            String token = key.token(link);
            assertThat(race(
                    () -> outcome(transactions, schema, () -> service.complete(token, "Premier mot de passe", AccountLinks.Purpose.INVITE)),
                    () -> outcome(transactions, schema, () -> service.complete(token, "Deuxième mot de passe", AccountLinks.Purpose.INVITE))))
                    .containsExactlyInAnyOrder("OK", "ACCOUNT_LINK_INVALID");
        } finally {
            root.sql("DROP SCHEMA IF EXISTS " + schema + " CASCADE").update();
        }
    }

    private UUID seedAdmin() {
        UUID id = UUID.randomUUID();
        root.sql("INSERT INTO users (id, email, full_name, role, password_hash) VALUES (:id, :email, 'Admin', 'admin', :hash)")
                .param("id", id).param("email", id + "@acc.test")
                .param("hash", passwords.encode("Mot de passe admin")).update();
        return id;
    }

    private <T> T inSchema(TransactionTemplate transactions, String schema, Supplier<T> operation) {
        return transactions.execute(status -> {
            root.sql("SET LOCAL search_path TO " + schema).update();
            return operation.get();
        });
    }

    private String outcome(TransactionTemplate transactions, String schema, Runnable mutation) {
        try {
            return inSchema(transactions, schema, () -> {
                mutation.run();
                return "OK";
            });
        } catch (AccountProblem problem) {
            return problem.code();
        }
    }

    private static List<String> race(Callable<String> first, Callable<String> second) throws Exception {
        var start = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var left = executor.submit(() -> { start.await(); return first.call(); });
            var right = executor.submit(() -> { start.await(); return second.call(); });
            start.countDown();
            return List.of(left.get(20, TimeUnit.SECONDS), right.get(20, TimeUnit.SECONDS));
        }
    }
}
