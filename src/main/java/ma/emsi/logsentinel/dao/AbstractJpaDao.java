package ma.emsi.logsentinel.dao;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import ma.emsi.logsentinel.persistence.JpaPersistence;

public abstract class AbstractJpaDao<T, ID> implements GenericDao<T, ID> {
    protected final JpaPersistence persistence;
    private final Class<T> entityType;

    protected AbstractJpaDao(JpaPersistence persistence, Class<T> entityType) {
        this.persistence = persistence;
        this.entityType = entityType;
    }

    @Override
    public Optional<T> findById(ID id) {
        return persistence.withEntityManager(
                entityManager -> Optional.ofNullable(entityManager.find(entityType, id)));
    }

    @Override
    public List<T> findAll() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select entity from "
                                                + entityType.getSimpleName()
                                                + " entity",
                                        entityType)
                                .getResultList());
    }

    @Override
    public T save(T entity) {
        return persistence.inTransaction(
                () ->
                        persistence.withEntityManager(
                                entityManager -> persistOrMerge(entityManager, entity)));
    }

    @Override
    public void delete(ID id) {
        persistence.inTransaction(
                () ->
                        persistence.withEntityManager(
                                entityManager -> {
                                    T entity = entityManager.find(entityType, id);
                                    if (entity != null) {
                                        entityManager.remove(entity);
                                    }
                                    return null;
                                }));
    }

    /** Runs a {@code select count(...)} query that has a single {@code :id} parameter. */
    protected static long count(EntityManager entityManager, String jpql, Object id) {
        return entityManager.createQuery(jpql, Long.class).setParameter("id", id).getSingleResult();
    }

    protected T persistOrMerge(EntityManager entityManager, T entity) {
        Object id =
                entityManager
                        .getEntityManagerFactory()
                        .getPersistenceUnitUtil()
                        .getIdentifier(entity);
        if (id == null) {
            entityManager.persist(entity);
            return entity;
        }
        return entityManager.merge(entity);
    }
}
