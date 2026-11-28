package ma.emsi.logsentinel.persistence;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

record DatabaseSettings(String jdbcUrl, String username, String password) {
    static DatabaseSettings fromEnvironment() {
        String username =
                environmentValue("LOGSENTINEL_DB_USER", "POSTGRES_USER", "logsentinel_user");
        String password =
                environmentValue(
                        "LOGSENTINEL_DB_PASSWORD", "POSTGRES_PASSWORD", "logsentinel_pass");
        String databaseUrl = System.getenv("DATABASE_URL");
        if (databaseUrl != null && !databaseUrl.isBlank()) {
            return fromDatabaseUrl(databaseUrl, username, password);
        }

        String jdbcUrl = environmentValue(
                "LOGSENTINEL_DB_URL", null, "jdbc:postgresql://localhost:5432/logsentinel");
        return new DatabaseSettings(jdbcUrl, username, password);
    }

    private static DatabaseSettings fromDatabaseUrl(
            String databaseUrl, String defaultUsername, String defaultPassword) {
        if (databaseUrl.startsWith("jdbc:postgresql:")) {
            return new DatabaseSettings(databaseUrl, defaultUsername, defaultPassword);
        }

        URI uri = URI.create(databaseUrl);
        String scheme = uri.getScheme();
        if (!"postgresql".equalsIgnoreCase(scheme) && !"postgres".equalsIgnoreCase(scheme)) {
            throw new IllegalArgumentException(
                    "DATABASE_URL must use postgresql:// or jdbc:postgresql://");
        }
        if (uri.getHost() == null || uri.getRawPath() == null || uri.getRawPath().length() < 2) {
            throw new IllegalArgumentException(
                    "DATABASE_URL must include a host and database name");
        }

        String username = defaultUsername;
        String password = defaultPassword;
        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo != null) {
            int separator = rawUserInfo.indexOf(':');
            username = decode(separator < 0 ? rawUserInfo : rawUserInfo.substring(0, separator));
            if (separator >= 0) {
                password = decode(rawUserInfo.substring(separator + 1));
            }
        }

        StringBuilder jdbcUrl = new StringBuilder("jdbc:postgresql://")
                .append(
                        uri.getRawAuthority()
                                .substring(
                                        rawUserInfo == null ? 0 : rawUserInfo.length() + 1))
                .append(uri.getRawPath());
        if (uri.getRawQuery() != null) {
            jdbcUrl.append('?').append(uri.getRawQuery());
        }
        return new DatabaseSettings(jdbcUrl.toString(), username, password);
    }

    private static String decode(String value) {
        return URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8);
    }

    private static String environmentValue(String primary, String secondary, String fallback) {
        String value = System.getenv(primary);
        if (value == null || value.isBlank()) {
            value = secondary == null ? null : System.getenv(secondary);
        }
        return value == null || value.isBlank() ? fallback : value;
    }
}
