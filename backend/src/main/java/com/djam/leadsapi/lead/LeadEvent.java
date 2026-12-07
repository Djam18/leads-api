package com.djam.leadsapi.lead;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "lead_events")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class LeadEvent {

    public enum EventType {
        CREATED,
        ASSIGNED,
        REASSIGNED,
        STATUS_CHANGED,
        NOTE_ADDED
    }

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "tenant_id", nullable = false)
    private UUID tenantId;

    @Column(name = "lead_id", nullable = false)
    private UUID leadId;

    @Column(name = "actor_advisor_id")
    private UUID actorAdvisorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", length = 30, nullable = false)
    private EventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private LeadStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", length = 20, nullable = false)
    private LeadStatus newStatus;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    private static LeadEvent of(
            UUID tenantId,
            UUID leadId,
            UUID actorId,
            EventType type,
            LeadStatus previous,
            LeadStatus next,
            String note,
            Instant at) {
        LeadEvent ev = new LeadEvent();
        ev.id = UUID.randomUUID();
        ev.tenantId = tenantId;
        ev.leadId = leadId;
        ev.actorAdvisorId = actorId;
        ev.eventType = type;
        ev.previousStatus = previous;
        ev.newStatus = next;
        ev.note = truncate(note);
        ev.occurredAt = at;
        return ev;
    }

    public static LeadEvent created(UUID tenantId, UUID leadId, Instant at) {
        return of(tenantId, leadId, null, EventType.CREATED, null, LeadStatus.NEW,
                "Public quote callback request submitted", at);
    }

    public static LeadEvent assigned(UUID tenantId, UUID leadId, UUID advisorId, Instant at) {
        return of(tenantId, leadId, advisorId, EventType.ASSIGNED, LeadStatus.NEW, LeadStatus.ASSIGNED,
                "Lead claimed by advisor", at);
    }

    public static LeadEvent reassigned(
            UUID tenantId, UUID leadId, UUID supervisorId, LeadStatus current, String note, Instant at) {
        return of(tenantId, leadId, supervisorId, EventType.REASSIGNED, current, current, note, at);
    }

    public static LeadEvent statusChanged(
            UUID tenantId, UUID leadId, UUID actorId, LeadStatus previous, LeadStatus next, String note, Instant at) {
        return of(tenantId, leadId, actorId, EventType.STATUS_CHANGED, previous, next, note, at);
    }

    public static LeadEvent noteAdded(
            UUID tenantId, UUID leadId, UUID actorId, LeadStatus current, String note, Instant at) {
        return of(tenantId, leadId, actorId, EventType.NOTE_ADDED, current, current, note, at);
    }

    private static String truncate(String note) {
        if (note == null || note.isBlank()) {
            return null;
        }
        String trimmed = note.trim();
        return trimmed.length() > 500 ? trimmed.substring(0, 500) : trimmed;
    }
}
