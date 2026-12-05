package ma.emsi.logsentinel.detection;

import java.time.Instant;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;

public class ThresholdCountEvaluator implements RuleEvaluator {
    @Override
    public boolean matches(DetectionRule rule, SecurityLog log, DetectionContext context) {
        if (log.getType() != LogType.LOGIN_FAILED
                || log.getSourceIp() == null
                || log.getOccurredAt() == null) {
            return false;
        }
        Instant to = log.getOccurredAt();
        Instant from = to.minusSeconds(rule.getTimeWindowMinutes() * 60L);
        return context.countFailedLoginsPerIp(log.getSourceIp(), from, to) >= rule.getThreshold();
    }
}
