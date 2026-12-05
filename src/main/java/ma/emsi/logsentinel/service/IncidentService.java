package ma.emsi.logsentinel.service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentHistory;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import ma.emsi.logsentinel.service.dto.IncidentForm;
import ma.emsi.logsentinel.util.BeanValidator;
import ma.emsi.logsentinel.util.HistoryHelper;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.util.Page;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

public class IncidentService {
    private final IncidentDao incidentDao;
    private final UserDao userDao;
    private final NoteDao noteDao;
    private final HistoryHelper historyHelper;
    private final TransactionRunner transactions;

    public IncidentService(
            IncidentDao incidentDao,
            UserDao userDao,
            NoteDao noteDao,
            HistoryHelper historyHelper,
            TransactionRunner transactions) {
        this.incidentDao = incidentDao;
        this.userDao = userDao;
        this.noteDao = noteDao;
        this.historyHelper = historyHelper;
        this.transactions = transactions;
    }

    // ---------------------------------------------------------------- read

    /** Administrators see every incident; analysts only the ones assigned to them. */
    public Page<Incident> search(AppUser user, IncidentFilter filter) {
        PermissionChecker.requireUser(user);
        IncidentFilter criteria = filter == null ? IncidentFilter.all() : filter;
        if (!user.isAdmin()) {
            criteria = criteria.withAnalystId(user.getId());
        }
        return incidentDao.search(criteria);
    }

    /** Upper bound of an export, so one request cannot dump an unbounded table. */
    public static final int MAX_EXPORT_ROWS = 10_000;

    /** Every incident matching the filter that the user may see, for CSV/PDF export. */
    public List<Incident> exportList(AppUser user, IncidentFilter filter) {
        PermissionChecker.requireUser(user);
        IncidentFilter criteria = filter == null ? IncidentFilter.all() : filter;
        if (!user.isAdmin()) {
            criteria = criteria.withAnalystId(user.getId());
        }
        return incidentDao.list(criteria, MAX_EXPORT_ROWS);
    }

    public Incident findById(AppUser user, Long incidentId) {
        Incident incident = requireIncident(incidentId);
        PermissionChecker.requireOwnerOrAdmin(user, incident);
        return incident;
    }

    /** The status and assignment history of an incident the user may see. */
    public List<IncidentHistory> history(AppUser user, Long incidentId) {
        findById(user, incidentId);
        return historyHelper.findByIncident(incidentId);
    }

    // ---------------------------------------------------------------- create

    /** Called by the detection engine: groups the event into an open incident or opens one. */
    public Incident handleEvent(SecurityEvent event) {
        Validator.requireNonNull(event, "Security event");
        Instant windowStart =
                event.getDetectedAt().minusSeconds(event.getRule().getTimeWindowMinutes() * 60L);
        Incident existing =
                incidentDao
                        .findOpenForIpAndRule(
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
        historyHelper.record(
                incident, null, IncidentStatus.OPEN, null, "Incident created automatically");
        return incident;
    }

    /** An administrator reports an incident that no detection rule raised. */
    public Incident createManual(AppUser admin, IncidentForm form) {
        PermissionChecker.requireAdmin(admin);
        validate(form);
        return transactions.inTransaction(
                () -> {
                    Incident incident = new Incident();
                    applyForm(incident, form);
                    incident.setStatus(IncidentStatus.OPEN);
                    incident.setCreatedAt(Instant.now());
                    incident.setAssignedAnalyst(
                            form.getAnalystId() == null
                                    ? autoAssignAnalyst()
                                    : requireActiveAnalyst(form.getAnalystId()));
                    BeanValidator.validate(incident);
                    Incident saved = incidentDao.save(incident);
                    historyHelper.record(
                            saved, null, IncidentStatus.OPEN, admin, "Incident reported manually");
                    return saved;
                });
    }

    // ---------------------------------------------------------------- update

    /** Edits title, description, severity and source IP. Resolved incidents are frozen. */
    public Incident update(AppUser user, Long incidentId, IncidentForm form) {
        validate(form);
        return transactions.inTransaction(
                () -> {
                    Incident incident = requireIncident(incidentId);
                    PermissionChecker.requireOwnerOrAdmin(user, incident);
                    if (incident.getStatus() == IncidentStatus.RESOLVED) {
                        throw new BusinessRuleException("Resolved incidents cannot be edited");
                    }
                    if (incident.getStatus() == IncidentStatus.UNDER_REVIEW
                            && form.getSeverity() != Severity.CRITICAL) {
                        throw new BusinessRuleException(
                                "An incident under review must stay CRITICAL");
                    }
                    Severity previousSeverity = incident.getSeverity();
                    applyForm(incident, form);
                    BeanValidator.validate(incident);
                    Incident saved = incidentDao.save(incident);
                    String comment =
                            previousSeverity == form.getSeverity()
                                    ? "Incident details updated"
                                    : "Severity changed from "
                                            + previousSeverity
                                            + " to "
                                            + form.getSeverity();
                    historyHelper.record(
                            saved, saved.getStatus(), saved.getStatus(), user, comment);
                    return saved;
                });
    }

    public Incident changeStatus(AppUser user, Long incidentId, IncidentStatus newStatus) {
        Validator.requireNonNull(newStatus, "Incident status");
        if (newStatus == IncidentStatus.RESOLVED) {
            // Resolution has its own rules (investigation note, review of CRITICAL incidents).
            return resolve(user, incidentId);
        }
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
            throw new BusinessRuleException(
                    "An incident cannot be resolved without an investigation note");
        }
        if (incident.getSeverity() == Severity.CRITICAL
                && incident.getStatus() != IncidentStatus.UNDER_REVIEW) {
            throw new BusinessRuleException(
                    "CRITICAL incidents must be under review before resolution");
        }
        if (incident.getSeverity() != Severity.CRITICAL
                && incident.getStatus() == IncidentStatus.UNDER_REVIEW) {
            throw new BusinessRuleException("Non-critical incidents cannot use UNDER_REVIEW");
        }
        return transition(user, incident, IncidentStatus.RESOLVED);
    }

    public Incident reassign(AppUser admin, Long incidentId, Long analystId) {
        PermissionChecker.requireAdmin(admin);
        return transactions.inTransaction(
                () -> {
                    Incident incident = requireIncident(incidentId);
                    if (incident.getStatus() == IncidentStatus.RESOLVED) {
                        throw new BusinessRuleException("Resolved incidents cannot be reassigned");
                    }
                    AppUser analyst = requireActiveAnalyst(analystId);
                    incident.setAssignedAnalyst(analyst);
                    Incident saved = incidentDao.save(incident);
                    historyHelper.record(
                            saved,
                            saved.getStatus(),
                            saved.getStatus(),
                            admin,
                            "Reassigned to " + analyst.getUsername());
                    return saved;
                });
    }

    // ---------------------------------------------------------------- delete

    /**
     * Deletes an incident with its notes and history. Its security events stay as detection
     * evidence. Only administrators may delete, and never an incident still being investigated.
     */
    public void delete(AppUser admin, Long incidentId) {
        PermissionChecker.requireAdmin(admin);
        Incident incident = requireIncident(incidentId);
        if (incident.getStatus() == IncidentStatus.IN_PROGRESS
                || incident.getStatus() == IncidentStatus.UNDER_REVIEW) {
            throw new BusinessRuleException(
                    "An incident under investigation cannot be deleted; resolve it first");
        }
        incidentDao.delete(incidentId);
    }

    // ---------------------------------------------------------------- helpers

    private Incident transition(AppUser user, Incident incident, IncidentStatus newStatus) {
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

    private static void validate(IncidentForm form) {
        BeanValidator.validate(form);
        if (form.getSourceIp() != null) {
            Validator.requireValidIp(form.getSourceIp());
        }
    }

    private static void applyForm(Incident incident, IncidentForm form) {
        incident.setTitle(form.getTitle().strip());
        incident.setDescription(form.getDescription());
        incident.setSeverity(form.getSeverity());
        incident.setSourceIp(form.getSourceIp());
    }

    private Incident requireIncident(Long incidentId) {
        Validator.requirePositive(incidentId == null ? 0 : incidentId, "Incident id");
        return incidentDao
                .findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incident not found"));
    }

    private AppUser requireActiveAnalyst(Long analystId) {
        Validator.requirePositive(analystId == null ? 0 : analystId, "Analyst id");
        AppUser analyst =
                userDao.findById(analystId)
                        .orElseThrow(() -> new NotFoundException("Analyst not found"));
        if (!analyst.isActive()
                || analyst.getRole() == null
                || analyst.getRole().getName() != RoleName.ANALYST) {
            throw new BusinessRuleException("Incidents can only be assigned to an active Analyst");
        }
        return analyst;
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
                .min(
                        Comparator.comparingLong(
                                analyst -> incidentDao.countOpenByAnalyst(analyst.getId())))
                .orElseThrow();
    }
}
