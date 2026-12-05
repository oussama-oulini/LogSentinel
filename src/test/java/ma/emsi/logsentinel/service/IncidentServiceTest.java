package ma.emsi.logsentinel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.service.dto.IncidentForm;
import ma.emsi.logsentinel.support.TestData;
import ma.emsi.logsentinel.util.HistoryHelper;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.util.Page;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {
    @Mock private IncidentDao incidentDao;
    @Mock private UserDao userDao;
    @Mock private NoteDao noteDao;
    @Mock private HistoryHelper historyHelper;

    private IncidentService service;
    private AppUser analystOne;
    private AppUser analystTwo;

    @BeforeEach
    void setup() {
        service =
                new IncidentService(
                        incidentDao,
                        userDao,
                        noteDao,
                        historyHelper,
                        TestData.directTransactions());
        analystOne = user(RoleName.ANALYST, 1L);
        analystTwo = user(RoleName.ANALYST, 2L);
    }

    @Test
    void autoAssignsAnalystWithFewestOpenIncidents() {
        when(userDao.findActiveAnalysts()).thenReturn(List.of(analystOne, analystTwo));
        when(incidentDao.countOpenByAnalyst(1L)).thenReturn(4L);
        when(incidentDao.countOpenByAnalyst(2L)).thenReturn(1L);
        when(incidentDao.findOpenForIpAndRule(any(), anyLong(), any()))
                .thenReturn(Optional.empty());
        when(incidentDao.save(any(Incident.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Incident incident = service.handleEvent(event());

        assertEquals(2L, incident.getAssignedAnalyst().getId());
    }

    @Test
    void groupsEventWithExistingOpenIncident() {
        Incident existing = new Incident();
        existing.setId(10L);
        existing.setSeverity(Severity.MEDIUM);
        existing.setStatus(IncidentStatus.OPEN);
        existing.setSourceIp("10.0.0.8");
        existing.setRule(rule());
        when(incidentDao.findOpenForIpAndRule(any(), anyLong(), any()))
                .thenReturn(Optional.of(existing));
        when(incidentDao.save(existing)).thenReturn(existing);

        Incident result = service.handleEvent(event());

        assertEquals(existing, result);
    }

    @Test
    void refusesResolveWithoutNote() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(noteDao.existsForIncident(10L)).thenReturn(false);

        assertThrows(BusinessRuleException.class, () -> service.resolve(analystOne, 10L));
    }

    @Test
    void refusesAnalystTouchingAnotherAnalystsIncident() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(
                ForbiddenException.class,
                () -> service.changeStatus(analystTwo, 10L, IncidentStatus.RESOLVED));
    }

    @Test
    void refusesResolveThroughChangeStatusWithoutNote() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(noteDao.existsForIncident(10L)).thenReturn(false);

        assertThrows(
                BusinessRuleException.class,
                () -> service.changeStatus(analystOne, 10L, IncidentStatus.RESOLVED));
        assertEquals(IncidentStatus.IN_PROGRESS, incident.getStatus());
    }

    @Test
    void refusesResolvingCriticalIncidentThroughChangeStatusWithoutReview() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.CRITICAL);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(noteDao.existsForIncident(10L)).thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () -> service.changeStatus(analystOne, 10L, IncidentStatus.RESOLVED));
        assertEquals(IncidentStatus.IN_PROGRESS, incident.getStatus());
    }

    @Test
    void resolvesThroughChangeStatusWhenRulesAreMet() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(noteDao.existsForIncident(10L)).thenReturn(true);

        Incident result = service.changeStatus(analystOne, 10L, IncidentStatus.RESOLVED);

        assertEquals(IncidentStatus.RESOLVED, result.getStatus());
        assertNotNull(result.getResolvedAt());
    }

    @Test
    void restrictsAnalystSearchToOwnIncidents() {
        Page<Incident> empty = new Page<>(List.of(), 0, 0, 20);
        when(incidentDao.search(any())).thenReturn(empty);

        service.search(analystOne, IncidentFilter.all().withAnalystId(2L));

        verify(incidentDao).search(org.mockito.ArgumentMatchers.argThat(f -> f.analystId() == 1L));
    }

    @Test
    void letsAdminSearchEveryIncident() {
        when(incidentDao.search(any())).thenReturn(new Page<>(List.of(), 0, 0, 20));

        service.search(TestData.user(RoleName.ADMIN, 9L), IncidentFilter.all());

        verify(incidentDao)
                .search(org.mockito.ArgumentMatchers.argThat(f -> f.analystId() == null));
    }

    @Test
    void createsManualIncidentForChosenAnalyst() {
        AppUser admin = TestData.user(RoleName.ADMIN, 9L);
        IncidentForm form =
                new IncidentForm("Phishing report", "User clicked", Severity.HIGH, "2001:db8::7");
        form.setAnalystId(2L);
        when(userDao.findById(2L)).thenReturn(Optional.of(analystTwo));
        when(incidentDao.save(any(Incident.class))).thenAnswer(call -> call.getArgument(0));

        Incident incident = service.createManual(admin, form);

        assertEquals(IncidentStatus.OPEN, incident.getStatus());
        assertEquals(analystTwo, incident.getAssignedAnalyst());
        assertEquals("2001:db8::7", incident.getSourceIp());
        verify(historyHelper)
                .record(
                        eq(incident),
                        eq(null),
                        eq(IncidentStatus.OPEN),
                        eq(admin),
                        eq("Incident reported manually"));
    }

    @Test
    void refusesManualIncidentWithInvalidInput() {
        IncidentForm form = new IncidentForm(" ", null, null, "not-an-ip");

        assertThrows(
                ValidationException.class,
                () -> service.createManual(TestData.user(RoleName.ADMIN, 9L), form));
        form.setTitle("Title");
        form.setSeverity(Severity.LOW);
        assertThrows(
                ValidationException.class,
                () -> service.createManual(TestData.user(RoleName.ADMIN, 9L), form));
        verify(incidentDao, never()).save(any());
    }

    @Test
    void refusesManualCreationByAnalyst() {
        assertThrows(
                ForbiddenException.class,
                () ->
                        service.createManual(
                                analystOne, new IncidentForm("t", null, Severity.LOW, null)));
    }

    @Test
    void updatesDetailsAndRecordsSeverityChange() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        incident.setTitle("Old");
        incident.setCreatedAt(Instant.now());
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(incidentDao.save(incident)).thenReturn(incident);

        Incident updated =
                service.update(
                        analystOne,
                        10L,
                        new IncidentForm("New title", "details", Severity.HIGH, "10.0.0.8"));

        assertEquals("New title", updated.getTitle());
        assertEquals(Severity.HIGH, updated.getSeverity());
        verify(historyHelper)
                .record(
                        incident,
                        IncidentStatus.IN_PROGRESS,
                        IncidentStatus.IN_PROGRESS,
                        analystOne,
                        "Severity changed from MEDIUM to HIGH");
    }

    @Test
    void refusesEditingResolvedIncident() {
        Incident incident = incident(IncidentStatus.RESOLVED, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(
                BusinessRuleException.class,
                () ->
                        service.update(
                                analystOne,
                                10L,
                                new IncidentForm("t", null, Severity.MEDIUM, null)));
    }

    @Test
    void keepsIncidentUnderReviewCritical() {
        Incident incident = incident(IncidentStatus.UNDER_REVIEW, analystOne, Severity.CRITICAL);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(
                BusinessRuleException.class,
                () ->
                        service.update(
                                analystOne, 10L, new IncidentForm("t", null, Severity.HIGH, null)));
    }

    @Test
    void deletesOnlyIncidentsNotUnderInvestigation() {
        AppUser admin = TestData.user(RoleName.ADMIN, 9L);
        Incident active = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(active));

        assertThrows(BusinessRuleException.class, () -> service.delete(admin, 10L));
        assertThrows(ForbiddenException.class, () -> service.delete(analystOne, 10L));
        active.setStatus(IncidentStatus.OPEN);
        service.delete(admin, 10L);
        verify(incidentDao).delete(10L);
    }

    @Test
    void reassignsToActiveAnalystAndRecordsIt() {
        AppUser admin = TestData.user(RoleName.ADMIN, 9L);
        Incident incident = incident(IncidentStatus.OPEN, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(userDao.findById(2L)).thenReturn(Optional.of(analystTwo));
        when(incidentDao.save(incident)).thenReturn(incident);

        service.reassign(admin, 10L, 2L);

        assertEquals(analystTwo, incident.getAssignedAnalyst());
        verify(historyHelper)
                .record(
                        incident,
                        IncidentStatus.OPEN,
                        IncidentStatus.OPEN,
                        admin,
                        "Reassigned to analyst2");
    }

    private SecurityEvent event() {
        SecurityEvent event = new SecurityEvent();
        event.setRule(rule());
        event.setSeverity(Severity.HIGH);
        event.setSourceIp("10.0.0.8");
        event.setDetectedAt(Instant.now());
        event.setDescription("Detection");
        return event;
    }

    private DetectionRule rule() {
        DetectionRule rule = new DetectionRule();
        rule.setId(5L);
        rule.setName("SSH threshold");
        rule.setTimeWindowMinutes(10);
        return rule;
    }

    private Incident incident(IncidentStatus status, AppUser assigned, Severity severity) {
        Incident incident = new Incident();
        incident.setId(10L);
        incident.setStatus(status);
        incident.setAssignedAnalyst(assigned);
        incident.setSeverity(severity);
        incident.setSourceIp("10.0.0.8");
        incident.setRule(rule());
        return incident;
    }

    private AppUser user(RoleName roleName, Long id) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(roleName.name().toLowerCase() + id);
        user.setActive(true);
        Role role = new Role();
        role.setId(roleName == RoleName.ADMIN ? 1L : 2L);
        role.setName(roleName);
        user.setRole(role);
        return user;
    }
}
