package bj.acc.api.users;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
class AccountLinkKey {

    private final byte[] secret;

    AccountLinkKey(@Value("${app.accounts.link-secret:}") String configuredSecret) {
        this.secret = configuredSecret.isBlank() ? new byte[0] : Base64.getDecoder().decode(configuredSecret);
        if (secret.length != 0 && secret.length < 32) {
            throw new IllegalArgumentException("ACCOUNT_LINK_SECRET doit contenir au moins 32 octets encodés en Base64.");
        }
    }

    boolean configured() {
        return secret.length > 0;
    }

    String token(UUID id) {
        if (!configured()) {
            throw new AccountProblem(HttpStatus.SERVICE_UNAVAILABLE, "ACCOUNT_LINKS_UNAVAILABLE",
                    "L’envoi des liens est indisponible. Contactez la personne chargée du portail.");
        }
        try {
            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(mac.doFinal(id.toString().getBytes(StandardCharsets.US_ASCII)));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Account link signing unavailable", failure);
        }
    }

    static byte[] digest(String token) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.US_ASCII));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Account link digest unavailable", failure);
        }
    }
}
