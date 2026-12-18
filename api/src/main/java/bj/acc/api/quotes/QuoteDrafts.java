package bj.acc.api.quotes;

import bj.acc.api.auth.SessionUser;
import bj.acc.api.users.UserRole;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class QuoteDrafts {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Africa/Porto-Novo");
    private static final String PROSPECT = query("prospect");
    private static final String LIST = query("list");
    private static final String NEXT_NUMBER = query("next-number");
    private static final String INSERT = query("insert");
    private static final String UPDATE = query("update");
    private static final RowMapper<Draft> DRAFT = (row, index) -> new Draft(row.getObject("id", UUID.class),
            row.getString("number"), row.getString("line"), row.getInt("revision"),
            row.getObject("validity_until", LocalDate.class));
    private final JdbcClient jdbc;

    QuoteDrafts(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    List<Draft> list(SessionUser actor, UUID id) {
        access(actor, id);
        return scope(jdbc.sql(LIST).param("id", id), actor).query(DRAFT).list();
    }

    @Transactional
    Draft create(SessionUser actor, UUID id) {
        var prospect = access(actor, id);
        LocalDate today = LocalDate.now(BUSINESS_ZONE);
        int sequence = jdbc.sql(NEXT_NUMBER).param("year", today.getYear()).query(Integer.class).optional()
                .orElseThrow(() -> new QuoteDraftProblem(HttpStatus.CONFLICT, "QUOTE_NUMBER_EXHAUSTED",
                        "Compteur annuel de devis épuisé."));
        String number = String.format(Locale.ROOT, "QT%04d-%04d", today.getYear(), sequence);
        return jdbc.sql(INSERT).param("quote", UUID.randomUUID()).param("number", number)
                .param("id", id).param("owner", prospect.owner()).param("line", prospect.line())
                .param("validity", today.plusDays(30)).query(DRAFT).single();
    }

    @Transactional
    Draft update(SessionUser actor, UUID id, UUID quote, int revision, LocalDate validity) {
        access(actor, id);
        if (validity.isBefore(LocalDate.now(BUSINESS_ZONE))) {
            throw new QuoteDraftProblem(HttpStatus.BAD_REQUEST, "QUOTE_INVALID_VALIDITY",
                        "La date de validité est passée.");
        }
        return scope(jdbc.sql(UPDATE).param("quote", quote).param("id", id)
                .param("revision", revision).param("validity", validity), actor).query(DRAFT).optional()
                .orElseThrow(() -> new QuoteDraftProblem(HttpStatus.CONFLICT, "QUOTE_DRAFT_CONFLICT",
                        "Ce brouillon a changé ou est indisponible. Actualisez la liste."));
    }

    private ProspectScope access(SessionUser actor, UUID id) {
        var prospect = jdbc.sql(PROSPECT).param("id", id).query((row, index) -> new ProspectScope(
                row.getObject("owner_id", UUID.class), row.getObject("assistant_id", UUID.class),
                row.getString("line_of_interest"))).optional()
                .orElseThrow(() -> new QuoteDraftProblem(HttpStatus.NOT_FOUND, "PROSPECT_NOT_FOUND",
                        "Prospect introuvable."));
        UUID assigned = actor.role() == UserRole.ASSISTANT ? prospect.assistant() : prospect.owner();
        if (!wide(actor) && !actor.id().equals(assigned)) {
            throw new QuoteDraftProblem(HttpStatus.FORBIDDEN, "PROSPECT_FORBIDDEN",
                        "Cette fiche est hors de votre portefeuille.");
        }
        return prospect;
    }

    private static JdbcClient.StatementSpec scope(JdbcClient.StatementSpec statement, SessionUser actor) {
        return statement.param("wide", wide(actor)).param("assistant", actor.role() == UserRole.ASSISTANT)
                .param("actor", actor.id());
    }

    private static boolean wide(SessionUser actor) {
        return actor.role() == UserRole.ADMIN || actor.role() == UserRole.SALES_MANAGER;
    }

    private static String query(String name) {
        try {
            return new ClassPathResource("sql/quotes/" + name + ".sql").getContentAsString(StandardCharsets.UTF_8);
        } catch (java.io.IOException failure) {
            throw new java.io.UncheckedIOException(failure);
        }
    }

    record Draft(UUID id, String number, String line, int revision, LocalDate validityUntil) {}
    private record ProspectScope(UUID owner, UUID assistant, String line) {}
}
