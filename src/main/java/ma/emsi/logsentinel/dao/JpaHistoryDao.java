package ma.emsi.logsentinel.dao;

import jakarta.persistence.EntityManager;
import java.util.List;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentHistory;
import ma.emsi.logsentinel.persistence.JpaPersistence;

public class JpaHistoryDao extends AbstractJpaDao<IncidentHistory, Long> implements HistoryDao {
    public JpaHistoryDao(JpaPersistence persistence) {
        super(persistence, IncidentHistory.class);
    }

    @Override
    public IncidentHistory save(IncidentHistory history) {
        if (history.getId() != null) {
            throw new UnsupportedOperationException("Incident history is immutable");
        }
        return persistence.inTransaction(
                () ->
                        persistence.withEntityManager(
                                entityManager -> saveHistory(entityManager, history)));
    }

    @Override
    public List<IncidentHistory> findByIncident(Long incidentId) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select history from IncidentHistory history"
                                                + " where history.incident.id = :incidentId"
                                                + " order by history.changedAt, history.id",
                                        IncidentHistory.class)
                                .setParameter("incidentId", incidentId)
                                .getResultList());
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("Incident history is immutable");
    }

    private IncidentHistory saveHistory(EntityManager entityManager, IncidentHistory history) {
        if (history.getIncident() == null || history.getIncident().getId() == null) {
            throw new IllegalArgumentException(
                    "Incident history must reference a persisted incident");
        }
        history.setIncident(
                entityManager.getReference(Incident.class, history.getIncident().getId()));
        entityManager.persist(history);
        return history;
    }
}
