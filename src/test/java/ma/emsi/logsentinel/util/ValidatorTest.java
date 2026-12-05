package ma.emsi.logsentinel.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ma.emsi.logsentinel.exception.ValidationException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidatorTest {
    @ParameterizedTest
    @ValueSource(
            strings = {
                "192.168.1.10",
                "0.0.0.0",
                "255.255.255.255",
                "2001:db8::1",
                "::1",
                "fe80::a:b"
            })
    void acceptsIpLiterals(String ip) {
        assertDoesNotThrow(() -> Validator.requireValidIp(ip));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "256.1.1.1",
                "1.2.3",
                "01.2.3.4x",
                "localhost",
                "example.com",
                "2001:db8::g",
                " "
            })
    void rejectsAnythingElseWithoutDnsLookup(String ip) {
        assertThrows(ValidationException.class, () -> Validator.requireValidIp(ip));
    }
}
