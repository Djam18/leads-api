package bj.acc.api.prospects;

import bj.acc.api.auth.SessionUser;
import bj.acc.api.users.UserRole;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class ProspectExportQueue {
    private static final String ENQUEUE = ProspectQueries.read("export-jobs/enqueue");
    private static final String LATEST = ProspectQueries.read("export-jobs/latest");
    private static final String FILE = ProspectQueries.read("export-jobs/file");
    private static final String CLAIM = ProspectQueries.read("export-jobs/claim");
    private static final String FINISH = ProspectQueries.read("export-jobs/finish");
    private static final String EXPIRE = ProspectQueries.read("export-jobs/expire");
    private static final String EXHAUSTED = ProspectQueries.read("export-jobs/exhausted");

    private final JdbcClient sql;

    ProspectExportQueue(JdbcClient sql) {
        this.sql = sql;
    }

    @Transactional
    ExportStatus enqueue(SessionUser actor) {
        requireAdmin(actor);
        sql.sql(ENQUEUE).param("id", UUID.randomUUID()).param("actor", actor.id()).update();
        return latest(actor).orElseThrow();
    }

    Optional<ExportStatus> latest(SessionUser actor) {
        requireAdmin(actor);
        return sql.sql(LATEST).param("actor", actor.id()).query((row, index) -> new ExportStatus(
                row.getObject("id", UUID.class), row.getString("state"),
                row.getObject("requested_at", OffsetDateTime.class),
                row.getObject("expires_at", OffsetDateTime.class), row.getString("failure_code"))).optional();
    }

    ExportStatus status(SessionUser actor, UUID id) {
        return latest(actor).filter(job -> job.id().equals(id)).orElseThrow(ProspectExportQueue::missing);
    }

    byte[] file(SessionUser actor, UUID id) {
        requireAdmin(actor);
        return sql.sql(FILE).param("id", id).param("actor", actor.id())
                .query((row, index) -> row.getBytes("csv")).optional().orElseThrow(ProspectExportQueue::missing);
    }

    Optional<Job> claim() {
        UUID lease = UUID.randomUUID();
        return sql.sql(CLAIM).param("lease", lease).query((row, index) -> new Job(
                row.getObject("id", UUID.class), row.getObject("requested_by", UUID.class), lease, row.getInt("attempts")))
                .optional();
    }

    void reap() {
        sql.sql(EXHAUSTED).update();
        sql.sql(EXPIRE).update();
    }

    void ready(Job job, byte[] csv) {
        finish(job, "ready", null, csv);
    }

    void failed(Job job, String reason, boolean retryable) {
        boolean retry = retryable && job.attempts() < 3;
        finish(job, retry ? "queued" : "failed", retry ? null : reason, null);
    }

    private void finish(Job job, String state, String reason, byte[] csv) {
        // An expired lease cannot overwrite a new worker's result.
        sql.sql(FINISH).param("id", job.id()).param("lease", job.lease()).param("state", state)
                .param("failure", reason, Types.VARCHAR).param("csv", csv, Types.BINARY).update();
    }

    private static void requireAdmin(SessionUser actor) {
        if (actor.role() != UserRole.ADMIN) throw ProspectProblem.forbidden();
    }

    private static ProspectProblem missing() {
        return new ProspectProblem(HttpStatus.NOT_FOUND, "PROSPECT_EXPORT_NOT_FOUND", "Cet export est indisponible.", java.util.List.of());
    }

    record ExportStatus(UUID id, String state, OffsetDateTime requestedAt, OffsetDateTime expiresAt, String failureCode) {}
    record Job(UUID id, UUID requester, UUID lease, int attempts) {}
}
