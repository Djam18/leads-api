package com.djam.leadsapi.lead;

import com.djam.leadsapi.common.error.ApiExceptions.InvalidCursorException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

public final class CursorCodec {

    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    public record CompositeCursor(Instant createdAt, UUID id) {
    }

    private CursorCodec() {
    }

    public static String encode(Instant createdAt, UUID id) {
        long epochMicros = Math.addExact(
                Math.multiplyExact(createdAt.getEpochSecond(), 1_000_000L),
                createdAt.getNano() / 1_000L);
        String raw = epochMicros + "|" + id;
        return ENCODER.encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public static CompositeCursor decode(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidCursorException("Pagination cursor must not be blank.");
        }
        try {
            String raw = new String(DECODER.decode(token.trim()), StandardCharsets.UTF_8);
            int sep = raw.indexOf('|');
            if (sep <= 0 || sep == raw.length() - 1) {
                throw new InvalidCursorException("Malformed pagination cursor payload.");
            }
            long epochMicros = Long.parseLong(raw.substring(0, sep));
            long epochSecond = Math.floorDiv(epochMicros, 1_000_000L);
            long microsRemainder = Math.floorMod(epochMicros, 1_000_000L);
            Instant instant = Instant.ofEpochSecond(epochSecond, microsRemainder * 1_000L);
            UUID id = UUID.fromString(raw.substring(sep + 1));
            return new CompositeCursor(instant, id);
        } catch (InvalidCursorException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new InvalidCursorException("Cursor parameter could not be decoded.");
        }
    }
}
