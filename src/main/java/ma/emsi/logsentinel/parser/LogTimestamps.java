package ma.emsi.logsentinel.parser;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.Month;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Extracts the time at which a log line was written, instead of the time it was imported. */
final class LogTimestamps {
    /** Classic syslog prefix, e.g. {@code Dec 5 10:15:30}. It carries no year and no zone. */
    private static final Pattern SYSLOG =
            Pattern.compile("^([A-Z][a-z]{2})\\s+(\\d{1,2})\\s+(\\d{2}):(\\d{2}):(\\d{2})\\s");

    /** RFC 3339 prefix written by rsyslog/journald, e.g. {@code 2026-12-05T10:15:30.123+01:00}. */
    private static final Pattern ISO = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2}T\\S+)\\s");

    /** Apache common/combined log time, e.g. {@code [05/Dec/2026:10:15:30 +0100]}. */
    private static final Pattern APACHE = Pattern.compile("\\[([^\\]]+)]");

    private static final DateTimeFormatter APACHE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MMM/yyyy:HH:mm:ss Z", Locale.ENGLISH);

    /** A syslog date further than this in the future belongs to the previous year. */
    private static final Duration FUTURE_TOLERANCE = Duration.ofDays(1);

    private LogTimestamps() {}

    static Optional<Instant> syslog(String line, Clock clock) {
        Matcher iso = ISO.matcher(line);
        if (iso.find()) {
            try {
                return Optional.of(OffsetDateTime.parse(iso.group(1)).toInstant());
            } catch (DateTimeException exception) {
                return Optional.empty();
            }
        }
        Matcher matcher = SYSLOG.matcher(line);
        if (!matcher.find()) {
            return Optional.empty();
        }
        Optional<Month> month = month(matcher.group(1));
        if (month.isEmpty()) {
            return Optional.empty();
        }
        int year = ZonedDateTime.now(clock).getYear();
        Instant now = clock.instant();
        try {
            Instant candidate = syslogInstant(year, month.get(), matcher, clock);
            if (candidate.isAfter(now.plus(FUTURE_TOLERANCE))) {
                candidate = syslogInstant(year - 1, month.get(), matcher, clock);
            }
            return Optional.of(candidate);
        } catch (DateTimeException exception) {
            return Optional.empty();
        }
    }

    static Optional<Instant> apache(String line) {
        Matcher matcher = APACHE.matcher(line);
        if (!matcher.find()) {
            return Optional.empty();
        }
        try {
            return Optional.of(ZonedDateTime.parse(matcher.group(1), APACHE_FORMAT).toInstant());
        } catch (DateTimeException exception) {
            return Optional.empty();
        }
    }

    private static Instant syslogInstant(int year, Month month, Matcher matcher, Clock clock) {
        return LocalDateTime.of(
                        year,
                        month,
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(3)),
                        Integer.parseInt(matcher.group(4)),
                        Integer.parseInt(matcher.group(5)))
                .atZone(clock.getZone())
                .toInstant();
    }

    private static Optional<Month> month(String abbreviation) {
        for (Month month : Month.values()) {
            if (month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).equals(abbreviation)) {
                return Optional.of(month);
            }
        }
        return Optional.empty();
    }
}
