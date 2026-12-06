package ma.emsi.logsentinel.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import ma.emsi.logsentinel.dao.StatsDao;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.util.PermissionChecker;

/**
 * Builds the dashboard figures. Administrators see every incident, analysts only the ones assigned
 * to them; log and detection figures are global, since every user can read logs.
 */
public class DashboardService {
    public static final int TREND_DAYS = 30;
    public static final int TOP_LIMIT = 10;

    private final StatsDao stats;
    private final Clock clock;

    public DashboardService(StatsDao stats, Clock clock) {
        this.stats = stats;
        this.clock = clock;
    }

    /** One day of the incident trend. */
    public record DayCount(LocalDate day, long count) {
        public LocalDate getDay() {
            return day;
        }

        public long getCount() {
            return count;
        }
    }

    /** Everything the dashboard shows, with JavaBean getters for the JSP. */
    public record Dashboard(
            boolean allIncidents,
            Instant generatedAt,
            long openIncidents,
            long criticalOpen,
            long resolvedLast30Days,
            Duration meanTimeToResolve,
            long logsLast24Hours,
            long eventsLast24Hours,
            Map<IncidentStatus, Long> incidentsByStatus,
            Map<Severity, Long> openBySeverity,
            List<DayCount> incidentsPerDay,
            List<StatsDao.Count> topSourceIps,
            List<StatsDao.Count> topRules,
            Map<LogType, Long> logsByTypeLast7Days) {

        public boolean isAllIncidents() {
            return allIncidents;
        }

        public Instant getGeneratedAt() {
            return generatedAt;
        }

        public long getOpenIncidents() {
            return openIncidents;
        }

        public long getCriticalOpen() {
            return criticalOpen;
        }

        public long getResolvedLast30Days() {
            return resolvedLast30Days;
        }

        /** "2 d 4 h", "3 h 12 min", "45 min", or "—" when nothing was resolved yet. */
        public String getMeanTimeToResolve() {
            return formatDuration(meanTimeToResolve);
        }

        public long getLogsLast24Hours() {
            return logsLast24Hours;
        }

        public long getEventsLast24Hours() {
            return eventsLast24Hours;
        }

        public Map<IncidentStatus, Long> getIncidentsByStatus() {
            return incidentsByStatus;
        }

        public Map<Severity, Long> getOpenBySeverity() {
            return openBySeverity;
        }

        public List<DayCount> getIncidentsPerDay() {
            return incidentsPerDay;
        }

        public List<StatsDao.Count> getTopSourceIps() {
            return topSourceIps;
        }

        public List<StatsDao.Count> getTopRules() {
            return topRules;
        }

        public Map<LogType, Long> getLogsByTypeLast7Days() {
            return logsByTypeLast7Days;
        }
    }

    public Dashboard build(AppUser user) {
        PermissionChecker.requireUser(user);
        Long analystId = user.isAdmin() ? null : user.getId();
        Instant now = clock.instant();
        Instant dayAgo = now.minus(Duration.ofDays(1));
        LocalDate today = LocalDate.ofInstant(now, ZoneOffset.UTC);
        LocalDate firstDay = today.minusDays(TREND_DAYS - 1L);
        Instant trendStart = firstDay.atStartOfDay(ZoneOffset.UTC).toInstant();

        Map<IncidentStatus, Long> byStatus = stats.incidentsByStatus(analystId);
        Map<Severity, Long> bySeverity = stats.unresolvedIncidentsBySeverity(analystId);
        long open =
                byStatus.entrySet().stream()
                        .filter(entry -> entry.getKey() != IncidentStatus.RESOLVED)
                        .mapToLong(Map.Entry::getValue)
                        .sum();
        Double meanSeconds = stats.averageResolutionSeconds(analystId);

        return new Dashboard(
                analystId == null,
                now,
                open,
                bySeverity.getOrDefault(Severity.CRITICAL, 0L),
                stats.resolvedSince(analystId, now.minus(Duration.ofDays(TREND_DAYS))),
                meanSeconds == null ? null : Duration.ofSeconds(Math.round(meanSeconds)),
                stats.logsSince(dayAgo),
                stats.eventsSince(dayAgo),
                byStatus,
                bySeverity,
                perDay(stats.incidentCreationDates(analystId, trendStart), firstDay, today),
                stats.topIncidentSourceIps(analystId, TOP_LIMIT),
                stats.topRules(now.minus(Duration.ofDays(TREND_DAYS)), TOP_LIMIT),
                stats.logsByTypeSince(now.minus(Duration.ofDays(7))));
    }

    /** One entry per UTC day from {@code first} to {@code last}, days without incidents at 0. */
    static List<DayCount> perDay(List<Instant> dates, LocalDate first, LocalDate last) {
        Map<LocalDate, Long> counts = new LinkedHashMap<>();
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            counts.put(day, 0L);
        }
        for (Instant date : dates) {
            counts.computeIfPresent(LocalDate.ofInstant(date, ZoneOffset.UTC), (d, n) -> n + 1);
        }
        List<DayCount> result = new ArrayList<>();
        counts.forEach((day, count) -> result.add(new DayCount(day, count)));
        return result;
    }

    static String formatDuration(Duration duration) {
        if (duration == null) {
            return "—";
        }
        long minutes = duration.toMinutes();
        if (minutes < 1) {
            return "< 1 min";
        }
        long days = minutes / (24 * 60);
        long hours = (minutes / 60) % 24;
        long rest = minutes % 60;
        if (days > 0) {
            return days + " d " + hours + " h";
        }
        if (hours > 0) {
            return hours + " h " + rest + " min";
        }
        return rest + " min";
    }
}
