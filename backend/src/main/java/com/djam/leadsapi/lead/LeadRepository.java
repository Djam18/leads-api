package com.djam.leadsapi.lead;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LeadRepository extends JpaRepository<Lead, UUID>, JpaSpecificationExecutor<Lead> {

    Optional<Lead> findByIdAndTenantId(UUID id, UUID tenantId);

    Optional<Lead> findByTrackingToken(String trackingToken);

    @Query(value = """
            SELECT AVG(EXTRACT(EPOCH FROM (first_contacted_at - created_at)))
            FROM leads
            WHERE tenant_id = :tenantId
              AND first_contacted_at IS NOT NULL
              AND (CAST(:countryCode AS VARCHAR) IS NULL OR country_code = CAST(:countryCode AS VARCHAR))
            """, nativeQuery = true)
    Double averageSpeedToContactSeconds(@Param("tenantId") UUID tenantId, @Param("countryCode") String countryCode);
}
