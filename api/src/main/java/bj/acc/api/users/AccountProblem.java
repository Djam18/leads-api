package bj.acc.api.users;

import org.springframework.http.HttpStatus;

final class AccountProblem extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    AccountProblem(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    HttpStatus status() { return status; }
    String code() { return code; }

    static AccountProblem conflict(String code, String message) {
        return new AccountProblem(HttpStatus.CONFLICT, code, message);
    }

    static AccountProblem invalidLink() {
        return new AccountProblem(HttpStatus.BAD_REQUEST, "ACCOUNT_LINK_INVALID",
                "Ce lien est invalide ou expiré. Demandez un nouveau lien à votre administrateur.");
    }
}
