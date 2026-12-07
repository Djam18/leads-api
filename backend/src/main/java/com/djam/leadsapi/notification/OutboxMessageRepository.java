package com.djam.leadsapi.notification;

import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutboxMessageRepository extends JpaRepository<OutboxMessage, UUID> {

    @Query(value = """
            SELECT * FROM outbox_messages
            WHERE status = 'PENDING'
              AND next_attempt_at <= :now
            ORDER BY next_attempt_at ASC
            LIMIT :batchSize
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxMessage> claimPendingBatch(@Param("now") Instant now, @Param("batchSize") int batchSize);

    Optional<OutboxMessage> findFirstByTenantIdAndLeadIdOrderByCreatedAtDesc(UUID tenantId, UUID leadId);

    Optional<OutboxMessage> findByIdAndTenantId(UUID id, UUID tenantId);

    List<OutboxMessage> findTop100ByTenantIdOrderByCreatedAtDesc(UUID tenantId);

    List<OutboxMessage> findTop100ByTenantIdAndStatusOrderByCreatedAtDesc(UUID tenantId, OutboxStatus status);

    long countByTenantIdAndStatus(UUID tenantId, OutboxStatus status);

    long countByStatus(OutboxStatus status);
}
