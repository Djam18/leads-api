package com.djam.leadsapi.tenant;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    Optional<Tenant> findBySlugAndActiveTrue(String slug);

    boolean existsBySlug(String slug);
}
