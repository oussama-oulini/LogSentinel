package ma.emsi.logsentinel.service;

import java.time.Instant;
import java.util.List;
import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.InvestigationNote;
import ma.emsi.logsentinel.util.BeanValidator;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

/**
 * Investigation notes of an incident. The assigned analyst and administrators may read and add
 * notes; only the author or an administrator may change or delete one; all become read-only once
 * the incident is resolved.
 */
public class NoteService {
    private final NoteDao noteDao;
    private final IncidentDao incidentDao;

    public NoteService(NoteDao noteDao, IncidentDao incidentDao) {
        this.noteDao = noteDao;
        this.incidentDao = incidentDao;
    }

    public List<InvestigationNote> listByIncident(AppUser user, Long incidentId) {
        Incident incident = requireIncident(incidentId);
        PermissionChecker.requireOwnerOrAdmin(user, incident);
        return noteDao.findByIncident(incidentId);
    }

    public InvestigationNote add(AppUser author, Long incidentId, String content) {
        PermissionChecker.requireUser(author);
        Incident incident = requireIncident(incidentId);
        PermissionChecker.requireOwnerOrAdmin(author, incident);
        requireEditable(incident);
        Instant now = Instant.now();
        InvestigationNote note = new InvestigationNote();
        note.setIncident(incident);
        note.setAuthor(author);
        note.setContent(normalize(content));
        note.setCreatedAt(now);
        note.setUpdatedAt(now);
        BeanValidator.validate(note);
        return noteDao.save(note);
    }

    public InvestigationNote edit(AppUser editor, Long noteId, String content) {
        InvestigationNote note = requireWritableNote(editor, noteId);
        note.setContent(normalize(content));
        note.setUpdatedAt(Instant.now());
        BeanValidator.validate(note);
        return noteDao.save(note);
    }

    public void delete(AppUser editor, Long noteId) {
        requireWritableNote(editor, noteId);
        noteDao.delete(noteId);
    }

    private InvestigationNote requireWritableNote(AppUser editor, Long noteId) {
        PermissionChecker.requireUser(editor);
        Validator.requirePositive(noteId == null ? 0 : noteId, "Note id");
        InvestigationNote note =
                noteDao.findById(noteId)
                        .orElseThrow(() -> new NotFoundException("Investigation note not found"));
        Incident incident = requireIncident(note.getIncident().getId());
        PermissionChecker.requireOwnerOrAdmin(editor, incident);
        requireEditable(incident);
        boolean author =
                note.getAuthor() != null && note.getAuthor().getId().equals(editor.getId());
        if (!editor.isAdmin() && !author) {
            throw new ForbiddenException(
                    "Only the note author or an administrator can change this note");
        }
        return note;
    }

    private static void requireEditable(Incident incident) {
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new BusinessRuleException("Notes are read-only after incident resolution");
        }
    }

    private static String normalize(String content) {
        return content == null ? null : content.strip();
    }

    private Incident requireIncident(Long incidentId) {
        Validator.requirePositive(incidentId == null ? 0 : incidentId, "Incident id");
        return incidentDao
                .findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incident not found"));
    }
}
