package com.djam.leadsapi.auth;

import com.djam.leadsapi.auth.AuthService.RegisterTenantCommand;
import com.djam.leadsapi.auth.AuthService.SessionProfile;
import com.djam.leadsapi.auth.AuthService.SessionTokensResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AuthController {

    public record RegisterTenantRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "slug must be lowercase alphanumeric hyphenated")
            @Size(min = 3, max = 60) String slug,
            @NotBlank @Size(min = 2, max = 120) String agencyName,
            @NotBlank @Pattern(regexp = "^[A-Za-z]{2}$") String defaultCountryCode,
            @NotBlank @Size(min = 2, max = 120) String supervisorFullName,
            @NotBlank @Email @Size(max = 180) String supervisorEmail,
            @NotBlank @Size(min = 8, max = 128) String supervisorPassword) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 180) String email,
            @NotBlank @Size(min = 8, max = 128) String password) {
    }

    public record RefreshRequest(
            @NotBlank String refreshToken) {
    }

    public record LogoutRequest(
            String refreshToken) {
    }

    public record ChangePasswordRequest(
            @NotBlank @Size(min = 8, max = 128) String currentPassword,
            @NotBlank @Size(min = 8, max = 128) String newPassword) {
    }

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/tenants/register")
    public ResponseEntity<SessionTokensResponse> registerTenant(@Valid @RequestBody RegisterTenantRequest req) {
        SessionTokensResponse session = authService.registerTenant(new RegisterTenantCommand(
                req.slug(),
                req.agencyName(),
                req.defaultCountryCode(),
                req.supervisorFullName(),
                req.supervisorEmail(),
                req.supervisorPassword()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(session);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<SessionTokensResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(authService.login(request.email(), request.password()));
    }

    @PostMapping("/auth/refresh")
    public ResponseEntity<SessionTokensResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) LogoutRequest request) {
        if (request != null) {
            authService.logout(request.refreshToken());
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .build();
    }

    @GetMapping("/auth/me")
    public ResponseEntity<SessionProfile> currentAdvisor() {
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(authService.getCurrentProfile(AuthenticatedAdvisor.current()));
    }

    @PatchMapping("/auth/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        AuthenticatedAdvisor caller = AuthenticatedAdvisor.current();
        authService.changePassword(caller.id(), request.currentPassword(), request.newPassword());
        return ResponseEntity.noContent()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .build();
    }
}
