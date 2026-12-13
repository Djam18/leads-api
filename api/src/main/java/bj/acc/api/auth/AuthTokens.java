package bj.acc.api.auth;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
class AuthTokens {

    static final Duration ACCESS_TTL = Duration.ofMinutes(15);
    static final Duration IDLE_TTL = Duration.ofHours(8);
    private static final String ISSUER = "acc-api";

    private final SecureRandom random = new SecureRandom();
    private final SecretKey key;
    private final JwtParser parser;

    AuthTokens(@Value("${app.auth.jwt-secret}") String secret, Clock clock) {
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        parser = Jwts.parser().verifyWith(key).requireIssuer(ISSUER)
                .clock(() -> Date.from(clock.instant())).build();
    }

    String access(UUID sessionId, UUID userId, Instant now) {
        return Jwts.builder().issuer(ISSUER).subject(userId.toString()).claim("sid", sessionId.toString())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plus(ACCESS_TTL)))
                .signWith(key, Jwts.SIG.HS256).compact();
    }

    Optional<AccessClaims> parse(String token) {
        try {
            var claims = parser.parseSignedClaims(token).getPayload();
            return Optional.of(new AccessClaims(
                    UUID.fromString(claims.get("sid", String.class)), UUID.fromString(claims.getSubject())));
        } catch (JwtException | IllegalArgumentException | NullPointerException exception) {
            return Optional.empty();
        }
    }

    String refresh() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static boolean validRefresh(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    static String hash(String refresh) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(refresh.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 indisponible", exception);
        }
    }

    record AccessClaims(UUID sessionId, UUID userId) {}
}
