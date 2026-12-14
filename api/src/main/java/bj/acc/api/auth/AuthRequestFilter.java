package bj.acc.api.auth;

import bj.acc.api.auth.AuthSessions.AccountSession;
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

    static final String CURRENT_USER = "bj.acc.api.auth.currentUser";

    private final AuthSessions sessions;

    AuthRequestFilter(AuthSessions sessions) {
        this.sessions = sessions;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AccountSession principal) {
            var user = sessions.activeUser(principal);
            if (user.isEmpty()) {
                request.getSession(false).invalidate();
                SecurityContextHolder.clearContext();
            } else {
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(authenticated(principal, user.get()));
                SecurityContextHolder.setContext(context);
                request.setAttribute(CURRENT_USER, user.get());
            }
        }
        chain.doFilter(request, response);
    }

    static UsernamePasswordAuthenticationToken authenticated(AccountSession principal, SessionUser user) {
        var authority = new SimpleGrantedAuthority("ROLE_" + user.role().name());
        return UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of(authority));
    }

    static void writeError(HttpServletResponse response, int status, ApiError error, ObjectMapper json)
            throws IOException {
        response.setStatus(status);
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), error);
    }
}
