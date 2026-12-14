package bj.acc.api.users;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.security.Principal;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
class AccountsController {

    private final AccountAdministration accounts;

    AccountsController(AccountAdministration accounts) {
        this.accounts = accounts;
    }

    @GetMapping
    AccountDirectory.Page list(@RequestParam(defaultValue = "") @Size(max = 254) String q,
            @RequestParam(required = false) AccountView.Status status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(name = "per_page", defaultValue = "20") @Min(1) @Max(50) int size) {
        return accounts.search(q, status, page, size);
    }

    @PostMapping
    ResponseEntity<AccountView> invite(Principal actor, @Valid @RequestBody Invite request) {
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(accounts.invite(id(actor), request.email(), request.fullName(), UserRole.fromCode(request.role())));
    }

    @PatchMapping("/{id}")
    AccountView update(Principal actor, @PathVariable UUID id, @Valid @RequestBody Update request) {
        return accounts.update(id(actor), id, request.fullName(), UserRole.fromCode(request.role()));
    }

    @PostMapping("/{id}/{action:invite|disable|enable|unlock|reset-password}")
    AccountView action(Principal actor, @PathVariable UUID id, @PathVariable String action) {
        return accounts.action(id(actor), id, AccountAdministration.Action.valueOf(action.replace('-', '_').toUpperCase(Locale.ROOT)));
    }

    private static UUID id(Principal actor) {
        return UUID.fromString(actor.getName());
    }

    private static final String ROLES = "admin|sales_manager|account_manager|assistant";

    record Invite(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 120) String fullName,
                  @NotNull @Pattern(regexp = ROLES) String role) {
        Invite {
            email = email == null ? null : email.strip().toLowerCase(Locale.ROOT);
            fullName = fullName == null ? null : fullName.strip();
        }
    }

    record Update(@NotBlank @Size(max = 120) String fullName, @NotNull @Pattern(regexp = ROLES) String role) {
        Update {
            fullName = fullName == null ? null : fullName.strip();
        }
    }
}
