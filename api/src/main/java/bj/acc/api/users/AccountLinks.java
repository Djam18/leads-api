package bj.acc.api.users;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class AccountLinks {

    private final JdbcClient jdbc;
    private final AccountLinkKey key;

    AccountLinks(JdbcClient jdbc, AccountLinkKey key) {
        this.jdbc = jdbc;
        this.key = key;
    }

    void issue(AccountDirectory.Account user, Purpose purpose, Instant now) {
        UUID id = UUID.randomUUID();
        byte[] digest = AccountLinkKey.digest(key.token(id));
        jdbc.sql("""
                UPDATE account_links SET revoked_at = :now
                WHERE user_id = :user AND purpose = :purpose AND used_at IS NULL AND revoked_at IS NULL
                """).param("now", now.atOffset(ZoneOffset.UTC)).param("user", user.id()).param("purpose", purpose.code())
                .update();
        jdbc.sql("""
                INSERT INTO account_links (id, user_id, purpose, digest, auth_version, expires_at)
                VALUES (:id, :user, :purpose, :digest, :version, :expires)
                """).param("id", id).param("user", user.id()).param("purpose", purpose.code()).param("digest", digest)
                .param("version", user.authVersion()).param("expires", now.plus(purpose.ttl).atOffset(ZoneOffset.UTC)).update();
        jdbc.sql("INSERT INTO account_mail (link_id, created_at, available_at) VALUES (:id, :now, :now)")
                .param("id", id).param("now", now.atOffset(ZoneOffset.UTC)).update();
    }

    Optional<UUID> owner(String token, Purpose purpose) {
        return jdbc.sql("SELECT user_id FROM account_links WHERE digest = :digest AND purpose = :purpose")
                .param("digest", AccountLinkKey.digest(token)).param("purpose", purpose.code()).query(UUID.class).optional();
    }

    boolean consume(String token, Purpose purpose, AccountDirectory.Account user, Instant now) {
        return jdbc.sql("""
                UPDATE account_links SET used_at = :now
                WHERE digest = :digest AND purpose = :purpose AND user_id = :user
                  AND expires_at > :now AND revoked_at IS NULL AND used_at IS NULL
                  AND (purpose = 'invite' OR auth_version = :version)
                """).param("digest", AccountLinkKey.digest(token)).param("purpose", purpose.code())
                .param("user", user.id()).param("now", now.atOffset(ZoneOffset.UTC))
                .param("version", user.authVersion()).update() == 1;
    }

    enum Purpose {
        INVITE(Duration.ofHours(48)), RESET(Duration.ofHours(1));

        private final Duration ttl;

        Purpose(Duration ttl) { this.ttl = ttl; }

        String code() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
}
