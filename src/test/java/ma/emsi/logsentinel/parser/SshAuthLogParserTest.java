package ma.emsi.logsentinel.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SshAuthLogParserTest {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private final SshAuthLogParser parser = new SshAuthLogParser(Clock.fixed(NOW, ZoneOffset.UTC));

    @ParameterizedTest
    @CsvSource({
        "Failed password for invalid user admin from 192.168.1.10 port 22 ssh2, LOGIN_FAILED",
        "Accepted password for alice from 10.0.0.5 port 22 ssh2, LOGIN_SUCCESS"
    })
    void parsesSupportedSshLines(String line, LogType expectedType) {
        assertTrue(parser.parse(line).isPresent());
        SecurityLog log = parser.parse(line).orElseThrow();
        assertEquals(expectedType, log.getType());
        assertTrue(log.getSourceIp().matches("[0-9.]+"));
    }

    @Test
    void usesSyslogTimestampInsteadOfImportTime() {
        SecurityLog log =
                parser.parse(
                                "Dec  5 10:15:30 web01 sshd[4242]: Failed password for root"
                                        + " from 203.0.113.7 port 50122 ssh2")
                        .orElseThrow();

        assertEquals(Instant.parse("2026-12-05T10:15:30Z"), log.getOccurredAt());
        assertEquals(NOW, log.getImportedAt());
        assertEquals("root", log.getUsername());
    }

    @Test
    void assignsSyslogDateInTheFutureToPreviousYear() {
        SecurityLog log =
                parser.parse(
                                "Dec 31 23:59:59 web01 sshd[1]: Failed password for root"
                                        + " from 203.0.113.7 port 22 ssh2")
                        .orElseThrow();

        assertEquals(Instant.parse("2025-12-31T23:59:59Z"), log.getOccurredAt());
    }

    @Test
    void readsIsoTimestampWithOffset() {
        SecurityLog log =
                parser.parse(
                                "2026-12-04T08:00:00.250+01:00 web01 sshd[7]: Accepted publickey"
                                        + " for alice from 10.0.0.5 port 22 ssh2")
                        .orElseThrow();

        assertEquals(Instant.parse("2026-12-04T07:00:00.250Z"), log.getOccurredAt());
    }

    @Test
    void fallsBackToImportTimeWithoutTimestamp() {
        SecurityLog log =
                parser.parse("Failed password for bob from 198.51.100.2 port 22 ssh2")
                        .orElseThrow();

        assertEquals(NOW, log.getOccurredAt());
    }
}
