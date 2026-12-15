package bj.acc.api.prospects;

import bj.acc.api.auth.SessionUser;
import bj.acc.api.users.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class FollowUps {
    private static final String OVERDUE = ProspectQueries.read("follow-ups/overdue");
    private static final String LIST = ProspectQueries.read("follow-ups/list");
    private static final String INSERT = ProspectQueries.read("follow-ups/insert");
    private static final String COMPLETE = ProspectQueries.read("follow-ups/complete");
    private final JdbcClient sql;
    private final ProspectRegister prospects;

    FollowUps(JdbcClient sql, ProspectRegister prospects) {
        this.sql = sql;
        this.prospects = prospects;
    }

    @Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    List<Entry> list(SessionUser actor, UUID prospect) {
        prospects.get(actor, prospect);
        return sql.sql(LIST).param("prospect", prospect).query(FollowUps::map).list();
    }

    OverduePage overdue(SessionUser actor, UUID owner, int page) {
        if (!ProspectStore.wide(actor)) throw ProspectProblem.forbidden();
        var today = LocalDate.now(java.time.ZoneId.of("Africa/Porto-Novo"));
        var entries = sql.sql(OVERDUE).param("owner", owner).param("today", today)
                .param("offset", (page - 1L) * 50).query(FollowUps::map).list();
        return new OverduePage(entries.stream().limit(50).toList(), entries.size() > 50);
    }

    record OverduePage(List<Entry> items, boolean hasNext) {}

    @Transactional
    void plan(SessionUser actor, UUID prospect, Plan plan) {
        requireManager(actor, prospect);
        sql.sql(INSERT).param("id", UUID.randomUUID()).param("prospect", prospect)
                .param("due", plan.dueAt()).param("reason", plan.reason().strip()).update();
    }

    @Transactional
    void complete(SessionUser actor, UUID prospect, UUID followUp) {
        requireManager(actor, prospect);
        if (sql.sql(COMPLETE).param("id", followUp).param("prospect", prospect).update() == 0) {
            throw new ProspectProblem(org.springframework.http.HttpStatus.NOT_FOUND, "FOLLOW_UP_NOT_FOUND", "Relance introuvable.");
        }
    }

    private void requireManager(SessionUser actor, UUID prospect) {
        if (actor.role() != UserRole.ACCOUNT_MANAGER) throw ProspectProblem.forbidden();
        prospects.accessible(actor, prospect, true);
    }

    private static Entry map(ResultSet row, int index) throws SQLException {
        return new Entry(row.getObject("id", UUID.class), row.getObject("prospect_id", UUID.class),
                row.getString("full_name"), row.getObject("owner_id", UUID.class), row.getString("owner_name"),
                row.getObject("due_at", LocalDate.class), row.getString("reason"), row.getObject("done_at", OffsetDateTime.class));
    }

    record Plan(@NotNull LocalDate dueAt, @NotBlank @Size(max = 300) String reason) {}
    record Entry(UUID id, UUID prospectId, String prospectName, UUID ownerId, String ownerName,
                 LocalDate dueAt, String reason, OffsetDateTime doneAt) {}
}
