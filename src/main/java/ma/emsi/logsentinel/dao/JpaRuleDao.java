package ma.emsi.logsentinel.dao;

import java.time.Instant;
import java.util.List;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.persistence.JpaPersistence;

public class JpaRuleDao extends AbstractJpaDao<DetectionRule, Long> implements RuleDao {
    public JpaRuleDao(JpaPersistence persistence) {
        super(persistence, DetectionRule.class);
    }

    @Override
    public List<DetectionRule> findEnabled() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select rule from DetectionRule rule where rule.enabled = true",
                                        DetectionRule.class)
                                .getResultList());
    }

    @Override
    public boolean isReferenced(Long ruleId) {
        return persistence.withEntityManager(
                entityManager ->
                        count(
                                                entityManager,
                                                "select count(event) from SecurityEvent event"
                                                        + " where event.rule.id = :id",
                                                ruleId)
                                        > 0
                                || count(
                                                entityManager,
                                                "select count(incident) from Incident incident"
                                                        + " where incident.rule.id = :id",
                                                ruleId)
                                        > 0);
    }

    @Override
    public List<DetectionRule> findAll() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select rule from DetectionRule rule order by rule.name",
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
