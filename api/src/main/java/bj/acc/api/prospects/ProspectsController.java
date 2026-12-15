package bj.acc.api.prospects;

import bj.acc.api.auth.SessionUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestController
@RequestMapping("/api/v1/prospects")
class ProspectsController {
    private final ProspectRegister prospects;
    private final FollowUps followUps;
    private final ProspectExportQueue exports;

    ProspectsController(ProspectRegister prospects, ProspectExportQueue exports, FollowUps followUps) {
        this.prospects = prospects;
        this.followUps = followUps;
        this.exports = exports;
    }

    @GetMapping
    Prospect.Page list(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor,
            @RequestParam(defaultValue = "") @Size(max = 254) String q,
            @RequestParam(required = false) Prospect.Line line,
            @RequestParam(defaultValue = "") @jakarta.validation.constraints.Pattern(regexp = "|new|contacted|qualified|quoted|won|lost") String status,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20", name = "per_page") @Min(1) @Max(50) int size) {
        return prospects.list(actor, q, line, status, page, size);
    }

    @GetMapping("/owners")
    List<Prospect.Person> owners(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor) {
        return prospects.owners(actor);
    }

    @GetMapping("/assistants")
    List<Prospect.Person> assistants(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor) {
        return prospects.assistants(actor);
    }

    @PostMapping("/exports")
    ResponseEntity<ProspectExportQueue.ExportStatus> enqueueExport(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor) {
        var job = exports.enqueue(actor);
        return ResponseEntity.accepted().location(URI.create("/api/v1/prospects/exports/" + job.id()))
                .cacheControl(CacheControl.noStore()).body(job);
    }

    @GetMapping("/exports/latest")
    ResponseEntity<LatestExport> latestExport(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new LatestExport(exports.latest(actor).orElse(null)));
    }

    @GetMapping("/exports/{id}")
    ResponseEntity<ProspectExportQueue.ExportStatus> exportStatus(
            @RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(exports.status(actor, id));
    }

    @GetMapping("/exports/{id}/file")
    ResponseEntity<byte[]> downloadExport(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=prospects.csv")
                .body(exports.file(actor, id));
    }

    @PostMapping
    ResponseEntity<Prospect> create(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor,
            @Valid @RequestBody Prospect.Input input) {
        var created = prospects.create(actor, input);
        return ResponseEntity.created(URI.create("/api/v1/prospects/" + created.id())).body(created);
    }

    @GetMapping("/{id}")
    Prospect get(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return prospects.get(actor, id);
    }

    @PatchMapping("/{id}")
    Prospect update(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id,
            @Valid @RequestBody Prospect.Input input) {
        return prospects.update(actor, id, input);
    }

    @PatchMapping("/{id}/status")
    Prospect transition(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id,
            @Valid @RequestBody Prospect.Transition transition) {
        return prospects.transition(actor, id, transition);
    }

    @PatchMapping("/{id}/assignment")
    Prospect assign(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id,
            @Valid @RequestBody Prospect.Assignment assignment) {
        return prospects.assign(actor, id, assignment);
    }

    @GetMapping("/follow-ups/overdue")
    FollowUps.OverduePage overdue(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor,
            @RequestParam(required = false) UUID owner, @RequestParam(defaultValue = "1") @Min(1) int page) {
        return followUps.overdue(actor, owner, page);
    }

    @GetMapping("/{id}/follow-ups")
    List<FollowUps.Entry> followUps(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return followUps.list(actor, id);
    }

    @PostMapping("/{id}/follow-ups")
    ResponseEntity<Void> planFollowUp(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id,
            @Valid @RequestBody FollowUps.Plan plan) {
        followUps.plan(actor, id, plan);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/follow-ups/{followUp}/complete")
    ResponseEntity<Void> completeFollowUp(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor,
            @PathVariable UUID id, @PathVariable UUID followUp) {
        followUps.complete(actor, id, followUp);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/history")
    List<Prospect.Event> history(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id) {
        return prospects.history(actor, id);
    }

    @PostMapping("/{id}/notes")
    ResponseEntity<Void> note(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor, @PathVariable UUID id,
            @Valid @RequestBody Prospect.Note note) {
        prospects.note(actor, id, note);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    ResponseEntity<Void> archive(@RequestAttribute(SessionUser.REQUEST_ATTRIBUTE) SessionUser actor,
            @PathVariable UUID id, @RequestParam @Min(0) int version) {
        prospects.archive(actor, id, version);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(ProspectProblem.class)
    ResponseEntity<ErrorBody> failure(ProspectProblem problem) {
        return ResponseEntity.status(problem.status).cacheControl(CacheControl.noStore())
                .body(new ErrorBody(problem.code, problem.getMessage(), problem.matches));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
            org.springframework.web.bind.MissingServletRequestParameterException.class})
    ResponseEntity<ErrorBody> invalid() {
        return failure(ProspectProblem.invalid("Vérifiez les champs saisis."));
    }

    record ErrorBody(String code, String message, List<ProspectProblem.Match> matches) {}
    record LatestExport(ProspectExportQueue.ExportStatus job) {}
}
