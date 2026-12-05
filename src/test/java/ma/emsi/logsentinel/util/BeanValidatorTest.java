package ma.emsi.logsentinel.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.service.dto.UserForm;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.Test;

class BeanValidatorTest {
    @Test
    void reportsEveryInvalidFieldOfAUser() {
        var user = TestData.user(RoleName.ANALYST, 1L);
        user.setUsername("a b");
        user.setEmail("not-an-email");

        ValidationException error =
                assertThrows(ValidationException.class, () -> BeanValidator.validate(user));

        assertTrue(error.getFieldErrors().containsKey("username"));
        assertTrue(error.getFieldErrors().containsKey("email"));
        assertTrue(error.getMessage().startsWith("Invalid input: "));
    }

    @Test
    void requiresPatternForBlockedIpRules() {
        DetectionRule rule = rule(RuleType.BLOCKED_IP);

        ValidationException error =
                assertThrows(ValidationException.class, () -> BeanValidator.validate(rule));

        assertEquals(
                java.util.List.of("pattern is required for BLOCKED_IP and SENSITIVE_URL rules"),
                error.getFieldErrors().get("patternPresentWhenRequired"));
        rule.setPattern("203.0.113.7");
        assertDoesNotThrow(() -> BeanValidator.validate(rule));
    }

    @Test
    void rejectsOutOfRangeThresholds() {
        DetectionRule rule = rule(RuleType.THRESHOLD_COUNT);
        rule.setThreshold(0);
        rule.setTimeWindowMinutes(20_000);

        ValidationException error =
                assertThrows(ValidationException.class, () -> BeanValidator.validate(rule));

        assertTrue(error.getFieldErrors().containsKey("threshold"));
        assertTrue(error.getFieldErrors().containsKey("timeWindowMinutes"));
    }

    @Test
    void checksIncidentStatusConsistency() {
        Incident incident = new Incident();
        incident.setTitle("Brute force");
        incident.setSeverity(Severity.HIGH);
        incident.setStatus(IncidentStatus.UNDER_REVIEW);
        incident.setCreatedAt(Instant.now());

        ValidationException error =
                assertThrows(ValidationException.class, () -> BeanValidator.validate(incident));

        assertTrue(error.getFieldErrors().containsKey("reviewReservedForCritical"));
        incident.setStatus(IncidentStatus.RESOLVED);
        error = assertThrows(ValidationException.class, () -> BeanValidator.validate(incident));
        assertTrue(error.getFieldErrors().containsKey("resolutionDateConsistent"));
    }

    @Test
    void requiresPasswordOnlyOnCreation() {
        UserForm form = new UserForm("alice", "alice@example.test", null, RoleName.ANALYST);

        assertDoesNotThrow(() -> BeanValidator.validate(form));
        assertThrows(
                ValidationException.class,
                () -> BeanValidator.validate(form, ValidationGroups.OnCreate.class));
        form.setPassword("short");
        assertThrows(ValidationException.class, () -> BeanValidator.validate(form));
    }

    private static DetectionRule rule(RuleType type) {
        DetectionRule rule = new DetectionRule();
        rule.setName("rule");
        rule.setType(type);
        rule.setSeverity(Severity.HIGH);
        rule.setThreshold(5);
        rule.setTimeWindowMinutes(10);
        rule.setCreatedAt(Instant.now());
        return rule;
    }
}
