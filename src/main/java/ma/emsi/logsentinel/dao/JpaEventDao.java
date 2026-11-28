package ma.emsi.logsentinel.dao;

import jakarta.persistence.EntityManager;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.persistence.JpaPersistence;

import java.util.LinkedHashSet;

public class JpaEventDao extends AbstractJpaDao<SecurityEvent, Long> implements EventDao {
    public JpaEventDao(JpaPersistence persistence) {
        super(persistence, SecurityEvent.class);
    }

    @Override
    public SecurityEvent save(SecurityEvent event) {
        if (event.getId() != null) {
            throw new UnsupportedOperationException("Security events are immutable");
        }
        return persistence.inTransaction(() ->
                persistence.withEntityManager(entityManager -> saveEvent(entityManager, event)));
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("Security events are immutable");
    }

    private SecurityEvent saveEvent(EntityManager entityManager, SecurityEvent event) {
        if (event.getRule() == null || event.getRule().getId() == null) {
            throw new IllegalArgumentException("A security event must reference a persisted rule");
        }
        event.setRule(entityManager.getReference(DetectionRule.class, event.getRule().getId()));
        if (event.getIncident() != null && event.getIncident().getId() != null) {
            event.setIncident(entityManager.getReference(
                    Incident.class, event.getIncident().getId()));
        }
        LinkedHashSet<SecurityLog> managedLogs = new LinkedHashSet<>();
        for (SecurityLog log : event.getEvidenceLogs()) {
            if (log.getId() == null) {
                throw new IllegalArgumentException(
                        "Security event evidence must reference persisted logs");
            }
            managedLogs.add(entityManager.getReference(SecurityLog.class, log.getId()));
        }
        event.setEvidenceLogs(managedLogs);
        entityManager.persist(event);
        return event;
    }
}
