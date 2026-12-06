package ma.emsi.logsentinel.web;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * Static helpers exposed to the JSP views as the {@code ls:} EL functions (see logsentinel.tld).
 */
public final class ViewFunctions {
    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss 'UTC'").withZone(ZoneOffset.UTC);

    private ViewFunctions() {}

    /** {@code 2026-12-05 10:15:30 UTC}, or an empty string for null. */
    public static String datetime(Instant instant) {
        return instant == null ? "" : DATE_TIME.format(instant);
    }

    /** Lower-case CSS class for an enum value, e.g. {@code CRITICAL} gives {@code critical}. */
    public static String css(Object value) {
        return value == null ? "" : value.toString().toLowerCase().replace('_', '-');
    }
}
