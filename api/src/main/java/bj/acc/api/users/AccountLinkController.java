package bj.acc.api.users;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
class AccountLinkController {

    private final AccountAdministration accounts;

    AccountLinkController(AccountAdministration accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/activate")
    ResponseEntity<Void> activate(@Valid @RequestBody Completion request) {
        accounts.complete(request.token(), request.password(), AccountLinks.Purpose.INVITE);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @PostMapping("/reset-password")
    ResponseEntity<Void> reset(@Valid @RequestBody Completion request) {
        accounts.complete(request.token(), request.password(), AccountLinks.Purpose.RESET);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    record Completion(@NotNull @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
                      @NotNull @Size(min = 12, max = 72) String password) {}
}
