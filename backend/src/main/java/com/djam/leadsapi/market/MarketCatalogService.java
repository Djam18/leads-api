package com.djam.leadsapi.market;

import com.djam.leadsapi.common.error.ApiExceptions.ResourceNotFoundException;
import com.djam.leadsapi.config.AppConfig;
import com.djam.leadsapi.tenant.Tenant;
import com.djam.leadsapi.tenant.TenantRepository;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class MarketCatalogService {

    public record TariffTierSummary(
            UUID tariffPlanId,
            CoverageTier coverageTier,
            int planVersion,
            BigDecimal baseMonthlyAmount,
            BigDecimal dependentMonthlyAmount,
            BigDecimal familyDiscountPct) {
    }

    public record MarketResponse(
            String countryCode,
            String countryName,
            String currency,
            int currencyMinorUnits,
            String dialPrefix,
            String timezone,
            List<TariffTierSummary> tiers) {
    }

    public record TenantPublicCatalog(
            UUID tenantId,
            String tenantSlug,
            String tenantName,
            String defaultCountryCode,
            List<MarketResponse> markets,
            String etag) {
    }

    public record ActiveTenantTariff(Tenant tenant, Market market, TariffPlan tariffPlan) {
    }

    private final TenantRepository tenantRepository;
    private final MarketRepository marketRepository;
    private final TariffPlanRepository tariffPlanRepository;
    private final CacheManager cacheManager;

    public MarketCatalogService(
            TenantRepository tenantRepository,
            MarketRepository marketRepository,
            TariffPlanRepository tariffPlanRepository,
            CacheManager cacheManager) {
        this.tenantRepository = tenantRepository;
        this.marketRepository = marketRepository;
        this.tariffPlanRepository = tariffPlanRepository;
        this.cacheManager = cacheManager;
    }

    @Cacheable(value = AppConfig.TENANT_MARKETS_CACHE, key = "#tenantSlug.toLowerCase()")
    public TenantPublicCatalog getTenantCatalog(String tenantSlug) {
        Tenant tenant = requireActiveTenant(tenantSlug);
        List<Market> activeMarkets = marketRepository.findByActiveTrueOrderByCountryCodeAsc();
        Map<String, List<TariffPlan>> plansByCountry = tariffPlanRepository
                .findByTenantIdAndActiveTrueOrderByCountryCodeAscPlanVersionDesc(tenant.getId())
                .stream()
                .collect(Collectors.groupingBy(TariffPlan::getCountryCode));

        StringBuilder fingerprint = new StringBuilder(tenant.getId().toString()).append('|');
        List<MarketResponse> markets = activeMarkets.stream()
                .filter(m -> plansByCountry.containsKey(m.getCountryCode()))
                .map(market -> {
                    int scale = market.getCurrencyMinorUnits();
                    List<TariffTierSummary> tiers = plansByCountry.get(market.getCountryCode()).stream()
                            .sorted(Comparator.comparingInt(tp -> tp.getCoverageTier().ordinal()))
                            .map(tp -> {
                                fingerprint.append(tp.getId()).append(':').append(tp.getPlanVersion()).append(';');
                                return new TariffTierSummary(
                                        tp.getId(),
                                        tp.getCoverageTier(),
                                        tp.getPlanVersion(),
                                        tp.getBaseMonthlyAmount().setScale(scale),
                                        tp.getDependentMonthlyAmount().setScale(scale),
                                        tp.getFamilyDiscountPct());
                            })
                            .toList();
                    return new MarketResponse(
                            market.getCountryCode(),
                            market.getCountryName(),
                            market.getCurrency(),
                            market.getCurrencyMinorUnits(),
                            market.getDialPrefix(),
                            market.getTimezone(),
                            tiers);
                })
                .toList();

        String etag = "\"" + sha256Hex(fingerprint.toString()).substring(0, 24) + "\"";
        return new TenantPublicCatalog(
                tenant.getId(),
                tenant.getSlug(),
                tenant.getName(),
                tenant.getDefaultCountryCode(),
                markets,
                etag);
    }

    @Cacheable(
            value = AppConfig.TENANT_TARIFF_CACHE,
            key = "#tenantSlug.toLowerCase() + ':' + #countryCode.toUpperCase() + ':' + #coverageTier.name()")
    public ActiveTenantTariff requireActiveTariff(String tenantSlug, String countryCode, CoverageTier coverageTier) {
        Tenant tenant = requireActiveTenant(tenantSlug);
        String normalizedCountry = countryCode.trim().toUpperCase(Locale.ROOT);
        Market market = marketRepository.findByCountryCodeAndActiveTrue(normalizedCountry)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Market '" + normalizedCountry + "' is not supported."));
        TariffPlan plan = tariffPlanRepository
                .findByTenantIdAndCountryCodeAndCoverageTierAndActiveTrue(tenant.getId(), normalizedCountry, coverageTier)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active tariff plan configured by brokerage '" + tenant.getSlug()
                                + "' for market '" + normalizedCountry + "' and tier '" + coverageTier + "'."));
        return new ActiveTenantTariff(tenant, market, plan);
    }

    public Tenant requireActiveTenant(String tenantSlug) {
        String normalizedSlug = tenantSlug.trim().toLowerCase(Locale.ROOT);
        return tenantRepository.findBySlugAndActiveTrue(normalizedSlug)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Brokerage workspace '" + normalizedSlug + "' was not found or is inactive."));
    }

    public void evictTenantCaches() {
        var c1 = cacheManager.getCache(AppConfig.TENANT_MARKETS_CACHE);
        if (c1 != null) {
            c1.clear();
        }
        var c2 = cacheManager.getCache(AppConfig.TENANT_TARIFF_CACHE);
        if (c2 != null) {
            c2.clear();
        }
    }

    private static String sha256Hex(String input) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(input.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
