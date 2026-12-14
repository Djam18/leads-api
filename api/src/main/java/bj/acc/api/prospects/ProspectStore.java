package bj.acc.api.prospects;

import bj.acc.api.prospects.Prospect.Line;
import bj.acc.api.auth.SessionUser;
import bj.acc.api.users.UserRole;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.databind.ObjectMapper;

@Repository
class ProspectStore {
    private static final String PROJECTION = ProspectQueries.read("projection");
    private static final String SCOPE = ProspectQueries.read("scope");
    private static final String FILTER = ProspectQueries.read("filter");

    private static final String ACTIVE_ROLE = ProspectQueries.read("active-role");
    private static final String PEOPLE = ProspectQueries.read("people");
    private static final String LOCK_CONTACT = ProspectQueries.read("lock-contact");
    private static final String DUPLICATES = ProspectQueries.read("duplicates");
    private static final String INSERT = ProspectQueries.read("insert");
    private static final String UPDATE = ProspectQueries.read("update");
    private static final String ASSIGN = ProspectQueries.read("assign");
    private static final String ARCHIVE = ProspectQueries.read("archive");
    private static final String WRITE_NOTE = ProspectQueries.read("write-note");
    private static final String HISTORY = ProspectQueries.read("history");
    private static final String AUDIT = ProspectQueries.read("audit");
    private static final String DELETE_HEALTH = ProspectQueries.read("delete-health");
    private static final String SAVE_HEALTH = ProspectQueries.read("save-health");
    private static final String COUNT = ProspectQueries.read("count").formatted(SCOPE, FILTER);
    private static final String LIST = ProspectQueries.read("list").formatted(PROJECTION, SCOPE, FILTER);
    private static final String CHANGE_STAGE = ProspectQueries.read("change-stage");
    private static final String FIND = ProspectQueries.read("find").formatted(PROJECTION);
    private static final String LOCK_PROSPECT = ProspectQueries.read("lock-prospect").formatted(FIND);

    private final JdbcClient sql;
    private final ObjectMapper json;

    ProspectStore(JdbcClient sql, ObjectMapper json) {
        this.sql = sql;
        this.json = json;
    }

    Prospect.Page list(SessionUser actor, String query, Line line, String stage, int page, int size) {
        long total = filter(scoped(COUNT, actor),
                query, line, stage).query(Long.class).single();
        var items = filter(scoped(LIST, actor),
                query, line, stage).param("size", size).param("offset", (long) (page - 1) * size).query(ProspectStore::map).list();
        return new Prospect.Page(items, total, page, size);
    }

    void changeStage(UUID id, String stage) {
        sql.sql(CHANGE_STAGE).param("id", id).param("stage", stage).update();
    }

    Row find(UUID id, boolean lock) {
        return sql.sql(lock ? LOCK_PROSPECT : FIND)
                .param("id", id).query((row, index) -> new Row(map(row, index), row.getObject("assistant_id", UUID.class)))
                .optional().orElseThrow(ProspectProblem::notFound);
    }

    boolean activeRole(UUID id, UserRole role) {
        return sql.sql(ACTIVE_ROLE).param("id", id).param("role", role.code()).query(UUID.class).optional().isPresent();
    }

    List<Prospect.Person> people(UserRole role) {
        return sql.sql(PEOPLE).param("role", role.code()).query((row, index) ->
                new Prospect.Person(row.getObject("id", UUID.class), row.getString("full_name"))).list();
    }

    void lockContacts(String... keys) {
        java.util.Arrays.stream(keys).filter(java.util.Objects::nonNull).distinct().sorted().forEach(key ->
            sql.sql(LOCK_CONTACT).param("key", key)
                    .query((row, index) -> true).single());
    }

    Duplicates duplicates(SessionUser actor, UUID excluded, String phone, String email) {
        var matches = sql.sql(DUPLICATES).param("excluded", excluded).param("phone", phone).param("email", email)
                .query((row, index) -> {
                    boolean allowed = visible(actor, row.getObject("owner_id", UUID.class), row.getObject("assistant_id", UUID.class));
                    return allowed ? Optional.of(new ProspectProblem.Match(row.getObject("id", UUID.class), row.getString("full_name")))
                            : Optional.<ProspectProblem.Match>empty();
                }).list();
        List<ProspectProblem.Match> visible = matches.stream().flatMap(Optional::stream).limit(10).toList();
        return new Duplicates(!matches.isEmpty(), visible);
    }

    void insert(UUID id, UUID owner, UUID assistant, Prospect.Input input, String phone, boolean override) {
        bind(sql.sql(INSERT), id, input, phone, override).param("owner", owner).param("assistant", assistant).update();
        saveHealth(id, input.health());
    }

    void update(UUID id, Prospect.Input input, String phone, boolean override) {
        bind(sql.sql(UPDATE), id, input, phone, override).update();
        saveHealth(id, input.health());
    }

    void assign(UUID id, Prospect.Assignment assignment) {
        sql.sql(ASSIGN).param("id", id).param("owner", assignment.ownerId()).param("assistant", assignment.assistantId()).update();
    }

    void archive(UUID id) {
        sql.sql(ARCHIVE)
                .param("id", id).update();
    }

    void note(UUID id, UUID actor, String text) {
        sql.sql(WRITE_NOTE)
                .param("noteId", UUID.randomUUID()).param("id", id).param("actor", actor).param("text", text).update();
    }

    List<Prospect.Event> history(UUID id) {
        return sql.sql(HISTORY).param("id", id).query((row, index) -> new Prospect.Event(row.getString("type"),
                row.getString("full_name"), row.getString("note"), row.getObject("at", OffsetDateTime.class))).list();
    }

    void audit(UUID id, UUID actor, String action, Prospect before, Prospect after, String reason) {
        var newValue = json.createObjectNode();
        if (after != null) newValue.set("prospect", json.valueToTree(after));
        if (reason != null) newValue.put("reason", reason);
        sql.sql(AUDIT).param("actor", actor).param("id", id).param("action", action)
                .param("old", before == null ? null : json.writeValueAsString(before)).param("new", newValue.toString()).update();
    }

    private void saveHealth(UUID id, Prospect.Health health) {
        if (health == null) {
            sql.sql(DELETE_HEALTH).param("id", id).update();
            return;
        }
        sql.sql(SAVE_HEALTH).param("id", id).param("beneficiaries", health.numberOfBeneficiaries())
                .param("dependants", health.numberOfDependants()).update();
    }

    private static JdbcClient.StatementSpec filter(JdbcClient.StatementSpec spec, String query, Line line, String stage) {
        String q = query.strip();
        String canonical = q.toLowerCase(java.util.Locale.ROOT);
        var matching = java.util.Arrays.stream(Line.values())
                .filter(branch -> branch.label().toLowerCase(java.util.Locale.ROOT).contains(canonical))
                .map(Line::name).toList();
        String digits = q.matches("[+0-9 .()\\-]+") ? q.replaceAll("[^0-9]", "") : "";
        return spec.param("stage", stage).param("q", q).param("matchingLines", matching.isEmpty() ? List.of("") : matching).param("line", line == null ? "" : line.name()).param("digits", digits);
    }

    private JdbcClient.StatementSpec scoped(String query, SessionUser actor) {
        return sql.sql(query).param("wide", wide(actor)).param("actor", actor.id()).param("assistant", actor.role() == UserRole.ASSISTANT);
    }

    static boolean visible(SessionUser actor, UUID owner, UUID assistant) {
        return wide(actor) || (actor.role() == UserRole.ASSISTANT ? actor.id().equals(assistant) : actor.id().equals(owner));
    }

    static boolean wide(SessionUser actor) {
        return actor.role() == UserRole.ADMIN || actor.role() == UserRole.SALES_MANAGER;
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec spec, UUID id, Prospect.Input data, String phone, boolean override) {
        return spec.param("id", id).param("name", data.fullName()).param("phone", phone).param("email", data.email())
                .param("company", data.company()).param("line", data.lineOfInterest().name()).param("source", data.source()).param("override", override);
    }

    private static Prospect map(ResultSet row, int index) throws SQLException {
        Integer beneficiaries = row.getObject("number_of_beneficiaries", Integer.class);
        return new Prospect(row.getObject("id", UUID.class), row.getObject("owner_id", UUID.class), row.getString("owner_name"),
                row.getObject("assistant_id", UUID.class), row.getString("full_name"), row.getString("phone"), row.getString("email"), row.getString("company"),
                Line.valueOf(row.getString("line_of_interest")), row.getString("status"), row.getString("source"),
                beneficiaries == null ? null : new Prospect.Health(beneficiaries, row.getInt("number_of_dependants")),
                row.getBoolean("duplicate_override"), row.getInt("version"), row.getObject("updated_at", OffsetDateTime.class));
    }

    record Row(Prospect prospect, UUID assistant) {}
    record Duplicates(boolean found, List<ProspectProblem.Match> visible) {}
}
