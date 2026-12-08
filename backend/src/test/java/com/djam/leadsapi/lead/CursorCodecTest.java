package com.djam.leadsapi.lead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.djam.leadsapi.common.error.ApiExceptions.InvalidCursorException;
import com.djam.leadsapi.lead.CursorCodec.CompositeCursor;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CursorCodecTest {

    @Test
    void roundTripsMicrosecondInstantAndUuidLosslessly() {
        Instant ts = Instant.parse("2026-12-08T09:15:42.987654Z");
        UUID id = UUID.fromString("4b91e7a2-58c1-4f9b-83b0-2a4c71d9f012");

        String token = CursorCodec.encode(ts, id);
        assertThat(token).doesNotContain("=").doesNotContain("+").doesNotContain("/");

        CompositeCursor decoded = CursorCodec.decode(token);
        assertThat(decoded.createdAt()).isEqualTo(ts);
        assertThat(decoded.id()).isEqualTo(id);
    }

    @Test
    void rejectsBlankNonBase64OrMalformedCursorPayloads() {
        assertThatThrownBy(() -> CursorCodec.decode(null)).isInstanceOf(InvalidCursorException.class);
        assertThatThrownBy(() -> CursorCodec.decode("   ")).isInstanceOf(InvalidCursorException.class);
        assertThatThrownBy(() -> CursorCodec.decode("%%%not-base64%%%")).isInstanceOf(InvalidCursorException.class);

        String missingSeparator = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("1765185000000000".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> CursorCodec.decode(missingSeparator)).isInstanceOf(InvalidCursorException.class);

        String invalidUuid = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("1765185000000000|not-a-uuid".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> CursorCodec.decode(invalidUuid)).isInstanceOf(InvalidCursorException.class);
    }
}
