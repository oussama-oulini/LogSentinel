package ma.emsi.logsentinel.util;

import ma.emsi.logsentinel.exception.ValidationException;

import java.net.InetAddress;

public final class Validator {
    private Validator() {
    }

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

    public static void requireValidIp(String ip) {
        requireNotBlank(ip, "IP address");
        try {
            InetAddress address = InetAddress.getByName(ip);
            if (!address.getHostAddress().equals(ip)
                    && !address.getHostAddress().replace(":", "").equals(ip.replace(":", ""))) {
                throw new ValidationException("Invalid IP address: " + ip);
            }
        } catch (ValidationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ValidationException("Invalid IP address: " + ip);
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
