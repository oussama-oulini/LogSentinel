package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityLog;

import java.util.List;

@FunctionalInterface
public interface RuleEvaluator {
    boolean matches(DetectionRule rule, SecurityLog log, List<SecurityLog> evidence);
}
