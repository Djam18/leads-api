package com.djam.leadsapi.lead;

import com.djam.leadsapi.auth.AuthenticatedAdvisor;
import com.djam.leadsapi.lead.LeadDtos.AddNoteRequest;
import com.djam.leadsapi.lead.LeadDtos.AssignLeadRequest;
import com.djam.leadsapi.lead.LeadDtos.CursorPageResponse;
import com.djam.leadsapi.lead.LeadDtos.FloorSummaryResponse;
import com.djam.leadsapi.lead.LeadDtos.LeadDetailResponse;
import com.djam.leadsapi.lead.LeadDtos.LeadResponse;
import com.djam.leadsapi.lead.LeadDtos.ReassignLeadRequest;
import com.djam.leadsapi.lead.LeadDtos.UpdateLeadStatusRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1/leads")
@RequiredArgsConstructor
public class LeadController {

    private final LeadService leadService;
    private final LeadStreamHub streamHub;

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream() {
        return streamHub.subscribe(AuthenticatedAdvisor.current().tenantId());
    }

    @GetMapping
    public ResponseEntity<CursorPageResponse<LeadResponse>> list(
            @RequestParam(required = false) String countryCode,
            @RequestParam(required = false) LeadStatus status,
            @RequestParam(defaultValue = "false") boolean assignedToMe,
            @RequestParam(defaultValue = "false") boolean callbacksDue,
            @RequestParam(name = "q", required = false) String search,
            @RequestParam(required = false) String cursor,
            @RequestParam(defaultValue = "20") int limit) {
        return noStore(leadService.listLeads(
                AuthenticatedAdvisor.current(), countryCode, status, assignedToMe, callbacksDue, search, cursor, limit));
    }

    @GetMapping("/summary")
    public ResponseEntity<FloorSummaryResponse> summary(@RequestParam(required = false) String countryCode) {
        return noStore(leadService.getFloorSummary(AuthenticatedAdvisor.current(), countryCode));
    }

    @GetMapping("/{id}")
    public ResponseEntity<LeadDetailResponse> detail(@PathVariable UUID id) {
        return noStore(leadService.getLeadDetail(AuthenticatedAdvisor.current(), id));
    }

    @PostMapping("/{id}/assign")
    public ResponseEntity<LeadResponse> assign(@PathVariable UUID id, @Valid @RequestBody AssignLeadRequest request) {
        return noStore(leadService.assignLead(AuthenticatedAdvisor.current(), id, request));
    }

    @PostMapping("/{id}/notes")
    public ResponseEntity<LeadResponse> addNote(@PathVariable UUID id, @Valid @RequestBody AddNoteRequest request) {
        return noStore(leadService.addNote(AuthenticatedAdvisor.current(), id, request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<LeadResponse> updateStatus(
            @PathVariable UUID id, @Valid @RequestBody UpdateLeadStatusRequest request) {
        return noStore(leadService.updateLeadStatus(AuthenticatedAdvisor.current(), id, request));
    }

    @PostMapping("/{id}/reassign")
    public ResponseEntity<LeadResponse> reassign(
            @PathVariable UUID id, @Valid @RequestBody ReassignLeadRequest request) {
        return noStore(leadService.reassignLead(AuthenticatedAdvisor.current(), id, request));
    }

    private static <T> ResponseEntity<T> noStore(T body) {
        return ResponseEntity.ok().header(HttpHeaders.CACHE_CONTROL, "no-store").body(body);
    }
}
