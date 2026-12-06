package ma.emsi.logsentinel.parser;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;

public class SshAuthLogParser implements LogLineParser {
    private static final int MAX_USERNAME = 120;
    private static final Pattern FAILED =
            Pattern.compile(
                    ".*Failed (?:password|publickey) for (?:invalid user )?(\\S+) from ([0-9.:a-fA-F]+).*");
    private static final Pattern ACCEPTED =
            Pattern.compile(".*Accepted (?:password|publickey) for (\\S+) from ([0-9.:a-fA-F]+).*");

    private final Clock clock;

    public SshAuthLogParser() {
        this(Clock.systemDefaultZone());
    }

    /** The clock's zone is used for syslog dates, which carry no zone of their own. */
    public SshAuthLogParser(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Optional<SecurityLog> parse(String line) {
        if (line == null) {
            return Optional.empty();
        }
        Matcher failed = FAILED.matcher(line);
        if (failed.matches()) {
            return Optional.of(
                    create(
                            line,
                            LogType.LOGIN_FAILED,
                            failed.group(2),
                            failed.group(1),
                            Severity.MEDIUM));
        }
        Matcher accepted = ACCEPTED.matcher(line);
        if (accepted.matches()) {
            return Optional.of(
                    create(
                            line,
                            LogType.LOGIN_SUCCESS,
                            accepted.group(2),
                            accepted.group(1),
                            Severity.LOW));
        }
        return Optional.empty();
    }

    private SecurityLog create(
            String line, LogType type, String ip, String username, Severity severity) {
        SecurityLog log = new SecurityLog();
        log.setType(type);
        log.setSeverity(severity);
        log.setSourceIp(ip);
        log.setRawLine(line);
        log.setSource("SSH");
        // Usernames come from untrusted input; keep them within the column size.
        log.setUsername(
                username.length() > MAX_USERNAME ? username.substring(0, MAX_USERNAME) : username);
        log.setDescription(
                type == LogType.LOGIN_FAILED
                        ? "Failed SSH authentication"
                        : "Successful SSH authentication");
        Instant importedAt = clock.instant();
        log.setOccurredAt(LogTimestamps.syslog(line, clock).orElse(importedAt));
        log.setImportedAt(importedAt);
        return log;
    }
}
