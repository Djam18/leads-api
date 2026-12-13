package bj.acc.api.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AuthController {

    private final AuthSessions sessions;
    private final HttpSessionSecurityContextRepository contexts;

    AuthController(AuthSessions sessions, HttpSessionSecurityContextRepository contexts) {
        this.sessions = sessions;
        this.contexts = contexts;
    }

    @GetMapping("/csrf")
    ResponseEntity<CsrfResponse> csrf(CsrfToken token) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new CsrfResponse(token.getHeaderName(), token.getToken()));
    }

    @PostMapping("/login")
    ResponseEntity<?> login(@Valid @RequestBody LoginRequest credentials, HttpServletRequest request,
            HttpServletResponse response) {
        var result = sessions.login(credentials.email(), credentials.password());
        if (result.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).cacheControl(CacheControl.noStore())
                    .body(ApiError.INVALID);
        }

        invalidate(request);
        var login = result.get();
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(AuthRequestFilter.authenticated(login.principal(), login.user()));
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        return session(login.user());
    }

    @GetMapping("/session")
    ResponseEntity<SessionUser> session(@RequestAttribute(AuthRequestFilter.CURRENT_USER) SessionUser user) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(user);
    }

    @PostMapping("/logout")
    ResponseEntity<Void> logout(HttpServletRequest request) {
        invalidate(request);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ApiError> invalidRequest() {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).body(ApiError.INVALID_REQUEST);
    }

    private static void invalidate(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    record LoginRequest(@NotBlank @Email @Size(max = 254) String email, @NotEmpty @Size(max = 72) String password) {
        LoginRequest {
            email = email == null ? null : AuthSessions.normalizeEmail(email);
        }
    }

    record CsrfResponse(String headerName, String token) {}
}
