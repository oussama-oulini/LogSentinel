package ma.emsi.logsentinel.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import ma.emsi.logsentinel.dao.JpaIncidentDao;
import ma.emsi.logsentinel.dao.JpaUserDao;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.util.BeanValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mindrot.jbcrypt.BCrypt;

/**
 * Applies the demonstration data set and checks that it obeys the application's own rules, so a
 * demo never shows data the application itself could not have produced.
 */
@EnabledIfEnvironmentVariable(named = "LOGSENTINEL_TEST_DATABASE", matches = "true")
class DemoDataPostgresTest {
    private static final String DEMO_INCIDENTS =
            " from incident i join app_user u on u.id = i.assigned_analyst_id"
                    + " where u.username in ('sara.analyst', 'youssef.analyst', 'karim.analyst')";

    @Test
    void demoDataFollowsTheBusinessRules() {
        try (JpaPersistence persistence = JpaPersistence.fromEnvironment()) {
            // Idempotent: the demo history table records it, a second call does nothing.
            JpaPersistence.seedDemoData(DatabaseSettings.fromEnvironment());
            JpaPersistence.seedDemoData(DatabaseSettings.fromEnvironment());

            JpaUserDao users = new JpaUserDao(persistence);
            AppUser admin = users.findByUsername("demo.admin").orElseThrow();
            assertTrue(admin.isAdmin());
            assertTrue(BCrypt.checkpw("Admin#Demo2026", admin.getPasswordHash()));
            AppUser analyst = users.findByUsername("sara.analyst").orElseThrow();
            assertTrue(BCrypt.checkpw("Analyst#Demo2026", analyst.getPasswordHash()));
            assertFalse(users.findByUsername("nadia.analyst").orElseThrow().isActive());

            assertTrue(count(persistence, "select count(*)" + DEMO_INCIDENTS) >= 12);
            assertEquals(
                    0,
                    count(
                            persistence,
                            "select count(*)"
                                    + DEMO_INCIDENTS
                                    + " and i.status = 'RESOLVED' and not exists"
                                    + " (select 1 from investigation_note n where n.incident_id = i.id)"),
                    "every resolved incident needs an investigation note");
            assertEquals(
                    0,
                    count(
                            persistence,
                            "select count(*)"
                                    + DEMO_INCIDENTS
                                    + " and ((i.status = 'RESOLVED') <> (i.resolved_at is not null)"
                                    + " or (i.status = 'UNDER_REVIEW' and i.severity <> 'CRITICAL'))"),
                    "resolution dates and review status must be consistent");
            assertEquals(
                    0,
                    count(
                            persistence,
                            "select count(*)"
                                    + DEMO_INCIDENTS
                                    + " and i.rule_id is not null and not exists (select 1 from"
                                    + " security_event e join security_event_evidence x"
                                    + " on x.event_id = e.id where e.incident_id = i.id)"),
                    "detected incidents need an event with evidence");

            List<Incident> incidents = new JpaIncidentDao(persistence).findAll();
            incidents.stream()
                    .filter(i -> i.getAssignedAnalyst() != null)
                    .filter(i -> i.getAssignedAnalyst().getUsername().endsWith(".analyst"))
                    .forEach(BeanValidator::validate);
        }
    }

    private static long count(JpaPersistence persistence, String sql) {
        return persistence.withEntityManager(
                entityManager ->
                        ((Number) entityManager.createNativeQuery(sql).getSingleResult())
                                .longValue());
    }
}
