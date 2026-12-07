package com.djam.leadsapi.lead;

import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LeadDtos {

    private LeadDtos() {
    }

    public enum PreferredChannel {
        WHATSAPP,
        PHONE_CALL
    }

    public record CreateLeadRequest(
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$", message = "countryCode must be a 2-letter ISO code")
            String countryCode,
            @NotBlank @Size(min = 2, max = 120)
            String fullName,
            @NotBlank @Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "phoneE164 must be a valid E.164 phone number")
            String phoneE164,
            @NotNull
            PreferredChannel preferredChannel,
            @Email @Size(max = 180)
            String email,
            @Min(1920) @Max(2010)
            int birthYear,
            @Min(0) @Max(15)
            int dependentsCount,
            @NotNull
            CoverageTier coverageTier,
            @Size(max = 1000)
            String notes) {
    }

    /** Public receipt returned (and replayed) for idempotent lead creation. Contains zero personal data. */
    public record LeadReceiptResponse(
            UUID id,
            String trackingToken,
            String tenantSlug,
            String countryCode,
            CoverageTier coverageTier,
            BigDecimal estimatedMonthlyPremium,
            String currency,
            int currencyMinorUnits,
            LeadStatus status,
            Instant createdAt) {
    }

    public record PublicTrackingResponse(
            String agencyName,
            String countryCode,
            CoverageTier coverageTier,
            BigDecimal estimatedMonthlyPremium,
            String currency,
            int currencyMinorUnits,
            LeadStatus status,
            String advisorFirstName,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record AssignLeadRequest(
            @NotNull @Min(0) Long version) {
    }

    public record ReassignLeadRequest(
            @NotNull @Min(0) Long version,
            @NotNull UUID targetAdvisorId) {
    }

    public record AddNoteRequest(
            @NotBlank @Size(max = 500) String note,
            Instant nextCallbackAt,
            boolean clearCallback) {
    }

    public record UpdateLeadStatusRequest(
            @NotNull @Min(0) Long version,
            @NotNull LeadStatus status,
            @Size(max = 1000) String notes) {
    }

    public record LeadResponse(
            UUID id,
            String countryCode,
            String fullName,
            String phoneE164,
            PreferredChannel preferredChannel,
            String email,
            int birthYear,
            int dependentsCount,
            CoverageTier coverageTier,
            UUID tariffPlanId,
            BigDecimal estimatedMonthlyPremium,
            String currency,
            int currencyMinorUnits,
            LeadStatus status,
            UUID assignedAdvisorId,
            String assignedAdvisorName,
            Instant assignedAt,
            Instant firstContactedAt,
            Instant nextCallbackAt,
            String notes,
            long version,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record LeadEventResponse(
            UUID id,
            UUID actorAdvisorId,
            String actorAdvisorName,
            String eventType,
            String previousStatus,
            LeadStatus newStatus,
            String note,
            Instant occurredAt) {
    }

    public record LeadDetailResponse(
            LeadResponse lead,
            OutboxStatus notificationStatus,
            List<LeadEventResponse> events) {
    }

    public record CursorPageResponse<T>(
            List<T> items,
            String nextCursor,
            boolean hasMore) {
    }

    public record FloorSummaryResponse(
            String countryCode,
            long unassignedNewCount,
            long myActiveAssignedCount,
            long convertedCount,
            long dueCallbacksCount,
            Double averageSpeedToContactSeconds,
            long outboxPendingCount,
            long outboxFailedCount) {
    }
}
