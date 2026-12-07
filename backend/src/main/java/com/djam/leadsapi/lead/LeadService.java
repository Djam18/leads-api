package com.djam.leadsapi.lead;

import com.djam.leadsapi.advisor.Advisor;
import com.djam.leadsapi.advisor.AdvisorRepository;
import com.djam.leadsapi.advisor.AdvisorRole;
import com.djam.leadsapi.auth.AuthenticatedAdvisor;
import com.djam.leadsapi.common.error.ApiExceptions.ConcurrentModificationException;
import com.djam.leadsapi.common.error.ApiExceptions.DomainValidationException;
import com.djam.leadsapi.common.error.ApiExceptions.IdempotencyPayloadMismatchException;
import com.djam.leadsapi.common.error.ApiExceptions.InvalidStatusTransitionException;
import com.djam.leadsapi.common.error.ApiExceptions.MissingIdempotencyKeyException;
import com.djam.leadsapi.common.error.ApiExceptions.ResourceAccessDeniedException;
import com.djam.leadsapi.common.error.ApiExceptions.ResourceNotFoundException;
import com.djam.leadsapi.lead.CursorCodec.CompositeCursor;
import com.djam.leadsapi.lead.LeadDtos.AddNoteRequest;
import com.djam.leadsapi.lead.LeadDtos.AssignLeadRequest;
import com.djam.leadsapi.lead.LeadDtos.CreateLeadRequest;
import com.djam.leadsapi.lead.LeadDtos.CursorPageResponse;
import com.djam.leadsapi.lead.LeadDtos.FloorSummaryResponse;
import com.djam.leadsapi.lead.LeadDtos.LeadDetailResponse;
import com.djam.leadsapi.lead.LeadDtos.LeadEventResponse;
import com.djam.leadsapi.lead.LeadDtos.LeadReceiptResponse;
import com.djam.leadsapi.lead.LeadDtos.LeadResponse;
import com.djam.leadsapi.lead.LeadDtos.PreferredChannel;
import com.djam.leadsapi.lead.LeadDtos.PublicTrackingResponse;
import com.djam.leadsapi.lead.LeadDtos.ReassignLeadRequest;
import com.djam.leadsapi.lead.LeadDtos.UpdateLeadStatusRequest;
import com.djam.leadsapi.market.Market;
import com.djam.leadsapi.market.MarketCatalogService;
import com.djam.leadsapi.market.MarketCatalogService.ActiveTenantTariff;
import com.djam.leadsapi.market.MarketRepository;
import com.djam.leadsapi.notification.OutboxMessage;
import com.djam.leadsapi.notification.OutboxMessage.OutboxChannel;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import com.djam.leadsapi.notification.OutboxMessageRepository;
import com.djam.leadsapi.quote.QuoteCalculatorService;
import com.djam.leadsapi.quote.QuoteCalculatorService.QuoteEstimateResponse;
import com.djam.leadsapi.tenant.Tenant;
import com.djam.leadsapi.tenant.TenantRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
public class LeadService {

    private static final String CREATE_LEAD_ENDPOINT = "POST /api/v1/public/tenants/{slug}/leads";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int EXPORT_MAX_ROWS = 10_000;
    private static final Sort KEYSET_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    public record CreateLeadOutcome(LeadReceiptResponse receipt, boolean idempotentReplay) {
    }

    private final LeadRepository leadRepository;
    private final LeadEventRepository leadEventRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final OutboxMessageRepository outboxRepository;
    private final AdvisorRepository advisorRepository;
    private final TenantRepository tenantRepository;
    private final MarketRepository marketRepository;
    private final MarketCatalogService marketCatalogService;
    private final QuoteCalculatorService quoteCalculatorService;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Value("${app.idempotency.ttl-hours:24}")
    private long idempotencyTtlHours;

    // ------------------------------------------------------------------ public funnel

    @Transactional
    public CreateLeadOutcome createPublicLead(String tenantSlug, String rawKey, CreateLeadRequest request) {
        String idempotencyKey = validateIdempotencyKey(rawKey);
        Instant now = nowMicros();

        String country = request.countryCode().trim().toUpperCase(Locale.ROOT);
        String fullName = request.fullName().trim();
        String phone = request.phoneE164().trim();
        String email = (request.email() != null && !request.email().isBlank())
                ? request.email().trim().toLowerCase(Locale.ROOT) : null;
        String notes = (request.notes() != null && !request.notes().isBlank()) ? request.notes().trim() : null;

        ActiveTenantTariff resolved = marketCatalogService.requireActiveTariff(tenantSlug, country, request.coverageTier());
        Tenant tenant = resolved.tenant();
        Market market = resolved.market();

        String requestHash = sha256Hex(String.join("|",
                tenant.getId().toString(), country, fullName, phone, request.preferredChannel().name(),
                email != null ? email : "", String.valueOf(request.birthYear()),
                String.valueOf(request.dependentsCount()), request.coverageTier().name(),
                notes != null ? notes : ""));

        IdempotencyRecord.Key recordKey = new IdempotencyRecord.Key(tenant.getId(), idempotencyKey);
        var existing = idempotencyRepository.findById(recordKey);
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            if (!record.isExpiredAt(now)) {
                if (!record.getRequestHash().equals(requestHash)) {
                    throw new IdempotencyPayloadMismatchException(
                            "Idempotency-Key '" + idempotencyKey + "' was already used with a different request payload.");
                }
                return new CreateLeadOutcome(
                        objectMapper.readValue(record.getResponseBody(), LeadReceiptResponse.class), true);
            }
            idempotencyRepository.delete(record);
            idempotencyRepository.flush();
        }

        if (!phone.startsWith(market.getDialPrefix())) {
            throw new DomainValidationException("Phone number must start with dial prefix '"
                    + market.getDialPrefix() + "' for market '" + country + "'.");
        }

        QuoteEstimateResponse quote = quoteCalculatorService.computeForTariff(
                tenant.getSlug(), market, resolved.tariffPlan(), request.birthYear(), request.dependentsCount());

        Lead lead = leadRepository.saveAndFlush(Lead.createNew(
                tenant.getId(),
                newTrackingToken(),
                country,
                resolved.tariffPlan().getId(),
                request.coverageTier(),
                market.getCurrency(),
                fullName,
                phone,
                request.preferredChannel(),
                email,
                (short) request.birthYear(),
                (short) request.dependentsCount(),
                quote.monthlyPremium(),
                notes,
                now));
        leadEventRepository.save(LeadEvent.created(tenant.getId(), lead.getId(), now));

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("leadId", lead.getId().toString());
        payload.put("tenantSlug", tenant.getSlug());
        payload.put("agencyName", tenant.getName());
        payload.put("countryCode", country);
        payload.put("phoneE164", phone);
        payload.put("trackingToken", lead.getTrackingToken());
        payload.put("monthlyPremium", lead.getEstimatedMonthlyPremium());
        payload.put("currency", lead.getCurrency());
        outboxRepository.save(OutboxMessage.createPending(
                tenant.getId(),
                lead.getId(),
                "LEAD_CONFIRMATION_REQUESTED",
                request.preferredChannel() == PreferredChannel.WHATSAPP ? OutboxChannel.WHATSAPP : OutboxChannel.SMS,
                objectMapper.writeValueAsString(payload),
                now));

        LeadReceiptResponse receipt = new LeadReceiptResponse(
                lead.getId(),
                lead.getTrackingToken(),
                tenant.getSlug(),
                country,
                lead.getCoverageTier(),
                lead.getEstimatedMonthlyPremium().setScale(market.getCurrencyMinorUnits()),
                lead.getCurrency(),
                market.getCurrencyMinorUnits(),
                lead.getStatus(),
                lead.getCreatedAt());
        idempotencyRepository.save(new IdempotencyRecord(
                tenant.getId(),
                idempotencyKey,
                CREATE_LEAD_ENDPOINT,
                requestHash,
                (short) 201,
                objectMapper.writeValueAsString(receipt),
                lead.getId(),
                now,
                now.plus(Duration.ofHours(idempotencyTtlHours))));

        publish(lead, "lead.created");
        return new CreateLeadOutcome(receipt, false);
    }

    @Transactional(readOnly = true)
    public PublicTrackingResponse trackPublicLead(String trackingToken) {
        Lead lead = leadRepository.findByTrackingToken(trackingToken)
                .orElseThrow(() -> new ResourceNotFoundException("No request matches this tracking reference."));
        Tenant tenant = tenantRepository.findById(lead.getTenantId())
                .orElseThrow(() -> new ResourceNotFoundException("No request matches this tracking reference."));
        String advisorFirstName = null;
        if (lead.getAssignedAdvisorId() != null) {
            advisorFirstName = advisorRepository.findByIdAndTenantId(lead.getAssignedAdvisorId(), lead.getTenantId())
                    .map(a -> a.getFullName().trim().split("\\s+")[0])
                    .orElse(null);
        }
        int minorUnits = minorUnitsFor(lead.getCountryCode());
        return new PublicTrackingResponse(
                tenant.getName(),
                lead.getCountryCode(),
                lead.getCoverageTier(),
                lead.getEstimatedMonthlyPremium().setScale(minorUnits),
                lead.getCurrency(),
                minorUnits,
                lead.getStatus(),
                advisorFirstName,
                lead.getCreatedAt(),
                lead.getUpdatedAt());
    }

    // ------------------------------------------------------------------ staff floor

    @Transactional(readOnly = true)
    public CursorPageResponse<LeadResponse> listLeads(
            AuthenticatedAdvisor caller,
            String countryCode,
            LeadStatus status,
            boolean assignedToMe,
            boolean callbacksDue,
            String search,
            String cursor,
            int limit) {
        int pageSize = Math.max(1, Math.min(50, limit));
        Specification<Lead> spec = filterSpec(caller, countryCode, status, assignedToMe, callbacksDue, search);
        if (cursor != null && !cursor.isBlank()) {
            CompositeCursor decoded = CursorCodec.decode(cursor);
            spec = spec.and(LeadSpecifications.olderThanCursor(decoded.createdAt(), decoded.id()));
        }

        List<Lead> rows = fetchOrdered(spec, pageSize + 1);
        boolean hasMore = rows.size() > pageSize;
        List<Lead> page = hasMore ? rows.subList(0, pageSize) : rows;

        List<LeadResponse> items = toResponses(caller.tenantId(), page);
        String nextCursor = null;
        if (hasMore) {
            Lead last = page.get(page.size() - 1);
            nextCursor = CursorCodec.encode(last.getCreatedAt(), last.getId());
        }
        return new CursorPageResponse<>(items, nextCursor, hasMore);
    }

    @Transactional(readOnly = true)
    public List<LeadResponse> exportLeads(AuthenticatedAdvisor caller, String countryCode, LeadStatus status) {
        Specification<Lead> spec = filterSpec(caller, countryCode, status, false, false, null);
        return toResponses(caller.tenantId(), fetchOrdered(spec, EXPORT_MAX_ROWS));
    }

    @Transactional(readOnly = true)
    public LeadDetailResponse getLeadDetail(AuthenticatedAdvisor caller, UUID leadId) {
        Lead lead = requireLead(caller.tenantId(), leadId);
        List<LeadEvent> events = leadEventRepository
                .findByTenantIdAndLeadIdOrderByOccurredAtAscIdAsc(caller.tenantId(), leadId);

        Set<UUID> advisorIds = events.stream().map(LeadEvent::getActorAdvisorId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        if (lead.getAssignedAdvisorId() != null) {
            advisorIds.add(lead.getAssignedAdvisorId());
        }
        Map<UUID, String> names = advisorNames(caller.tenantId(), advisorIds);

        OutboxStatus notificationStatus = outboxRepository
                .findFirstByTenantIdAndLeadIdOrderByCreatedAtDesc(caller.tenantId(), leadId)
                .map(OutboxMessage::getStatus)
                .orElse(OutboxStatus.NONE);

        List<LeadEventResponse> eventResponses = events.stream()
                .map(ev -> new LeadEventResponse(
                        ev.getId(),
                        ev.getActorAdvisorId(),
                        ev.getActorAdvisorId() != null ? names.get(ev.getActorAdvisorId()) : null,
                        ev.getEventType().name(),
                        ev.getPreviousStatus() != null ? ev.getPreviousStatus().name() : null,
                        ev.getNewStatus(),
                        ev.getNote(),
                        ev.getOccurredAt()))
                .toList();

        return new LeadDetailResponse(
                toResponse(lead, minorUnitsFor(lead.getCountryCode()),
                        lead.getAssignedAdvisorId() != null ? names.get(lead.getAssignedAdvisorId()) : null),
                notificationStatus,
                eventResponses);
    }

    @Transactional
    public LeadResponse assignLead(AuthenticatedAdvisor caller, UUID leadId, AssignLeadRequest request) {
        Lead lead = requireLead(caller.tenantId(), leadId);
        requireVersion(lead, request.version(), "Lead has already been claimed or modified by another advisor");

        Instant now = nowMicros();
        lead.claimForAdvisor(caller.id(), now);
        Lead saved = leadRepository.saveAndFlush(lead);
        leadEventRepository.save(LeadEvent.assigned(caller.tenantId(), saved.getId(), caller.id(), now));
        publish(saved, "lead.assigned");
        return toResponse(saved, minorUnitsFor(saved.getCountryCode()), caller.fullName());
    }

    @Transactional
    public LeadResponse addNote(AuthenticatedAdvisor caller, UUID leadId, AddNoteRequest request) {
        Lead lead = requireLead(caller.tenantId(), leadId);
        requireOwnerOrSupervisor(lead, caller);
        if (lead.getAssignedAdvisorId() == null) {
            throw new InvalidStatusTransitionException("Claim the lead before logging notes.");
        }
        Instant now = nowMicros();
        if (request.nextCallbackAt() != null && request.nextCallbackAt().isBefore(now)) {
            throw new DomainValidationException("nextCallbackAt must be in the future.");
        }
        lead.recordNote(request.note(), request.nextCallbackAt(), request.clearCallback(), now);
        Lead saved = leadRepository.saveAndFlush(lead);
        leadEventRepository.save(LeadEvent.noteAdded(
                caller.tenantId(), saved.getId(), caller.id(), saved.getStatus(), request.note(), now));
        publish(saved, "lead.updated");
        return respond(saved);
    }

    @Transactional
    public LeadResponse updateLeadStatus(AuthenticatedAdvisor caller, UUID leadId, UpdateLeadStatusRequest request) {
        Lead lead = requireLead(caller.tenantId(), leadId);
        requireOwnerOrSupervisor(lead, caller);
        requireVersion(lead, request.version(), "Lead version conflict");

        Instant now = nowMicros();
        LeadStatus previous = lead.transitionStatus(request.status(), request.notes(), now);
        Lead saved = leadRepository.saveAndFlush(lead);
        leadEventRepository.save(LeadEvent.statusChanged(
                caller.tenantId(), saved.getId(), caller.id(), previous, saved.getStatus(), request.notes(), now));
        publish(saved, "lead.updated");
        return respond(saved);
    }

    @Transactional
    public LeadResponse reassignLead(AuthenticatedAdvisor caller, UUID leadId, ReassignLeadRequest request) {
        if (caller.role() != AdvisorRole.SUPERVISOR) {
            throw new ResourceAccessDeniedException("Only a SUPERVISOR can reassign leads.");
        }
        Lead lead = requireLead(caller.tenantId(), leadId);
        requireVersion(lead, request.version(), "Lead version conflict");

        Advisor target = advisorRepository.findByIdAndTenantId(request.targetAdvisorId(), caller.tenantId())
                .filter(Advisor::isActive)
                .orElseThrow(() -> new ResourceNotFoundException("Target advisor was not found in this brokerage."));
        if (target.getId().equals(lead.getAssignedAdvisorId())) {
            throw new DomainValidationException("Lead is already assigned to this advisor.");
        }

        Instant now = nowMicros();
        lead.reassignTo(target.getId(), now);
        Lead saved = leadRepository.saveAndFlush(lead);
        leadEventRepository.save(LeadEvent.reassigned(
                caller.tenantId(), saved.getId(), caller.id(), saved.getStatus(),
                "Reassigned to " + target.getFullName(), now));
        publish(saved, "lead.assigned");
        return toResponse(saved, minorUnitsFor(saved.getCountryCode()), target.getFullName());
    }

    @Transactional(readOnly = true)
    public FloorSummaryResponse getFloorSummary(AuthenticatedAdvisor caller, String countryCode) {
        String country = normalizeCountry(countryCode);
        UUID tenantId = caller.tenantId();
        Specification<Lead> base = LeadSpecifications.forTenant(tenantId);
        if (country != null) {
            base = base.and(LeadSpecifications.inCountry(country));
        }
        long unassigned = leadRepository.count(base.and(LeadSpecifications.withStatus(LeadStatus.NEW)));
        long converted = leadRepository.count(base.and(LeadSpecifications.withStatus(LeadStatus.CONVERTED)));
        long mine = leadRepository.count(base
                .and(LeadSpecifications.assignedTo(caller.id()))
                .and(LeadSpecifications.withStatusIn(
                        List.of(LeadStatus.ASSIGNED, LeadStatus.CONTACTED, LeadStatus.QUALIFIED))));
        long dueCallbacks = leadRepository.count(base
                .and(LeadSpecifications.callbackDue(nowMicros()))
                .and(LeadSpecifications.assignedTo(caller.id())));
        return new FloorSummaryResponse(
                country,
                unassigned,
                mine,
                converted,
                dueCallbacks,
                leadRepository.averageSpeedToContactSeconds(tenantId, country),
                outboxRepository.countByTenantIdAndStatus(tenantId, OutboxStatus.PENDING),
                outboxRepository.countByTenantIdAndStatus(tenantId, OutboxStatus.FAILED));
    }

    // ------------------------------------------------------------------ helpers

    private Specification<Lead> filterSpec(
            AuthenticatedAdvisor caller,
            String countryCode,
            LeadStatus status,
            boolean assignedToMe,
            boolean callbacksDue,
            String search) {
        Specification<Lead> spec = LeadSpecifications.forTenant(caller.tenantId());
        String country = normalizeCountry(countryCode);
        if (country != null) {
            spec = spec.and(LeadSpecifications.inCountry(country));
        }
        if (status != null) {
            spec = spec.and(LeadSpecifications.withStatus(status));
        }
        if (assignedToMe) {
            spec = spec.and(LeadSpecifications.assignedTo(caller.id()));
        }
        if (callbacksDue) {
            spec = spec.and(LeadSpecifications.callbackDue(nowMicros()));
        }
        if (search != null && !search.isBlank()) {
            spec = spec.and(LeadSpecifications.matchesPhoneOrName(search));
        }
        return spec;
    }

    private List<Lead> fetchOrdered(Specification<Lead> spec, int max) {
        return leadRepository.findBy(spec, q -> q.sortBy(KEYSET_ORDER).limit(max).all());
    }

    private List<LeadResponse> toResponses(UUID tenantId, List<Lead> leads) {
        Map<UUID, String> names = advisorNames(tenantId, leads.stream()
                .map(Lead::getAssignedAdvisorId).filter(Objects::nonNull).collect(Collectors.toSet()));
        Map<String, Integer> minorUnits = marketRepository.findAll().stream()
                .collect(Collectors.toMap(Market::getCountryCode, m -> (int) m.getCurrencyMinorUnits()));
        return leads.stream()
                .map(l -> toResponse(
                        l,
                        minorUnits.getOrDefault(l.getCountryCode(), 0),
                        l.getAssignedAdvisorId() != null ? names.get(l.getAssignedAdvisorId()) : null))
                .toList();
    }

    private LeadResponse respond(Lead lead) {
        String assigneeName = null;
        if (lead.getAssignedAdvisorId() != null) {
            assigneeName = advisorRepository.findByIdAndTenantId(lead.getAssignedAdvisorId(), lead.getTenantId())
                    .map(Advisor::getFullName).orElse(null);
        }
        return toResponse(lead, minorUnitsFor(lead.getCountryCode()), assigneeName);
    }

    private Lead requireLead(UUID tenantId, UUID leadId) {
        return leadRepository.findByIdAndTenantId(leadId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Lead '" + leadId + "' was not found."));
    }

    private static void requireOwnerOrSupervisor(Lead lead, AuthenticatedAdvisor caller) {
        if (lead.getAssignedAdvisorId() != null
                && caller.role() != AdvisorRole.SUPERVISOR
                && !caller.id().equals(lead.getAssignedAdvisorId())) {
            throw new ResourceAccessDeniedException(
                    "Lead '" + lead.getId() + "' is assigned to another advisor. Only the assignee or a SUPERVISOR may update it.");
        }
    }

    private static void requireVersion(Lead lead, Long expected, String message) {
        if (!lead.getVersion().equals(expected)) {
            throw new ConcurrentModificationException(
                    message + " (expected version: " + expected + ", actual version: " + lead.getVersion() + ").");
        }
    }

    private void publish(Lead lead, String type) {
        eventPublisher.publishEvent(new LeadChangedEvent(
                lead.getTenantId(), type, lead.getId(), lead.getCountryCode(), lead.getStatus(),
                lead.getVersion() != null ? lead.getVersion() : 0L));
    }

    private Map<UUID, String> advisorNames(UUID tenantId, Set<UUID> ids) {
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        return advisorRepository.findByTenantIdAndIdIn(tenantId, ids).stream()
                .collect(Collectors.toMap(Advisor::getId, Advisor::getFullName));
    }

    private int minorUnitsFor(String countryCode) {
        return marketRepository.findById(countryCode).map(m -> (int) m.getCurrencyMinorUnits()).orElse(0);
    }

    private static String normalizeCountry(String countryCode) {
        return (countryCode != null && !countryCode.isBlank()) ? countryCode.trim().toUpperCase(Locale.ROOT) : null;
    }

    private Instant nowMicros() {
        return Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private static LeadResponse toResponse(Lead lead, int minorUnits, String assignedAdvisorName) {
        return new LeadResponse(
                lead.getId(),
                lead.getCountryCode(),
                lead.getFullName(),
                lead.getPhoneE164(),
                lead.getPreferredChannel(),
                lead.getEmail(),
                lead.getBirthYear(),
                lead.getDependentsCount(),
                lead.getCoverageTier(),
                lead.getTariffPlanId(),
                lead.getEstimatedMonthlyPremium().setScale(minorUnits),
                lead.getCurrency(),
                minorUnits,
                lead.getStatus(),
                lead.getAssignedAdvisorId(),
                assignedAdvisorName,
                lead.getAssignedAt(),
                lead.getFirstContactedAt(),
                lead.getNextCallbackAt(),
                lead.getNotes(),
                lead.getVersion() != null ? lead.getVersion() : 0L,
                lead.getCreatedAt(),
                lead.getUpdatedAt());
    }

    private static String newTrackingToken() {
        byte[] bytes = new byte[24];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String validateIdempotencyKey(String key) {
        if (key == null || key.isBlank()) {
            throw new MissingIdempotencyKeyException("Header 'Idempotency-Key' is mandatory when submitting a lead.");
        }
        String trimmed = key.trim();
        if (trimmed.length() < 8 || trimmed.length() > 128) {
            throw new MissingIdempotencyKeyException("Header 'Idempotency-Key' must be between 8 and 128 characters.");
        }
        return trimmed;
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
