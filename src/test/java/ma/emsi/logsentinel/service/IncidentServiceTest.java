package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.util.HistoryHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentServiceTest {
    @Mock
    private IncidentDao incidentDao;
    @Mock
    private UserDao userDao;
    @Mock
    private NoteDao noteDao;
    @Mock
    private HistoryHelper historyHelper;

    private IncidentService service;
    private AppUser analystOne;
    private AppUser analystTwo;

    @BeforeEach
    void setup() {
        service = new IncidentService(incidentDao, userDao, noteDao, historyHelper);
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

        assertThrows(BusinessRuleException.class,
                () -> service.resolve(analystOne, 10L));
    }

    @Test
    void refusesAnalystTouchingAnotherAnalystsIncident() {
        Incident incident = incident(IncidentStatus.IN_PROGRESS, analystOne, Severity.MEDIUM);
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(ForbiddenException.class,
                () -> service.changeStatus(analystTwo, 10L, IncidentStatus.RESOLVED));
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
