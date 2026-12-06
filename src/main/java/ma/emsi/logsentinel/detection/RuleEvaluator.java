package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityLog;

@FunctionalInterface
public interface RuleEvaluator {
    /**
     * Tells whether {@code log} triggers {@code rule}. The log is already stored, so it is included
     * in the counts that {@code context} returns.
     */
    boolean matches(DetectionRule rule, SecurityLog log, DetectionContext context);
}
