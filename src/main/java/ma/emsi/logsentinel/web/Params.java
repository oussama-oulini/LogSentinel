package ma.emsi.logsentinel.web;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import ma.emsi.logsentinel.exception.ValidationException;

/**
 * Reads typed request parameters. A blank parameter means "not given"; a present but malformed one
 * is a {@link ValidationException}, which the error filter turns into HTTP 400.
 */
public final class Params {
    private Params() {}

    public static String string(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null || value.isBlank() ? null : value.strip();
    }

    /** Like {@link #string} but keeps inner and outer whitespace, for passwords. */
    public static String raw(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null || value.isEmpty() ? null : value;
    }

    public static Long optionalLong(HttpServletRequest request, String name) {
        String value = string(request, name);
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            throw new ValidationException(name + " must be a number");
        }
    }

    public static int intOrDefault(HttpServletRequest request, String name, int fallback) {
        Long value = optionalLong(request, name);
        if (value == null) {
            return fallback;
        }
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            throw new ValidationException(name + " is out of range");
        }
        return value.intValue();
    }

    public static boolean flag(HttpServletRequest request, String name) {
        String value = string(request, name);
        return value != null && ("on".equalsIgnoreCase(value) || "true".equalsIgnoreCase(value));
    }

    public static <E extends Enum<E>> E optionalEnum(
            HttpServletRequest request, String name, Class<E> type) {
        String value = string(request, name);
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new ValidationException("Unknown " + name + ": " + value);
        }
    }

    /** A {@code yyyy-MM-dd} date, as the start of that day in UTC. */
    public static Instant dayStart(HttpServletRequest request, String name) {
        LocalDate day = date(request, name);
        return day == null ? null : day.atStartOfDay(ZoneOffset.UTC).toInstant();
    }

    /** A {@code yyyy-MM-dd} date, as the last instant of that day in UTC. */
    public static Instant dayEnd(HttpServletRequest request, String name) {
        LocalDate day = date(request, name);
        return day == null
                ? null
                : day.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusNanos(1);
    }

    private static LocalDate date(HttpServletRequest request, String name) {
        String value = string(request, name);
        if (value == null) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException exception) {
            throw new ValidationException(name + " must be a date (yyyy-MM-dd)");
        }
    }
}
