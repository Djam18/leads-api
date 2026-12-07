package com.djam.leadsapi.quote;

import com.djam.leadsapi.common.error.ApiExceptions.DomainValidationException;
import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.market.Market;
import com.djam.leadsapi.market.MarketCatalogService;
import com.djam.leadsapi.market.MarketCatalogService.ActiveTenantTariff;
import com.djam.leadsapi.market.TariffPlan;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Year;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class QuoteCalculatorService {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE_MONTHS = new BigDecimal("12");
    private static final int FAMILY_DISCOUNT_DEPENDENTS_THRESHOLD = 3;
    private static final int MIN_ADULT_AGE = 18;
    private static final int MAX_APPLICANT_AGE = 105;

    public record QuoteRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$", message = "countryCode must be a 2-letter ISO code")
            String countryCode,
            @Min(1920) @Max(2010)
            int birthYear,
            @Min(0) @Max(15)
            int dependentsCount,
            @NotNull
            CoverageTier coverageTier) {
    }

    public record QuoteEstimateResponse(
            String tenantSlug,
            String countryCode,
            UUID tariffPlanId,
            int planVersion,
            CoverageTier coverageTier,
            BigDecimal monthlyPremium,
            BigDecimal annualPremium,
            String currency,
            int currencyMinorUnits,
            int applicantAge,
            boolean familyDiscountApplied) {
    }

    private final MarketCatalogService marketCatalogService;
    private final Clock clock;

    public QuoteCalculatorService(MarketCatalogService marketCatalogService, Clock clock) {
        this.marketCatalogService = marketCatalogService;
        this.clock = clock;
    }

    public QuoteEstimateResponse simulate(String tenantSlug, QuoteRequest request) {
        ActiveTenantTariff resolved = marketCatalogService.requireActiveTariff(
                tenantSlug, request.countryCode(), request.coverageTier());
        return computeForTariff(
                resolved.tenant().getSlug(),
                resolved.market(),
                resolved.tariffPlan(),
                request.birthYear(),
                request.dependentsCount());
    }

    public QuoteEstimateResponse computeForTariff(
            String tenantSlug,
            Market market,
            TariffPlan plan,
            int birthYear,
            int dependentsCount) {
        int age = Year.now(clock).getValue() - birthYear;
        if (age < MIN_ADULT_AGE || age > MAX_APPLICANT_AGE) {
            throw new DomainValidationException(
                    "Primary policyholder age must be between " + MIN_ADULT_AGE + " and " + MAX_APPLICANT_AGE + " years.");
        }

        BigDecimal ageFactor = (age >= 55)
                ? plan.getAgeBand55PlusFactor()
                : (age >= 30 ? plan.getAgeBand3054Factor() : BigDecimal.ONE);

        BigDecimal subtotal = plan.getBaseMonthlyAmount().multiply(ageFactor)
                .add(plan.getDependentMonthlyAmount().multiply(BigDecimal.valueOf(dependentsCount)));

        boolean familyDiscountApplied = dependentsCount >= FAMILY_DISCOUNT_DEPENDENTS_THRESHOLD
                && plan.getFamilyDiscountPct().compareTo(BigDecimal.ZERO) > 0;
        if (familyDiscountApplied) {
            BigDecimal retention = ONE_HUNDRED.subtract(plan.getFamilyDiscountPct())
                    .divide(ONE_HUNDRED, 6, RoundingMode.HALF_UP);
            subtotal = subtotal.multiply(retention);
        }

        int minorUnits = market.getCurrencyMinorUnits();
        BigDecimal monthly = subtotal.setScale(minorUnits, RoundingMode.HALF_UP);
        BigDecimal annual = monthly.multiply(TWELVE_MONTHS).setScale(minorUnits, RoundingMode.HALF_UP);

        return new QuoteEstimateResponse(
                tenantSlug,
                market.getCountryCode(),
                plan.getId(),
                plan.getPlanVersion(),
                plan.getCoverageTier(),
                monthly,
                annual,
                market.getCurrency(),
                minorUnits,
                age,
                familyDiscountApplied);
    }
}
