package ma.emsi.logsentinel.dao;

import java.time.Instant;
import java.util.List;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.persistence.JpaPersistence;
import ma.emsi.logsentinel.util.SearchCriteria;

public class JpaLogDao extends AbstractJpaDao<SecurityLog, Long> implements LogDao {
    public JpaLogDao(JpaPersistence persistence) {
        super(persistence, SecurityLog.class);
    }

    @Override
    public List<SecurityLog> search(SearchCriteria criteria, LogType type, Severity severity) {
        StringBuilder query = new StringBuilder("select log from SecurityLog log where 1 = 1");
        if (type != null) {
            query.append(" and log.type = :type");
        }
        if (severity != null) {
            query.append(" and log.severity = :severity");
        }
        if (criteria != null && criteria.ipAddress() != null) {
            query.append(" and log.sourceIp = :ipAddress");
        }
        String keyword = criteria == null ? null : LikePatterns.contains(criteria.keyword());
        if (keyword != null) {
            query.append(
                    " and (lower(log.rawLine) like :keyword escape '!'"
                            + " or lower(log.description) like :keyword escape '!'"
                            + " or lower(log.username) like :keyword escape '!')");
        }
        if (criteria != null && criteria.from() != null) {
            query.append(" and log.occurredAt >= :from");
        }
        if (criteria != null && criteria.to() != null) {
            query.append(" and log.occurredAt <= :to");
        }
        query.append(" order by log.occurredAt desc");

        return persistence.withEntityManager(
                entityManager -> {
                    var typedQuery = entityManager.createQuery(query.toString(), SecurityLog.class);
                    if (type != null) {
                        typedQuery.setParameter("type", type);
                    }
                    if (severity != null) {
                        typedQuery.setParameter("severity", severity);
                    }
                    if (criteria != null && criteria.ipAddress() != null) {
                        typedQuery.setParameter("ipAddress", criteria.ipAddress());
                    }
                    if (keyword != null) {
                        typedQuery.setParameter("keyword", keyword);
                    }
                    if (criteria != null && criteria.from() != null) {
                        typedQuery.setParameter("from", criteria.from());
                    }
                    if (criteria != null && criteria.to() != null) {
                        typedQuery.setParameter("to", criteria.to());
                    }
                    typedQuery.setFirstResult(criteria == null ? 0 : criteria.offset());
                    typedQuery.setMaxResults(criteria == null ? 20 : criteria.size());
                    return typedQuery.getResultList();
                });
    }

    @Override
    public long countFailedLoginsPerIp(String ipAddress, Instant from, Instant to) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select count(log) from SecurityLog log "
                                                + "where log.type = :type and log.sourceIp = :ipAddress "
                                                + "and log.occurredAt >= :from and log.occurredAt <= :to",
                                        Long.class)
                                .setParameter("type", LogType.LOGIN_FAILED)
                                .setParameter("ipAddress", ipAddress)
                                .setParameter("from", from)
                                .setParameter("to", to)
                                .getSingleResult());
    }

    @Override
    public void deleteById(Long id) {
        super.delete(id);
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException(
                "Security logs require a service-level Admin check");
    }

    @Override
    public SecurityLog save(SecurityLog log) {
        if (log.getId() != null) {
            throw new UnsupportedOperationException("Security logs are immutable");
        }
        return super.save(log);
    }

    @Override
    public List<SecurityLog> findAll() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select log from SecurityLog log order by log.occurredAt desc",
                                        SecurityLog.class)
                                .getResultList());
    }
}
