package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityLog;

import java.util.List;

public class BlockedIpEvaluator implements RuleEvaluator {
    @Override
    public boolean matches(DetectionRule rule, SecurityLog log, List<SecurityLog> evidence) {
        return rule.getPattern() != null
                && rule.getPattern().equalsIgnoreCase(log.getSourceIp());
    }
}
