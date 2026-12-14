package bj.acc.api.users;

import java.util.UUID;

record AccountView(UUID id, String email, String fullName, UserRole role, Status status, Delivery delivery) {

    enum Status { ACTIVE, INVITED, LOCKED, DISABLED }

    record Delivery(String purpose, String state) {}
}
