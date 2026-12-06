package ma.emsi.logsentinel.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import org.junit.jupiter.api.Test;

class ApacheLogParserTest {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private final ApacheLogParser parser = new ApacheLogParser(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void parsesCombinedLogLineWithItsOwnTimestamp() {
        SecurityLog log =
                parser.parse(
                                "203.0.113.9 - - [05/Dec/2026:10:15:30 +0100] \"GET /admin HTTP/1.1\""
                                        + " 403 512 \"-\" \"curl/8.0\"")
                        .orElseThrow();

        assertEquals(LogType.PERMISSION_DENIED, log.getType());
        assertEquals(Severity.MEDIUM, log.getSeverity());
        assertEquals("203.0.113.9", log.getSourceIp());
        assertEquals("HTTP 403 request to /admin", log.getDescription());
        assertEquals(Instant.parse("2026-12-05T09:15:30Z"), log.getOccurredAt());
        assertEquals(NOW, log.getImportedAt());
    }

    @Test
    void fallsBackToImportTimeWhenTimestampIsInvalid() {
        SecurityLog log =
                parser.parse("203.0.113.9 - - [not a date] \"GET / HTTP/1.1\" 200 10")
                        .orElseThrow();

        assertEquals(NOW, log.getOccurredAt());
    }

    @Test
    void ignoresUnrelatedLines() {
        assertTrue(parser.parse("garbage").isEmpty());
    }
}
