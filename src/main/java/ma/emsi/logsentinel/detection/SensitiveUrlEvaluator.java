package ma.emsi.logsentinel.detection;

import java.util.Locale;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityLog;

public class SensitiveUrlEvaluator implements RuleEvaluator {
    @Override
    public boolean matches(DetectionRule rule, SecurityLog log, DetectionContext context) {
        return rule.getPattern() != null
                && log.getDescription() != null
                && log.getDescription()
                        .toLowerCase(Locale.ROOT)
                        .contains(rule.getPattern().toLowerCase(Locale.ROOT));
    }
}
