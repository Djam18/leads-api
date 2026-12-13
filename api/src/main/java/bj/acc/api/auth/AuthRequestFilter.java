package bj.acc.api.auth;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

final class AuthRequestFilter extends OncePerRequestFilter {

    private static final List<String> COOKIE_ACTIONS = List.of(
            "/api/v1/auth/login", "/api/v1/auth/refresh", "/api/v1/auth/logout");

    private final AuthSessions sessions;
    private final ObjectMapper json;

    AuthRequestFilter(AuthSessions sessions, ObjectMapper json) {
        this.sessions = sessions;
        this.json = json;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if ("POST".equals(request.getMethod()) && COOKIE_ACTIONS.contains(request.getRequestURI().substring(request.getContextPath().length()))
                && !"1".equals(request.getHeader("X-ACC-Client"))) {
            writeError(response, HttpServletResponse.SC_FORBIDDEN, ApiError.CLIENT_REQUIRED, json);
            return;
        }

        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            sessions.authenticate(authorization.substring(7)).ifPresent(principal -> {
                var authority = new SimpleGrantedAuthority("ROLE_" + principal.user().role().name());
                var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of(authority));
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authentication);
                SecurityContextHolder.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }

    static void writeError(HttpServletResponse response, int status, ApiError error, ObjectMapper json)
            throws IOException {
        response.setStatus(status);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), error);
    }
}
