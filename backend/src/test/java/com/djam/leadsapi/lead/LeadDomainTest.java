package com.djam.leadsapi.lead;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.djam.leadsapi.common.error.ApiExceptions.InvalidStatusTransitionException;
import com.djam.leadsapi.lead.LeadDtos.PreferredChannel;
import com.djam.leadsapi.market.CoverageTier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LeadDomainTest {

    private static final UUID TENANT_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID TARIFF_ID = UUID.fromString("11111111-0001-4000-8000-000000000002");
    private static final UUID ADVISOR_A = UUID.fromString("22222222-0000-4000-8000-000000000001");
    private static final UUID ADVISOR_B = UUID.fromString("22222222-0000-4000-8000-000000000002");
    private static final Instant T0 = Instant.parse("2026-12-08T08:00:00Z");

    @Test
    void enforcesLifecycleTransitionsAndStampsFirstContactedAtOnce() {
        Lead lead = newSampleLead();
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.NEW);
        assertThat(lead.getFirstContactedAt()).isNull();

        // Cannot transition unassigned NEW lead directly via transitionStatus
        assertThatThrownBy(() -> lead.transitionStatus(LeadStatus.CONTACTED, "Direct jump", T0.plusSeconds(10)))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("must be claimed via /assign");

        // Claim NEW -> ASSIGNED
        Instant tClaim = T0.plusSeconds(30);
        lead.claimForAdvisor(ADVISOR_A, tClaim);
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.ASSIGNED);
        assertThat(lead.getAssignedAdvisorId()).isEqualTo(ADVISOR_A);
        assertThat(lead.getAssignedAt()).isEqualTo(tClaim);
        assertThat(lead.getFirstContactedAt()).isNull();

        // Double claim on ASSIGNED lead is rejected
        assertThatThrownBy(() -> lead.claimForAdvisor(ADVISOR_B, tClaim.plusSeconds(1)))
                .isInstanceOf(InvalidStatusTransitionException.class);

        // Disallowed jump ASSIGNED -> CONVERTED is rejected
        assertThatThrownBy(() -> lead.transitionStatus(LeadStatus.CONVERTED, null, tClaim.plusSeconds(5)))
                .isInstanceOf(InvalidStatusTransitionException.class);

        // ASSIGNED -> CONTACTED stamps firstContactedAt
        Instant tContact = T0.plusSeconds(120);
        LeadStatus prev1 = lead.transitionStatus(LeadStatus.CONTACTED, "  Spoke on WhatsApp  ", tContact);
        assertThat(prev1).isEqualTo(LeadStatus.ASSIGNED);
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.CONTACTED);
        assertThat(lead.getFirstContactedAt()).isEqualTo(tContact);
        assertThat(lead.getNotes()).isEqualTo("Spoke on WhatsApp");

        // CONTACTED -> QUALIFIED -> CONVERTED preserves original firstContactedAt
        Instant tQualify = T0.plusSeconds(300);
        lead.transitionStatus(LeadStatus.QUALIFIED, null, tQualify);
        lead.transitionStatus(LeadStatus.CONVERTED, "Policy signed", T0.plusSeconds(600));
        assertThat(lead.getStatus()).isEqualTo(LeadStatus.CONVERTED);
        assertThat(lead.getFirstContactedAt()).isEqualTo(tContact);
        assertThat(lead.getNotes()).isEqualTo("Policy signed");

        // Terminal states (CONVERTED / LOST) reject all further transitions
        assertThatThrownBy(() -> lead.transitionStatus(LeadStatus.LOST, null, T0.plusSeconds(700)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void restrictsReassignmentToActiveNonTerminalAssignedLeads() {
        Lead lead = newSampleLead();

        // Cannot reassign NEW lead
        assertThatThrownBy(() -> lead.reassignTo(ADVISOR_B, T0.plusSeconds(10)))
                .isInstanceOf(InvalidStatusTransitionException.class);

        lead.claimForAdvisor(ADVISOR_A, T0.plusSeconds(10));
        UUID previous = lead.reassignTo(ADVISOR_B, T0.plusSeconds(40));
        assertThat(previous).isEqualTo(ADVISOR_A);
        assertThat(lead.getAssignedAdvisorId()).isEqualTo(ADVISOR_B);

        // Once LOST, reassignment is blocked
        lead.transitionStatus(LeadStatus.LOST, "Unreachable", T0.plusSeconds(90));
        assertThatThrownBy(() -> lead.reassignTo(ADVISOR_A, T0.plusSeconds(120)))
                .isInstanceOf(InvalidStatusTransitionException.class);
    }

    @Test
    void recordsNotesAndSchedulesOrClearsNextCallback() {
        Lead lead = newSampleLead();
        lead.claimForAdvisor(ADVISOR_A, T0);

        Instant callback = T0.plusSeconds(3600);
        lead.recordNote("  Call back after work  ", callback, false, T0.plusSeconds(60));
        assertThat(lead.getNotes()).isEqualTo("Call back after work");
        assertThat(lead.getNextCallbackAt()).isEqualTo(callback);

        // Logging note without callback keeps existing callback unless clearCallback=true
        lead.recordNote("Left WhatsApp voice note", null, false, T0.plusSeconds(120));
        assertThat(lead.getNextCallbackAt()).isEqualTo(callback);

        lead.recordNote("Client answered, clearing reminder", null, true, T0.plusSeconds(180));
        assertThat(lead.getNextCallbackAt()).isNull();
    }

    private static Lead newSampleLead() {
        return Lead.createNew(
                TENANT_ID,
                "track-unit-0001",
                "BJ",
                TARIFF_ID,
                CoverageTier.BALANCED,
                "XOF",
                "Koffi Mensah",
                "+2290166421890",
                PreferredChannel.WHATSAPP,
                "koffi@example.bj",
                (short) 1990,
                (short) 2,
                new BigDecimal("27000"),
                null,
                T0);
    }
}
