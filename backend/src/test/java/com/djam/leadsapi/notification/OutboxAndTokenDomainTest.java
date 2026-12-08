package com.djam.leadsapi.notification;

import static org.assertj.core.api.Assertions.assertThat;

import com.djam.leadsapi.auth.RefreshToken;
import com.djam.leadsapi.lead.IdempotencyRecord;
import com.djam.leadsapi.notification.OutboxMessage.OutboxChannel;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OutboxAndTokenDomainTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID LEAD_ID = UUID.fromString("33333333-0000-4000-8000-000000000001");
    private static final UUID ADVISOR_ID = UUID.fromString("22222222-0000-4000-8000-000000000001");
    private static final Instant NOW = Instant.parse("2026-12-08T09:00:00Z");

    @Test
    void transitionsOutboxMessageThroughBackoffDeadLetterAndSupervisorReplay() {
        OutboxMessage msg = OutboxMessage.createPending(
                TENANT_ID, LEAD_ID, "LEAD_CONFIRMATION_REQUESTED", OutboxChannel.WHATSAPP, "{}", NOW);

        // Cannot reset a PENDING message
        assertThat(msg.resetForRetry(NOW)).isFalse();

        // First 2 failures keep status PENDING and truncate oversized error strings to 500 chars
        String longError = "E".repeat(650);
        msg.recordFailure(longError, 3, NOW.plusSeconds(10), NOW);
        assertThat(msg.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(msg.getAttemptCount()).isEqualTo((short) 1);
        assertThat(msg.getLastError()).hasSize(500);

        msg.recordFailure(null, 3, NOW.plusSeconds(30), NOW);
        assertThat(msg.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(msg.getLastError()).isEqualTo("Unknown gateway error");

        // 3rd failure hits maxAttempts -> FAILED dead-letter
        Instant failTime = NOW.plusSeconds(60);
        msg.recordFailure("503 Gateway Unavailable", 3, failTime.plusSeconds(60), failTime);
        assertThat(msg.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(msg.getProcessedAt()).isEqualTo(failTime);

        // Supervisor replay resets back to PENDING with 0 attempts
        Instant replayTime = failTime.plusSeconds(120);
        assertThat(msg.resetForRetry(replayTime)).isTrue();
        assertThat(msg.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(msg.getAttemptCount()).isZero();
        assertThat(msg.getProcessedAt()).isNull();

        // Successful delivery marks SENT and clears lastError
        msg.markSent(replayTime.plusSeconds(2));
        assertThat(msg.getStatus()).isEqualTo(OutboxStatus.SENT);
        assertThat(msg.getLastError()).isNull();
    }

    @Test
    void evaluatesRefreshTokenUsabilityAndIdempotencyExpirationBoundaries() {
        RefreshToken token = new RefreshToken(
                UUID.randomUUID(), TENANT_ID, ADVISOR_ID, "a".repeat(64), NOW.plusSeconds(3600), null, NOW);
        assertThat(token.isUsableAt(NOW.plusSeconds(60))).isTrue();
        assertThat(token.isUsableAt(NOW.plusSeconds(3600))).isFalse();

        token.revoke(NOW.plusSeconds(120));
        assertThat(token.isUsableAt(NOW.plusSeconds(121))).isFalse();

        IdempotencyRecord record = new IdempotencyRecord(
                TENANT_ID, "idem-key-01", "POST /leads", "b".repeat(64), (short) 201, "{}", LEAD_ID,
                NOW, NOW.plusSeconds(600));
        assertThat(record.isExpiredAt(NOW.plusSeconds(599))).isFalse();
        assertThat(record.isExpiredAt(NOW.plusSeconds(600))).isTrue();
    }
}
