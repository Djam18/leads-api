package com.djam.leadsapi.market;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TariffPlanRepository extends JpaRepository<TariffPlan, UUID> {

    List<TariffPlan> findByTenantIdAndActiveTrueOrderByCountryCodeAscPlanVersionDesc(UUID tenantId);

    List<TariffPlan> findByTenantIdOrderByCountryCodeAscCoverageTierAscPlanVersionDesc(UUID tenantId);

    Optional<TariffPlan> findByTenantIdAndCountryCodeAndCoverageTierAndActiveTrue(
            UUID tenantId, String countryCode, CoverageTier coverageTier);

    Optional<TariffPlan> findFirstByTenantIdAndCountryCodeAndCoverageTierOrderByPlanVersionDesc(
            UUID tenantId, String countryCode, CoverageTier coverageTier);
}
