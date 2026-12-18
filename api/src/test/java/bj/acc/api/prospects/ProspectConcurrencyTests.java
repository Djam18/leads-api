package bj.acc.api.prospects;

import bj.acc.api.AbstractIntegrationTest;
import bj.acc.api.auth.SessionUser;
import bj.acc.api.users.UserRole;
import java.util.List;
import java.util.UUID;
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
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;

class ProspectConcurrencyTests extends AbstractIntegrationTest {
    @Autowired DataSource dataSource;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;

    @Test
    void simultaneousCreatesWithTheSamePhoneRequireAnExplicitOverride() throws Exception {
        String schema = "prospect_race_" + UUID.randomUUID().toString().replace("-", "");
        var transactions = new TransactionTemplate(new DataSourceTransactionManager(dataSource));
        try {
            Flyway.configure().dataSource(dataSource).schemas(schema).load().migrate();
            var register = new ProspectRegister(new ProspectStore(jdbc, json));
            var first = scoped(transactions, schema, this::manager);
            var second = scoped(transactions, schema, this::manager);
            var input = new Prospect.Input("Test concurrent", "0197550011", null, null, Prospect.Line.motor,
                    null, null, null, null, null);
            var start = new CountDownLatch(1);
            try (var workers = Executors.newFixedThreadPool(2)) {
                var left = workers.submit(() -> submit(start, transactions, schema, register, first, input));
                var right = workers.submit(() -> submit(start, transactions, schema, register, second, input));
                start.countDown();
                assertThat(List.of(left.get(15, TimeUnit.SECONDS), right.get(15, TimeUnit.SECONDS)))
                        .containsExactlyInAnyOrder("created", "PROSPECT_DUPLICATE");
            }
            assertThat(scoped(transactions, schema, () ->
                    jdbc.sql("SELECT count(*) FROM prospects").query(Long.class).single())).isEqualTo(1L);
        } finally {
            jdbc.sql("DROP SCHEMA IF EXISTS " + schema + " CASCADE").update();
        }
    }

    private SessionUser manager() {
        UUID id = UUID.randomUUID();
        String email = id + "@acc.test";
        jdbc.sql("""
                INSERT INTO users (id, email, full_name, role, password_hash)
                VALUES (:id, :email, 'Gestionnaire', 'account_manager', 'fixture')
                """).param("id", id).param("email", email).update();
        return new SessionUser(id, email, "Gestionnaire", UserRole.ACCOUNT_MANAGER);
    }

    private String submit(CountDownLatch start, TransactionTemplate transactions, String schema, ProspectRegister register,
            SessionUser actor, Prospect.Input input) throws InterruptedException {
        if (!start.await(10, TimeUnit.SECONDS)) throw new IllegalStateException("The concurrency test did not start.");
        try {
            scoped(transactions, schema, () -> register.create(actor, input));
            return "created";
        } catch (ProspectProblem problem) {
            return problem.code;
        }
    }

    private <T> T scoped(TransactionTemplate transactions, String schema, Supplier<T> action) {
        return transactions.execute(status -> {
            jdbc.sql("SET LOCAL search_path TO " + schema).update();
            return action.get();
        });
    }
}
