package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.DetectionRule;

import java.util.List;

public interface RuleDao extends GenericDao<DetectionRule, Long> {
    List<DetectionRule> findEnabled();
}
