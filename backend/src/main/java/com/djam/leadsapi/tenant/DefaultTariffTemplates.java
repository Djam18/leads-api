package com.djam.leadsapi.tenant;

import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.market.TariffPlan;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class DefaultTariffTemplates {

    private record TemplateRow(
            String country,
            CoverageTier tier,
            String base,
            String dependent,
            String age3054,
            String age55Plus,
            String familyDisc) {
    }

    private static final List<TemplateRow> TEMPLATES = List.of(
            new TemplateRow("BJ", CoverageTier.ESSENTIAL, "8500.00", "3500.00", "1.1500", "1.5500", "10.00"),
            new TemplateRow("BJ", CoverageTier.BALANCED, "15000.00", "6000.00", "1.2000", "1.6500", "10.00"),
            new TemplateRow("BJ", CoverageTier.COMPREHENSIVE, "28500.00", "11000.00", "1.2500", "1.7500", "12.00"),
            new TemplateRow("CI", CoverageTier.ESSENTIAL, "10000.00", "4000.00", "1.1500", "1.5500", "10.00"),
            new TemplateRow("CI", CoverageTier.BALANCED, "17500.00", "7000.00", "1.2000", "1.6500", "10.00"),
            new TemplateRow("CI", CoverageTier.COMPREHENSIVE, "32000.00", "12500.00", "1.2500", "1.7500", "12.00"),
            new TemplateRow("SN", CoverageTier.ESSENTIAL, "9500.00", "3800.00", "1.1500", "1.5500", "10.00"),
            new TemplateRow("SN", CoverageTier.BALANCED, "17000.00", "6800.00", "1.2000", "1.6500", "10.00"),
            new TemplateRow("SN", CoverageTier.COMPREHENSIVE, "31000.00", "12000.00", "1.2500", "1.7500", "12.00"),
            new TemplateRow("CM", CoverageTier.ESSENTIAL, "9000.00", "3600.00", "1.1500", "1.5500", "10.00"),
            new TemplateRow("CM", CoverageTier.BALANCED, "16000.00", "6500.00", "1.2000", "1.6500", "10.00"),
            new TemplateRow("CM", CoverageTier.COMPREHENSIVE, "29500.00", "11500.00", "1.2500", "1.7500", "12.00"),
            new TemplateRow("GH", CoverageTier.ESSENTIAL, "185.00", "75.50", "1.1500", "1.5500", "10.00"),
            new TemplateRow("GH", CoverageTier.BALANCED, "340.00", "135.25", "1.2000", "1.6500", "10.00"),
            new TemplateRow("GH", CoverageTier.COMPREHENSIVE, "640.00", "245.75", "1.2500", "1.7500", "12.00"));

    private DefaultTariffTemplates() {
    }

    public static List<TariffPlan> buildInitialPlansForTenant(UUID tenantId, Instant now) {
        return TEMPLATES.stream()
                .map(t -> new TariffPlan(
                        UUID.randomUUID(),
                        tenantId,
                        t.country(),
                        t.tier(),
                        1,
                        new BigDecimal(t.base()),
                        new BigDecimal(t.dependent()),
                        new BigDecimal(t.age3054()),
                        new BigDecimal(t.age55Plus()),
                        new BigDecimal(t.familyDisc()),
                        true,
                        now))
                .toList();
    }
}
