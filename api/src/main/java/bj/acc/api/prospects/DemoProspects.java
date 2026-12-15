package bj.acc.api.prospects;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(2)
@ConditionalOnProperty(name = "app.demo.prospects", havingValue = "true")
class DemoProspects implements ApplicationRunner {
    private static final String DEMO_OWNERS = ProspectQueries.seed("demo-owners");
    private static final String LOCK_DEMO = ProspectQueries.seed("lock-demo");
    private static final String INSERT_DEMO = ProspectQueries.seed("insert-demo");

    private static final String FOLLOW_UPS = ProspectQueries.seed("follow-ups");
    private final JdbcClient sql;

    DemoProspects(JdbcClient sql) {
        this.sql = sql;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        var owners = sql.sql(DEMO_OWNERS).query(java.util.UUID.class).list();
        if (owners.isEmpty()) {
            throw new IllegalStateException("Créez un gestionnaire actif ou activez ACC_DEMO_ACCOUNTS avant ACC_DEMO_PROSPECTS.");
        }

        // Only serialize repeat invocations of this opt-in fixture.
        sql.sql(LOCK_DEMO).query((row, index) -> true).single();
        for (int i = 0; i < owners.size(); i++) {
            sql.sql(INSERT_DEMO).param("owner", owners.get(i)).param("count", owners.size()).param("position", i).update();
        }
        sql.sql(FOLLOW_UPS).update();
    }
}
