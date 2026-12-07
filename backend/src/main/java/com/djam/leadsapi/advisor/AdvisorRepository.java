package com.djam.leadsapi.advisor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdvisorRepository extends JpaRepository<Advisor, UUID> {

    Optional<Advisor> findByEmail(String email);

    Optional<Advisor> findByIdAndTenantId(UUID id, UUID tenantId);

    List<Advisor> findByTenantIdOrderByCreatedAtAsc(UUID tenantId);

    List<Advisor> findByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    boolean existsByEmail(String email);
}
