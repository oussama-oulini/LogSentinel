package ma.emsi.logsentinel.support;

import java.time.Instant;
import java.util.function.Supplier;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.persistence.TransactionRunner;

/** Small builders shared by the unit tests. */
public final class TestData {
    private TestData() {}

    /** Runs the operation directly, as a transaction that always commits. */
    public static TransactionRunner directTransactions() {
        return new TransactionRunner() {
            @Override
            public <T> T inTransaction(Supplier<T> operation) {
                return operation.get();
            }
        };
    }

    public static Role role(RoleName name) {
        return new Role(name == RoleName.ADMIN ? 1L : 2L, name);
    }

    public static AppUser user(RoleName roleName, Long id) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(roleName.name().toLowerCase() + id);
        user.setEmail(roleName.name().toLowerCase() + id + "@example.test");
        user.setPasswordHash("$2a$10$hash");
        user.setActive(true);
        user.setRole(role(roleName));
        user.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        return user;
    }
}
