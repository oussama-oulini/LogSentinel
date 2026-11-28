package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.model.SecurityLog;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThresholdCountEvaluatorTest {
    private final ThresholdCountEvaluator evaluator = new ThresholdCountEvaluator();

    @Test
    void detectsConfiguredFailedLoginThreshold() {
        DetectionRule rule = rule(3);
        SecurityLog latest = failed("192.168.1.20", Instant.now());
        List<SecurityLog> evidence = new ArrayList<>();
        evidence.add(failed("192.168.1.20", latest.getOccurredAt().minusSeconds(120)));
        evidence.add(failed("192.168.1.20", latest.getOccurredAt().minusSeconds(60)));
        evidence.add(latest);

        assertTrue(evaluator.matches(rule, latest, evidence));
    }

    @Test
    void doesNotDetectBelowThreshold() {
        DetectionRule rule = rule(3);
        SecurityLog latest = failed("192.168.1.21", Instant.now());
        List<SecurityLog> evidence = List.of(
                failed("192.168.1.21", latest.getOccurredAt().minusSeconds(60)),
                latest);

        assertFalse(evaluator.matches(rule, latest, evidence));
    }

    private DetectionRule rule(int threshold) {
        DetectionRule rule = new DetectionRule();
        rule.setType(RuleType.THRESHOLD_COUNT);
        rule.setThreshold(threshold);
        rule.setTimeWindowMinutes(10);
        return rule;
    }

    private SecurityLog failed(String ip, Instant occurredAt) {
        SecurityLog log = new SecurityLog();
        log.setType(LogType.LOGIN_FAILED);
        log.setSourceIp(ip);
        log.setOccurredAt(occurredAt);
        return log;
    }
}
