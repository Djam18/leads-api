package com.djam.leadsapi.auth;

import com.djam.leadsapi.advisor.Advisor;
import com.djam.leadsapi.advisor.AdvisorRepository;
import com.djam.leadsapi.advisor.AdvisorRole;
import com.djam.leadsapi.common.error.ApiExceptions.AuthenticationFailedException;
import com.djam.leadsapi.common.error.ApiExceptions.DuplicateResourceException;
import com.djam.leadsapi.common.error.ApiExceptions.ResourceNotFoundException;
import com.djam.leadsapi.market.MarketRepository;
import com.djam.leadsapi.market.TariffPlanRepository;
import com.djam.leadsapi.tenant.DefaultTariffTemplates;
import com.djam.leadsapi.tenant.Tenant;
import com.djam.leadsapi.tenant.TenantRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final Duration REFRESH_TTL = Duration.ofDays(7);

    public record TenantSummary(UUID id, String slug, String name, String defaultCountryCode) {
    }

    public record AdvisorSummary(
            UUID id,
            UUID tenantId,
            String tenantSlug,
            String email,
            String fullName,
            AdvisorRole role,
            String primaryCountryCode) {
    }

    public record SessionTokensResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresIn,
            AdvisorSummary advisor,
            TenantSummary tenant) {
    }

    public record RegisterTenantCommand(
            String slug,
            String agencyName,
            String defaultCountryCode,
            String supervisorFullName,
            String supervisorEmail,
            String supervisorPassword) {
    }

    private final AdvisorRepository advisorRepository;
    private final TenantRepository tenantRepository;
    private final MarketRepository marketRepository;
    private final TariffPlanRepository tariffPlanRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Clock clock;
    private final long accessExpirationSeconds;

    public AuthService(
            AdvisorRepository advisorRepository,
            TenantRepository tenantRepository,
            MarketRepository marketRepository,
            TariffPlanRepository tariffPlanRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder,
            Clock clock,
            @Value("${app.jwt.expiration-seconds:3600}") long accessExpirationSeconds) {
        this.advisorRepository = advisorRepository;
        this.tenantRepository = tenantRepository;
        this.marketRepository = marketRepository;
        this.tariffPlanRepository = tariffPlanRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.clock = clock;
        this.accessExpirationSeconds = accessExpirationSeconds;
    }

    @Transactional
    public SessionTokensResponse registerTenant(RegisterTenantCommand cmd) {
        String slug = cmd.slug().trim().toLowerCase(Locale.ROOT);
        String email = cmd.supervisorEmail().trim().toLowerCase(Locale.ROOT);
        String country = cmd.defaultCountryCode().trim().toUpperCase(Locale.ROOT);

        if (tenantRepository.existsBySlug(slug)) {
            throw new DuplicateResourceException("Brokerage slug '" + slug + "' is already registered.");
        }
        if (advisorRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email '" + email + "' is already registered.");
        }
        if (marketRepository.findByCountryCodeAndActiveTrue(country).isEmpty()) {
            throw new ResourceNotFoundException("Market '" + country + "' is not active or supported.");
        }

        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        Tenant tenant = tenantRepository.saveAndFlush(
                new Tenant(UUID.randomUUID(), slug, cmd.agencyName().trim(), country, true, now, now));

        tariffPlanRepository.saveAll(DefaultTariffTemplates.buildInitialPlansForTenant(tenant.getId(), now));

        Advisor supervisor = advisorRepository.saveAndFlush(new Advisor(
                UUID.randomUUID(),
                tenant.getId(),
                email,
                passwordEncoder.encode(cmd.supervisorPassword()),
                cmd.supervisorFullName().trim(),
                AdvisorRole.SUPERVISOR,
                country,
                true,
                now,
                now));

        return mintSession(supervisor, tenant, now);
    }

    @Transactional
    public SessionTokensResponse login(String rawEmail, String rawPassword) {
        String email = rawEmail.trim().toLowerCase(Locale.ROOT);
        Advisor advisor = advisorRepository.findByEmail(email)
                .filter(Advisor::isActive)
                .filter(a -> passwordEncoder.matches(rawPassword, a.getPasswordHash()))
                .orElseThrow(() -> new AuthenticationFailedException("Invalid email or password."));

        Tenant tenant = tenantRepository.findById(advisor.getTenantId())
                .filter(Tenant::isActive)
                .orElseThrow(() -> new AuthenticationFailedException("Brokerage workspace is inactive."));

        return mintSession(advisor, tenant, Instant.now(clock).truncatedTo(ChronoUnit.MICROS));
    }

    @Transactional(noRollbackFor = AuthenticationFailedException.class)
    public SessionTokensResponse refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new AuthenticationFailedException("Refresh token is missing.");
        }
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        String hash = sha256Hex(rawRefreshToken.trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AuthenticationFailedException("Invalid refresh token."));

        if (!existing.isUsableAt(now)) {
            refreshTokenRepository.revokeAllActiveForAdvisor(existing.getAdvisorId(), now);
            throw new AuthenticationFailedException("Refresh token is expired or has already been rotated.");
        }

        existing.revoke(now);
        Advisor advisor = advisorRepository.findById(existing.getAdvisorId())
                .filter(Advisor::isActive)
                .orElseThrow(() -> new AuthenticationFailedException("Advisor account is inactive."));
        Tenant tenant = tenantRepository.findById(advisor.getTenantId())
                .filter(Tenant::isActive)
                .orElseThrow(() -> new AuthenticationFailedException("Brokerage workspace is inactive."));

        return mintSession(advisor, tenant, now);
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        refreshTokenRepository.findByTokenHash(sha256Hex(rawRefreshToken.trim()))
                .ifPresent(rt -> rt.revoke(now));
    }

    @Transactional
    public void changePassword(UUID advisorId, String currentPassword, String newPassword) {
        Advisor advisor = advisorRepository.findById(advisorId)
                .filter(Advisor::isActive)
                .orElseThrow(() -> new AuthenticationFailedException("Advisor account is not active."));
        if (!passwordEncoder.matches(currentPassword, advisor.getPasswordHash())) {
            throw new AuthenticationFailedException("Current password is incorrect.");
        }
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MICROS);
        advisor.changePasswordHash(passwordEncoder.encode(newPassword), now);
        refreshTokenRepository.revokeAllActiveForAdvisor(advisorId, now);
    }

    @Transactional(readOnly = true)
    public SessionProfile getCurrentProfile(AuthenticatedAdvisor caller) {
        Tenant tenant = tenantRepository.findById(caller.tenantId())
                .orElseThrow(() -> new AuthenticationFailedException("Tenant not found."));
        return new SessionProfile(
                new AdvisorSummary(
                        caller.id(),
                        caller.tenantId(),
                        caller.tenantSlug(),
                        caller.email(),
                        caller.fullName(),
                        caller.role(),
                        caller.primaryCountryCode()),
                new TenantSummary(tenant.getId(), tenant.getSlug(), tenant.getName(), tenant.getDefaultCountryCode()));
    }

    public record SessionProfile(AdvisorSummary advisor, TenantSummary tenant) {
    }

    private SessionTokensResponse mintSession(Advisor advisor, Tenant tenant, Instant now) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(advisor.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(accessExpirationSeconds))
                .id(UUID.randomUUID().toString())
                .claim("tid", tenant.getId().toString())
                .claim("tSlug", tenant.getSlug())
                .claim("email", advisor.getEmail())
                .claim("name", advisor.getFullName())
                .claim("role", advisor.getRole().name())
                .claim("market", advisor.getPrimaryCountryCode())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        byte[] randomBytes = new byte[32];
        SECURE_RANDOM.nextBytes(randomBytes);
        String rawRefresh = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        refreshTokenRepository.save(new RefreshToken(
                UUID.randomUUID(),
                tenant.getId(),
                advisor.getId(),
                sha256Hex(rawRefresh),
                now.plus(REFRESH_TTL),
                null,
                now));

        return new SessionTokensResponse(
                accessToken,
                rawRefresh,
                "Bearer",
                accessExpirationSeconds,
                new AdvisorSummary(
                        advisor.getId(),
                        tenant.getId(),
                        tenant.getSlug(),
                        advisor.getEmail(),
                        advisor.getFullName(),
                        advisor.getRole(),
                        advisor.getPrimaryCountryCode()),
                new TenantSummary(tenant.getId(), tenant.getSlug(), tenant.getName(), tenant.getDefaultCountryCode()));
    }

    private static String sha256Hex(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
