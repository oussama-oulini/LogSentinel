package ma.emsi.logsentinel.dao;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.Severity;

/**
 * Aggregate queries for the dashboard. Every incident query takes an optional {@code analystId}:
 * null counts all incidents, a value counts only the incidents assigned to that analyst.
 */
public interface StatsDao {
    /** A label with its count, for "top N" lists. */
    record Count(String label, long count) {
        // JavaBean getters for JSP (Expression Language 5 does not read record accessors).
        public String getLabel() {
            return label;
        }

        public long getCount() {
            return count;
        }
    }

    Map<IncidentStatus, Long> incidentsByStatus(Long analystId);

    /** Severity of the incidents that are not resolved yet. */
    Map<Severity, Long> unresolvedIncidentsBySeverity(Long analystId);

    /** Creation dates of the incidents created since {@code from}, for a per-day histogram. */
    List<Instant> incidentCreationDates(Long analystId, Instant from);

    long resolvedSince(Long analystId, Instant from);

    /** Mean time from creation to resolution, in seconds; null when nothing was resolved. */
    Double averageResolutionSeconds(Long analystId);

    /** Source IPs with the most incidents. */
    List<Count> topIncidentSourceIps(Long analystId, int limit);

    /** Detection rules that raised the most security events since {@code from}. */
    List<Count> topRules(Instant from, int limit);

    long logsSince(Instant from);

    Map<LogType, Long> logsByTypeSince(Instant from);

    long eventsSince(Instant from);
}
