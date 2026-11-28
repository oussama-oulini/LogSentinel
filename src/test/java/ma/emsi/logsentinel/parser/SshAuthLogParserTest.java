package ma.emsi.logsentinel.parser;

import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SshAuthLogParserTest {
    private final SshAuthLogParser parser = new SshAuthLogParser();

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
}
