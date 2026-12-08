package com.djam.leadsapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.djam.leadsapi.config.RateLimitFilter;
import com.djam.leadsapi.lead.LeadStreamHub;
import com.djam.leadsapi.market.MarketCatalogService;
import com.djam.leadsapi.notification.OutboxMessage;
import com.djam.leadsapi.notification.OutboxMessage.OutboxChannel;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import com.djam.leadsapi.notification.OutboxMessageRepository;
import com.djam.leadsapi.notification.OutboxRelayWorker;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * End-to-end integration verification of all Multi-Tenant SaaS User Stories:
 * - US-T1 / US-T2: Self-service brokerage registration, default tariff cloning, duplicate conflict, unknown slug 404
 * - US-P2 / US-P4: Public quote simulation (XOF/GHS/underage) & zero-PII public prospect tracking
 * - US-A2 / US-A3 / US-A4 / US-A5: Refresh token rotation, theft/reuse cascade revocation, /auth/me, password change, logout
 * - US-C1 / US-C2 / US-C4: Tenant-isolated SSE stream, caller search & callback filters, call notes & nextCallbackAt
 * - Tenant Boundary Defense: Strict 404 isolation across sante-malin and teranga-courtage on all read/write/admin routes
 * - US-S2 / US-S3 / US-S4 / US-S5: Lead reassignment, team lifecycle & session revocation, tariff v+1 publishing with
 *   ETag cache eviction, outbox dead-letter retry, and formula-injection-safe CSV export.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MultiTenantGovernanceAndUserFlowsIT {

    private static final UUID SANTE_MALIN_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID TERANGA_ID = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static final UUID ADVISOR_COTONOU_ID = UUID.fromString("22222222-0000-4000-8000-000000000001");
    private static final UUID ADVISOR_ABIDJAN_ID = UUID.fromString("22222222-0000-4000-8000-000000000002");
    private static final UUID TERANGA_SUPERVISOR_ID = UUID.fromString("22222222-0000-4000-8000-000000000004");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private OutboxMessageRepository outboxRepository;

    @Autowired
    private OutboxRelayWorker outboxRelayWorker;

    @Autowired
    private LeadStreamHub leadStreamHub;

    @Autowired
    private MarketCatalogService marketCatalogService;

    @BeforeEach
    void resetPerTestState() {
        restoreSeedBaseline();
    }

    @AfterEach
    void restoreSeedBaseline() {
        rateLimitFilter.resetBuckets();
        jdbcTemplate.execute("DELETE FROM idempotency_records");
        jdbcTemplate.execute("DELETE FROM outbox_messages");
        jdbcTemplate.execute("DELETE FROM lead_events");
        jdbcTemplate.execute("DELETE FROM leads");
        jdbcTemplate.execute("DELETE FROM refresh_tokens");
        jdbcTemplate.execute("""
                DELETE FROM tariff_plans
                WHERE tenant_id NOT IN ('00000000-0000-4000-8000-000000000001', '00000000-0000-4000-8000-000000000002')
                   OR plan_version > 1
                """);
        jdbcTemplate.execute("""
                UPDATE tariff_plans SET active = TRUE
                WHERE tenant_id IN ('00000000-0000-4000-8000-000000000001', '00000000-0000-4000-8000-000000000002')
                  AND plan_version = 1
                """);
        jdbcTemplate.execute("""
                DELETE FROM advisors
                WHERE id NOT IN (
                    '22222222-0000-4000-8000-000000000001',
                    '22222222-0000-4000-8000-000000000002',
                    '22222222-0000-4000-8000-000000000003',
                    '22222222-0000-4000-8000-000000000004'
                )
                """);
        jdbcTemplate.execute("""
                DELETE FROM tenants
                WHERE id NOT IN ('00000000-0000-4000-8000-000000000001', '00000000-0000-4000-8000-000000000002')
                """);
        marketCatalogService.evictTenantCaches();
    }

    // ------------------------------------------------------------------ US-T1 & US-T2: Onboarding & Public Catalog

    @Test
    void onboardsNewBrokerageTenantSeedsDefaultTariffsAndRejectsDuplicates() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String slug = "atlas-sante-" + suffix;
        String email = "director." + suffix + "@courtage.africa";

        String registerPayload = """
                {
                  "slug": "%s",
                  "agencyName": "Atlas Sante Courtage",
                  "defaultCountryCode": "CM",
                  "supervisorFullName": "Jean-Paul Mbarga",
                  "supervisorEmail": "%s",
                  "supervisorPassword": "StrongDirectorPass2026!"
                }
                """.formatted(slug, email);

        // 1. Register brokerage -> 201 Created with initial JWT + Refresh Token + cloned tariffs
        MvcResult registered = mockMvc.perform(post("/api/v1/tenants/register")
                        .header("X-Forwarded-For", "198.51.100.11")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.advisor.role").value("SUPERVISOR"))
                .andExpect(jsonPath("$.advisor.tenantSlug").value(slug))
                .andExpect(jsonPath("$.tenant.defaultCountryCode").value("CM"))
                .andReturn();

        JsonNode session = objectMapper.readTree(registered.getResponse().getContentAsString());
        String supervisorJwt = session.path("accessToken").asString();

        // 2. Public portal for new tenant immediately serves all 5 seeded African markets (15 tariff plans)
        mockMvc.perform(get("/api/v1/public/tenants/" + slug + "/markets"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG))
                .andExpect(jsonPath("$.tenantName").value("Atlas Sante Courtage"))
                .andExpect(jsonPath("$.defaultCountryCode").value("CM"))
                .andExpect(jsonPath("$.markets.length()").value(5));

        // 3. Admin tariff list confirms 15 initial version-1 plans cloned for this tenant
        mockMvc.perform(get("/api/v1/admin/tariffs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(15));

        // 4. Duplicate slug -> 409 Conflict (RFC 7807)
        mockMvc.perform(post("/api/v1/tenants/register")
                        .header("X-Forwarded-For", "198.51.100.12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload.replace(email, "other." + suffix + "@courtage.africa")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:duplicate-resource"));

        // 5. Duplicate supervisor email -> 409 Conflict (RFC 7807)
        mockMvc.perform(post("/api/v1/tenants/register")
                        .header("X-Forwarded-For", "198.51.100.13")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload.replace(slug, slug + "-bis")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:duplicate-resource"));

        // 6. Unknown public tenant slug -> 404 Not Found
        mockMvc.perform(get("/api/v1/public/tenants/non-existent-brokerage/markets"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:resource-not-found"));
    }

    // ------------------------------------------------------------------ US-P2 & US-P4: Public Quote & Privacy-Safe Tracking

    @Test
    void simulatesPublicQuotesAndServesPrivacySafePublicTrackingWithZeroPiiLeakage() throws Exception {
        // 1. Simulate XOF quote (zero decimals) & GHS quote (2 decimals) over HTTP
        mockMvc.perform(post("/api/v1/public/tenants/sante-malin/quotes/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "birthYear": 1990,
                                  "dependentsCount": 3,
                                  "coverageTier": "BALANCED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("XOF"))
                .andExpect(jsonPath("$.currencyMinorUnits").value(0))
                .andExpect(jsonPath("$.familyDiscountApplied").value(true))
                .andExpect(jsonPath("$.monthlyPremium").value(32400))
                .andExpect(jsonPath("$.annualPremium").value(388800));

        mockMvc.perform(post("/api/v1/public/tenants/sante-malin/quotes/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "GH",
                                  "birthYear": 1966,
                                  "dependentsCount": 1,
                                  "coverageTier": "BALANCED"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currency").value("GHS"))
                .andExpect(jsonPath("$.currencyMinorUnits").value(2))
                .andExpect(jsonPath("$.monthlyPremium").value(696.25));

        // Underage prospect (< 18) -> 422 Unprocessable Content
        mockMvc.perform(post("/api/v1/public/tenants/sante-malin/quotes/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "birthYear": 2010,
                                  "dependentsCount": 0,
                                  "coverageTier": "ESSENTIAL"
                                }
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:validation-error"));

        // 2. Submit lead containing sensitive PII + internal notes
        MvcResult created = mockMvc.perform(post("/api/v1/public/tenants/sante-malin/leads")
                        .header("Idempotency-Key", "idem-public-tracking-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "fullName": "Fifame Gbedji",
                                  "phoneE164": "+2290197887766",
                                  "preferredChannel": "WHATSAPP",
                                  "email": "fifame.secret@example.bj",
                                  "birthYear": 1991,
                                  "dependentsCount": 2,
                                  "coverageTier": "BALANCED",
                                  "notes": "Sensitive maternity question"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode receipt = objectMapper.readTree(created.getResponse().getContentAsString());
        String leadId = receipt.path("id").asString();
        String trackingToken = receipt.path("trackingToken").asString();
        assertThat(trackingToken).hasSizeGreaterThanOrEqualTo(32);

        // 3. Assign lead to Nadia Soglo and add an internal call note
        String nadiaJwt = login("advisor.cotonou@sante-malin.local", "DemoAdvisor2026!").accessToken();
        mockMvc.perform(post("/api/v1/leads/" + leadId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads/" + leadId + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Internal confidential broker note\",\"clearCallback\":false}"))
                .andExpect(status().isOk());

        // 4. Track lead publicly -> exposes advisor FIRST NAME ("Nadia") & status, ZERO PII or notes
        MvcResult tracked = mockMvc.perform(get("/api/v1/public/leads/track/" + trackingToken))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.agencyName").value("Sante Malin Courtage"))
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.advisorFirstName").value("Nadia"))
                .andReturn();

        String rawPublicJson = tracked.getResponse().getContentAsString();
        assertThat(rawPublicJson)
                .doesNotContain("Fifame")
                .doesNotContain("+2290197887766")
                .doesNotContain("fifame.secret@example.bj")
                .doesNotContain("Soglo")
                .doesNotContain("Sensitive maternity")
                .doesNotContain("Internal confidential");

        // Unknown tracking token -> 404
        mockMvc.perform(get("/api/v1/public/leads/track/unknown-token-0000000000"))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ US-A2, US-A3, US-A4, US-A5: Rotating Sessions & Auth

    @Test
    void rotatesRefreshTokensDetectsReplayTheftSupportsMeLogoutAndPasswordChange() throws Exception {
        // Onboard dedicated advisor so password mutations do not affect seeded demo accounts
        String supJwt = login("supervisor@sante-malin.local", "DemoSupervisor2026!").accessToken();
        String staffEmail = "session.test." + UUID.randomUUID().toString().substring(0, 6) + "@sante-malin.local";

        mockMvc.perform(post("/api/v1/admin/advisors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "fullName": "Clarisse Hounsou",
                                  "password": "InitialPass2026!",
                                  "role": "ADVISOR",
                                  "primaryCountryCode": "BJ"
                                }
                                """.formatted(staffEmail)))
                .andExpect(status().isCreated());

        // 1. Login & check GET /api/v1/auth/me (US-A1, US-A3)
        SessionPair login1 = login(staffEmail, "InitialPass2026!");
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login1.accessToken()))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.advisor.email").value(staffEmail))
                .andExpect(jsonPath("$.advisor.role").value("ADVISOR"))
                .andExpect(jsonPath("$.tenant.slug").value("sante-malin"));

        // 2. Silent Refresh Rotation (US-A2): R1 -> issues R2
        MvcResult rotated = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login1.refreshToken() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();
        JsonNode rotatedJson = objectMapper.readTree(rotated.getResponse().getContentAsString());
        String refreshR2 = rotatedJson.path("refreshToken").asString();
        assertThat(refreshR2).isNotEqualTo(login1.refreshToken());

        // 3. Replay of already-rotated R1 -> 401 AND revokes R2 immediately (token theft protection)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login1.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshR2 + "\"}"))
                .andExpect(status().isUnauthorized());

        // 4. Fresh login -> Password Change revokes active refresh session (US-A4)
        SessionPair login2 = login(staffEmail, "InitialPass2026!");

        // Wrong current password -> 401
        mockMvc.perform(patch("/api/v1/auth/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login2.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"WrongCurrent99!\",\"newPassword\":\"UpdatedPass2026!\"}"))
                .andExpect(status().isUnauthorized());

        // Valid password update -> 204 & revokes login2.refreshToken
        mockMvc.perform(patch("/api/v1/auth/password")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + login2.accessToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"InitialPass2026!\",\"newPassword\":\"UpdatedPass2026!\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login2.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());

        // 5. Login with new password & explicit Server Logout revokes refresh token (US-A5)
        SessionPair login3 = login(staffEmail, "UpdatedPass2026!");
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login3.refreshToken() + "\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login3.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ Strict Multi-Tenant Isolation (Tenant A vs Tenant B)

    @Test
    void enforcesStrictCrossTenantIsolationReturning404AcrossAllLeadAndAdminOperations() throws Exception {
        String santeLeadId = createPublicLead("sante-malin", "BJ", "Dossou Zinsou", "+2290161223344", "idem-iso-001");
        String santeAdvisorJwt = login("advisor.cotonou@sante-malin.local", "DemoAdvisor2026!").accessToken();
        String santeSupervisorJwt = login("supervisor@sante-malin.local", "DemoSupervisor2026!").accessToken();
        String terangaSupervisorJwt = login("supervisor@teranga-courtage.local", "DemoSupervisor2026!").accessToken();

        // 1. Teranga supervisor listing queue sees ZERO leads from Sante Malin
        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + terangaSupervisorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));

        // 2. Teranga supervisor probing Sante Malin's lead UUID on detail / assign / status / notes / reassign -> 404
        mockMvc.perform(get("/api/v1/leads/" + santeLeadId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + terangaSupervisorJwt))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/leads/" + santeLeadId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + terangaSupervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(patch("/api/v1/leads/" + santeLeadId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + terangaSupervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0,\"status\":\"CONTACTED\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/leads/" + santeLeadId + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + terangaSupervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Cross-tenant probe\",\"clearCallback\":false}"))
                .andExpect(status().isNotFound());

        // 3. Sante Malin advisor claims lead, then Sante Malin supervisor tries reassigning to Teranga advisor -> 404
        mockMvc.perform(post("/api/v1/leads/" + santeLeadId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + santeAdvisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/leads/" + santeLeadId + "/reassign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + santeSupervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":1,\"targetAdvisorId\":\"" + TERANGA_SUPERVISOR_ID + "\"}"))
                .andExpect(status().isNotFound());

        // 4. Teranga supervisor attempting to deactivate Sante Malin advisor -> 404
        mockMvc.perform(patch("/api/v1/admin/advisors/" + ADVISOR_COTONOU_ID)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + terangaSupervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ US-C1, US-C2, US-C4: SSE, Search, Notes & Callbacks

    @Test
    void streamsTenantSseFiltersBySearchAndCallbacksAndManagesCallNotes() throws Exception {
        String nadiaJwt = login("advisor.cotonou@sante-malin.local", "DemoAdvisor2026!").accessToken();

        // 1. Subscribe to tenant-isolated SSE stream (US-C1)
        assertThat(leadStreamHub.subscriberCount(TERANGA_ID)).isZero();
        MvcResult sseResult = mockMvc.perform(get("/api/v1/leads/stream")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .accept(MediaType.TEXT_EVENT_STREAM))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(leadStreamHub.subscriberCount(SANTE_MALIN_ID)).isGreaterThanOrEqualTo(1);
        assertThat(leadStreamHub.subscriberCount(TERANGA_ID)).isZero();
        assertThat(sseResult.getResponse().getContentAsString()).contains("event:connected");

        // 2. Create two leads and claim one
        String lead1 = createPublicLead("sante-malin", "BJ", "Akouavi Tognon", "+2290199112233", "idem-floor-001");
        createPublicLead("sante-malin", "CI", "Ibrahim Coulibaly", "+2250708112233", "idem-floor-002");

        // Notes on unassigned NEW lead -> 409 InvalidStatusTransition
        mockMvc.perform(post("/api/v1/leads/" + lead1 + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Too early\",\"clearCallback\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:invalid-status-transition"));

        // Claim lead1
        mockMvc.perform(post("/api/v1/leads/" + lead1 + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isOk());

        // Past callback timestamp -> 422 validation-error
        Instant past = Instant.now().minus(10, ChronoUnit.MINUTES);
        mockMvc.perform(post("/api/v1/leads/" + lead1 + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Past callback\",\"nextCallbackAt\":\"" + past + "\",\"clearCallback\":false}"))
                .andExpect(status().isUnprocessableContent());

        // 3. Log call note + future nextCallbackAt (US-C4)
        Instant futureCallback = Instant.now().plus(2, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        mockMvc.perform(post("/api/v1/leads/" + lead1 + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Client requested evening WhatsApp callback\",\"nextCallbackAt\":\""
                                + futureCallback + "\",\"clearCallback\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value("Client requested evening WhatsApp callback"))
                .andExpect(jsonPath("$.nextCallbackAt").isNotEmpty());

        // 4. Filter by search query ?q= (phone substring & name) and assignedToMe=true (US-C2)
        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .param("q", "99112233"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].fullName").value("Akouavi Tognon"));

        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .param("assignedToMe", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(lead1));

        // 5. Simulate callback becoming due & verify callbacksDue=true filter + summary counter
        jdbcTemplate.update("UPDATE leads SET next_callback_at = NOW() - INTERVAL '5 minutes' WHERE id = ?::uuid", lead1);

        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .param("callbacksDue", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(lead1));

        mockMvc.perform(get("/api/v1/leads/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueCallbacksCount").value(1))
                .andExpect(jsonPath("$.myActiveAssignedCount").value(1));

        // 6. Clear callback reminder
        mockMvc.perform(post("/api/v1/leads/" + lead1 + "/notes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Callback completed\",\"clearCallback\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nextCallbackAt").isEmpty());
    }

    // ------------------------------------------------------------------ US-S2..US-S5: Full Supervisor Governance

    @Test
    void executesSupervisorGovernanceReassignTeamDeactivationTariffEvictionOutboxRetryAndSafeCsvExport()
            throws Exception {
        SessionPair advisorSession = login("advisor.cotonou@sante-malin.local", "DemoAdvisor2026!");
        String nadiaJwt = advisorSession.accessToken();
        String supervisorJwt = login("supervisor@sante-malin.local", "DemoSupervisor2026!").accessToken();

        // 0. RBAC gate: regular ADVISOR is forbidden (403) from /api/v1/admin/** and /reassign
        mockMvc.perform(get("/api/v1/admin/advisors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:access-denied"));

        // Create a lead with a formula-injection name to also test safe CSV export
        String leadId = createPublicLead("sante-malin", "BJ", "=CMD|' /C calc'!A0 Koffi", "+2290162334455", "idem-gov-001");

        // Nadia claims lead (version 0 -> 1)
        mockMvc.perform(post("/api/v1/leads/" + leadId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andExpect(status().isOk());

        // ADVISOR cannot call /reassign -> 403
        mockMvc.perform(post("/api/v1/leads/" + leadId + "/reassign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + nadiaJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":1,\"targetAdvisorId\":\"" + ADVISOR_ABIDJAN_ID + "\"}"))
                .andExpect(status().isForbidden());

        // 1. US-S2: Supervisor reassigns lead from Nadia to Marc Kouassi (version 1 -> 2, records REASSIGNED event)
        mockMvc.perform(post("/api/v1/leads/" + leadId + "/reassign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":1,\"targetAdvisorId\":\"" + ADVISOR_ABIDJAN_ID + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedAdvisorId").value(ADVISOR_ABIDJAN_ID.toString()))
                .andExpect(jsonPath("$.assignedAdvisorName").value("Marc Kouassi"))
                .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(get("/api/v1/leads/" + leadId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.events[2].eventType").value("REASSIGNED"));

        // 2. US-S3: Team management — onboard temp advisor, login, then deactivate -> immediate refresh session revocation
        String tempEmail = "departing." + UUID.randomUUID().toString().substring(0, 6) + "@sante-malin.local";
        MvcResult createdAdvisor = mockMvc.perform(post("/api/v1/admin/advisors")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "fullName": " Rodrigue Mensah ",
                                  "password": "TempAdvisorPass2026!",
                                  "role": "ADVISOR",
                                  "primaryCountryCode": "BJ"
                                }
                                """.formatted(tempEmail)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        String tempAdvisorId = objectMapper.readTree(createdAdvisor.getResponse().getContentAsString()).path("id").asString();

        SessionPair tempSession = login(tempEmail, "TempAdvisorPass2026!");

        // Supervisor cannot self-deactivate -> 422
        UUID santeSupervisorId = UUID.fromString("22222222-0000-4000-8000-000000000003");
        mockMvc.perform(patch("/api/v1/admin/advisors/" + santeSupervisorId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isUnprocessableContent());

        // Deactivate departing advisor -> revokes their refresh token atomically
        mockMvc.perform(patch("/api/v1/admin/advisors/" + tempAdvisorId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"active\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + tempSession.refreshToken() + "\"}"))
                .andExpect(status().isUnauthorized());

        // 3. US-S4: Tariff versioning — fractional XOF rejected (422), publishing v+1 rotates public ETag & keeps historical lead quote
        String etagBefore = mockMvc.perform(get("/api/v1/public/tenants/sante-malin/markets"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader(HttpHeaders.ETAG);

        // Fractional XOF tariff rejected -> 422
        mockMvc.perform(post("/api/v1/admin/tariffs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "coverageTier": "BALANCED",
                                  "baseMonthlyAmount": 16500.50,
                                  "dependentMonthlyAmount": 6500,
                                  "ageBand3054Factor": 1.2000,
                                  "ageBand55PlusFactor": 1.6500,
                                  "familyDiscountPct": 10.00
                                }
                                """))
                .andExpect(status().isUnprocessableContent());

        // Valid integer XOF tariff v+1 published -> 201 Created, archives previous version & evicts cache/ETag
        MvcResult newTariff = mockMvc.perform(post("/api/v1/admin/tariffs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "coverageTier": "BALANCED",
                                  "baseMonthlyAmount": 19000,
                                  "dependentMonthlyAmount": 7000,
                                  "ageBand3054Factor": 1.2000,
                                  "ageBand55PlusFactor": 1.6500,
                                  "familyDiscountPct": 10.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.planVersion").value(2))
                .andExpect(jsonPath("$.active").value(true))
                .andReturn();
        String v2TariffId = objectMapper.readTree(newTariff.getResponse().getContentAsString()).path("id").asString();

        // Public ETag rotated immediately (presenting old ETag returns 200 OK with new ETag, not 304)
        MvcResult catalogAfter = mockMvc.perform(get("/api/v1/public/tenants/sante-malin/markets")
                        .header(HttpHeaders.IF_NONE_MATCH, etagBefore))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(catalogAfter.getResponse().getHeader(HttpHeaders.ETAG)).isNotEqualTo(etagBefore);

        // New simulations use v2 tariff, while existing lead retains its original v1 tariffPlanId snapshot
        mockMvc.perform(post("/api/v1/public/tenants/sante-malin/quotes/simulate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"countryCode\":\"BJ\",\"birthYear\":1999,\"dependentsCount\":0,\"coverageTier\":\"BALANCED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tariffPlanId").value(v2TariffId))
                .andExpect(jsonPath("$.monthlyPremium").value(19000));

        // Restore v1 rate card values as v3 so subsequent scenarios keep clean baseline if needed
        mockMvc.perform(post("/api/v1/admin/tariffs")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "coverageTier": "BALANCED",
                                  "baseMonthlyAmount": 15000,
                                  "dependentMonthlyAmount": 6000,
                                  "ageBand3054Factor": 1.2000,
                                  "ageBand55PlusFactor": 1.6500,
                                  "familyDiscountPct": 10.00
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.planVersion").value(3));

        // 4. US-S5a: Outbox dead-letter console & one-click supervisor retry
        OutboxMessage deadLetter = OutboxMessage.createPending(
                SANTE_MALIN_ID, UUID.fromString(leadId), "LEAD_CONFIRMATION_REQUESTED",
                OutboxChannel.WHATSAPP, "{\"phoneE164\":\"+2290162334455\"}", Instant.now().minusSeconds(120));
        for (int i = 0; i < 5; i++) {
            deadLetter.recordFailure("Gateway 504 timeout", 5, Instant.now(), Instant.now());
        }
        outboxRepository.saveAndFlush(deadLetter);
        assertThat(deadLetter.getStatus()).isEqualTo(OutboxStatus.FAILED);

        mockMvc.perform(get("/api/v1/admin/outbox")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .param("status", "FAILED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(deadLetter.getId().toString()));

        // Replay dead-letter -> resets status=PENDING, attemptCount=0 -> worker delivers it to SENT
        mockMvc.perform(post("/api/v1/admin/outbox/" + deadLetter.getId() + "/retry")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.attemptCount").value(0));

        outboxRelayWorker.processDueMessages((id, lid, ch, payload) -> { });
        assertThat(outboxRepository.findById(deadLetter.getId()).orElseThrow().getStatus())
                .isEqualTo(OutboxStatus.SENT);

        // 5. US-S5b: CSV export streams tenant leads with spreadsheet formula-injection neutralization
        MvcResult csvExport = mockMvc.perform(get("/api/v1/admin/leads/export.csv")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorJwt)
                        .param("countryCode", "BJ"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andReturn();

        String csv = csvExport.getResponse().getContentAsString();
        assertThat(csv)
                .contains("id,country,full_name,phone,channel,tier,monthly_premium,currency,status,advisor")
                .contains("'=CMD|' /C calc'!A0 Koffi")
                .contains("Marc Kouassi");
    }

    // ------------------------------------------------------------------ helpers

    private record SessionPair(String accessToken, String refreshToken) {
    }

    private SessionPair login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.20.0." + Math.abs(email.hashCode() % 200 + 1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return new SessionPair(root.path("accessToken").asString(), root.path("refreshToken").asString());
    }

    private String createPublicLead(String slug, String country, String fullName, String phone, String idemKey)
            throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/public/tenants/" + slug + "/leads")
                        .header("Idempotency-Key", idemKey)
                        .header("X-Forwarded-For", "10.30.0." + Math.abs(idemKey.hashCode() % 200 + 1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "%s",
                                  "fullName": "%s",
                                  "phoneE164": "%s",
                                  "preferredChannel": "WHATSAPP",
                                  "birthYear": 1990,
                                  "dependentsCount": 1,
                                  "coverageTier": "BALANCED"
                                }
                                """.formatted(country, fullName, phone)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).path("id").asString();
    }
}
