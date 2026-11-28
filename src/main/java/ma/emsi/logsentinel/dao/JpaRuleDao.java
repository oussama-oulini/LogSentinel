package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.persistence.JpaPersistence;

import java.time.Instant;
import java.util.List;

public class JpaRuleDao extends AbstractJpaDao<DetectionRule, Long> implements RuleDao {
    public JpaRuleDao(JpaPersistence persistence) {
        super(persistence, DetectionRule.class);
    }

    @Override
    public List<DetectionRule> findEnabled() {
        return persistence.withEntityManager(entityManager ->
                entityManager.createQuery(
                                "select rule from DetectionRule rule where rule.enabled = true",
                                DetectionRule.class)
                        .getResultList());
    }

    @Override
    public DetectionRule save(DetectionRule rule) {
        if (rule.getId() == null && rule.getCreatedAt() == null) {
            rule.setCreatedAt(Instant.now());
        }
        return super.save(rule);
    }
}
