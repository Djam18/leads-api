package bj.acc.api.users;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class AccountMailQueue {

    private final JdbcClient jdbc;
    private final AccountLinkKey key;
    private final JavaMailSender sender;
    private final URI origin;
    private final String from;
    private final boolean enabled;

    AccountMailQueue(JdbcClient jdbc, AccountLinkKey key, JavaMailSender sender,
            @Value("${app.accounts.link-origin}") URI origin,
            @Value("${app.accounts.mail-from}") String from,
            @Value("${app.accounts.mail-enabled:true}") boolean enabled) {
        this.jdbc = jdbc;
        this.key = key;
        this.sender = sender;
        this.origin = origin;
        this.from = from;
        this.enabled = enabled;
        boolean allowedScheme = "https".equals(origin.getScheme()) || "http".equals(origin.getScheme()) && loopback(origin);
        boolean rootPath = "".equals(origin.getRawPath()) || "/".equals(origin.getRawPath());
        if (!allowedScheme || !rootPath || origin.getHost() == null || origin.getUserInfo() != null
                || origin.getQuery() != null || origin.getFragment() != null) {
            throw new IllegalArgumentException("ACCOUNT_LINK_ORIGIN doit désigner l’origine HTTPS du portail ou une adresse HTTP locale.");
        }
    }

    private static boolean loopback(URI origin) {
        return "localhost".equals(origin.getHost()) || "127.0.0.1".equals(origin.getHost()) || "[::1]".equals(origin.getHost());
    }

    @Scheduled(fixedDelayString = "${app.accounts.mail-delay:2000}")
    void process() {
        if (!enabled || !key.configured()) {
            return;
        }
        expireUnavailable();
        for (int i = 0; i < 10 && deliverNext(); i++) {
            // Bound each poll to keep the scheduler available.
        }
    }

    boolean deliverNext() {
        var pending = claim();
        if (pending.isEmpty()) {
            return false;
        }
        var job = pending.get();
        try {
            send(job);
        } catch (MailException failure) {
            finish(job, false);
            return true;
        }
        finish(job, true);
        return true;
    }

    private Optional<Job> claim() {
        UUID lease = UUID.randomUUID();
        return jdbc.sql("""
                WITH next_mail AS (
                    SELECT m.link_id, l.purpose, u.email
                    FROM account_mail m JOIN account_links l ON l.id = m.link_id JOIN users u ON u.id = l.user_id
                    WHERE m.state = 'queued' AND m.available_at <= now() AND m.attempts < 4
                      AND l.expires_at > now() AND l.used_at IS NULL AND l.revoked_at IS NULL
                      AND u.deleted_at IS NULL AND ((l.purpose = 'invite' AND u.activated_at IS NULL)
                        OR (l.purpose = 'reset' AND u.is_active AND l.auth_version = u.auth_version))
                    ORDER BY m.available_at, m.link_id LIMIT 1 FOR UPDATE OF m SKIP LOCKED
                )
                UPDATE account_mail m SET attempts = attempts + 1, available_at = now() + interval '1 minute',
                    lease_id = :lease
                FROM next_mail n WHERE m.link_id = n.link_id
                RETURNING m.link_id, n.email, n.purpose
                """).param("lease", lease).query((row, index) -> new Job(row.getObject("link_id", UUID.class),
                row.getString("email"), row.getString("purpose"), lease)).optional();
    }

    private void expireUnavailable() {
        jdbc.sql("""
                UPDATE account_mail m SET state = CASE WHEN m.attempts >= 4 THEN 'failed' ELSE 'cancelled' END,
                  lease_id = NULL
                FROM account_links l JOIN users u ON u.id = l.user_id
                WHERE m.link_id = l.id AND m.state = 'queued' AND m.available_at <= now()
                  AND (m.attempts >= 4 OR l.expires_at <= now() OR l.used_at IS NOT NULL
                    OR l.revoked_at IS NOT NULL OR u.deleted_at IS NOT NULL
                    OR (l.purpose = 'reset' AND (NOT u.is_active OR l.auth_version <> u.auth_version)))
                """).update();
    }

    private void finish(Job job, boolean sent) {
        jdbc.sql("""
                UPDATE account_mail SET state = CASE WHEN :sent THEN 'sent' WHEN attempts >= 4 THEN 'failed' ELSE 'queued' END,
                  available_at = now() + attempts * interval '15 seconds', lease_id = NULL
                WHERE link_id = :id AND lease_id = :lease
                """).param("sent", sent).param("id", job.id()).param("lease", job.lease()).update();
    }

    private void send(Job job) {
        boolean invite = "invite".equals(job.purpose());
        String fragment = invite ? "activation" : "reinitialisation";
        String url = origin.resolve("/").toString() + "#" + fragment + "/" + key.token(job.id());
        var message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(job.email());
        message.setSubject(invite ? "ACC — Activez votre compte" : "ACC — Réinitialisez votre mot de passe");
        message.setText(invite
                ? "Votre cabinet vous invite à rejoindre le portail ACC. Ce lien est valable 48 heures.\n\n" + url
                : "Une réinitialisation a été demandée pour votre compte ACC. Ce lien est valable une heure.\n\n" + url);
        sender.send(message);
    }

    private record Job(UUID id, String email, String purpose, UUID lease) {}

    @Configuration(proxyBeanMethods = false)
    @EnableScheduling
    static class Scheduling {}
}
