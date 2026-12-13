package bj.acc.api;

import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
class AuthFlowTests extends AbstractIntegrationTest {

    private static final String BASE = "/api/v1/auth";
    private static final String PASSWORD = "Mot de passe test ACC";

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;
    @MockitoSpyBean Clock clock;

    private UUID id;
    private String email;

    @BeforeEach
    void createAccount() {
        id = UUID.randomUUID();
        email = id + "@acc.test";
        jdbc.sql("""
                INSERT INTO users (id, email, full_name, password_hash, role)
                VALUES (:id, :email, 'Gestionnaire ACC', :password, 'account_manager')
                """).param("id", id).param("email", email).param("password", encoder.encode(PASSWORD)).update();
    }

    @Test
    void temporarySessionIsReplacedAndLogoutRevokesAccess() throws Exception {
        var anonymous = csrf(null);
        Cookie authenticated = login(email.toUpperCase(java.util.Locale.ROOT), PASSWORD, anonymous)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("account_manager"))
                .andExpect(cookie().httpOnly("acc_session", true))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse().getCookie("acc_session");

        assertThat(authenticated).isNotNull();
        assertThat(authenticated.getValue()).isNotEqualTo(anonymous.cookie().getValue());
        mvc.perform(get(BASE + "/session").cookie(anonymous.cookie())).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/session").cookie(authenticated))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        assertThat(jdbc.sql("SELECT count(*) FROM audit_log WHERE actor_id = :id AND action = 'auth.login'")
                .param("id", id).query(Long.class).single()).isEqualTo(1);

        mvc.perform(post(BASE + "/logout").cookie(authenticated).header("X-CSRF-TOKEN", anonymous.token()))
                .andExpect(status().isForbidden());
        var signedIn = csrf(authenticated);
        mvc.perform(post(BASE + "/logout").cookie(authenticated).header("X-CSRF-TOKEN", signedIn.token()))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge("acc_session", 0));
        mvc.perform(get(BASE + "/session").cookie(authenticated))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
    }

    @Test
    void existingBcryptPasswordIsUpgradedOnSuccessfulLogin() throws Exception {
        String legacyHash = new BCryptPasswordEncoder().encode(PASSWORD);
        jdbc.sql("UPDATE users SET password_hash = :hash WHERE id = :id")
                .param("hash", legacyHash).param("id", id).update();

        Cookie authenticated = signIn();
        assertThat(jdbc.sql("SELECT password_hash FROM users WHERE id = :id").param("id", id)
                .query(String.class).single()).startsWith("{argon2id}$argon2id$");
        mvc.perform(get(BASE + "/session").cookie(authenticated)).andExpect(status().isOk());
    }

    @Test
    void changingRoleRevokesSessionsEvenWhenTheOriginalRoleIsRestored() throws Exception {
        Cookie first = signIn();
        Cookie second = signIn();
        jdbc.sql("UPDATE users SET role = 'assistant' WHERE id = :id").param("id", id).update();
        jdbc.sql("UPDATE users SET role = 'account_manager' WHERE id = :id").param("id", id).update();
        mvc.perform(get(BASE + "/session").cookie(first)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/session").cookie(second)).andExpect(status().isUnauthorized());
    }

    @Test
    void sessionHasAnAbsoluteDeadline() throws Exception {
        Instant now = Instant.now();
        doReturn(now).when(clock).instant();
        Cookie authenticated = signIn();

        doReturn(now.plus(12, ChronoUnit.HOURS)).when(clock).instant();
        mvc.perform(get(BASE + "/session").cookie(authenticated)).andExpect(status().isUnauthorized());
    }

    @Test
    void loginRequiresCsrfAndContractIsServed() throws Exception {
        mvc.perform(post(BASE + "/login").contentType(MediaType.APPLICATION_JSON)
                        .content(json.writeValueAsBytes(java.util.Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("AUTH_FORBIDDEN"));
        mvc.perform(post(BASE + "/logout")).andExpect(status().isForbidden());
        mvc.perform(get("/openapi.yaml")).andExpect(status().isOk());
    }

    @Test
    void fiveFailuresTemporarilyLockAccountWithoutRevealingItsExistence() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            login(email, "Incorrect").andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.code").value("AUTH_INVALID"));
        }
        login(email, PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID"));
        login("inconnu@acc.test", PASSWORD).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID"));

        jdbc.sql("UPDATE users SET locked_until = now() - interval '1 second' WHERE id = :id").param("id", id).update();
        login(email, PASSWORD).andExpect(status().isOk());
        assertThat(jdbc.sql("SELECT failed_attempts FROM users WHERE id = :id")
                .param("id", id).query(Integer.class).single()).isZero();
    }

    private Cookie signIn() throws Exception {
        return login(email, PASSWORD).andExpect(status().isOk()).andReturn().getResponse().getCookie("acc_session");
    }

    private BrowserCsrf csrf(Cookie sessionCookie) throws Exception {
        var request = get(BASE + "/csrf");
        if (sessionCookie != null) {
            request.cookie(sessionCookie);
        }
        var response = mvc.perform(request).andExpect(status().isOk()).andReturn().getResponse();
        Cookie issued = sessionCookie == null ? response.getCookie("acc_session") : sessionCookie;
        return new BrowserCsrf(issued, json.readTree(response.getContentAsString()).get("token").asString());
    }

    private ResultActions login(String address, String password) throws Exception {
        return login(address, password, csrf(null));
    }

    private ResultActions login(String address, String password, BrowserCsrf csrf) throws Exception {
        return mvc.perform(post(BASE + "/login").cookie(csrf.cookie()).header("X-CSRF-TOKEN", csrf.token())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(java.util.Map.of("email", address, "password", password))));
    }

    private record BrowserCsrf(Cookie cookie, String token) {}
}
