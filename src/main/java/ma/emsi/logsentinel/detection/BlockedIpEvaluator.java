package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityLog;

public class BlockedIpEvaluator implements RuleEvaluator {
    @Override
    public boolean matches(DetectionRule rule, SecurityLog log, DetectionContext context) {
        return rule.getPattern() != null && rule.getPattern().equalsIgnoreCase(log.getSourceIp());
    }
}
