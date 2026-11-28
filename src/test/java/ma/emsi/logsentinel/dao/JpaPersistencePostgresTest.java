package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.persistence.JpaPersistence;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(named = "LOGSENTINEL_TEST_DATABASE", matches = "true")
class JpaPersistencePostgresTest {
    @Test
    void appliesMigrationsAndOpensJpaEntityManager() {
        try (JpaPersistence persistence = JpaPersistence.fromEnvironment()) {
            Number result = persistence.withEntityManager(entityManager ->
                    (Number) entityManager.createNativeQuery("select 1").getSingleResult());
            assertEquals(1, result.intValue());
            Number roles = persistence.withEntityManager(entityManager ->
                    (Number) entityManager.createQuery(
                                    "select count(role) from Role role", Long.class)
                            .getSingleResult());
            assertEquals(2, roles.intValue());
        }
    }
}
