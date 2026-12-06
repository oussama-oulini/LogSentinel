package ma.emsi.logsentinel.export;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.SecurityLog;

/** The columns of each export. CSV and PDF share them, so both files always agree. */
public final class ExportTables {
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss'Z'").withZone(ZoneOffset.UTC);

    private ExportTables() {}

    public static ExportTable incidents(List<Incident> incidents) {
        List<List<String>> rows = new ArrayList<>();
        for (Incident incident : incidents) {
            rows.add(
                    List.of(
                            text(incident.getId()),
                            text(incident.getTitle()),
                            text(incident.getSeverity()),
                            text(incident.getStatus()),
                            text(incident.getSourceIp()),
                            incident.getAssignedAnalyst() == null
                                    ? ""
                                    : text(incident.getAssignedAnalyst().getUsername()),
                            incident.getRule() == null ? "" : text(incident.getRule().getName()),
                            date(incident.getCreatedAt()),
                            date(incident.getResolvedAt())));
        }
        return new ExportTable(
                "Security incidents",
                List.of(
                        "ID",
                        "Title",
                        "Severity",
                        "Status",
                        "Source IP",
                        "Analyst",
                        "Rule",
                        "Created (UTC)",
                        "Resolved (UTC)"),
                new float[] {4, 24, 8, 10, 11, 9, 14, 11, 11},
                rows);
    }

    public static ExportTable logs(List<SecurityLog> logs) {
        List<List<String>> rows = new ArrayList<>();
        for (SecurityLog log : logs) {
            rows.add(
                    List.of(
                            text(log.getId()),
                            date(log.getOccurredAt()),
                            text(log.getType()),
                            text(log.getSeverity()),
                            text(log.getSourceIp()),
                            text(log.getUsername()),
                            text(log.getSource()),
                            text(log.getRawLine())));
        }
        return new ExportTable(
                "Security logs",
                List.of(
                        "ID",
                        "Occurred (UTC)",
                        "Type",
                        "Severity",
                        "Source IP",
                        "User",
                        "Source",
                        "Raw line"),
                new float[] {5, 12, 11, 7, 11, 8, 6, 40},
                rows);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static String date(Instant instant) {
        return instant == null ? "" : DATE_TIME.format(instant);
    }
}
