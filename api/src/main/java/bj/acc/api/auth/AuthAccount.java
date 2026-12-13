package bj.acc.api.auth;

import bj.acc.api.users.UserRole;
import java.time.Instant;
import java.util.UUID;

record AuthAccount(
        UUID id, String email, String fullName, UserRole role, String passwordHash,
        boolean active, int failedAttempts, Instant lockedUntil, long authVersion) {

    boolean lockedAt(Instant now) {
        return lockedUntil != null && now.isBefore(lockedUntil);
    }
}
