package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;

import java.time.Instant;
import java.util.List;

public class ThresholdCountEvaluator implements RuleEvaluator {
    @Override
    public boolean matches(DetectionRule rule, SecurityLog log, List<SecurityLog> evidence) {
        if (log.getType() != LogType.LOGIN_FAILED) {
            return false;
        }
        Instant from = log.getOccurredAt().minusSeconds(rule.getTimeWindowMinutes() * 60L);
        long count = evidence.stream()
                .filter(item -> item.getType() == LogType.LOGIN_FAILED)
                .filter(item -> item.getSourceIp() != null
                        && item.getSourceIp().equals(log.getSourceIp()))
                .filter(item -> !item.getOccurredAt().isBefore(from))
                .filter(item -> !item.getOccurredAt().isAfter(log.getOccurredAt()))
                .count();
        return count >= rule.getThreshold();
    }
}
