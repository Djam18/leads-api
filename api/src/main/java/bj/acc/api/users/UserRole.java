package bj.acc.api.users;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

public enum UserRole {
    ADMIN,
    SALES_MANAGER,
    ACCOUNT_MANAGER,
    ASSISTANT;

    @JsonValue
    public String code() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static UserRole fromCode(String code) {
        return valueOf(code.toUpperCase(Locale.ROOT));
    }
}
