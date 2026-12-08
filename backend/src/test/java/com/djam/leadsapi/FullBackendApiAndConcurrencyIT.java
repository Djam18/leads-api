package com.djam.leadsapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.djam.leadsapi.config.RateLimitFilter;
import com.djam.leadsapi.lead.IdempotencyRecord;
import com.djam.leadsapi.lead.IdempotencyRepository;
import com.djam.leadsapi.lead.Lead;
import com.djam.leadsapi.lead.LeadDtos.PreferredChannel;
import com.djam.leadsapi.lead.LeadRepository;
import com.djam.leadsapi.market.CoverageTier;
import com.djam.leadsapi.notification.NotificationGateway;
import com.djam.leadsapi.notification.OutboxMessage;
import com.djam.leadsapi.notification.OutboxMessage.OutboxStatus;
import com.djam.leadsapi.notification.OutboxMessageRepository;
import com.djam.leadsapi.notification.OutboxRelayWorker;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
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

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FullBackendApiAndConcurrencyIT {

    private static final UUID SANTE_MALIN_ID = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final String PUBLIC_LEADS = "/api/v1/public/tenants/sante-malin/leads";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RateLimitFilter rateLimitFilter;

    @Autowired
    private LeadRepository leadRepository;

    @Autowired
    private OutboxMessageRepository outboxRepository;

    @Autowired
    private IdempotencyRepository idempotencyRepository;

    @Autowired
    private OutboxRelayWorker outboxRelayWorker;

    @BeforeEach
    void cleanMutableTables() {
        rateLimitFilter.resetBuckets();
        jdbcTemplate.execute("DELETE FROM idempotency_records");
        jdbcTemplate.execute("DELETE FROM outbox_messages");
        jdbcTemplate.execute("DELETE FROM lead_events");
        jdbcTemplate.execute("DELETE FROM leads");
    }

    @Test
    void servesOpenApiSpecHealthAndConditionalEtagMarkets() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk());

        MvcResult first = mockMvc.perform(get("/api/v1/public/tenants/sante-malin/markets"))
                .andExpect(status().isOk())
                .andExpect(header().exists(HttpHeaders.ETAG))
                .andExpect(jsonPath("$.tenantSlug").value("sante-malin"))
                .andExpect(jsonPath("$.markets.length()").value(5))
                .andExpect(jsonPath("$.markets[0].countryCode").value("BJ"))
                .andExpect(jsonPath("$.markets[0].currency").value("XOF"))
                .andReturn();

        String etag = first.getResponse().getHeader(HttpHeaders.ETAG);
        assertThat(etag).isNotBlank();

        mockMvc.perform(get("/api/v1/public/tenants/sante-malin/markets").header(HttpHeaders.IF_NONE_MATCH, etag))
                .andExpect(status().isNotModified())
                .andExpect(header().string(HttpHeaders.ETAG, etag));
    }

    @Test
    void enforcesJwtAuthenticationAndLoginRateLimitingWithRfc7807() throws Exception {
        // Protected endpoint without token -> 401 ProblemDetail
        mockMvc.perform(get("/api/v1/leads"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_PROBLEM_JSON_VALUE))
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:authentication-required"))
                .andExpect(jsonPath("$.correlationId").isNotEmpty());

        // Tampered token -> 401 ProblemDetail
        mockMvc.perform(get("/api/v1/leads").header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 5 failed login attempts from dedicated IP -> 401, 6th -> 429 + Retry-After
        String bruteForceIp = "198.51.100.77";
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header("X-Forwarded-For", bruteForceIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"advisor.cotonou@sante-malin.local\",\"password\":\"WrongPassword99!\"}"))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", bruteForceIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"advisor.cotonou@sante-malin.local\",\"password\":\"WrongPassword99!\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:rate-limit-exceeded"));
    }

    @Test
    void guaranteesAtomicIdempotencyAndRejectsKeyPayloadMismatch() throws Exception {
        String payload = """
                {
                  "countryCode": "BJ",
                  "fullName": "Koffi Mensah",
                  "phoneE164": "+2290166421890",
                  "preferredChannel": "WHATSAPP",
                  "email": "koffi@example.bj",
                  "birthYear": 1990,
                  "dependentsCount": 3,
                  "coverageTier": "BALANCED",
                  "notes": "Family coverage inquiry"
                }
                """;

        // Missing Idempotency-Key -> 400 ProblemDetail
        mockMvc.perform(post(PUBLIC_LEADS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:missing-idempotency-key"));

        // Dial prefix mismatch (BJ with +233 phone) -> 422 ProblemDetail
        mockMvc.perform(post(PUBLIC_LEADS)
                        .header("Idempotency-Key", "idem-dial-mismatch-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.replace("+2290166421890", "+233244123456")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:validation-error"));

        // 1st valid submission -> 201 Created
        String idemKey = "idem-koffi-mobile-retry-001";
        MvcResult first = mockMvc.perform(post(PUBLIC_LEADS)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Idempotent-Replay", "false"))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                .andExpect(jsonPath("$.currency").value("XOF"))
                .andExpect(jsonPath("$.estimatedMonthlyPremium").value(32400))
                .andReturn();

        String createdId = objectMapper.readTree(first.getResponse().getContentAsString()).path("id").asString();

        // 2nd identical retry -> 201 Replay, zero duplicate lead or outbox row
        mockMvc.perform(post(PUBLIC_LEADS)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("X-Idempotent-Replay", "true"))
                .andExpect(jsonPath("$.id").value(createdId));

        assertThat(leadRepository.count()).isEqualTo(1L);
        assertThat(outboxRepository.count()).isEqualTo(1L);

        // 3rd call reusing same Idempotency-Key with altered payload -> 422 mismatch
        mockMvc.perform(post(PUBLIC_LEADS)
                        .header("Idempotency-Key", idemKey)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload.replace("Koffi Mensah", "Koffi Mensah Altered")))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:idempotency-payload-mismatch"));
    }

    @Test
    void paginatesWithCompositeKeysetCursorAcrossIdenticalMicrosecondTimestamps() throws Exception {
        String token = loginAndGetToken("advisor.cotonou@sante-malin.local", "DemoAdvisor2026!");
        Instant sharedInstant = Instant.parse("2026-12-07T15:00:00.123456Z");
        UUID tariffId = UUID.fromString("11111111-0001-4000-8000-000000000002");

        // 3 leads at the EXACT same microsecond + 2 leads earlier
        for (int i = 0; i < 5; i++) {
            Instant ts = (i < 3) ? sharedInstant : sharedInstant.minusSeconds(i * 10L);
            Lead lead = Lead.createNew(
                    SANTE_MALIN_ID,
                    "tracking-test-" + i + "-abcdefghijklmnop",
                    "BJ",
                    tariffId,
                    CoverageTier.BALANCED,
                    "XOF",
                    "Prospect " + i,
                    "+229016600000" + i,
                    PreferredChannel.WHATSAPP,
                    null,
                    (short) 1992,
                    (short) 1,
                    new BigDecimal("21000"),
                    null,
                    ts);
            leadRepository.saveAndFlush(lead);
        }

        Set<String> seenIds = new HashSet<>();
        String cursor = null;
        int pages = 0;
        do {
            var req = get("/api/v1/leads")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .param("countryCode", "BJ")
                    .param("status", "NEW")
                    .param("limit", "2");
            if (cursor != null) {
                req = req.param("cursor", cursor);
            }
            MvcResult res = mockMvc.perform(req)
                    .andExpect(status().isOk())
                    .andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
                    .andReturn();
            JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
            for (JsonNode item : root.path("items")) {
                boolean added = seenIds.add(item.path("id").asString());
                assertThat(added).as("No duplicate lead across cursor pages").isTrue();
            }
            cursor = root.path("hasMore").asBoolean() ? root.path("nextCursor").asString() : null;
            pages++;
        } while (cursor != null);

        assertThat(seenIds).hasSize(5);
        assertThat(pages).isEqualTo(3);

        // Tampered cursor -> 400 invalid-cursor
        mockMvc.perform(get("/api/v1/leads")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .param("cursor", "not-a-valid-cursor!!"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:invalid-cursor"));
    }

    @Test
    void preventsDoubleAssignmentUnderConcurrentRaceAndEnforcesAbacAndSla() throws Exception {
        String advisorAToken = loginAndGetToken("advisor.cotonou@sante-malin.local", "DemoAdvisor2026!");
        String advisorBToken = loginAndGetToken("advisor.abidjan@sante-malin.local", "DemoAdvisor2026!");
        String supervisorToken = loginAndGetToken("supervisor@sante-malin.local", "DemoSupervisor2026!");

        // Create a fresh lead via public API
        MvcResult created = mockMvc.perform(post(PUBLIC_LEADS)
                        .header("Idempotency-Key", "idem-race-lead-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "BJ",
                                  "fullName": "Adjovi Houngbedji",
                                  "phoneE164": "+2290197112233",
                                  "preferredChannel": "WHATSAPP",
                                  "birthYear": 1988,
                                  "dependentsCount": 2,
                                  "coverageTier": "COMPREHENSIVE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        String leadId = objectMapper.readTree(created.getResponse().getContentAsString()).path("id").asString();

        // Simultaneous 2-thread race on version = 0 using CountDownLatch
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startGun = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);

        List<Callable<Integer>> tasks = List.of(
                () -> attemptAssign(leadId, advisorAToken, ready, startGun),
                () -> attemptAssign(leadId, advisorBToken, ready, startGun));

        List<Future<Integer>> futures = new ArrayList<>();
        for (Callable<Integer> task : tasks) {
            futures.add(pool.submit(task));
        }
        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        startGun.countDown();

        int statusA = futures.get(0).get(10, TimeUnit.SECONDS);
        int statusB = futures.get(1).get(10, TimeUnit.SECONDS);
        pool.shutdown();

        assertThat(List.of(statusA, statusB)).containsExactlyInAnyOrder(200, 409);

        String winnerToken = (statusA == 200) ? advisorAToken : advisorBToken;
        String loserToken = (statusA == 200) ? advisorBToken : advisorAToken;

        // Losing advisor attempts PATCH /status -> 403 Forbidden (Anti-IDOR / ABAC)
        mockMvc.perform(patch("/api/v1/leads/" + leadId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + loserToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":1,\"status\":\"CONTACTED\",\"notes\":\"Unauthorized attempt\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("urn:problem-type:leads-api:access-denied"));

        // Winning advisor transitions ASSIGNED -> CONTACTED (stamps firstContactedAt, version -> 2)
        mockMvc.perform(patch("/api/v1/leads/" + leadId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + winnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":1,\"status\":\"CONTACTED\",\"notes\":\"Spoke on WhatsApp\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.firstContactedAt").isNotEmpty());

        // Winning advisor advances CONTACTED -> QUALIFIED (version -> 3)
        mockMvc.perform(patch("/api/v1/leads/" + leadId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + winnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":2,\"status\":\"QUALIFIED\",\"notes\":\"Documents verified\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(3));

        // Supervisor overrides QUALIFIED -> CONVERTED (version -> 4)
        mockMvc.perform(patch("/api/v1/leads/" + leadId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":3,\"status\":\"CONVERTED\",\"notes\":\"Supervisor validated enrollment\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONVERTED"))
                .andExpect(jsonPath("$.version").value(4));

        // Detail endpoint returns full audit trail (CREATED, ASSIGNED, 3x STATUS_CHANGED = 5 events)
        mockMvc.perform(get("/api/v1/leads/" + leadId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notificationStatus").value("PENDING"))
                .andExpect(jsonPath("$.events.length()").value(5));

        // Floor summary reflects converted lead & speed-to-contact KPI
        mockMvc.perform(get("/api/v1/leads/summary")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + supervisorToken)
                        .param("countryCode", "BJ"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.convertedCount").value(1))
                .andExpect(jsonPath("$.outboxPendingCount").value(1));
    }

    @Test
    void processesOutboxWithSkipLockedRetriesDeadLetterAndPurgesExpiredIdempotency() throws Exception {
        mockMvc.perform(post("/api/v1/public/tenants/sante-malin/leads")
                        .header("Idempotency-Key", "idem-outbox-success-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "countryCode": "GH",
                                  "fullName": "Kwame Boateng",
                                  "phoneE164": "+233244987654",
                                  "preferredChannel": "PHONE_CALL",
                                  "birthYear": 1985,
                                  "dependentsCount": 1,
                                  "coverageTier": "BALANCED"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("GHS"));

        AtomicInteger sentCalls = new AtomicInteger();
        int processed = outboxRelayWorker.processDueMessages((outboxId, leadId, channel, payload) -> sentCalls.incrementAndGet());
        assertThat(processed).isEqualTo(1);
        assertThat(sentCalls.get()).isEqualTo(1);
        assertThat(outboxRepository.countByStatus(OutboxStatus.SENT)).isEqualTo(1L);

        // Simulate a poison outbox message exhausting all 5 attempts -> transitions to FAILED (Dead-Letter)
        Lead anyLead = leadRepository.findAll().get(0);
        OutboxMessage poison = OutboxMessage.createPending(
                SANTE_MALIN_ID, anyLead.getId(), "LEAD_CONFIRMATION_REQUESTED", OutboxMessage.OutboxChannel.WHATSAPP,
                "{\"phoneE164\":\"+233244987654\"}", Instant.now().minusSeconds(60));
        outboxRepository.saveAndFlush(poison);

        NotificationGateway failingGateway = (id, lid, ch, p) -> {
            throw new RuntimeException("Simulated telecom gateway 503 timeout");
        };
        for (int attempt = 1; attempt <= 5; attempt++) {
            jdbcTemplate.update("UPDATE outbox_messages SET next_attempt_at = NOW() - INTERVAL '1 second' WHERE id = ?", poison.getId());
            outboxRelayWorker.processDueMessages(failingGateway);
        }

        OutboxMessage reloadedPoison = outboxRepository.findById(poison.getId()).orElseThrow();
        assertThat(reloadedPoison.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(reloadedPoison.getAttemptCount()).isEqualTo((short) 5);
        assertThat(reloadedPoison.getLastError()).contains("Simulated telecom gateway 503");

        // Verify TTL cleanup of expired idempotency_records
        idempotencyRepository.saveAndFlush(new IdempotencyRecord(
                SANTE_MALIN_ID,
                "expired-key-001",
                "POST /api/v1/public/tenants/{slug}/leads",
                "a".repeat(64),
                (short) 201,
                "{}",
                null,
                Instant.now().minusSeconds(90_000),
                Instant.now().minusSeconds(60)));
        int purged = outboxRelayWorker.purgeExpiredIdempotencyRecords();
        assertThat(purged).isEqualTo(1);
    }

    private int attemptAssign(String leadId, String token, CountDownLatch ready, CountDownLatch startGun) throws Exception {
        ready.countDown();
        startGun.await(5, TimeUnit.SECONDS);
        return mockMvc.perform(post("/api/v1/leads/" + leadId + "/assign")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"version\":0}"))
                .andReturn()
                .getResponse()
                .getStatus();
    }

    private String loginAndGetToken(String email, String password) throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "10.0.0." + Math.abs(email.hashCode() % 200 + 1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(loginResult.getResponse().getContentAsString())
                .path("accessToken")
                .asString();
    }
}
