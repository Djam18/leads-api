package bj.acc.api.users;

import bj.acc.api.users.AccountLinks.Purpose;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AccountAdministration {

    private final AccountDirectory directory;
    private final AccountLinks links;
    private final PasswordEncoder passwords;
    private final Clock clock;

    AccountAdministration(AccountDirectory directory, AccountLinks links, PasswordEncoder passwords, Clock clock) {
        this.directory = directory;
        this.links = links;
        this.passwords = passwords;
        this.clock = clock;
    }

    AccountDirectory.Page search(String query, AccountView.Status status, int page, int size) {
        return directory.search(query.strip(), status, page, size);
    }

    @Transactional
    AccountView invite(UUID actor, String email, String name, UserRole role) {
        lockAdministrator(actor);
        UUID id = UUID.randomUUID();
        if (!directory.invite(id, email, name, role)) {
            throw AccountProblem.conflict("ACCOUNT_DUPLICATE", "Un compte utilise déjà cette adresse e-mail.");
        }
        return send(actor, account(id), Purpose.INVITE);
    }

    @Transactional
    AccountView update(UUID actor, UUID id, String name, UserRole role) {
        lockAdministrator(actor);
        var account = account(id);
        if (role != UserRole.ADMIN) {
            keepAdministrator(account);
        }
        directory.update(id, name, role);
        directory.audit(actor, id, "account.update");
        return directory.view(id);
    }

    @Transactional
    AccountView action(UUID actor, UUID id, Action action) {
        lockAdministrator(actor);
        var account = account(id);
        return switch (action) {
            case INVITE -> {
                require(!account.activated());
                yield send(actor, account, Purpose.INVITE);
            }
            case RESET_PASSWORD -> {
                require(account.active());
                yield send(actor, account, Purpose.RESET);
            }
            case DISABLE -> {
                require(account.active());
                keepAdministrator(account);
                directory.changeState(id, false);
                directory.audit(actor, id, "account.disable");
                yield directory.view(id);
            }
            case ENABLE -> {
                require(account.activated() && !account.active());
                directory.changeState(id, true);
                directory.unlock(id);
                directory.audit(actor, id, "account.enable");
                yield directory.view(id);
            }
            case UNLOCK -> {
                require(directory.view(id).status() == AccountView.Status.LOCKED);
                directory.unlock(id);
                directory.audit(actor, id, "account.unlock");
                yield directory.view(id);
            }
        };
    }

    @Transactional
    void complete(String token, String password, Purpose purpose) {
        var id = links.owner(token, purpose).orElseThrow(AccountProblem::invalidLink);
        var user = directory.lock(id).orElseThrow(AccountProblem::invalidLink);
        if ((purpose == Purpose.INVITE ? user.activated() : !user.active())
                || !links.consume(token, purpose, user, clock.instant())) {
            throw AccountProblem.invalidLink();
        }
        directory.changePassword(user.id(), passwords.encode(password));
        directory.audit(user.id(), user.id(), purpose == Purpose.INVITE ? "account.activate" : "account.reset");
    }

    private AccountView send(UUID actor, AccountDirectory.Account user, Purpose purpose) {
        links.issue(user, purpose, clock.instant());
        directory.audit(actor, user.id(), purpose == Purpose.INVITE ? "account.invite" : "account.request_reset");
        return directory.view(user.id());
    }

    private void lockAdministrator(UUID id) {
        directory.serializeMutations();
        if (directory.lock(id).filter(user -> user.active() && user.role() == UserRole.ADMIN).isEmpty()) {
            throw new AccountProblem(HttpStatus.FORBIDDEN, "AUTH_FORBIDDEN", "Cette requête n’est pas autorisée.");
        }
    }

    private AccountDirectory.Account account(UUID id) {
        return directory.lock(id).orElseThrow(() ->
                new AccountProblem(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Ce compte est introuvable."));
    }

    private void keepAdministrator(AccountDirectory.Account account) {
        if (account.role() == UserRole.ADMIN && account.active() && directory.activeAdmins() <= 1) {
            throw AccountProblem.conflict("ACCOUNT_LAST_ADMIN", "Le dernier administrateur actif doit conserver son accès.");
        }
    }

    private static void require(boolean allowed) {
        if (!allowed) {
            throw AccountProblem.conflict("ACCOUNT_STATE", "Cette action n’est pas disponible dans l’état actuel du compte.");
        }
    }

    enum Action { INVITE, RESET_PASSWORD, DISABLE, ENABLE, UNLOCK }
}
