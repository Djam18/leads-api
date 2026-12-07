package com.djam.leadsapi.lead;

import com.djam.leadsapi.common.error.ApiExceptions.InvalidStatusTransitionException;
import com.djam.leadsapi.lead.LeadDtos.PreferredChannel;
import com.djam.leadsapi.market.CoverageTier;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "leads")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lead {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    @Column(name = "tracking_token", length = 64, nullable = false, updatable = false, unique = true)
    private String trackingToken;

    @Column(name = "country_code", length = 2, nullable = false)
    private String countryCode;

    @Column(name = "tariff_plan_id", nullable = false)
    private UUID tariffPlanId;

    @Enumerated(EnumType.STRING)
    @Column(name = "coverage_tier", length = 20, nullable = false)
    private CoverageTier coverageTier;

    @Column(name = "currency", length = 3, nullable = false)
    private String currency;

    @Column(name = "full_name", length = 120, nullable = false)
    private String fullName;

    @Column(name = "phone_e164", length = 20, nullable = false)
    private String phoneE164;

    @Enumerated(EnumType.STRING)
    @Column(name = "preferred_channel", length = 20, nullable = false)
    private PreferredChannel preferredChannel;

    @Column(name = "email", length = 180)
    private String email;

    @Column(name = "birth_year", nullable = false)
    private short birthYear;

    @Column(name = "dependents_count", nullable = false)
    private short dependentsCount;

    @Column(name = "estimated_monthly_premium", precision = 14, scale = 2, nullable = false)
    private BigDecimal estimatedMonthlyPremium;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private LeadStatus status;

    @Column(name = "assigned_advisor_id")
    private UUID assignedAdvisorId;

    @Column(name = "assigned_at")
    private Instant assignedAt;

    @Column(name = "first_contacted_at")
    private Instant firstContactedAt;

    @Column(name = "next_callback_at")
    private Instant nextCallbackAt;

    @Column(name = "notes", columnDefinition = "text")
    private String notes;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static Lead createNew(
            UUID tenantId,
            String trackingToken,
            String countryCode,
            UUID tariffPlanId,
            CoverageTier coverageTier,
            String currency,
            String fullName,
            String phoneE164,
            PreferredChannel preferredChannel,
            String email,
            short birthYear,
            short dependentsCount,
            BigDecimal estimatedMonthlyPremium,
            String notes,
            Instant now) {
        Lead lead = new Lead();
        lead.id = UUID.randomUUID();
        lead.tenantId = tenantId;
        lead.trackingToken = trackingToken;
        lead.countryCode = countryCode;
        lead.tariffPlanId = tariffPlanId;
        lead.coverageTier = coverageTier;
        lead.currency = currency;
        lead.fullName = fullName;
        lead.phoneE164 = phoneE164;
        lead.preferredChannel = preferredChannel;
        lead.email = email;
        lead.birthYear = birthYear;
        lead.dependentsCount = dependentsCount;
        lead.estimatedMonthlyPremium = estimatedMonthlyPremium;
        lead.status = LeadStatus.NEW;
        lead.notes = notes;
        lead.createdAt = now;
        lead.updatedAt = now;
        return lead;
    }

    public void claimForAdvisor(UUID advisorId, Instant now) {
        if (status != LeadStatus.NEW) {
            throw new InvalidStatusTransitionException(
                    "Only leads in NEW status can be claimed (current status: " + status + ").");
        }
        this.status = LeadStatus.ASSIGNED;
        this.assignedAdvisorId = advisorId;
        this.assignedAt = now;
        this.updatedAt = now;
    }

    public UUID reassignTo(UUID newAdvisorId, Instant now) {
        if (status == LeadStatus.NEW || status == LeadStatus.CONVERTED || status == LeadStatus.LOST) {
            throw new InvalidStatusTransitionException(
                    "Only active assigned leads can be reassigned (current status: " + status + ").");
        }
        UUID previous = this.assignedAdvisorId;
        this.assignedAdvisorId = newAdvisorId;
        this.assignedAt = now;
        this.updatedAt = now;
        return previous;
    }

    public LeadStatus transitionStatus(LeadStatus target, String updatedNotes, Instant now) {
        if (status == LeadStatus.NEW) {
            throw new InvalidStatusTransitionException(
                    "Unassigned NEW leads must be claimed via /assign before updating status.");
        }
        if (!status.canTransitionTo(target)) {
            throw new InvalidStatusTransitionException(
                    "Cannot transition lead status from " + status + " to " + target + ".");
        }
        LeadStatus previous = this.status;
        this.status = target;
        if (firstContactedAt == null && target.requiresFirstContactTimestamp()) {
            this.firstContactedAt = now;
        }
        if (updatedNotes != null && !updatedNotes.isBlank()) {
            this.notes = updatedNotes.trim();
        }
        this.updatedAt = now;
        return previous;
    }

    public void recordNote(String note, Instant callbackAt, boolean clearCallback, Instant now) {
        this.notes = note.trim();
        if (clearCallback) {
            this.nextCallbackAt = null;
        } else if (callbackAt != null) {
            this.nextCallbackAt = callbackAt;
        }
        this.updatedAt = now;
    }
}
