package bj.acc.api;

import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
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
    void sessionRotatesAndLogoutRevokesBearerAndRefresh() throws Exception {
        var signedIn = login(email.toUpperCase(java.util.Locale.ROOT), PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("account_manager"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(cookie().httpOnly("acc_refresh", true))
                .andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse();
        String bearer = json.readTree(signedIn.getContentAsString()).get("accessToken").asString();
        Cookie first = signedIn.getCookie("acc_refresh");
        assertThat(first).isNotNull();

        mvc.perform(get(BASE + "/session").header("Authorization", "Bearer " + bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        assertThat(jdbc.sql("SELECT count(*) FROM audit_log WHERE actor_id = :id AND action = 'auth.login'")
                .param("id", id).query(Long.class).single()).isEqualTo(1);

        var renewed = mvc.perform(post(BASE + "/refresh").header("X-ACC-Client", "1").cookie(first))
                .andExpect(status().isOk()).andReturn().getResponse();
        Cookie next = renewed.getCookie("acc_refresh");
        assertThat(next).isNotNull();
        assertThat(next.getValue()).isNotEqualTo(first.getValue());
        mvc.perform(post(BASE + "/refresh").header("X-ACC-Client", "1").cookie(first))
                .andExpect(status().isUnauthorized());

        mvc.perform(post(BASE + "/logout").header("X-ACC-Client", "1").cookie(next))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge("acc_refresh", 0));
        mvc.perform(get(BASE + "/session").header("Authorization", "Bearer " + bearer))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
        mvc.perform(post(BASE + "/refresh").header("X-ACC-Client", "1").cookie(next))
                .andExpect(status().isUnauthorized());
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

    @Test
    void cookieActionsRequireSameOriginClientHeaderAndContractIsServed() throws Exception {
        mvc.perform(post(BASE + "/refresh")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_CLIENT_REQUIRED"));
        mvc.perform(post(BASE + "/logout")).andExpect(status().isForbidden());
        mvc.perform(get("/openapi.yaml")).andExpect(status().isOk());
    }

    private ResultActions login(String address, String password) throws Exception {
        return mvc.perform(post(BASE + "/login").header("X-ACC-Client", "1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(java.util.Map.of("email", address, "password", password))));
    }
}
