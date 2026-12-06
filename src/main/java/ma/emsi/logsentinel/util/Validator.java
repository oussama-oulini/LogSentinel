package ma.emsi.logsentinel.util;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;
import ma.emsi.logsentinel.exception.ValidationException;

public final class Validator {
    private static final Pattern IPV4 =
            Pattern.compile(
                    "((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)");
    private static final Pattern IPV6_CHARACTERS = Pattern.compile("[0-9A-Fa-f:.]+");

    private Validator() {}

    public static void requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required");
        }
    }

    public static void requirePositive(int value, String field) {
        if (value <= 0) {
            throw new ValidationException(field + " must be greater than zero");
        }
    }

    public static void requirePositive(long value, String field) {
        if (value <= 0) {
            throw new ValidationException(field + " must be greater than zero");
        }
    }

    /**
     * Accepts an IPv4 address in dotted form or an IPv6 address (compressed or not). It never
     * resolves host names, so no DNS lookup happens.
     */
    public static void requireValidIp(String ip) {
        requireNotBlank(ip, "IP address");
        if (!isValidIp(ip)) {
            throw new ValidationException("Invalid IP address: " + ip);
        }
    }

    public static boolean isValidIp(String ip) {
        if (ip == null) {
            return false;
        }
        if (IPV4.matcher(ip).matches()) {
            return true;
        }
        if (ip.indexOf(':') < 0 || !IPV6_CHARACTERS.matcher(ip).matches()) {
            return false;
        }
        try {
            // A literal made only of hex digits, colons and dots is parsed, never looked up.
            return InetAddress.getByName(ip) instanceof Inet6Address;
        } catch (UnknownHostException exception) {
            return false;
        }
    }

    public static void requireNonNull(Object value, String field) {
        if (value == null) {
            throw new ValidationException(field + " is required");
        }
    }

    public static void requireEnum(Object value, String field) {
        requireNonNull(value, field);
    }
}
