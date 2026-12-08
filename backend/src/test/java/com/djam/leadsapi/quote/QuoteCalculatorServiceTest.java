package com.djam.leadsapi.quote;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.djam.leadsapi.common.error.ApiExceptions.DomainValidationException;
import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.market.Market;
import com.djam.leadsapi.market.MarketCatalogService;
import com.djam.leadsapi.market.MarketCatalogService.ActiveTenantTariff;
import com.djam.leadsapi.market.TariffPlan;
import com.djam.leadsapi.quote.QuoteCalculatorService.QuoteEstimateResponse;
import com.djam.leadsapi.quote.QuoteCalculatorService.QuoteRequest;
import com.djam.leadsapi.tenant.Tenant;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuoteCalculatorServiceTest {

    private static final Clock FIXED_2026_CLOCK =
            Clock.fixed(Instant.parse("2026-12-07T12:00:00Z"), ZoneOffset.UTC);
    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final Instant EFFECTIVE_FROM = Instant.parse("2026-01-01T00:00:00Z");

    private MarketCatalogService catalogService;
    private QuoteCalculatorService calculator;
    private Market beninXof;
    private TariffPlan beninBalanced;
    private Market ghanaGhs;
    private TariffPlan ghanaBalanced;

    @BeforeEach
    void setUp() {
        catalogService = mock(MarketCatalogService.class);
        calculator = new QuoteCalculatorService(catalogService, FIXED_2026_CLOCK);

        beninXof = new Market("BJ", "Benin", "XOF", (short) 0, "+229", "Africa/Porto-Novo", true);
        beninBalanced = new TariffPlan(
                UUID.fromString("11111111-0001-4000-8000-000000000002"),
                TENANT_ID,
                "BJ",
                CoverageTier.BALANCED,
                1,
                new BigDecimal("15000.00"),
                new BigDecimal("6000.00"),
                new BigDecimal("1.2000"),
                new BigDecimal("1.6500"),
                new BigDecimal("10.00"),
                true,
                EFFECTIVE_FROM);

        ghanaGhs = new Market("GH", "Ghana", "GHS", (short) 2, "+233", "Africa/Accra", true);
        ghanaBalanced = new TariffPlan(
                UUID.fromString("11111111-0005-4000-8000-000000000002"),
                TENANT_ID,
                "GH",
                CoverageTier.BALANCED,
                1,
                new BigDecimal("340.00"),
                new BigDecimal("135.25"),
                new BigDecimal("1.2000"),
                new BigDecimal("1.6500"),
                new BigDecimal("10.00"),
                true,
                EFFECTIVE_FROM);
    }

    @Test
    void computesZeroDecimalXofWithAgeMultiplierAndFamilyDiscount() {
        when(catalogService.requireActiveTariff("sante-malin", "BJ", CoverageTier.BALANCED))
                .thenReturn(activeTariff(beninXof, beninBalanced));

        QuoteEstimateResponse res =
                calculator.simulate("sante-malin", new QuoteRequest("BJ", 1990, 3, CoverageTier.BALANCED));

        assertThat(res.applicantAge()).isEqualTo(36);
        assertThat(res.currency()).isEqualTo("XOF");
        assertThat(res.currencyMinorUnits()).isZero();
        assertThat(res.familyDiscountApplied()).isTrue();
        assertThat(res.monthlyPremium()).isEqualByComparingTo("32400");
        assertThat(res.monthlyPremium().scale()).isZero();
        assertThat(res.annualPremium()).isEqualByComparingTo("388800");
    }

    @Test
    void computesTwoDecimalGhsWithSeniorFactorAndHalfUpRounding() {
        when(catalogService.requireActiveTariff("sante-malin", "GH", CoverageTier.BALANCED))
                .thenReturn(activeTariff(ghanaGhs, ghanaBalanced));

        QuoteEstimateResponse res =
                calculator.simulate("sante-malin", new QuoteRequest("GH", 1966, 1, CoverageTier.BALANCED));

        assertThat(res.applicantAge()).isEqualTo(60);
        assertThat(res.currency()).isEqualTo("GHS");
        assertThat(res.currencyMinorUnits()).isEqualTo(2);
        assertThat(res.familyDiscountApplied()).isFalse();
        assertThat(res.monthlyPremium()).isEqualByComparingTo("696.25");
        assertThat(res.monthlyPremium().scale()).isEqualTo(2);
        assertThat(res.annualPremium()).isEqualByComparingTo("8355.00");
    }

    @Test
    void rejectsUnderagePrimaryApplicant() {
        when(catalogService.requireActiveTariff("sante-malin", "BJ", CoverageTier.BALANCED))
                .thenReturn(activeTariff(beninXof, beninBalanced));

        assertThatThrownBy(() -> calculator.simulate(
                        "sante-malin", new QuoteRequest("BJ", 2010, 0, CoverageTier.BALANCED)))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("between 18 and 105");
    }

    private static ActiveTenantTariff activeTariff(Market market, TariffPlan plan) {
        Tenant tenant = new Tenant(
                TENANT_ID, "sante-malin", "Sante Malin", "BJ", true, EFFECTIVE_FROM, EFFECTIVE_FROM);
        return new ActiveTenantTariff(tenant, market, plan);
    }
}
