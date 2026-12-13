package bj.acc.api.auth;

import bj.acc.api.auth.AuthSessions.IssuedSession;
import bj.acc.api.auth.AuthSessions.SessionPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private static final String REFRESH_COOKIE = "acc_refresh";
    private static final String COOKIE_PATH = "/api/v1/auth";

    private final AuthSessions sessions;
    private final boolean secureCookie;

    AuthController(AuthSessions sessions, @Value("${app.auth.secure-cookie:true}") boolean secureCookie) {
        this.sessions = sessions;
        this.secureCookie = secureCookie;
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        var session = sessions.login(request.email(), request.password()).session();
        return session == null ? unauthorized(ApiError.INVALID) : issued(session);
    }

    @PostMapping("/refresh")
    ResponseEntity<?> refresh(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        return sessions.refresh(refreshToken)
                .<ResponseEntity<?>>map(this::issued)
                .orElseGet(() -> unauthorized(ApiError.REQUIRED));
    }

    @GetMapping("/session")
    ResponseEntity<SessionUser> session(@AuthenticationPrincipal SessionPrincipal principal) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(principal.user());
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(@AuthenticationPrincipal SessionPrincipal principal,
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        sessions.logout(principal, refreshToken);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString()).build();
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ApiError> invalidRequest() {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).body(ApiError.INVALID_REQUEST);
    }

    private ResponseEntity<TokenResponse> issued(IssuedSession session) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), AuthTokens.IDLE_TTL).toString())
                .body(new TokenResponse(session.accessToken(), "Bearer", AuthTokens.ACCESS_TTL.toSeconds(), session.user()));
    }

    private static ResponseEntity<ApiError> unauthorized(ApiError error) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore()).body(error);
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value).httpOnly(true).secure(secureCookie)
                .sameSite("Strict").path(COOKIE_PATH).maxAge(maxAge).build();
    }

    record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotEmpty @Size(max = 72) String password) {
        LoginRequest {
            email = email == null ? null : AuthSessions.normalizeEmail(email);
        }
    }

    record TokenResponse(String accessToken, String tokenType, long expiresIn, SessionUser user) {}
}
