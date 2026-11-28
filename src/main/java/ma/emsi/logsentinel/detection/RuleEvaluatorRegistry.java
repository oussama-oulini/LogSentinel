package ma.emsi.logsentinel.detection;

import ma.emsi.logsentinel.model.RuleType;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public class RuleEvaluatorRegistry {
    private final Map<RuleType, RuleEvaluator> evaluators = new EnumMap<>(RuleType.class);

    public RuleEvaluatorRegistry() {
        evaluators.put(RuleType.THRESHOLD_COUNT, new ThresholdCountEvaluator());
        evaluators.put(RuleType.BLOCKED_IP, new BlockedIpEvaluator());
        evaluators.put(RuleType.SENSITIVE_URL, new SensitiveUrlEvaluator());
    }

    public Optional<RuleEvaluator> forType(RuleType type) {
        return Optional.ofNullable(evaluators.get(type));
    }
}
