package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.util.HistoryHelper;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public class IncidentService {
    private final IncidentDao incidentDao;
    private final UserDao userDao;
    private final NoteDao noteDao;
    private final HistoryHelper historyHelper;

    public IncidentService(IncidentDao incidentDao, UserDao userDao,
                           NoteDao noteDao, HistoryHelper historyHelper) {
        this.incidentDao = incidentDao;
        this.userDao = userDao;
        this.noteDao = noteDao;
        this.historyHelper = historyHelper;
    }

    public Incident handleEvent(SecurityEvent event) {
        Validator.requireNonNull(event, "Security event");
        Instant windowStart = event.getDetectedAt().minusSeconds(
                event.getRule().getTimeWindowMinutes() * 60L);
        Incident existing = incidentDao.findOpenForIpAndRule(
                        event.getSourceIp(), event.getRule().getId(), windowStart)
                .orElse(null);
        if (existing != null) {
            existing.getEvents().add(event);
            event.setIncident(existing);
            if (event.getSeverity().isAtLeast(existing.getSeverity())) {
                existing.setSeverity(event.getSeverity());
            }
            return incidentDao.save(existing);
        }
        Incident incident = newIncident(event);
        incident.setAssignedAnalyst(autoAssignAnalyst());
        incident = incidentDao.save(incident);
        event.setIncident(incident);
        historyHelper.record(incident, null, IncidentStatus.OPEN, null,
                "Incident created automatically");
        return incident;
    }

    public Incident changeStatus(AppUser user, Long incidentId, IncidentStatus newStatus) {
        Incident incident = requireIncident(incidentId);
        PermissionChecker.requireOwnerOrAdmin(user, incident);
        if (incident.getStatus() == IncidentStatus.OPEN
                && newStatus == IncidentStatus.IN_PROGRESS) {
            return transition(user, incident, IncidentStatus.IN_PROGRESS);
        }
        if (newStatus == IncidentStatus.UNDER_REVIEW) {
            if (incident.getSeverity() != Severity.CRITICAL) {
                throw new BusinessRuleException("Only CRITICAL incidents can enter UNDER_REVIEW");
            }
            PermissionChecker.requireAdmin(user);
        }
        return transition(user, incident, newStatus);
    }

    public Incident resolve(AppUser user, Long incidentId) {
        Incident incident = requireIncident(incidentId);
        PermissionChecker.requireOwnerOrAdmin(user, incident);
        if (!noteDao.existsForIncident(incidentId)) {
            throw new BusinessRuleException("An incident cannot be resolved without an investigation note");
        }
        if (incident.getSeverity() == Severity.CRITICAL
                && incident.getStatus() != IncidentStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("CRITICAL incidents must be under review before resolution");
        }
        if (incident.getSeverity() != Severity.CRITICAL
                && incident.getStatus() == IncidentStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("Non-critical incidents cannot use UNDER_REVIEW");
        }
        return transition(user, incident, IncidentStatus.RESOLVED);
    }

    public Incident reassign(AppUser admin, Long incidentId, Long analystId) {
        PermissionChecker.requireAdmin(admin);
        Incident incident = requireIncident(incidentId);
        AppUser analyst = userDao.findById(analystId)
                .orElseThrow(() -> new NotFoundException("Analyst not found"));
        if (!analyst.isActive() || analyst.getRole() == null
                || analyst.getRole().getName() != ma.emsi.logsentinel.model.RoleName.ANALYST) {
            throw new BusinessRuleException("Reassignment requires an active Analyst");
        }
        incident.setAssignedAnalyst(analyst);
        return incidentDao.save(incident);
    }

    private Incident transition(AppUser user, Incident incident,
                                IncidentStatus newStatus) {
        IncidentStatus previous = incident.getStatus();
        if (!previous.canTransitionTo(newStatus, incident.getSeverity())) {
            throw new BusinessRuleException(
                    "Invalid incident transition: " + previous + " to " + newStatus);
        }
        incident.setStatus(newStatus);
        if (newStatus == IncidentStatus.RESOLVED) {
            incident.setResolvedAt(Instant.now());
        }
        incidentDao.save(incident);
        historyHelper.record(incident, previous, newStatus, user, "");
        return incident;
    }

    private Incident requireIncident(Long incidentId) {
        Validator.requirePositive(incidentId == null ? 0 : incidentId, "Incident id");
        return incidentDao.findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incident not found"));
    }

    private Incident newIncident(SecurityEvent event) {
        Incident incident = new Incident();
        incident.setTitle("Security incident: " + event.getRule().getName());
        incident.setDescription(event.getDescription());
        incident.setSeverity(event.getSeverity());
        incident.setStatus(IncidentStatus.OPEN);
        incident.setSourceIp(event.getSourceIp());
        incident.setRule(event.getRule());
        incident.setCreatedAt(Instant.now());
        incident.getEvents().add(event);
        return incident;
    }

    private AppUser autoAssignAnalyst() {
        List<AppUser> analysts = userDao.findActiveAnalysts();
        if (analysts.isEmpty()) {
            throw new BusinessRuleException("No active Analyst is available for assignment");
        }
        return analysts.stream()
                .min(Comparator.comparingLong(analyst ->
                        incidentDao.countOpenByAnalyst(analyst.getId())))
                .orElseThrow();
    }
}
