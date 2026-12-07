package com.djam.leadsapi.notification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "outbox_messages")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxMessage {

    public enum OutboxChannel {
        WHATSAPP,
        SMS
    }

    public enum OutboxStatus {
        PENDING,
        SENT,
        FAILED,
        NONE
    }

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "lead_id", nullable = false)
    private UUID leadId;

    @Column(name = "event_type", length = 50, nullable = false)
    private String eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "channel", length = 20, nullable = false)
    private OutboxChannel channel;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "payload", columnDefinition = "jsonb", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private OutboxStatus status;

    @Column(name = "attempt_count", nullable = false)
    private short attemptCount;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    public static OutboxMessage createPending(
            UUID tenantId,
            UUID leadId,
            String eventType,
            OutboxChannel channel,
            String payloadJson,
            Instant now) {
        OutboxMessage msg = new OutboxMessage();
        msg.id = UUID.randomUUID();
        msg.tenantId = tenantId;
        msg.leadId = leadId;
        msg.eventType = eventType;
        msg.channel = channel;
        msg.payload = payloadJson;
        msg.status = OutboxStatus.PENDING;
        msg.attemptCount = 0;
        msg.nextAttemptAt = now;
        msg.createdAt = now;
        return msg;
    }

    public void markSent(Instant now) {
        this.attemptCount = (short) (this.attemptCount + 1);
        this.status = OutboxStatus.SENT;
        this.processedAt = now;
        this.lastError = null;
    }

    public void recordFailure(String errorDetail, int maxAttempts, Instant nextRetryAt, Instant now) {
        this.attemptCount = (short) (this.attemptCount + 1);
        String sanitized = (errorDetail == null) ? "Unknown gateway error" : errorDetail;
        this.lastError = sanitized.length() > 500 ? sanitized.substring(0, 500) : sanitized;
        if (this.attemptCount >= maxAttempts) {
            this.status = OutboxStatus.FAILED;
            this.processedAt = now;
        } else {
            this.status = OutboxStatus.PENDING;
            this.nextAttemptAt = nextRetryAt;
        }
    }

    public boolean resetForRetry(Instant now) {
        if (this.status != OutboxStatus.FAILED) {
            return false;
        }
        this.status = OutboxStatus.PENDING;
        this.attemptCount = 0;
        this.nextAttemptAt = now;
        this.processedAt = null;
        return true;
    }
}
