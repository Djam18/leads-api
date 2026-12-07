package com.djam.leadsapi.config;

import com.djam.leadsapi.common.error.GlobalExceptionHandler;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private static final int MAX_BUCKETS = 10_000;

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private volatile boolean enabled;
    private final int loginPerMinute;
    private final int leadCreatePerMinute;
    private final int publicReadPerMinute;
    private final int advisorApiPerMinute;

    public RateLimitFilter(
            ObjectMapper objectMapper,
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.login-per-minute:5}") int loginPerMinute,
            @Value("${app.rate-limit.lead-create-per-minute:10}") int leadCreatePerMinute,
            @Value("${app.rate-limit.public-read-per-minute:30}") int publicReadPerMinute,
            @Value("${app.rate-limit.advisor-api-per-minute:120}") int advisorApiPerMinute) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.loginPerMinute = loginPerMinute;
        this.leadCreatePerMinute = leadCreatePerMinute;
        this.publicReadPerMinute = publicReadPerMinute;
        this.advisorApiPerMinute = advisorApiPerMinute;
    }

    public void resetBuckets() {
        buckets.clear();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (!enabled || !path.startsWith("/api/v1/") || "/api/v1/leads/stream".equals(path)) {
            filterChain.doFilter(request, response);
            return;
        }
        if (buckets.size() > MAX_BUCKETS) {
            buckets.clear();
        }

        String method = request.getMethod();
        int quota;
        String key;
        if (HttpMethod.POST.matches(method) && ("/api/v1/auth/login".equals(path) || "/api/v1/tenants/register".equals(path))) {
            quota = loginPerMinute;
            key = "auth:" + resolveClientIp(request);
        } else if (HttpMethod.POST.matches(method) && path.startsWith("/api/v1/public/") && path.endsWith("/leads")) {
            quota = leadCreatePerMinute;
            key = "lead-create:" + resolveClientIp(request);
        } else if (path.startsWith("/api/v1/public/")) {
            quota = publicReadPerMinute;
            key = "public-read:" + resolveClientIp(request);
        } else {
            quota = advisorApiPerMinute;
            key = "staff:" + resolveActorOrIp(request);
        }

        Bucket bucket = buckets.computeIfAbsent(key, k -> Bucket.builder()
                .addLimit(limit -> limit.capacity(quota).refillGreedy(quota, Duration.ofMinutes(1)))
                .build());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        response.setHeader("X-RateLimit-Limit", String.valueOf(quota));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(probe.getRemainingTokens()));

        if (!probe.isConsumed()) {
            long retrySec = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1L);
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", String.valueOf(retrySec));
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            ProblemDetail pd = GlobalExceptionHandler.buildProblem(
                    HttpStatus.TOO_MANY_REQUESTS,
                    URI.create("urn:problem-type:leads-api:rate-limit-exceeded"),
                    "Rate limit exceeded",
                    "Too many requests. Retry after " + retrySec + " seconds.",
                    request);
            objectMapper.writeValue(response.getOutputStream(), pd);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private static String resolveActorOrIp(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return resolveClientIp(request);
    }

    private static String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }
}
