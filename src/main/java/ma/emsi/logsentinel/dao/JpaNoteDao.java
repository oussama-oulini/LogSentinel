package ma.emsi.logsentinel.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.InvestigationNote;
import ma.emsi.logsentinel.persistence.JpaPersistence;

import java.time.Instant;
import java.util.List;

public class JpaNoteDao extends AbstractJpaDao<InvestigationNote, Long> implements NoteDao {
    public JpaNoteDao(JpaPersistence persistence) {
        super(persistence, InvestigationNote.class);
    }

    @Override
    public List<InvestigationNote> findByIncident(Long incidentId) {
        return persistence.withEntityManager(entityManager ->
                entityManager.createQuery(
                                "select note from InvestigationNote note "
                                        + "join fetch note.incident "
                                        + "join fetch note.author "
                                        + "where note.incident.id = :incidentId",
                                InvestigationNote.class)
                        .setParameter("incidentId", incidentId)
                        .getResultList());
    }

    @Override
    public boolean existsForIncident(Long incidentId) {
        return persistence.withEntityManager(entityManager ->
                entityManager.createQuery(
                                "select count(note) from InvestigationNote note "
                                        + "where note.incident.id = :incidentId",
                                Long.class)
                        .setParameter("incidentId", incidentId)
                        .getSingleResult() > 0);
    }

    @Override
    public InvestigationNote save(InvestigationNote note) {
        return persistence.inTransaction(() ->
                persistence.withEntityManager(entityManager -> saveNote(entityManager, note)));
    }

    private InvestigationNote saveNote(EntityManager entityManager, InvestigationNote note) {
        Instant now = Instant.now();
        if (note.getId() == null) {
            if (note.getCreatedAt() == null) {
                note.setCreatedAt(now);
            }
            note.setUpdatedAt(now);
        } else {
            note.setUpdatedAt(now);
        }
        if (note.getIncident() != null && note.getIncident().getId() != null) {
            note.setIncident(entityManager.getReference(
                    Incident.class, note.getIncident().getId()));
        }
        if (note.getAuthor() != null && note.getAuthor().getId() != null) {
            note.setAuthor(entityManager.getReference(
                    AppUser.class, note.getAuthor().getId()));
        }
        return persistOrMerge(entityManager, note);
    }
}
