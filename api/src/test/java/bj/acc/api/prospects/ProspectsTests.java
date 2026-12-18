package bj.acc.api.prospects;

import bj.acc.api.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
class ProspectsTests extends AbstractIntegrationTest {
    private static final String ROOT = "/api/v1/prospects";
    private static final String AUTH = "/api/v1/auth/";
    private static final String PASSWORD = "Mot de passe prospects";
    @Autowired MockMvc mvc;
    @Autowired JdbcClient sql;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwords;
    @Autowired ProspectExportQueue exportQueue;
    @Autowired ProspectExportWorker exportWorker;

    private UUID managerId;
    private Cookie manager;

    @BeforeEach
    void signIn() throws Exception {
        managerId = user("account_manager");
        manager = login(managerId);
    }

    @Test
    void createsAndUpdatesQuoteDraftWithinThePortfolio() throws Exception {
        String id = create(manager, input("Devis brouillon", "0197550047", null));
        String path = ROOT + "/" + id + "/quotes";
        var today = java.time.LocalDate.now(java.time.ZoneId.of("Africa/Porto-Novo"));
        var response = write(post(path), manager, null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.validityUntil").value(today.plusDays(30).toString()))
                .andExpect(jsonPath("$.number").value(org.hamcrest.Matchers.startsWith("QT" + today.getYear() + "-")))
                .andReturn().getResponse();
        String draft = json.readTree(response.getContentAsString()).get("id").asString();
        mvc.perform(get(path).cookie(login(user("account_manager")))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PROSPECT_FORBIDDEN"));
        write(patch(path + "/" + draft), manager, Map.of("revision", 0, "validityUntil", today.toString()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUOTE_INVALID_REQUEST"));
        var expired = Map.of("revision", 1, "validityUntil", today.minusDays(1).toString());
        write(patch(path + "/" + draft), manager, expired).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("QUOTE_INVALID_VALIDITY"));
        var edit = Map.of("revision", 1, "validityUntil", today.plusDays(31).toString());
        write(patch(path + "/" + draft), manager, edit).andExpect(status().isOk())
                .andExpect(jsonPath("$.revision").value(2));
        write(patch(path + "/" + draft), manager, edit).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("QUOTE_DRAFT_CONFLICT"));
        mvc.perform(get(path).cookie(manager)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].revision").value(2))
                .andExpect(jsonPath("$[0].validityUntil").value(today.plusDays(31).toString()));
    }

    @Test
    void tracksOverdueFollowUpsAndCompletesThemIdempotently() throws Exception {
        String id = create(manager, input("Relances", "0197550045", null));
        String route = ROOT + "/" + id + "/follow-ups";
        var today = java.time.LocalDate.now(java.time.ZoneId.of("Africa/Porto-Novo"));
        write(post(route), manager, Map.of("reason", "Hier", "dueAt", today.minusDays(1).toString()))
                .andExpect(status().isNoContent());
        write(post(route), manager, Map.of("reason", "Aujourd’hui", "dueAt", today.toString()))
                .andExpect(status().isNoContent());
        var rows = mvc.perform(get(route).cookie(manager)).andReturn().getResponse();
        String followUp = json.readTree(rows.getContentAsString()).get(0).get("id").asString();
        Cookie supervisor = login(user("sales_manager"));
        mvc.perform(get(ROOT + "/follow-ups/overdue").cookie(manager)).andExpect(status().isForbidden());
        mvc.perform(get(ROOT + "/follow-ups/overdue").cookie(supervisor)).andExpect(jsonPath("$.items.length()").value(1));
        write(patch(route + "/" + followUp + "/complete"), manager, null).andExpect(status().isNoContent());
        write(patch(route + "/" + followUp + "/complete"), manager, null).andExpect(status().isNoContent());
        mvc.perform(get(ROOT + "/follow-ups/overdue").cookie(supervisor)).andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void filtersPipelineAndRejectsInvalidOrOutOfPortfolioTransitions() throws Exception {
        String id = create(manager, input("Pipeline", "0197550044", null));
        String route = ROOT + "/" + id + "/status";
        var contact = Map.of("stage", "contacted", "version", 0);
        write(patch(route), login(user("account_manager")), contact).andExpect(status().isForbidden());
        write(patch(route), manager, Map.of("stage", "quoted", "version", 0)).andExpect(status().isConflict());
        write(patch(route), manager, contact).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("contacted"));
        write(patch(route), manager, contact).andExpect(status().isConflict());
        mvc.perform(get(ROOT).cookie(manager).param("status", "contacted")).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get(ROOT + "/" + id + "/history").cookie(manager))
                .andExpect(jsonPath("$[*].type").value(org.hamcrest.Matchers.hasItem("prospect.status")));
    }

    @Test
    void createsSearchesEditsAndRecordsHistoryAndNotes() throws Exception {
        var payload = input("Aïcha Dossou", "01 97 55 00 01", " Contact@ACC.TEST ");
        String id = create(manager, payload);
        mvc.perform(get(ROOT).cookie(manager).param("q", "Automobile"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].phone").value("+2290197550001"))
                .andExpect(jsonPath("$.items[0].email").value("contact@acc.test"))
                .andExpect(jsonPath("$.items[0].status").value("new"));
        mvc.perform(get(ROOT).cookie(manager).param("q", "97 55 00 01"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1));
        mvc.perform(get(ROOT).cookie(manager).param("q", "contact@acc.test"))
                .andExpect(jsonPath("$.total").value(1));
        payload.put("fullName", "Aïcha Adjovi");
        payload.put("version", 0);
        write(patch(ROOT + "/" + id), manager, payload).andExpect(status().isOk()).andExpect(jsonPath("$.version").value(1));
        write(patch(ROOT + "/" + id), manager, payload).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("PROSPECT_STALE"));
        write(post(ROOT + "/" + id + "/notes"), manager, Map.of("note", "Rappeler en fin de semaine"))
                .andExpect(status().isNoContent());
        mvc.perform(get(ROOT + "/" + id + "/history").cookie(manager))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].type").value("prospect.note"))
                .andExpect(jsonPath("$[0].note").value("Rappeler en fin de semaine"))
                .andExpect(jsonPath("$[*].type").value(org.hamcrest.Matchers.hasItem("prospect.update")));
        assertThat(sql.sql("""
                SELECT old_value ->> 'fullName' FROM audit_log
                WHERE target_id = cast(:id AS uuid) AND action = 'prospect.update'
                """).param("id", id).query(String.class).single()).isEqualTo("Aïcha Dossou");
    }

    @Test
    void hidesOtherPortfoliosAndAuditsExplicitDuplicateOverride() throws Exception {
        var first = input("Fiche confidentielle", "0197550002", "doublon@acc.test");
        String privateId = create(manager, first);
        Cookie another = login(user("account_manager"));
        mvc.perform(get(ROOT + "/" + privateId).cookie(another)).andExpect(status().isForbidden());
        mvc.perform(get(ROOT + "/" + privateId + "/history").cookie(another)).andExpect(status().isForbidden());
        mvc.perform(get(ROOT).cookie(another).param("q", "confidentielle")).andExpect(jsonPath("$.total").value(0));
        var second = input("Nouveau contact", "+2290197550002", "autre@acc.test");
        write(post(ROOT), another, second).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PROSPECT_DUPLICATE")).andExpect(jsonPath("$.matches").isEmpty())
                .andExpect(content().string(not(containsString(privateId))));
        write(post(ROOT), manager, second).andExpect(status().isConflict()).andExpect(jsonPath("$.matches[0].id").value(privateId));
        second.put("duplicateReason", "Numéro partagé par deux membres du foyer");
        String id = create(another, second);
        mvc.perform(get(ROOT + "/" + id).cookie(another)).andExpect(jsonPath("$.duplicateOverride").value(true));
        assertThat(sql.sql("""
                SELECT new_value ->> 'reason' FROM audit_log WHERE target_id = cast(:id AS uuid) AND action = 'prospect.create'
                """).param("id", id).query(String.class).single()).isEqualTo(second.get("duplicateReason"));

        var third = input("Courriel identique", "0197550009", " DOUBLON@ACC.TEST ");
        write(post(ROOT), another, third).andExpect(status().isConflict()).andExpect(jsonPath("$.matches").isEmpty());
    }

    @Test
    void validatesContactsAndRestrictsHealthToHeadcounts() throws Exception {
        var payload = input("Prospect", "97550003", null);
        write(post(ROOT), manager, payload).andExpect(status().isBadRequest());
        payload.put("phone", "0197550003");
        payload.put("health", Map.of("numberOfBeneficiaries", 2, "numberOfDependants", 1));
        write(post(ROOT), manager, payload).andExpect(status().isBadRequest());
        payload.put("lineOfInterest", "health_group");
        String id = create(manager, payload);
        mvc.perform(get(ROOT + "/" + id).cookie(manager)).andExpect(jsonPath("$.health.numberOfBeneficiaries").value(2));
        write(post(ROOT + "/" + id + "/notes"), manager, Map.of("note", "Texte non confirmé", "noMedicalData", false))
                .andExpect(status().isBadRequest());
    }

    @Test
    void limitsAssignmentExportAndArchivalAndChecksCsrf() throws Exception {
        String id = create(manager, input("=Contact sensible", "0197550004", null));
        UUID assistantId = user("assistant");
        Cookie assistant = login(assistantId);
        Cookie admin = login(user("admin"));
        mvc.perform(get(ROOT + "/" + id).cookie(assistant)).andExpect(status().isForbidden());
        write(patch(ROOT + "/" + id + "/assignment"), admin, Map.of("ownerId", managerId, "assistantId", assistantId, "version", 0))
                .andExpect(status().isOk()).andExpect(jsonPath("$.assistantId").value(assistantId.toString()));
        mvc.perform(get(ROOT + "/" + id).cookie(assistant)).andExpect(status().isOk());
        write(delete(ROOT + "/" + id).param("version", "1"), manager, null).andExpect(status().isForbidden());
        mvc.perform(delete(ROOT + "/" + id).param("version", "1").cookie(admin)).andExpect(status().isForbidden());
        write(delete(ROOT + "/" + id).param("version", "1"), admin, null).andExpect(status().isNoContent());
        mvc.perform(get(ROOT + "/" + id).cookie(admin)).andExpect(status().isNotFound());
        create(manager, input("Coordonnées réutilisables", "0197550004", null));
    }

    @Test
    void preparesCsvInTheBackgroundAndOnlyTheRequestingAdminCanDownloadIt() throws Exception {
        create(manager, input("=Contact sensible", "0197550004", null));
        var admin = login(user("admin"));
        var other = login(user("admin"));
        var exports = ROOT + "/exports";
        mvc.perform(get(exports + "/latest").cookie(manager)).andExpect(status().isForbidden());
        write(post(exports), manager, null).andExpect(status().isForbidden());
        mvc.perform(post(exports).cookie(admin)).andExpect(status().isForbidden());
        var job = write(post(exports), admin, null).andExpect(status().isAccepted())
                .andExpect(jsonPath("$.state").value("queued")).andReturn().getResponse();
        String location = job.getHeader("Location");
        assertThat(location).startsWith(exports + "/");
        write(post(exports), admin, null).andExpect(status().isAccepted()).andExpect(header().string("Location", location));
        mvc.perform(get(location + "/file").cookie(admin)).andExpect(status().isNotFound());
        mvc.perform(get(location).cookie(other)).andExpect(status().isNotFound());
        assertThat(exportWorker.processNext()).isTrue();
        mvc.perform(get(exports + "/latest").cookie(admin)).andExpect(status().isOk())
                .andExpect(jsonPath("$.job.state").value("ready"));
        mvc.perform(get(location + "/file").cookie(other)).andExpect(status().isNotFound());
        mvc.perform(get(location + "/file").cookie(admin)).andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", "attachment; filename=prospects.csv"))
                .andExpect(content().string(containsString("'=Contact sensible")));
        sql.sql("UPDATE prospect_export_jobs SET finished_at = now() - interval '2 hours' WHERE id = :id")
                .param("id", UUID.fromString(location.substring(location.lastIndexOf('/') + 1))).update();
        mvc.perform(get(location + "/file").cookie(admin)).andExpect(status().isNotFound());
        exportQueue.reap();
        assertThat(sql.sql("SELECT count(*) FROM prospect_export_jobs").query(Long.class).single()).isZero();
    }

    @Test
    void reclaimsExpiredLeasesAndStopsAfterThreeAttempts() throws Exception {
        var admin = login(user("admin"));
        var response = write(post(ROOT + "/exports"), admin, null).andReturn().getResponse();
        var old = exportQueue.claim().orElseThrow();
        assertThat(exportQueue.claim()).isEmpty();
        expireClaim(old.id());
        var next = exportQueue.claim().orElseThrow();
        assertThat(next.attempts()).isEqualTo(2);
        exportQueue.ready(old, new byte[]{1});
        mvc.perform(get(response.getHeader("Location")).cookie(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("running"));
        exportQueue.failed(next, "generation_failed", true);
        assertThat(exportQueue.claim()).isEmpty();
        expireClaim(old.id());
        exportQueue.claim().orElseThrow();
        expireClaim(old.id());
        exportQueue.reap();
        mvc.perform(get(response.getHeader("Location")).cookie(admin))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("failed"));
    }

    @Test
    void seedsFiftyFourRowsAndPreservesEditedAndArchivedFixtures() {
        var fixture = new DemoProspects(sql);
        fixture.run(null);
        sql.sql("""
                UPDATE prospects SET full_name = 'Démo modifiée', phone = '+2290197550012',
                  email = 'modifie@acc.test', deleted_at = now()
                WHERE email = 'prospect-demo-1@acc.test'
                """).update();
        fixture.run(null);
        assertThat(sql.sql("SELECT count(*) FROM prospects").query(Long.class).single()).isEqualTo(54);
        assertThat(sql.sql("SELECT full_name FROM prospects WHERE deleted_at IS NOT NULL").query(String.class).single())
                .isEqualTo("Démo modifiée");
    }

    private void expireClaim(UUID id) {
        sql.sql("UPDATE prospect_export_jobs SET available_at = now() WHERE id = :id").param("id", id).update();
    }

    @Test
    void retrievesASearchedRecordAmongOneThousandProspects() throws Exception {
        sql.sql("""
                INSERT INTO prospects (id, owner_id, full_name, phone, line_of_interest, email)
                SELECT gen_random_uuid(), :owner, 'Test ' || n, '+2290198' || lpad(n::text, 6, '0'), 'motor',
                       'mille-' || n || '@acc.test'
                FROM generate_series(1, 1000) AS s(n)
                """).param("owner", managerId).update();
        mvc.perform(get(ROOT).cookie(manager).param("page", "2").param("per_page", "20"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1000))
                .andExpect(jsonPath("$.items.length()").value(20));
        mvc.perform(get(ROOT).cookie(manager).param("q", "mille-1000@acc.test"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.items[0].fullName").value("Test 1000"));
    }

    private static Map<String, Object> input(String name, String phone, String email) {
        Map<String, Object> fields = new LinkedHashMap<>();
        fields.put("fullName", name);
        fields.put("phone", phone);
        fields.put("email", email);
        fields.put("lineOfInterest", "motor");
        return fields;
    }

    private UUID user(String role) {
        UUID id = UUID.randomUUID();
        sql.sql("INSERT INTO users (id,email,full_name,role,password_hash) VALUES (:id,:email,'Compte test',:role,:hash)")
                .param("id", id).param("email", id + "@acc.test").param("role", role).param("hash", passwords.encode(PASSWORD)).update();
        return id;
    }

    private Cookie login(UUID id) throws Exception {
        return write(post(AUTH + "login"), null, Map.of("email", id + "@acc.test", "password", PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("acc_session");
    }

    private String create(Cookie session, Map<String, Object> fields) throws Exception {
        var result = write(post(ROOT), session, fields).andExpect(status().isCreated()).andReturn().getResponse();
        return json.readTree(result.getContentAsString()).get("id").asString();
    }

    private ResultActions write(MockHttpServletRequestBuilder action, Cookie session, Map<String, ?> data) throws Exception {
        var csrf = get(AUTH + "csrf");
        if (session != null) csrf.cookie(session);
        var response = mvc.perform(csrf).andExpect(status().isOk()).andReturn().getResponse();
        action.cookie(session == null ? response.getCookie("acc_session") : session)
                .header("X-CSRF-TOKEN", json.readTree(response.getContentAsString()).get("token").asString());
        if (data != null) action.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(data));
        return mvc.perform(action);
    }
}
