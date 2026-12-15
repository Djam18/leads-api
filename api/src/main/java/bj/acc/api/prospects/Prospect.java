package bj.acc.api.prospects;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

record Prospect(UUID id, UUID ownerId, String ownerName, UUID assistantId, String fullName, String phone, String email,
                String company, Line lineOfInterest, String status, String source, Health health,
                boolean duplicateOverride, int version, OffsetDateTime updatedAt) {

    enum Stage { new_prospect, contacted, qualified, quoted, won, lost;
        String code() { return this == new_prospect ? "new" : name(); }
    }

    record Transition(@NotNull Stage stage, @NotNull @Min(0) Integer version) {}

    enum Line {
        motor, health_individual, health_group, home, business, transit, liability;

        boolean isHealth() {
            return this == health_individual || this == health_group;
        }

        String label() {
            return switch (this) {
                case motor -> "Automobile";
                case health_individual -> "Santé individuelle";
                case health_group -> "Santé collective";
                case home -> "Habitation";
                case business -> "Multirisque professionnelle";
                case transit -> "Transport";
                case liability -> "Responsabilité civile";
            };
        }
    }

    record Health(@NotNull @Min(1) Integer numberOfBeneficiaries, @NotNull @Min(0) Integer numberOfDependants) {}

    record Input(@NotBlank @Size(max = 120) String fullName, @NotBlank @Size(max = 40) String phone,
                 @Email @Size(max = 254) String email, @Size(max = 120) String company, @NotNull Line lineOfInterest,
                 @Size(max = 100) String source, UUID ownerId, @Valid Health health,
                 @Size(max = 300) String duplicateReason, @Min(0) Integer version) {

        Input {
            fullName = clean(fullName);
            phone = clean(phone);
            email = clean(email);
            email = email == null ? null : email.toLowerCase(Locale.ROOT);
            company = clean(company);
            source = clean(source);
            duplicateReason = clean(duplicateReason);
        }
    }

    record Note(@NotBlank @Size(max = 1500) String note, @NotNull Boolean noMedicalData) {
        Note {
            note = clean(note);
        }
    }

    record Assignment(@NotNull UUID ownerId, UUID assistantId, @NotNull @Min(0) Integer version) {}

    record Page(List<Prospect> items, long total, int page, int perPage) {}
    record Person(UUID id, String fullName) {}
    record Event(String type, String actor, String note, OffsetDateTime at) {}

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
