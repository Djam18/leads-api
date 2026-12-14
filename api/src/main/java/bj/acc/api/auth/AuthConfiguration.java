package bj.acc.api.auth;

import java.time.Clock;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.session.web.http.DefaultCookieSerializer;
import tools.jackson.databind.ObjectMapper;

@Configuration(proxyBeanMethods = false)
class AuthConfiguration {

    @Bean
    Clock authClock() {
        return Clock.systemUTC();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        var bcrypt = new BCryptPasswordEncoder(12);
        var passwords = new DelegatingPasswordEncoder("argon2id", Map.of(
                "argon2id", new Argon2PasswordEncoder(16, 32, 1, 19456, 2), "bcrypt", bcrypt));
        passwords.setDefaultPasswordEncoderForMatches(bcrypt);
        return passwords;
    }

    @Bean
    DefaultCookieSerializer sessionCookie(@Value("${app.auth.secure-cookie:true}") boolean secureCookie) {
        var cookie = new DefaultCookieSerializer();
        cookie.setCookieName("acc_session");
        cookie.setCookiePath("/api/v1");
        cookie.setUseHttpOnlyCookie(true);
        cookie.setUseSecureCookie(secureCookie);
        cookie.setSameSite("Lax");
        return cookie;
    }

    @Bean
    HttpSessionSecurityContextRepository sessionContexts() {
        var contexts = new HttpSessionSecurityContextRepository();
        contexts.setDisableUrlRewriting(true);
        return contexts;
    }

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http, AuthSessions sessions,
            HttpSessionSecurityContextRepository contexts, ObjectMapper json) throws Exception {
        return http
                .securityContext(context -> context.securityContextRepository(contexts))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, exception) ->
                                AuthRequestFilter.writeError(response, 401, ApiError.REQUIRED, json))
                        .accessDeniedHandler((request, response, exception) ->
                                AuthRequestFilter.writeError(response, 403, ApiError.FORBIDDEN, json)))
                .authorizeHttpRequests(access -> access
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login", "/api/v1/auth/logout",
                                "/api/v1/auth/activate", "/api/v1/auth/reset-password").permitAll()
                        .requestMatchers("/api/v1/users", "/api/v1/users/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/csrf", "/actuator/health", "/openapi.yaml",
                                "/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(new AuthRequestFilter(sessions), CsrfFilter.class)
                .build();
    }
}
