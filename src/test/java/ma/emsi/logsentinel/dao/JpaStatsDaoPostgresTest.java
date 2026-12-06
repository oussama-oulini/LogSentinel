package ma.emsi.logsentinel.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.persistence.JpaPersistence;
import ma.emsi.logsentinel.util.IncidentFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Runs every dashboard query and the export query against PostgreSQL (JPQL and native SQL). */
@EnabledIfEnvironmentVariable(named = "LOGSENTINEL_TEST_DATABASE", matches = "true")
class JpaStatsDaoPostgresTest {
    @Test
    void runsEveryAggregateQuery() {
        try (JpaPersistence persistence = JpaPersistence.fromEnvironment()) {
            JpaStatsDao stats = new JpaStatsDao(persistence);
            Instant monthAgo = Instant.now().minus(30, ChronoUnit.DAYS);

            for (Long analystId : new Long[] {null, Long.MAX_VALUE}) {
                assertEquals(
                        IncidentStatus.values().length, stats.incidentsByStatus(analystId).size());
                assertEquals(
                        Severity.values().length,
                        stats.unresolvedIncidentsBySeverity(analystId).size());
                assertTrue(stats.incidentCreationDates(analystId, monthAgo).size() >= 0);
                assertTrue(stats.resolvedSince(analystId, monthAgo) >= 0);
                Double mean = stats.averageResolutionSeconds(analystId);
                assertTrue(mean == null || mean >= 0);
                assertTrue(stats.topIncidentSourceIps(analystId, 5).size() <= 5);
            }
            // An analyst who does not exist has no incidents at all.
            assertTrue(
                    stats.incidentsByStatus(Long.MAX_VALUE).values().stream()
                            .allMatch(count -> count == 0));
            assertTrue(stats.topRules(monthAgo, 5).size() <= 5);
            assertTrue(stats.logsSince(monthAgo) >= 0);
            assertEquals(LogType.values().length, stats.logsByTypeSince(monthAgo).size());
            assertTrue(stats.eventsSince(monthAgo) >= 0);

            List<?> exported =
                    new JpaIncidentDao(persistence)
                            .list(
                                    new IncidentFilter(
                                            null,
                                            Severity.HIGH,
                                            null,
                                            null,
                                            "x",
                                            monthAgo,
                                            Instant.now(),
                                            3,
                                            1),
                                    10);
            assertTrue(exported.size() <= 10);
        }
    }
}
