package ma.emsi.logsentinel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.InvestigationNote;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {
    @Mock private NoteDao noteDao;
    @Mock private IncidentDao incidentDao;

    private NoteService service;
    private AppUser owner;
    private AppUser admin;
    private Incident incident;

    @BeforeEach
    void setup() {
        service = new NoteService(noteDao, incidentDao);
        owner = TestData.user(RoleName.ANALYST, 2L);
        admin = TestData.user(RoleName.ADMIN, 1L);
        incident = new Incident();
        incident.setId(10L);
        incident.setStatus(IncidentStatus.IN_PROGRESS);
        incident.setSeverity(Severity.MEDIUM);
        incident.setAssignedAnalyst(owner);
    }

    @Test
    void addsTrimmedNote() {
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));
        when(noteDao.save(any(InvestigationNote.class))).thenAnswer(call -> call.getArgument(0));

        InvestigationNote note = service.add(owner, 10L, "  Blocked the IP at the firewall  ");

        assertEquals("Blocked the IP at the firewall", note.getContent());
        assertEquals(owner, note.getAuthor());
    }

    @Test
    void rejectsBlankNote() {
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        ValidationException error =
                assertThrows(ValidationException.class, () -> service.add(owner, 10L, "   "));

        assertTrue(error.getFieldErrors().containsKey("content"));
        verify(noteDao, never()).save(any());
    }

    @Test
    void letsAuthorOrAdminDeleteButNotAnotherAnalyst() {
        InvestigationNote note = note(admin);
        when(noteDao.findById(5L)).thenReturn(Optional.of(note));
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(ForbiddenException.class, () -> service.delete(owner, 5L));
        service.delete(admin, 5L);
        verify(noteDao).delete(5L);
    }

    @Test
    void freezesNotesOfResolvedIncident() {
        incident.setStatus(IncidentStatus.RESOLVED);
        incident.setResolvedAt(Instant.now());
        when(noteDao.findById(5L)).thenReturn(Optional.of(note(owner)));
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(BusinessRuleException.class, () -> service.delete(owner, 5L));
        assertThrows(BusinessRuleException.class, () -> service.edit(owner, 5L, "late edit"));
    }

    @Test
    void hidesNotesFromOtherAnalysts() {
        when(incidentDao.findById(10L)).thenReturn(Optional.of(incident));

        assertThrows(
                ForbiddenException.class,
                () -> service.listByIncident(TestData.user(RoleName.ANALYST, 3L), 10L));
    }

    private InvestigationNote note(AppUser author) {
        InvestigationNote note = new InvestigationNote();
        note.setId(5L);
        note.setIncident(incident);
        note.setAuthor(author);
        note.setContent("note");
        note.setCreatedAt(Instant.now());
        note.setUpdatedAt(Instant.now());
        return note;
    }
}
