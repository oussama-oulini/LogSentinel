package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.EventDao;
import ma.emsi.logsentinel.dao.LogDao;
import ma.emsi.logsentinel.dao.RuleDao;
import ma.emsi.logsentinel.detection.RuleEvaluatorRegistry;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class DetectionEngine {
    private final RuleDao ruleDao;
    private final LogDao logDao;
    private final EventDao eventDao;
    private final RuleEvaluatorRegistry evaluators;
    private final IncidentService incidentService;

    public DetectionEngine(RuleDao ruleDao, LogDao logDao, EventDao eventDao,
                           RuleEvaluatorRegistry evaluators, IncidentService incidentService) {
        this.ruleDao = ruleDao;
        this.logDao = logDao;
        this.eventDao = eventDao;
        this.evaluators = evaluators;
        this.incidentService = incidentService;
    }

    public List<SecurityEvent> evaluate(SecurityLog log) {
        List<SecurityLog> evidenceLogs = logDao.findAll();
        if (log.getId() != null && evidenceLogs.stream().noneMatch(item ->
                item.getId().equals(log.getId()))) {
            evidenceLogs = java.util.stream.Stream.concat(
                    evidenceLogs.stream(), java.util.stream.Stream.of(log))
                    .toList();
        }
        List<SecurityLog> evidence = evidenceLogs;
        return ruleDao.findEnabled().stream()
                .filter(rule -> evaluators.forType(rule.getType())
                        .map(evaluator -> evaluator.matches(rule, log, evidence))
                        .orElse(false))
                .map(rule -> createEvent(rule, log))
                .toList();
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
