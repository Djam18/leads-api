package com.djam.leadsapi.market;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "tariff_plans")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class TariffPlan {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "country_code", length = 2, nullable = false)
    private String countryCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "coverage_tier", length = 20, nullable = false)
    private CoverageTier coverageTier;

    @Column(name = "plan_version", nullable = false)
    private int planVersion;

    @Column(name = "base_monthly_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal baseMonthlyAmount;

    @Column(name = "dependent_monthly_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal dependentMonthlyAmount;

    @Column(name = "age_band_30_54_factor", precision = 5, scale = 4, nullable = false)
    private BigDecimal ageBand3054Factor;

    @Column(name = "age_band_55_plus_factor", precision = 5, scale = 4, nullable = false)
    private BigDecimal ageBand55PlusFactor;

    @Column(name = "family_discount_pct", precision = 5, scale = 2, nullable = false)
    private BigDecimal familyDiscountPct;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    public void archive() {
        this.active = false;
    }
}
