package bj.acc.api.prospects;

import java.util.List;
import org.springframework.http.HttpStatus;

final class ProspectProblem extends RuntimeException {
    final HttpStatus status;
    final String code;
    final List<Match> matches;

    ProspectProblem(HttpStatus status, String code, String message) {
        this(status, code, message, List.of());
    }

    ProspectProblem(HttpStatus status, String code, String message, List<Match> matches) {
        super(message);
        this.status = status;
        this.code = code;
        this.matches = matches;
    }

    static ProspectProblem invalid(String message) {
        return new ProspectProblem(HttpStatus.BAD_REQUEST, "PROSPECT_INVALID", message);
    }

    static ProspectProblem forbidden() {
        return new ProspectProblem(HttpStatus.FORBIDDEN, "PROSPECT_FORBIDDEN", "Vous n’avez pas accès à cette action ou à ce portefeuille.");
    }

    static ProspectProblem notFound() {
        return new ProspectProblem(HttpStatus.NOT_FOUND, "PROSPECT_NOT_FOUND", "Ce prospect est introuvable.");
    }

    record Match(java.util.UUID id, String fullName) {}
}
