package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.RuleDao;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

import java.time.Instant;

public class RuleService {
    private final RuleDao ruleDao;

    public RuleService(RuleDao ruleDao) {
        this.ruleDao = ruleDao;
    }

    public DetectionRule create(AppUser admin, DetectionRule rule) {
        PermissionChecker.requireAdmin(admin);
        validate(rule);
        rule.setCreatedAt(Instant.now());
        return ruleDao.save(rule);
    }

    public DetectionRule update(AppUser admin, DetectionRule rule) {
        PermissionChecker.requireAdmin(admin);
        validate(rule);
        ruleDao.findById(rule.getId())
                .orElseThrow(() -> new NotFoundException("Detection rule not found"));
        return ruleDao.save(rule);
    }

    public DetectionRule setEnabled(AppUser admin, Long ruleId, boolean enabled) {
        PermissionChecker.requireAdmin(admin);
        DetectionRule rule = ruleDao.findById(ruleId)
                .orElseThrow(() -> new NotFoundException("Detection rule not found"));
        rule.setEnabled(enabled);
        return ruleDao.save(rule);
    }

    public void delete(AppUser admin, Long ruleId) {
        PermissionChecker.requireAdmin(admin);
        ruleDao.findById(ruleId)
                .orElseThrow(() -> new NotFoundException("Detection rule not found"));
        ruleDao.delete(ruleId);
    }

    private void validate(DetectionRule rule) {
        Validator.requireNonNull(rule, "Detection rule");
        Validator.requireNotBlank(rule.getName(), "Rule name");
        Validator.requireEnum(rule.getType(), "Rule type");
        Validator.requireEnum(rule.getSeverity(), "Severity");
        Validator.requirePositive(rule.getThreshold(), "Threshold");
        Validator.requirePositive(rule.getTimeWindowMinutes(), "Time window");
        if (rule.getType() == RuleType.BLOCKED_IP
                || rule.getType() == RuleType.SENSITIVE_URL) {
            Validator.requireNotBlank(rule.getPattern(), "Rule pattern");
        }
    }
}
