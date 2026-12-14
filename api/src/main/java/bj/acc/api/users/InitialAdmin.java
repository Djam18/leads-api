package bj.acc.api.users;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Order(0)
class InitialAdmin implements ApplicationRunner {

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transaction;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    InitialAdmin(JdbcTemplate jdbc, TransactionTemplate transaction, PasswordEncoder passwords,
            @Value("${app.bootstrap.admin-email:}") String email,
            @Value("${app.bootstrap.admin-password:}") String password) {
        this.jdbc = jdbc;
        this.transaction = transaction;
        this.passwords = passwords;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isEmpty()) {
            return;
        }
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+") || email.length() > 254
                || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Vérifiez les paramètres du premier compte administrateur.");
        }

        transaction.executeWithoutResult(status -> {
            jdbc.execute("LOCK TABLE users IN SHARE ROW EXCLUSIVE MODE");
            jdbc.update("""
                    INSERT INTO users (id, email, full_name, password_hash, role)
                    SELECT ?, ?, 'Administration ACC', ?, 'admin'
                    WHERE NOT EXISTS (SELECT 1 FROM users)
                    """, UUID.randomUUID(), email, passwords.encode(password));
        });
    }
}
