package bj.acc.api.quotes;

import bj.acc.api.auth.SessionUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;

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

    @ExceptionHandler(QuoteDraftProblem.class)
    ResponseEntity<ErrorBody> error(QuoteDraftProblem error) {
        return ResponseEntity.status(error.status()).body(new ErrorBody(error.code(), error.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ErrorBody> invalidRequest() {
        return ResponseEntity.badRequest().body(new ErrorBody("QUOTE_INVALID_REQUEST", "Vérifiez les données du brouillon."));
    }

    record ErrorBody(String code, String message) {}

    record Edit(@NotNull @Min(1) Integer revision, @NotNull LocalDate validityUntil) {}
}
