package com.djam.leadsapi.market;

import com.djam.leadsapi.lead.LeadDtos.CreateLeadRequest;
import com.djam.leadsapi.lead.LeadDtos.LeadReceiptResponse;
import com.djam.leadsapi.lead.LeadDtos.PublicTrackingResponse;
import com.djam.leadsapi.lead.LeadService;
import com.djam.leadsapi.lead.LeadService.CreateLeadOutcome;
import com.djam.leadsapi.market.MarketCatalogService.TenantPublicCatalog;
import com.djam.leadsapi.quote.QuoteCalculatorService;
import com.djam.leadsapi.quote.QuoteCalculatorService.QuoteEstimateResponse;
import com.djam.leadsapi.quote.QuoteCalculatorService.QuoteRequest;
import jakarta.validation.Valid;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
public class PublicTenantController {

    private static final String PUBLIC_CACHE_CONTROL = "public, max-age=300, stale-while-revalidate=60";

    private final MarketCatalogService marketCatalogService;
    private final QuoteCalculatorService quoteCalculatorService;
    private final LeadService leadService;

    @GetMapping("/tenants/{slug}/markets")
    public ResponseEntity<TenantPublicCatalog> markets(
            @PathVariable String slug,
            @RequestHeader(value = HttpHeaders.IF_NONE_MATCH, required = false) String ifNoneMatch) {
        TenantPublicCatalog catalog = marketCatalogService.getTenantCatalog(slug);
        if (ifNoneMatch != null && etagMatches(ifNoneMatch, catalog.etag())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED)
                    .header(HttpHeaders.ETAG, catalog.etag())
                    .header(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE_CONTROL)
                    .build();
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.ETAG, catalog.etag())
                .header(HttpHeaders.CACHE_CONTROL, PUBLIC_CACHE_CONTROL)
                .body(catalog);
    }

    @PostMapping("/tenants/{slug}/quotes/simulate")
    public ResponseEntity<QuoteEstimateResponse> simulate(
            @PathVariable String slug, @Valid @RequestBody QuoteRequest request) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-cache")
                .body(quoteCalculatorService.simulate(slug, request));
    }

    @PostMapping("/tenants/{slug}/leads")
    public ResponseEntity<LeadReceiptResponse> createLead(
            @PathVariable String slug,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody CreateLeadRequest request) {
        CreateLeadOutcome outcome = leadService.createPublicLead(slug, idempotencyKey, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .location(URI.create("/api/v1/public/leads/track/" + outcome.receipt().trackingToken()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Idempotent-Replay", String.valueOf(outcome.idempotentReplay()))
                .body(outcome.receipt());
    }

    @GetMapping("/leads/track/{trackingToken}")
    public ResponseEntity<PublicTrackingResponse> track(@PathVariable String trackingToken) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(leadService.trackPublicLead(trackingToken));
    }

    private static boolean etagMatches(String headerValue, String currentEtag) {
        String current = currentEtag.replace("W/", "").trim();
        for (String token : headerValue.split(",")) {
            String candidate = token.trim().replace("W/", "").trim();
            if ("*".equals(candidate) || current.equals(candidate)) {
                return true;
            }
        }
        return false;
    }
}
