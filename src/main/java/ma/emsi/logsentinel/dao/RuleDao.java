package ma.emsi.logsentinel.dao;

import java.util.List;
import ma.emsi.logsentinel.model.DetectionRule;

public interface RuleDao extends GenericDao<DetectionRule, Long> {
    List<DetectionRule> findEnabled();

    /** True when security events or incidents point to the rule, so deleting it would lose them. */
    boolean isReferenced(Long ruleId);
}
