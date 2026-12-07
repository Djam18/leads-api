package com.djam.leadsapi.lead;

import java.time.Instant;
import java.util.Collection;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class LeadSpecifications {

    private LeadSpecifications() {
    }

    public static Specification<Lead> forTenant(UUID tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenantId"), tenantId);
    }

    public static Specification<Lead> inCountry(String countryCode) {
        return (root, query, cb) -> cb.equal(root.get("countryCode"), countryCode);
    }

    public static Specification<Lead> withStatus(LeadStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Lead> withStatusIn(Collection<LeadStatus> statuses) {
        return (root, query, cb) -> root.get("status").in(statuses);
    }

    public static Specification<Lead> assignedTo(UUID advisorId) {
        return (root, query, cb) -> cb.equal(root.get("assignedAdvisorId"), advisorId);
    }

    public static Specification<Lead> callbackDue(Instant now) {
        return (root, query, cb) -> cb.and(
                cb.isNotNull(root.get("nextCallbackAt")),
                cb.lessThanOrEqualTo(root.get("nextCallbackAt"), now),
                root.get("status").in(LeadStatus.ASSIGNED, LeadStatus.CONTACTED, LeadStatus.QUALIFIED));
    }

    public static Specification<Lead> matchesPhoneOrName(String rawTerm) {
        String term = "%" + rawTerm.trim().toLowerCase().replace("%", "").replace("_", "") + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("phoneE164")), term),
                cb.like(cb.lower(root.get("fullName")), term));
    }

    public static Specification<Lead> olderThanCursor(Instant createdAt, UUID id) {
        return (root, query, cb) -> cb.or(
                cb.lessThan(root.get("createdAt"), createdAt),
                cb.and(
                        cb.equal(root.get("createdAt"), createdAt),
                        cb.lessThan(root.<UUID>get("id"), id)));
    }
}
