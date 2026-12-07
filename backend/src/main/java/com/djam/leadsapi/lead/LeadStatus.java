package com.djam.leadsapi.lead;

import java.util.EnumSet;
import java.util.Set;

public enum LeadStatus {
    NEW,
    ASSIGNED,
    CONTACTED,
    QUALIFIED,
    CONVERTED,
    LOST;

    public Set<LeadStatus> allowedNextStatuses() {
        return switch (this) {
            case NEW -> EnumSet.of(ASSIGNED);
            case ASSIGNED -> EnumSet.of(CONTACTED, LOST);
            case CONTACTED -> EnumSet.of(QUALIFIED, LOST);
            case QUALIFIED -> EnumSet.of(CONVERTED, LOST);
            case CONVERTED, LOST -> EnumSet.noneOf(LeadStatus.class);
        };
    }

    public boolean canTransitionTo(LeadStatus target) {
        return allowedNextStatuses().contains(target);
    }

    public boolean requiresFirstContactTimestamp() {
        return this == CONTACTED || this == QUALIFIED || this == CONVERTED;
    }
}
