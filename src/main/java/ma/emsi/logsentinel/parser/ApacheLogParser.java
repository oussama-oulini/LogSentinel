package ma.emsi.logsentinel.parser;

import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;

import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ApacheLogParser implements LogLineParser {
    private static final Pattern APACHE = Pattern.compile(
            "^([\\d.:a-fA-F]+)\\s+.*?\"(?:GET|POST|PUT|DELETE|HEAD|PATCH)\\s+(\\S+)\\s+[^\\\"]+\"\\s+(\\d{3}).*$");

    @Override
    public Optional<SecurityLog> parse(String line) {
        if (line == null) {
            return Optional.empty();
        }
        Matcher matcher = APACHE.matcher(line);
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int status = Integer.parseInt(matcher.group(3));
        SecurityLog log = new SecurityLog();
        log.setType(status == 403 ? LogType.PERMISSION_DENIED : LogType.HTTP_REQUEST);
        log.setSeverity(status >= 500 ? Severity.HIGH : status == 403 ? Severity.MEDIUM : Severity.LOW);
        log.setSourceIp(matcher.group(1));
        log.setRawLine(line);
        log.setSource("APACHE");
        log.setDescription("HTTP " + status + " request to " + matcher.group(2));
        log.setOccurredAt(Instant.now());
        log.setImportedAt(Instant.now());
        return Optional.of(log);
    }
}
