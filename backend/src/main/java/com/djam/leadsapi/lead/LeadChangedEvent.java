package com.djam.leadsapi.lead;

import java.util.UUID;

/** Domain event published inside a transaction and relayed to SSE subscribers only after commit. */
public record LeadChangedEvent(
        UUID tenantId,
        String type,
        UUID leadId,
        String countryCode,
        LeadStatus status,
        long version) {
}
