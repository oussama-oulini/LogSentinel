package ma.emsi.logsentinel.service;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import ma.emsi.logsentinel.dao.EventDao;
import ma.emsi.logsentinel.dao.LogDao;
import ma.emsi.logsentinel.dao.RuleDao;
import ma.emsi.logsentinel.detection.DetectionContext;
import ma.emsi.logsentinel.detection.RuleEvaluatorRegistry;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import ma.emsi.logsentinel.util.Validator;

public class DetectionEngine {
    private final RuleDao ruleDao;
    private final EventDao eventDao;
    private final RuleEvaluatorRegistry evaluators;
    private final IncidentService incidentService;
    private final TransactionRunner transactions;
    private final DetectionContext context;

    public DetectionEngine(
            RuleDao ruleDao,
            LogDao logDao,
            EventDao eventDao,
            RuleEvaluatorRegistry evaluators,
            IncidentService incidentService,
            TransactionRunner transactions) {
        this.ruleDao = ruleDao;
        this.eventDao = eventDao;
        this.evaluators = evaluators;
        this.incidentService = incidentService;
        this.transactions = transactions;
        this.context = logDao::countFailedLoginsPerIp;
    }

    /**
     * Evaluates every enabled rule against a stored log. Each triggered rule creates a security
     * event and opens or updates an incident; all of it is committed together or not at all.
     */
    public List<SecurityEvent> evaluate(SecurityLog log) {
        Validator.requireNonNull(log, "Security log");
        if (log.getId() == null) {
            throw new IllegalArgumentException("Only stored security logs can be evaluated");
        }
        return transactions.inTransaction(
                () ->
                        ruleDao.findEnabled().stream()
                                .filter(rule -> triggers(rule, log))
                                .map(rule -> createEvent(rule, log))
                                .toList());
    }

    private boolean triggers(DetectionRule rule, SecurityLog log) {
        return evaluators
                .forType(rule.getType())
                .map(evaluator -> evaluator.matches(rule, log, context))
                .orElse(false);
    }

    private SecurityEvent createEvent(DetectionRule rule, SecurityLog log) {
        SecurityEvent event = new SecurityEvent();
        event.setRule(rule);
        event.setSourceIp(log.getSourceIp());
        event.setSeverity(rule.getSeverity());
        event.setDetectedAt(Instant.now());
        event.setDescription("Detection rule triggered: " + rule.getName());
        Set<SecurityLog> evidence = new LinkedHashSet<>();
        evidence.add(log);
        event.setEvidenceLogs(evidence);
        eventDao.save(event);
        incidentService.handleEvent(event);
        return event;
    }
}
