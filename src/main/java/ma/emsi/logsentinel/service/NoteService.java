package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.IncidentDao;
import ma.emsi.logsentinel.dao.NoteDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.InvestigationNote;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

import java.time.Instant;

public class NoteService {
    private final NoteDao noteDao;
    private final IncidentDao incidentDao;

    public NoteService(NoteDao noteDao, IncidentDao incidentDao) {
        this.noteDao = noteDao;
        this.incidentDao = incidentDao;
    }

    public InvestigationNote add(AppUser author, Long incidentId, String content) {
        PermissionChecker.requireUser(author);
        Incident incident = requireIncident(incidentId);
        PermissionChecker.requireOwnerOrAdmin(author, incident);
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new BusinessRuleException("Notes are read-only after incident resolution");
        }
        Validator.requireNotBlank(content, "Note content");
        InvestigationNote note = new InvestigationNote();
        note.setIncident(incident);
        note.setAuthor(author);
        note.setContent(content);
        note.setCreatedAt(Instant.now());
        return noteDao.save(note);
    }

    public InvestigationNote edit(AppUser editor, Long noteId, String content) {
        PermissionChecker.requireUser(editor);
        InvestigationNote note = noteDao.findById(noteId)
                .orElseThrow(() -> new NotFoundException("Investigation note not found"));
        Incident incident = requireIncident(note.getIncident().getId());
        PermissionChecker.requireOwnerOrAdmin(editor, incident);
        if (incident.getStatus() == IncidentStatus.RESOLVED) {
            throw new BusinessRuleException("Notes are read-only after incident resolution");
        }
        Validator.requireNotBlank(content, "Note content");
        boolean author = note.getAuthor() != null
                && note.getAuthor().getId().equals(editor.getId());
        if (!editor.isAdmin() && !author) {
            throw new ma.emsi.logsentinel.exception.ForbiddenException(
                    "Only the note author or an administrator can edit this note");
        }
        note.setContent(content);
        note.setUpdatedAt(Instant.now());
        return noteDao.save(note);
    }

    private Incident requireIncident(Long incidentId) {
        return incidentDao.findById(incidentId)
                .orElseThrow(() -> new NotFoundException("Incident not found"));
    }
}
