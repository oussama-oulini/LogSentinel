package ma.emsi.logsentinel.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.persistence.JpaPersistence;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.util.Page;

public class JpaIncidentDao extends AbstractJpaDao<Incident, Long> implements IncidentDao {
    public JpaIncidentDao(JpaPersistence persistence) {
        super(persistence, Incident.class);
    }

    @Override
    public long countOpenByAnalyst(Long analystId) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select count(incident) from Incident incident "
                                                + "where incident.assignedAnalyst.id = :analystId "
                                                + "and incident.status in :statuses",
                                        Long.class)
                                .setParameter("analystId", analystId)
                                .setParameter(
                                        "statuses",
                                        List.of(
                                                IncidentStatus.OPEN,
                                                IncidentStatus.IN_PROGRESS,
                                                IncidentStatus.UNDER_REVIEW))
                                .getSingleResult());
    }

    @Override
    public Optional<Incident> findOpenForIpAndRule(String ipAddress, Long ruleId, Instant from) {
        return persistence.withEntityManager(
                entityManager -> {
                    List<Incident> matches =
                            entityManager
                                    .createQuery(
                                            "select incident from Incident incident "
                                                    + "where incident.sourceIp = :ipAddress "
                                                    + "and incident.rule.id = :ruleId "
                                                    + "and incident.status <> :resolved "
                                                    + "and incident.createdAt >= :from "
                                                    + "order by incident.createdAt desc",
                                            Incident.class)
                                    .setParameter("ipAddress", ipAddress)
                                    .setParameter("ruleId", ruleId)
                                    .setParameter("resolved", IncidentStatus.RESOLVED)
                                    .setParameter("from", from)
                                    .setMaxResults(1)
                                    .getResultList();
                    if (matches.isEmpty()) {
                        return Optional.empty();
                    }
                    Long incidentId = matches.get(0).getId();
                    return entityManager
                            .createQuery(
                                    "select distinct incident from Incident incident "
                                            + "left join fetch incident.events "
                                            + "where incident.id = :incidentId",
                                    Incident.class)
                            .setParameter("incidentId", incidentId)
                            .getResultStream()
                            .findFirst();
                });
    }

    @Override
    public List<Incident> findByAssignedAnalyst(Long analystId) {
        return persistence.withEntityManager(
                entityManager ->
                        incidentQuery(entityManager, "incident.assignedAnalyst.id = :analystId")
                                .setParameter("analystId", analystId)
                                .getResultList());
    }

    @Override
    public Optional<Incident> findById(Long id) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select distinct incident from Incident incident "
                                                + "left join fetch incident.events "
                                                + "where incident.id = :id",
                                        Incident.class)
                                .setParameter("id", id)
                                .getResultStream()
                                .findFirst());
    }

    @Override
    public List<Incident> findAll() {
        return persistence.withEntityManager(
                entityManager -> incidentQuery(entityManager, "1 = 1").getResultList());
    }

    @Override
    public Page<Incident> search(IncidentFilter filter) {
        IncidentFilter criteria = filter == null ? IncidentFilter.all() : filter;
        Where where = where(criteria);
        return persistence.withEntityManager(
                entityManager -> {
                    TypedQuery<Long> count =
                            entityManager.createQuery(
                                    "select count(incident) from Incident incident" + where.jpql(),
                                    Long.class);
                    where.parameters().forEach(count::setParameter);
                    List<Incident> content =
                            listQuery(entityManager, where)
                                    .setFirstResult(criteria.offset())
                                    .setMaxResults(criteria.size())
                                    .getResultList();
                    return new Page<>(
                            content, count.getSingleResult(), criteria.page(), criteria.size());
                });
    }

    @Override
    public List<Incident> list(IncidentFilter filter, int maxResults) {
        Where where = where(filter == null ? IncidentFilter.all() : filter);
        return persistence.withEntityManager(
                entityManager ->
                        listQuery(entityManager, where).setMaxResults(maxResults).getResultList());
    }

    /** A JPQL where clause and the values of its named parameters. */
    private record Where(String jpql, Map<String, Object> parameters) {}

    private static Where where(IncidentFilter criteria) {
        StringBuilder where = new StringBuilder(" where 1 = 1");
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (criteria.status() != null) {
            where.append(" and incident.status = :status");
            parameters.put("status", criteria.status());
        }
        if (criteria.severity() != null) {
            where.append(" and incident.severity = :severity");
            parameters.put("severity", criteria.severity());
        }
        if (criteria.analystId() != null) {
            where.append(" and incident.assignedAnalyst.id = :analystId");
            parameters.put("analystId", criteria.analystId());
        }
        if (criteria.sourceIp() != null) {
            where.append(" and incident.sourceIp = :sourceIp");
            parameters.put("sourceIp", criteria.sourceIp());
        }
        String keyword = LikePatterns.contains(criteria.keyword());
        if (keyword != null) {
            where.append(" and (lower(incident.title) like :keyword escape '!'")
                    .append(" or lower(incident.description) like :keyword escape '!')");
            parameters.put("keyword", keyword);
        }
        if (criteria.from() != null) {
            where.append(" and incident.createdAt >= :from");
            parameters.put("from", criteria.from());
        }
        if (criteria.to() != null) {
            where.append(" and incident.createdAt <= :to");
            parameters.put("to", criteria.to());
        }
        return new Where(where.toString(), parameters);
    }

    private static TypedQuery<Incident> listQuery(EntityManager entityManager, Where where) {
        TypedQuery<Incident> query =
                entityManager.createQuery(
                        "select incident from Incident incident "
                                + "left join fetch incident.assignedAnalyst "
                                + "left join fetch incident.rule"
                                + where.jpql()
                                + " order by incident.createdAt desc, incident.id desc",
                        Incident.class);
        where.parameters().forEach(query::setParameter);
        return query;
    }

    /**
     * Deletes an incident with its notes and history (cascaded by the database). Its security
     * events are kept as detection evidence and simply detached from the incident.
     */
    @Override
    public void delete(Long id) {
        persistence.inTransaction(
                () ->
                        persistence.withEntityManager(
                                entityManager -> {
                                    Incident incident = entityManager.find(Incident.class, id);
                                    if (incident == null) {
                                        return null;
                                    }
                                    entityManager
                                            .createQuery(
                                                    "update SecurityEvent event set event.incident = null "
                                                            + "where event.incident.id = :id")
                                            .setParameter("id", id)
                                            .executeUpdate();
                                    entityManager
                                            .createQuery(
                                                    "delete from InvestigationNote note where note.incident.id = :id")
                                            .setParameter("id", id)
                                            .executeUpdate();
                                    entityManager
                                            .createQuery(
                                                    "delete from IncidentHistory history where history.incident.id = :id")
                                            .setParameter("id", id)
                                            .executeUpdate();
                                    entityManager.remove(incident);
                                    return null;
                                }));
    }

    @Override
    public Incident save(Incident incident) {
        return persistence.inTransaction(
                () ->
                        persistence.withEntityManager(
                                entityManager -> saveWithEvents(entityManager, incident)));
    }

    /**
     * Saves the incident and links its events to it. New events are inserted; events already stored
     * are immutable, so they are only re-pointed at the incident with one bulk update and their
     * lazy collections (evidence logs) are never touched. This lets an incident loaded in an
     * earlier request be saved without reloading its events.
     */
    private Incident saveWithEvents(EntityManager entityManager, Incident incident) {
        if (incident.getAssignedAnalyst() != null) {
            incident.setAssignedAnalyst(
                    entityManager.getReference(
                            AppUser.class, incident.getAssignedAnalyst().getId()));
        }
        if (incident.getRule() != null) {
            incident.setRule(
                    entityManager.getReference(DetectionRule.class, incident.getRule().getId()));
        }
        Incident managedIncident = persistOrMerge(entityManager, incident);
        boolean eventsLoaded =
                entityManager
                        .getEntityManagerFactory()
                        .getPersistenceUnitUtil()
                        .isLoaded(incident, "events");
        if (!eventsLoaded) {
            return managedIncident;
        }
        List<Long> storedEventIds = new ArrayList<>();
        for (SecurityEvent event : incident.getEvents()) {
            event.setIncident(managedIncident);
            if (event.getId() != null) {
                storedEventIds.add(event.getId());
                continue;
            }
            if (event.getRule() != null) {
                event.setRule(
                        entityManager.getReference(DetectionRule.class, event.getRule().getId()));
            }
            LinkedHashSet<SecurityLog> managedLogs = new LinkedHashSet<>();
            for (SecurityLog log : event.getEvidenceLogs()) {
                if (log.getId() != null) {
                    managedLogs.add(entityManager.getReference(SecurityLog.class, log.getId()));
                }
            }
            event.setEvidenceLogs(managedLogs);
            entityManager.persist(event);
        }
        if (!storedEventIds.isEmpty()) {
            entityManager
                    .createQuery(
                            "update SecurityEvent event set event.incident = :incident"
                                    + " where event.id in :ids"
                                    + " and (event.incident is null or event.incident <> :incident)")
                    .setParameter("incident", managedIncident)
                    .setParameter("ids", storedEventIds)
                    .executeUpdate();
        }
        return managedIncident;
    }

    private TypedQuery<Incident> incidentQuery(EntityManager entityManager, String predicate) {
        return entityManager.createQuery(
                "select distinct incident from Incident incident "
                        + "left join fetch incident.events where "
                        + predicate,
                Incident.class);
    }
}
