package ma.emsi.logsentinel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import ma.emsi.logsentinel.dao.RuleDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RuleServiceTest {
    @Mock private RuleDao ruleDao;

    private RuleService service;
    private AppUser admin;

    @BeforeEach
    void setup() {
        service = new RuleService(ruleDao);
        admin = TestData.user(RoleName.ADMIN, 1L);
    }

    @Test
    void createsValidRule() {
        when(ruleDao.save(any(DetectionRule.class))).thenAnswer(call -> call.getArgument(0));

        DetectionRule created = service.create(admin, rule(RuleType.BLOCKED_IP, " 203.0.113.7 "));

        assertEquals("203.0.113.7", created.getPattern());
    }

    @Test
    void rejectsBlockedIpRuleWithoutValidIp() {
        assertThrows(
                ValidationException.class,
                () -> service.create(admin, rule(RuleType.BLOCKED_IP, null)));
        assertThrows(
                ValidationException.class,
                () -> service.create(admin, rule(RuleType.BLOCKED_IP, "evil.example")));
        verify(ruleDao, never()).save(any());
    }

    @Test
    void refusesRuleChangesByAnalyst() {
        assertThrows(
                ForbiddenException.class,
                () ->
                        service.create(
                                TestData.user(RoleName.ANALYST, 2L),
                                rule(RuleType.THRESHOLD_COUNT, null)));
    }

    @Test
    void updateKeepsCreationDate() {
        Instant created = Instant.parse("2026-01-01T00:00:00Z");
        DetectionRule stored = rule(RuleType.THRESHOLD_COUNT, null);
        stored.setId(4L);
        stored.setCreatedAt(created);
        when(ruleDao.findById(4L)).thenReturn(Optional.of(stored));
        when(ruleDao.save(stored)).thenReturn(stored);
        DetectionRule changes = rule(RuleType.THRESHOLD_COUNT, null);
        changes.setThreshold(8);

        DetectionRule updated = service.update(admin, 4L, changes);

        assertEquals(8, updated.getThreshold());
        assertEquals(created, updated.getCreatedAt());
    }

    @Test
    void refusesDeletingRuleThatAlreadyFired() {
        DetectionRule stored = rule(RuleType.THRESHOLD_COUNT, null);
        when(ruleDao.findById(4L)).thenReturn(Optional.of(stored));
        when(ruleDao.isReferenced(4L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.delete(admin, 4L));
        verify(ruleDao, never()).delete(any());
    }

    private static DetectionRule rule(RuleType type, String pattern) {
        DetectionRule rule = new DetectionRule();
        rule.setName("SSH brute force");
        rule.setType(type);
        rule.setSeverity(Severity.HIGH);
        rule.setThreshold(5);
        rule.setTimeWindowMinutes(10);
        rule.setPattern(pattern);
        rule.setEnabled(true);
        return rule;
    }
}
