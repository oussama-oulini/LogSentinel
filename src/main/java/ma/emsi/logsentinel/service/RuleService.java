package ma.emsi.logsentinel.service;

import java.time.Instant;
import java.util.List;
import ma.emsi.logsentinel.dao.RuleDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.util.BeanValidator;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

/** Detection rules: every user can read them, only administrators can change them. */
public class RuleService {
    private final RuleDao ruleDao;

    public RuleService(RuleDao ruleDao) {
        this.ruleDao = ruleDao;
    }

    public List<DetectionRule> findAll(AppUser user) {
        PermissionChecker.requireUser(user);
        return ruleDao.findAll();
    }

    public DetectionRule findById(AppUser user, Long ruleId) {
        PermissionChecker.requireUser(user);
        return requireRule(ruleId);
    }

    public DetectionRule create(AppUser admin, DetectionRule rule) {
        PermissionChecker.requireAdmin(admin);
        Validator.requireNonNull(rule, "Detection rule");
        rule.setId(null);
        rule.setCreatedAt(Instant.now());
        validate(rule);
        return ruleDao.save(rule);
    }

    /** Copies the editable fields of {@code changes} onto the stored rule {@code ruleId}. */
    public DetectionRule update(AppUser admin, Long ruleId, DetectionRule changes) {
        PermissionChecker.requireAdmin(admin);
        Validator.requireNonNull(changes, "Detection rule");
        DetectionRule rule = requireRule(ruleId);
        rule.setName(changes.getName());
        rule.setType(changes.getType());
        rule.setSeverity(changes.getSeverity());
        rule.setThreshold(changes.getThreshold());
        rule.setTimeWindowMinutes(changes.getTimeWindowMinutes());
        rule.setPattern(changes.getPattern());
        rule.setEnabled(changes.isEnabled());
        validate(rule);
        return ruleDao.save(rule);
    }

    public DetectionRule setEnabled(AppUser admin, Long ruleId, boolean enabled) {
        PermissionChecker.requireAdmin(admin);
        DetectionRule rule = requireRule(ruleId);
        rule.setEnabled(enabled);
        return ruleDao.save(rule);
    }

    /** Deletes a rule that never fired; a rule with events or incidents must be disabled. */
    public void delete(AppUser admin, Long ruleId) {
        PermissionChecker.requireAdmin(admin);
        requireRule(ruleId);
        if (ruleDao.isReferenced(ruleId)) {
            throw new BusinessRuleException(
                    "This rule already raised events or incidents; disable it instead");
        }
        ruleDao.delete(ruleId);
    }

    private static void validate(DetectionRule rule) {
        if (rule.getName() != null) {
            rule.setName(rule.getName().strip());
        }
        if (rule.getPattern() != null) {
            rule.setPattern(rule.getPattern().isBlank() ? null : rule.getPattern().strip());
        }
        BeanValidator.validate(rule);
        if (rule.getType() == RuleType.BLOCKED_IP) {
            Validator.requireValidIp(rule.getPattern());
        }
    }

    private DetectionRule requireRule(Long ruleId) {
        Validator.requirePositive(ruleId == null ? 0 : ruleId, "Rule id");
        return ruleDao.findById(ruleId)
                .orElseThrow(() -> new NotFoundException("Detection rule not found"));
    }
}
