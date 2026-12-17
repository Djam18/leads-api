package bj.acc.api.quotes;

import bj.acc.api.auth.SessionUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/prospects/{id}/quotes")
class QuoteDraftController {
    private final QuoteDrafts drafts;

    QuoteDraftController(QuoteDrafts drafts) {
        this.drafts = drafts;
    }

    @GetMapping
    List<QuoteDrafts.Draft> list(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return drafts.list(actor, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    QuoteDrafts.Draft create(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return drafts.create(actor, id);
    }

    @PatchMapping("/{quote}")
    QuoteDrafts.Draft update(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id,
            @PathVariable UUID quote, @Valid @RequestBody Edit input) {
        return drafts.update(actor, id, quote, input.revision(), input.validityUntil());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> error(ResponseStatusException error) {
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", error.getReason()));
    }

    record Edit(@NotNull @Min(1) Integer revision, @NotNull LocalDate validityUntil) {}
}
