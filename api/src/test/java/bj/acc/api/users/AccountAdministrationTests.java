package bj.acc.api.users;

import bj.acc.api.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class AccountAdministrationTests extends AbstractIntegrationTest {

    private static final String USERS = "/api/v1/users";
    private static final String AUTH = "/api/v1/auth/";
    private static final String PASSWORD = "Mot de passe initial ACC";
    private static final String REPLACEMENT = "Nouveau mot de passe ACC";
    private static final String INVALID = "ACCOUNT_LINK_INVALID";

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired ObjectMapper json;
    @Autowired PasswordEncoder passwords;
    @Autowired AccountLinkKey key;
    @Autowired AccountMailQueue queue;

    private UUID adminId;
    private Cookie administrator;
    private String email;

    @BeforeEach
    void createAdmin() throws Exception {
        adminId = createAccount("admin");
        administrator = signIn(address(adminId), PASSWORD);
        email = address(UUID.randomUUID());
    }

    @Test
    void searchesAndPagesAccountsWithoutExposingPasswordData() throws Exception {
        invite("assistant").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("INVITED"));
        mvc.perform(get(USERS).cookie(administrator).param("q", email.toUpperCase(java.util.Locale.ROOT))
                        .param("status", "INVITED").param("per_page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.perPage").value(1)).andExpect(jsonPath("$.items[0].email").value(email))
                .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist());
        mvc.perform(get(USERS).cookie(administrator).param("page", "2").param("status", "INVITED").param("per_page", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get(USERS).cookie(administrator).param("per_page", "0"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("ACCOUNT_INVALID_REQUEST"));
    }

    @Test
    void invitationsNormalizeEmailPreventDuplicatesAndRejectInvalidRoles() throws Exception {
        invite("super_user").andExpect(status().isBadRequest());
        invite("assistant").andExpect(status().isCreated()).andExpect(jsonPath("$.delivery.state").value("queued"));
        write(post(USERS), administrator, Map.of("email", " " + email.toUpperCase(java.util.Locale.ROOT) + " ",
                        "fullName", "Autre compte", "role", "assistant"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ACCOUNT_DUPLICATE"));
        login(email, PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void sendsInvitationAndUsesTheReplacementLinkOnce() throws Exception {
        String account = inviteAccount();
        String previous = link(account, "invite");
        action(account, "invite").andExpect(status().isOk());
        complete("activate", previous, PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(INVALID));

        String current = link(account, "invite");
        jdbc.sql("UPDATE account_mail SET available_at = now() WHERE state = 'queued'").update();
        assertThat(queue.deliverNext()).isTrue();
        var mail = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());
        assertThat(mail.getValue().getTo()).containsExactly(email);
        assertThat(mail.getValue().getText()).contains("#activation/" + current).doesNotContain(previous);

        complete("activate", current, "court").andExpect(status().isBadRequest());
        complete("reset-password", current, PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(INVALID));
        complete("activate", current, PASSWORD).andExpect(status().isNoContent());
        complete("activate", current, REPLACEMENT).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(INVALID));
        signIn(email, PASSWORD);
    }

    @Test
    void expiredLinksAreRejectedAndSmtpFailureCanBeReissued() throws Exception {
        String account = inviteAccount();
        String first = link(account, "invite");
        jdbc.sql("UPDATE account_links SET expires_at = now() - interval '1 second' WHERE user_id = cast(:id AS uuid)")
                .param("id", account).update();
        complete("activate", first, PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(INVALID));
        action(account, "invite").andExpect(status().isOk());

        doThrow(new MailSendException("SMTP temporarily unavailable")).when(mailSender).send(any(SimpleMailMessage.class));
        for (int attempt = 0; attempt < 4; attempt++) {
            jdbc.sql("UPDATE account_mail SET available_at = now() WHERE state = 'queued'").update();
            assertThat(queue.deliverNext()).isTrue();
        }
        assertThat(queue.deliverNext()).isFalse();
        verify(mailSender, times(4)).send(any(SimpleMailMessage.class));
        mvc.perform(get(USERS).cookie(administrator).param("q", email))
                .andExpect(jsonPath("$.items[0].delivery.state").value("failed"));
        action(account, "invite").andExpect(status().isOk()).andExpect(jsonPath("$.delivery.state").value("queued"));
    }

    @Test
    void resetsPasswordAndRevokesEverySessionOnlyWhenLinkIsCompleted() throws Exception {
        UUID id = createAccount("assistant");
        Cookie first = signIn(address(id), PASSWORD);
        Cookie second = signIn(address(id), PASSWORD);
        action(id.toString(), "reset-password").andExpect(status().isOk());
        mvc.perform(get(AUTH + "session").cookie(first)).andExpect(status().isOk());
        String token = link(id.toString(), "reset");
        complete("reset-password", token, REPLACEMENT).andExpect(status().isNoContent());
        mvc.perform(get(AUTH + "session").cookie(first)).andExpect(status().isUnauthorized());
        mvc.perform(get(AUTH + "session").cookie(second)).andExpect(status().isUnauthorized());
        complete("reset-password", token, PASSWORD).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value(INVALID));
        login(address(id), PASSWORD).andExpect(status().isUnauthorized());
        signIn(address(id), REPLACEMENT);
    }

    @Test
    void unlocksDisablesAndEnablesExistingAccounts() throws Exception {
        UUID id = createAccount("assistant");
        Cookie employee = signIn(address(id), PASSWORD);
        jdbc.sql("UPDATE users SET locked_until = now() + interval '15 minutes', failed_attempts = 5 WHERE id = :id")
                .param("id", id).update();
        login(address(id), PASSWORD).andExpect(status().isUnauthorized());
        action(id.toString(), "unlock").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        signIn(address(id), PASSWORD);
        action(id.toString(), "disable").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DISABLED"));
        mvc.perform(get(AUTH + "session").cookie(employee)).andExpect(status().isUnauthorized());
        action(id.toString(), "reset-password").andExpect(status().isConflict());
        login(address(id), PASSWORD).andExpect(status().isUnauthorized());
        action(id.toString(), "enable").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        signIn(address(id), PASSWORD);
    }

    @Test
    void protectsLastAdministratorAndRevokesSessionsAfterARoleChange() throws Exception {
        action(adminId.toString(), "disable").andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ACCOUNT_LAST_ADMIN"));
        write(patch(USERS + "/" + adminId), administrator, Map.of("fullName", "Administration", "role", "assistant"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ACCOUNT_LAST_ADMIN"));

        UUID second = createAccount("admin");
        Cookie previous = signIn(address(second), PASSWORD);
        write(patch(USERS + "/" + second), administrator, Map.of("fullName", "Responsable", "role", "sales_manager"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Responsable"))
                .andExpect(jsonPath("$.role").value("sales_manager"));
        mvc.perform(get(AUTH + "session").cookie(previous)).andExpect(status().isUnauthorized());
        mvc.perform(get(USERS).cookie(signIn(address(second), PASSWORD))).andExpect(status().isForbidden());
    }

    @Test
    void usersEndpointsRequireAdministratorAndValidCsrf() throws Exception {
        mvc.perform(get(USERS)).andExpect(status().isUnauthorized());
        UUID ordinary = createAccount("account_manager");
        Cookie employee = signIn(address(ordinary), PASSWORD);
        mvc.perform(get(USERS).cookie(employee)).andExpect(status().isForbidden());
        write(post(USERS + "/" + adminId + "/unlock"), employee, null).andExpect(status().isForbidden());
        mvc.perform(post(USERS + "/" + adminId + "/unlock").cookie(administrator)).andExpect(status().isForbidden());
        action(UUID.randomUUID().toString(), "disable").andExpect(status().isNotFound());
    }

    private UUID createAccount(String role) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO users (id, email, full_name, role, password_hash) VALUES (:id, :email, 'Compte test', :role, :hash)")
                .param("id", id).param("email", address(id)).param("role", role).param("hash", passwords.encode(PASSWORD)).update();
        return id;
    }

    private String inviteAccount() throws Exception {
        return json.readTree(invite("assistant").andExpect(status().isCreated()).andReturn().getResponse().getContentAsString())
                .get("id").asString();
    }

    private ResultActions invite(String role) throws Exception {
        return write(post(USERS), administrator, Map.of("email", email, "fullName", "Camille Accounts", "role", role));
    }

    private ResultActions action(String id, String action) throws Exception {
        return write(post(USERS + "/" + id + "/" + action), administrator, null);
    }

    private String link(String id, String purpose) {
        return key.token(jdbc.sql("""
                SELECT id FROM account_links WHERE user_id = cast(:id AS uuid) AND purpose = :purpose AND revoked_at IS NULL
                """).param("id", id).param("purpose", purpose).query(UUID.class).single());
    }

    private ResultActions complete(String action, String token, String password) throws Exception {
        return write(post(AUTH + action), null, Map.of("token", token, "password", password));
    }

    private Cookie signIn(String address, String password) throws Exception {
        return login(address, password).andExpect(status().isOk()).andReturn().getResponse().getCookie("acc_session");
    }

    private ResultActions login(String address, String password) throws Exception {
        return write(post(AUTH + "login"), null, Map.of("email", address, "password", password));
    }

    private ResultActions write(MockHttpServletRequestBuilder request, Cookie cookie, Map<String, String> data) throws Exception {
        var csrfRequest = get(AUTH + "csrf");
        if (cookie != null) csrfRequest.cookie(cookie);
        var response = mvc.perform(csrfRequest).andExpect(status().isOk()).andReturn().getResponse();
        String csrf = json.readTree(response.getContentAsString()).get("token").asString();
        request.cookie(cookie == null ? response.getCookie("acc_session") : cookie).header("X-CSRF-TOKEN", csrf);
        if (data != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(data));
        return mvc.perform(request);
    }

    private static String address(UUID id) {
        return id + "@acc.test";
    }
}
