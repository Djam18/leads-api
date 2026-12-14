package bj.acc.api.auth;

import bj.acc.api.users.UserRole;
import java.util.UUID;

public record SessionUser(UUID id, String email, String fullName, UserRole role) {
    static SessionUser from(AuthAccount account) {
        return new SessionUser(account.id(), account.email(), account.fullName(), account.role());
    }
}
