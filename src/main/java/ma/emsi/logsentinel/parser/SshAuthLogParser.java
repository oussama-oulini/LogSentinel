package ma.emsi.logsentinel.parser;

import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;

import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SshAuthLogParser implements LogLineParser {
    private static final Pattern FAILED = Pattern.compile(
            ".*Failed (?:password|publickey) for (?:invalid user )?(\\S+) from ([0-9.:a-fA-F]+).*");
    private static final Pattern ACCEPTED = Pattern.compile(
            ".*Accepted (?:password|publickey) for (\\S+) from ([0-9.:a-fA-F]+).*");

    @Override
    public Optional<SecurityLog> parse(String line) {
        if (line == null) {
            return Optional.empty();
        }
        Matcher failed = FAILED.matcher(line);
        if (failed.matches()) {
            return Optional.of(create(line, LogType.LOGIN_FAILED, failed.group(2),
                    failed.group(1), Severity.MEDIUM));
        }
        Matcher accepted = ACCEPTED.matcher(line);
        if (accepted.matches()) {
            return Optional.of(create(line, LogType.LOGIN_SUCCESS, accepted.group(2),
                    accepted.group(1), Severity.LOW));
        }
        return Optional.empty();
    }

    private SecurityLog create(String line, LogType type, String ip,
                               String username, Severity severity) {
        SecurityLog log = new SecurityLog();
        log.setType(type);
        log.setSeverity(severity);
        log.setSourceIp(ip);
        log.setRawLine(line);
        log.setSource("SSH");
        log.setUsername(username);
        log.setDescription(type == LogType.LOGIN_FAILED
                ? "Failed SSH authentication" : "Successful SSH authentication");
        log.setOccurredAt(Instant.now());
        log.setImportedAt(Instant.now());
        return log;
    }
}
