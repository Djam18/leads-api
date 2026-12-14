package bj.acc.api.users;

import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Order(1)
@ConditionalOnProperty(name = "app.demo.accounts", havingValue = "true")
class DemoAccounts implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwords;
    private final String demoPassword;

    DemoAccounts(JdbcTemplate jdbc, PasswordEncoder passwords, @Value("${app.demo.account-password:}") String demoPassword) {
        this.jdbc = jdbc;
        this.passwords = passwords;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!demoPassword.isEmpty() && (demoPassword.length() < 12 || demoPassword.length() > 72)) {
            throw new IllegalArgumentException("ACC_DEMO_ACCOUNT_PASSWORD doit contenir entre 12 et 72 caractères.");
        }
        Boolean adminExists = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM users WHERE role = 'admin' AND is_active AND deleted_at IS NULL)
                """, Boolean.class);
        if (!Boolean.TRUE.equals(adminExists)) {
            throw new IllegalStateException("Amorcez d’abord le compte administrateur avant de charger le jeu de démo W-02.");
        }

        String hash = passwords.encode(demoPassword.isEmpty() ? UUID.randomUUID().toString() : demoPassword);
        jdbc.update("""
                INSERT INTO users (id, email, full_name, role, password_hash, is_active,
                                   activated_at, failed_attempts, locked_until)
                SELECT gen_random_uuid(), 'demo-' || lpad(n::text, 2, '0') || '@acc.test',
                    (ARRAY['Aïcha', 'Boris', 'Camille', 'Diane', 'Élias', 'Fanta', 'Gisèle', 'Hugo', 'Inès'])[1 + (n - 1) % 9]
                    || ' ' || (ARRAY['Adjovi', 'Amoussou', 'Dossou', 'Gandonou', 'Hounton', 'Sossa'])[1 + (n - 1) / 9],
                    (ARRAY['assistant', 'account_manager', 'sales_manager'])[1 + ((n - 1) / 9) % 3],
                    CASE WHEN n % 9 <> 7 THEN ? END,
                    n % 9 NOT IN (7, 8),
                    CASE WHEN n % 9 <> 7 THEN now() END,
                    CASE WHEN n % 9 = 0 THEN 5 ELSE 0 END,
                    CASE WHEN n % 9 = 0 THEN now() + interval '15 minutes' END
                FROM generate_series(1, 54) AS series(n)
                ON CONFLICT (email) DO NOTHING
                """, hash);
    }
}
