package com.djam.leadsapi.notification;

import com.djam.leadsapi.lead.IdempotencyRepository;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OutboxRelayWorker implements HealthIndicator {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayWorker.class);
    private static final long BASE_BACKOFF_SECONDS = 5L;

    private final OutboxMessageRepository outboxRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final NotificationGateway notificationGateway;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final boolean workerEnabled;
    private final int batchSize;
    private final int maxAttempts;

    public OutboxRelayWorker(
            OutboxMessageRepository outboxRepository,
            IdempotencyRepository idempotencyRepository,
            NotificationGateway notificationGateway,
            TransactionTemplate transactionTemplate,
            Clock clock,
            @Value("${app.outbox.worker-enabled:true}") boolean workerEnabled,
            @Value("${app.outbox.batch-size:20}") int batchSize,
            @Value("${app.outbox.max-attempts:5}") int maxAttempts) {
        this.outboxRepository = outboxRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.notificationGateway = notificationGateway;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
        this.workerEnabled = workerEnabled;
        this.batchSize = batchSize;
        this.maxAttempts = maxAttempts;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:2000}")
    public void scheduledPoll() {
        if (workerEnabled) {
            processDueMessages(notificationGateway);
        }
    }

    @Scheduled(fixedDelay = 3_600_000L, initialDelay = 60_000L)
    public int purgeExpiredIdempotencyRecords() {
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        Integer deleted = transactionTemplate.execute(status -> idempotencyRepository.deleteExpired(now));
        int count = deleted != null ? deleted : 0;
        if (count > 0) {
            log.info("idempotency_ttl_purged deletedCount={}", count);
        }
        return count;
    }

    public int processDueMessages(NotificationGateway gateway) {
        Integer processedCount = transactionTemplate.execute(tx -> {
            Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
            List<OutboxMessage> batch = outboxRepository.claimPendingBatch(now, batchSize);
            for (OutboxMessage message : batch) {
                try {
                    gateway.dispatchConfirmation(
                            message.getId(),
                            message.getLeadId(),
                            message.getChannel(),
                            message.getPayload());
                    message.markSent(now);
                } catch (Exception ex) {
                    int nextAttemptNumber = message.getAttemptCount() + 1;
                    long exponentialDelay = BASE_BACKOFF_SECONDS * (1L << Math.min(nextAttemptNumber, 6));
                    long jitterMillis = ThreadLocalRandom.current().nextLong(100L, 900L);
                    Instant nextRetryAt = now.plusSeconds(exponentialDelay).plusMillis(jitterMillis);
                    message.recordFailure(ex.getMessage(), maxAttempts, nextRetryAt, now);
                    log.warn("outbox_delivery_failed outboxId={} leadId={} attempt={} newStatus={}",
                            message.getId(), message.getLeadId(), nextAttemptNumber, message.getStatus());
                }
            }
            return batch.size();
        });
        return processedCount != null ? processedCount : 0;
    }

    @Override
    public Health health() {
        long pending = outboxRepository.countByStatus(OutboxStatus.PENDING);
        long failed = outboxRepository.countByStatus(OutboxStatus.FAILED);
        return Health.up()
                .withDetail("outboxPending", pending)
                .withDetail("outboxFailed", failed)
                .build();
    }
}
