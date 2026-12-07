package com.djam.leadsapi.auth;

import com.djam.leadsapi.advisor.AdvisorRole;
import com.djam.leadsapi.common.error.ApiExceptions.AuthenticationFailedException;
import java.util.UUID;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

public record AuthenticatedAdvisor(
        UUID id,
        UUID tenantId,
        String tenantSlug,
        String email,
        String fullName,
        AdvisorRole role,
        String primaryCountryCode) {

    public static AuthenticatedAdvisor fromJwt(Jwt jwt) {
        return new AuthenticatedAdvisor(
                UUID.fromString(jwt.getSubject()),
                UUID.fromString(jwt.getClaimAsString("tid")),
                jwt.getClaimAsString("tSlug"),
                jwt.getClaimAsString("email"),
                jwt.getClaimAsString("name"),
                AdvisorRole.valueOf(jwt.getClaimAsString("role")),
                jwt.getClaimAsString("market"));
    }

    public static AuthenticatedAdvisor current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return fromJwt(jwt);
        }
        throw new AuthenticationFailedException("Authenticated tenant session is required.");
    }
}
