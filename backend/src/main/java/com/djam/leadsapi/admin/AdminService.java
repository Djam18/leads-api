package com.djam.leadsapi.admin;

import com.djam.leadsapi.advisor.Advisor;
import com.djam.leadsapi.advisor.AdvisorRepository;
import com.djam.leadsapi.advisor.AdvisorRole;
import com.djam.leadsapi.auth.AuthenticatedAdvisor;
import com.djam.leadsapi.auth.RefreshTokenRepository;
import com.djam.leadsapi.common.error.ApiExceptions.DomainValidationException;
import com.djam.leadsapi.common.error.ApiExceptions.DuplicateResourceException;
import com.djam.leadsapi.common.error.ApiExceptions.ResourceNotFoundException;
import com.djam.leadsapi.lead.Lead;
import com.djam.leadsapi.lead.LeadRepository;
import com.djam.leadsapi.lead.LeadSpecifications;
import com.djam.leadsapi.lead.LeadStatus;
import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.market.Market;
import com.djam.leadsapi.market.MarketCatalogService;
import com.djam.leadsapi.market.MarketRepository;
import com.djam.leadsapi.market.TariffPlan;
import com.djam.leadsapi.market.TariffPlanRepository;
import com.djam.leadsapi.notification.OutboxMessage;
import com.djam.leadsapi.notification.OutboxMessage.OutboxChannel;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import com.djam.leadsapi.notification.OutboxMessageRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {

    private static final List<LeadStatus> ACTIVE_STATUSES =
            List.of(LeadStatus.ASSIGNED, LeadStatus.CONTACTED, LeadStatus.QUALIFIED);

    public record AdvisorView(
            UUID id, String email, String fullName, AdvisorRole role,
            String primaryCountryCode, boolean active, long activeLeadCount, Instant createdAt) {
    }

    public record CreateAdvisorCommand(
            String email, String fullName, String password, AdvisorRole role, String primaryCountryCode) {
    }

    public record UpdateAdvisorCommand(AdvisorRole role, String primaryCountryCode, Boolean active) {
    }

    public record TariffView(
            UUID id, String countryCode, CoverageTier coverageTier, int planVersion,
            BigDecimal baseMonthlyAmount, BigDecimal dependentMonthlyAmount,
            BigDecimal ageBand3054Factor, BigDecimal ageBand55PlusFactor,
            BigDecimal familyDiscountPct, boolean active, Instant effectiveFrom) {
    }

    public record PublishTariffCommand(
            String countryCode, CoverageTier coverageTier,
            BigDecimal baseMonthlyAmount, BigDecimal dependentMonthlyAmount,
            BigDecimal ageBand3054Factor, BigDecimal ageBand55PlusFactor, BigDecimal familyDiscountPct) {
    }

    public record OutboxView(
            UUID id, UUID leadId, String eventType, OutboxChannel channel, OutboxStatus status,
            int attemptCount, String lastError, Instant createdAt, Instant processedAt) {
    }

    private final AdvisorRepository advisorRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final LeadRepository leadRepository;
    private final MarketRepository marketRepository;
    private final TariffPlanRepository tariffPlanRepository;
    private final OutboxMessageRepository outboxRepository;
    private final MarketCatalogService marketCatalogService;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    // ------------------------------------------------------------------ team

    @Transactional(readOnly = true)
    public List<AdvisorView> listAdvisors(AuthenticatedAdvisor caller) {
        return advisorRepository.findByTenantIdOrderByCreatedAtAsc(caller.tenantId()).stream()
                .map(a -> toView(a, leadRepository.count(LeadSpecifications.forTenant(caller.tenantId())
                        .and(LeadSpecifications.assignedTo(a.getId()))
                        .and(LeadSpecifications.withStatusIn(ACTIVE_STATUSES)))))
                .toList();
    }

    @Transactional
    public AdvisorView createAdvisor(AuthenticatedAdvisor caller, CreateAdvisorCommand cmd) {
        String email = cmd.email().trim().toLowerCase(Locale.ROOT);
        if (advisorRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email '" + email + "' is already registered.");
        }
        String country = cmd.primaryCountryCode().trim().toUpperCase(Locale.ROOT);
        requireActiveMarket(country);
        Instant now = nowMicros();
        Advisor saved = advisorRepository.saveAndFlush(new Advisor(
                UUID.randomUUID(), caller.tenantId(), email, passwordEncoder.encode(cmd.password()),
                cmd.fullName().trim(), cmd.role(), country, true, now, now));
        return toView(saved, 0L);
    }

    @Transactional
    public AdvisorView updateAdvisor(AuthenticatedAdvisor caller, UUID advisorId, UpdateAdvisorCommand cmd) {
        Advisor advisor = advisorRepository.findByIdAndTenantId(advisorId, caller.tenantId())
                .orElseThrow(() -> new ResourceNotFoundException("Advisor '" + advisorId + "' was not found."));
        if (Boolean.FALSE.equals(cmd.active()) && advisor.getId().equals(caller.id())) {
            throw new DomainValidationException("You cannot deactivate your own account.");
        }
        String country = null;
        if (cmd.primaryCountryCode() != null && !cmd.primaryCountryCode().isBlank()) {
            country = cmd.primaryCountryCode().trim().toUpperCase(Locale.ROOT);
            requireActiveMarket(country);
        }
        Instant now = nowMicros();
        advisor.updateGovernance(cmd.role(), country, cmd.active(), now);
        if (Boolean.FALSE.equals(cmd.active())) {
            refreshTokenRepository.revokeAllActiveForAdvisor(advisor.getId(), now);
        }
        long workload = leadRepository.count(LeadSpecifications.forTenant(caller.tenantId())
                .and(LeadSpecifications.assignedTo(advisor.getId()))
                .and(LeadSpecifications.withStatusIn(ACTIVE_STATUSES)));
        return toView(advisor, workload);
    }

    // ------------------------------------------------------------------ tariffs

    @Transactional(readOnly = true)
    public List<TariffView> listTariffs(AuthenticatedAdvisor caller) {
        return tariffPlanRepository.findByTenantIdOrderByCountryCodeAscCoverageTierAscPlanVersionDesc(caller.tenantId())
                .stream().map(AdminService::toView).toList();
    }

    @Transactional
    public TariffView publishTariff(AuthenticatedAdvisor caller, PublishTariffCommand cmd) {
        String country = cmd.countryCode().trim().toUpperCase(Locale.ROOT);
        Market market = requireActiveMarket(country);
        if (market.getCurrencyMinorUnits() == 0
                && (hasFraction(cmd.baseMonthlyAmount()) || hasFraction(cmd.dependentMonthlyAmount()))) {
            throw new DomainValidationException(
                    "Amounts for zero-decimal currency " + market.getCurrency() + " must be whole numbers.");
        }
        if (cmd.ageBand55PlusFactor().compareTo(cmd.ageBand3054Factor()) < 0
                || cmd.ageBand3054Factor().compareTo(BigDecimal.ONE) < 0) {
            throw new DomainValidationException("Age factors must satisfy 1.0 <= age30-54 <= age55+.");
        }

        Instant now = nowMicros();
        int nextVersion = tariffPlanRepository
                .findFirstByTenantIdAndCountryCodeAndCoverageTierOrderByPlanVersionDesc(
                        caller.tenantId(), country, cmd.coverageTier())
                .map(p -> p.getPlanVersion() + 1)
                .orElse(1);

        tariffPlanRepository.findByTenantIdAndCountryCodeAndCoverageTierAndActiveTrue(
                caller.tenantId(), country, cmd.coverageTier()).ifPresent(current -> {
                    current.archive();
                    tariffPlanRepository.saveAndFlush(current);
                });

        TariffPlan created = tariffPlanRepository.saveAndFlush(new TariffPlan(
                UUID.randomUUID(), caller.tenantId(), country, cmd.coverageTier(), nextVersion,
                cmd.baseMonthlyAmount(), cmd.dependentMonthlyAmount(),
                cmd.ageBand3054Factor(), cmd.ageBand55PlusFactor(), cmd.familyDiscountPct(), true, now));
        marketCatalogService.evictTenantCaches();
        return toView(created);
    }

    // ------------------------------------------------------------------ outbox

    @Transactional(readOnly = true)
    public List<OutboxView> listOutbox(AuthenticatedAdvisor caller, OutboxStatus status) {
        List<OutboxMessage> rows = (status == null)
                ? outboxRepository.findTop100ByTenantIdOrderByCreatedAtDesc(caller.tenantId())
                : outboxRepository.findTop100ByTenantIdAndStatusOrderByCreatedAtDesc(caller.tenantId(), status);
        return rows.stream().map(AdminService::toView).toList();
    }

    @Transactional
    public OutboxView retryOutbox(AuthenticatedAdvisor caller, UUID messageId) {
        OutboxMessage message = outboxRepository.findByIdAndTenantId(messageId, caller.tenantId())
                .orElseThrow(() -> new ResourceNotFoundException("Outbox message '" + messageId + "' was not found."));
        if (!message.resetForRetry(nowMicros())) {
            throw new DomainValidationException("Only FAILED outbox messages can be retried.");
        }
        return toView(message);
    }

    // ------------------------------------------------------------------ export

    @Transactional(readOnly = true)
    public Map<UUID, String> advisorNameIndex(AuthenticatedAdvisor caller) {
        return advisorRepository.findByTenantIdOrderByCreatedAtAsc(caller.tenantId()).stream()
                .collect(Collectors.toMap(Advisor::getId, Advisor::getFullName));
    }

    @Transactional(readOnly = true)
    public List<Lead> leadsForExport(AuthenticatedAdvisor caller, String country, LeadStatus status) {
        var spec = LeadSpecifications.forTenant(caller.tenantId());
        if (country != null && !country.isBlank()) {
            spec = spec.and(LeadSpecifications.inCountry(country.trim().toUpperCase(Locale.ROOT)));
        }
        if (status != null) {
            spec = spec.and(LeadSpecifications.withStatus(status));
        }
        return leadRepository.findAll(spec, org.springframework.data.domain.Sort.by(
                org.springframework.data.domain.Sort.Order.desc("createdAt"),
                org.springframework.data.domain.Sort.Order.desc("id")));
    }

    // ------------------------------------------------------------------ helpers

    private Market requireActiveMarket(String country) {
        return marketRepository.findByCountryCodeAndActiveTrue(country)
                .orElseThrow(() -> new ResourceNotFoundException("Market '" + country + "' is not supported."));
    }

    private static boolean hasFraction(BigDecimal value) {
        return value.stripTrailingZeros().scale() > 0;
    }

    private Instant nowMicros() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private static AdvisorView toView(Advisor a, long workload) {
        return new AdvisorView(a.getId(), a.getEmail(), a.getFullName(), a.getRole(),
                a.getPrimaryCountryCode(), a.isActive(), workload, a.getCreatedAt());
    }

    private static TariffView toView(TariffPlan p) {
        return new TariffView(p.getId(), p.getCountryCode(), p.getCoverageTier(), p.getPlanVersion(),
                p.getBaseMonthlyAmount(), p.getDependentMonthlyAmount(), p.getAgeBand3054Factor(),
                p.getAgeBand55PlusFactor(), p.getFamilyDiscountPct(), p.isActive(), p.getEffectiveFrom());
    }

    private static OutboxView toView(OutboxMessage m) {
        return new OutboxView(m.getId(), m.getLeadId(), m.getEventType(), m.getChannel(), m.getStatus(),
                m.getAttemptCount(), m.getLastError(), m.getCreatedAt(), m.getProcessedAt());
    }
}
