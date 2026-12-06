package ma.emsi.logsentinel.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.persistence.JpaPersistence;

/** Dashboard aggregates computed by the database (group by / count / avg), never in memory. */
public class JpaStatsDao implements StatsDao {
    private final JpaPersistence persistence;

    public JpaStatsDao(JpaPersistence persistence) {
        this.persistence = persistence;
    }

    @Override
    public Map<IncidentStatus, Long> incidentsByStatus(Long analystId) {
        Map<IncidentStatus, Long> counts = zeros(IncidentStatus.class);
        persistence
                .withEntityManager(
                        entityManager ->
                                scoped(
                                                entityManager,
                                                "select incident.status, count(incident)"
                                                        + " from Incident incident where 1 = 1",
                                                " group by incident.status",
                                                analystId)
                                        .getResultList())
                .forEach(row -> counts.put((IncidentStatus) row[0], (Long) row[1]));
        return counts;
    }

    @Override
    public Map<Severity, Long> unresolvedIncidentsBySeverity(Long analystId) {
        Map<Severity, Long> counts = zeros(Severity.class);
        persistence
                .withEntityManager(
                        entityManager ->
                                scoped(
                                                entityManager,
                                                "select incident.severity, count(incident)"
                                                        + " from Incident incident"
                                                        + " where incident.status <> :resolved",
                                                " group by incident.severity",
                                                analystId)
                                        .setParameter("resolved", IncidentStatus.RESOLVED)
                                        .getResultList())
                .forEach(row -> counts.put((Severity) row[0], (Long) row[1]));
        return counts;
    }

    @Override
    public List<Instant> incidentCreationDates(Long analystId, Instant from) {
        return persistence.withEntityManager(
                entityManager -> {
                    String jpql =
                            "select incident.createdAt from Incident incident"
                                    + " where incident.createdAt >= :from"
                                    + (analystId == null
                                            ? ""
                                            : " and incident.assignedAnalyst.id = :analystId");
                    TypedQuery<Instant> query =
                            entityManager
                                    .createQuery(jpql, Instant.class)
                                    .setParameter("from", from);
                    if (analystId != null) {
                        query.setParameter("analystId", analystId);
                    }
                    return query.getResultList();
                });
    }

    @Override
    public long resolvedSince(Long analystId, Instant from) {
        return persistence.withEntityManager(
                entityManager -> {
                    String jpql =
                            "select count(incident) from Incident incident"
                                    + " where incident.resolvedAt >= :from"
                                    + (analystId == null
                                            ? ""
                                            : " and incident.assignedAnalyst.id = :analystId");
                    TypedQuery<Long> query =
                            entityManager.createQuery(jpql, Long.class).setParameter("from", from);
                    if (analystId != null) {
                        query.setParameter("analystId", analystId);
                    }
                    return query.getSingleResult();
                });
    }

    @Override
    public Double averageResolutionSeconds(Long analystId) {
        // PostgreSQL computes the interval; JPQL has no portable duration arithmetic.
        return persistence.withEntityManager(
                entityManager -> {
                    String sql =
                            "select avg(extract(epoch from (resolved_at - created_at)))"
                                    + " from incident where resolved_at is not null"
                                    + (analystId == null ? "" : " and assigned_analyst_id = ?1");
                    var query = entityManager.createNativeQuery(sql);
                    if (analystId != null) {
                        query.setParameter(1, analystId);
                    }
                    Object result = query.getSingleResult();
                    return result == null ? null : ((Number) result).doubleValue();
                });
    }

    @Override
    public List<Count> topIncidentSourceIps(Long analystId, int limit) {
        return persistence.withEntityManager(
                entityManager ->
                        scoped(
                                        entityManager,
                                        "select incident.sourceIp, count(incident)"
                                                + " from Incident incident"
                                                + " where incident.sourceIp is not null",
                                        " group by incident.sourceIp"
                                                + " order by count(incident) desc,"
                                                + " incident.sourceIp",
                                        analystId)
                                .setMaxResults(limit)
                                .getResultList()
                                .stream()
                                .map(row -> new Count((String) row[0], (Long) row[1]))
                                .toList());
    }

    @Override
    public List<Count> topRules(Instant from, int limit) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select event.rule.name, count(event)"
                                                + " from SecurityEvent event"
                                                + " where event.detectedAt >= :from"
                                                + " group by event.rule.name"
                                                + " order by count(event) desc, event.rule.name",
                                        Object[].class)
                                .setParameter("from", from)
                                .setMaxResults(limit)
                                .getResultList()
                                .stream()
                                .map(row -> new Count((String) row[0], (Long) row[1]))
                                .toList());
    }

    @Override
    public long logsSince(Instant from) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select count(log) from SecurityLog log"
                                                + " where log.occurredAt >= :from",
                                        Long.class)
                                .setParameter("from", from)
                                .getSingleResult());
    }

    @Override
    public Map<LogType, Long> logsByTypeSince(Instant from) {
        Map<LogType, Long> counts = zeros(LogType.class);
        persistence
                .withEntityManager(
                        entityManager ->
                                entityManager
                                        .createQuery(
                                                "select log.type, count(log) from SecurityLog log"
                                                        + " where log.occurredAt >= :from"
                                                        + " group by log.type",
                                                Object[].class)
                                        .setParameter("from", from)
                                        .getResultList())
                .forEach(row -> counts.put((LogType) row[0], (Long) row[1]));
        return counts;
    }

    @Override
    public long eventsSince(Instant from) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select count(event) from SecurityEvent event"
                                                + " where event.detectedAt >= :from",
                                        Long.class)
                                .setParameter("from", from)
                                .getSingleResult());
    }

    /** {@code select ... where <condition> [and analyst] <tail>}, with the analyst bound. */
    private static TypedQuery<Object[]> scoped(
            EntityManager entityManager, String head, String tail, Long analystId) {
        String jpql =
                head
                        + (analystId == null ? "" : " and incident.assignedAnalyst.id = :analystId")
                        + tail;
        TypedQuery<Object[]> query = entityManager.createQuery(jpql, Object[].class);
        if (analystId != null) {
            query.setParameter("analystId", analystId);
        }
        return query;
    }

    private static <E extends Enum<E>> Map<E, Long> zeros(Class<E> type) {
        Map<E, Long> counts = new EnumMap<>(type);
        for (E value : type.getEnumConstants()) {
            counts.put(value, 0L);
        }
        return counts;
    }
}
