package bj.acc.api.prospects;

import bj.acc.api.auth.SessionUser;
import bj.acc.api.users.UserRole;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ProspectRegister {
    private final ProspectStore store;

    ProspectRegister(ProspectStore store) {
        this.store = store;
    }

    Prospect.Page list(SessionUser actor, String q, Prospect.Line line, String stage, int page, int size) {
        return store.list(actor, q, line, stage, page, size);
    }

    Prospect get(SessionUser actor, UUID id) {
        return accessible(actor, id, false);
    }

    List<Prospect.Event> history(SessionUser actor, UUID id) {
        accessible(actor, id, false);
        return store.history(id);
    }

    List<Prospect.Person> owners(SessionUser actor) {
        return actor.role() == UserRole.ACCOUNT_MANAGER ? List.of(new Prospect.Person(actor.id(), actor.fullName()))
                : store.people(UserRole.ACCOUNT_MANAGER);
    }

    List<Prospect.Person> assistants(SessionUser actor) {
        if (!ProspectStore.wide(actor)) throw ProspectProblem.forbidden();
        return store.people(UserRole.ASSISTANT);
    }

    @Transactional
    Prospect create(SessionUser actor, Prospect.Input input) {
        String phone = validate(input);
        UUID id = UUID.randomUUID();
        UUID owner = actor.role() == UserRole.ACCOUNT_MANAGER ? actor.id() : input.ownerId();
        UUID assistant = actor.role() == UserRole.ASSISTANT ? actor.id() : null;
        requireOwner(owner);
        store.lockContacts(phoneKey(phone), emailKey(input.email()));
        boolean override = confirmDuplicates(actor, id, phone, input);
        store.insert(id, owner, assistant, input, phone, override);
        var created = store.find(id, false).prospect();
        store.audit(id, actor.id(), "prospect.create", null, created, override ? input.duplicateReason() : null);
        return created;
    }

    @Transactional
    Prospect update(SessionUser actor, UUID id, Prospect.Input input) {
        var previous = accessible(actor, id, true);
        requireVersion(previous, input.version());
        String phone = validate(input);
        boolean changed = !phone.equals(previous.phone()) || !Objects.equals(input.email(), previous.email());
        boolean override = false;
        if (changed) {
            store.lockContacts(phoneKey(previous.phone()), emailKey(previous.email()), phoneKey(phone), emailKey(input.email()));
            override = confirmDuplicates(actor, id, phone, input);
        }
        store.update(id, input, phone, override);
        var updated = store.find(id, false).prospect();
        store.audit(id, actor.id(), "prospect.update", previous, updated, override ? input.duplicateReason() : null);
        return updated;
    }

    @Transactional
    void note(SessionUser actor, UUID id, Prospect.Note note) {
        var prospect = accessible(actor, id, true);
        if (prospect.lineOfInterest().isHealth() && !Boolean.TRUE.equals(note.noMedicalData())) {
            throw ProspectProblem.invalid("Confirmez que la note ne contient aucune donnée médicale.");
        }
        store.note(id, actor.id(), note.note());
    }

    @Transactional
    Prospect assign(SessionUser actor, UUID id, Prospect.Assignment assignment) {
        if (!ProspectStore.wide(actor)) throw ProspectProblem.forbidden();
        var before = accessible(actor, id, true);
        requireVersion(before, assignment.version());
        requireOwner(assignment.ownerId());
        if (assignment.assistantId() != null && !store.activeRole(assignment.assistantId(), UserRole.ASSISTANT)) {
            throw ProspectProblem.invalid("Choisissez un assistant actif.");
        }
        store.assign(id, assignment);
        var after = store.find(id, false).prospect();
        store.audit(id, actor.id(), "prospect.assign", before, after, null);
        return after;
    }

    @Transactional
    void archive(SessionUser actor, UUID id, int version) {
        requireAdmin(actor);
        var previous = accessible(actor, id, true);
        requireVersion(previous, version);
        store.lockContacts(phoneKey(previous.phone()), emailKey(previous.email()));
        store.archive(id);
        store.audit(id, actor.id(), "prospect.archive", previous, null, null);
    }

    @Transactional
    Prospect transition(SessionUser actor, UUID id, Prospect.Transition input) {
        if (actor.role() != UserRole.ACCOUNT_MANAGER) throw ProspectProblem.forbidden();
        var before = accessible(actor, id, true);
        requireVersion(before, input.version());
        String target = input.stage().code();
        boolean allowed = switch (before.status()) {
            case "new" -> target.equals("contacted");
            case "contacted" -> target.equals("qualified") || target.equals("lost");
            default -> false;
        };
        if (!allowed) throw new ProspectProblem(HttpStatus.CONFLICT, "PROSPECT_TRANSITION", "Ce changement de statut est indisponible.");
        store.changeStage(id, target);
        var after = accessible(actor, id, false);
        store.audit(id, actor.id(), "prospect.status", before, after, null);
        return after;
    }

    Prospect accessible(SessionUser actor, UUID id, boolean lock) {
        var row = store.find(id, lock);
        if (!ProspectStore.visible(actor, row.prospect().ownerId(), row.assistant())) throw ProspectProblem.forbidden();
        return row.prospect();
    }

    private void requireOwner(UUID id) {
        if (id == null || !store.activeRole(id, UserRole.ACCOUNT_MANAGER)) {
            throw ProspectProblem.invalid("Choisissez un gestionnaire de portefeuille actif.");
        }
    }

    private boolean confirmDuplicates(SessionUser actor, UUID id, String phone, Prospect.Input input) {
        var matches = store.duplicates(actor, id, phone, input.email());
        if (matches.found() && input.duplicateReason() == null) {
            throw new ProspectProblem(HttpStatus.CONFLICT, "PROSPECT_DUPLICATE",
                    "Une fiche utilise déjà ces coordonnées. Vérifiez la saisie ou justifiez la dérogation.", matches.visible());
        }
        return matches.found();
    }

    private static String validate(Prospect.Input input) {
        if (input.health() != null && !input.lineOfInterest().isHealth()) {
            throw ProspectProblem.invalid("Les effectifs sont réservés aux demandes santé.");
        }
        return ProspectContacts.phone(input.phone());
    }

    private static void requireVersion(Prospect record, Integer version) {
        if (version == null || record.version() != version) {
            throw new ProspectProblem(HttpStatus.CONFLICT, "PROSPECT_STALE",
                    "Cette fiche a changé. Actualisez-la avant de poursuivre.");
        }
    }

    private static void requireAdmin(SessionUser actor) {
        if (actor.role() != UserRole.ADMIN) throw ProspectProblem.forbidden();
    }

    private static String phoneKey(String phone) { return "prospect:phone:" + phone; }
    private static String emailKey(String mail) { return mail == null ? null : "prospect:email:" + mail; }
}
