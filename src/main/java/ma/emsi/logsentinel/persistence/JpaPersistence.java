package ma.emsi.logsentinel.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.Persistence;
import ma.emsi.logsentinel.exception.AppException;
import org.flywaydb.core.Flyway;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public final class JpaPersistence implements AutoCloseable, TransactionRunner {
    private final EntityManagerFactory entityManagerFactory;
    private final ThreadLocal<EntityManager> currentEntityManager = new ThreadLocal<>();

    private JpaPersistence(EntityManagerFactory entityManagerFactory) {
        this.entityManagerFactory = entityManagerFactory;
    }

    public static JpaPersistence fromEnvironment() {
        DatabaseSettings settings = DatabaseSettings.fromEnvironment();
        Flyway.configure()
                .dataSource(settings.jdbcUrl(), settings.username(), settings.password())
                .load()
                .migrate();

        Map<String, Object> properties = new HashMap<>();
        properties.put("jakarta.persistence.jdbc.url", settings.jdbcUrl());
        properties.put("jakarta.persistence.jdbc.user", settings.username());
        properties.put("jakarta.persistence.jdbc.password", settings.password());
        properties.put("hibernate.hbm2ddl.auto", "validate");

        try {
            return new JpaPersistence(
                    Persistence.createEntityManagerFactory("logsentinel", properties));
        } catch (RuntimeException exception) {
            throw new AppException("Could not initialize JPA persistence", exception);
        }
    }

    public <T> T withEntityManager(Function<EntityManager, T> operation) {
        EntityManager activeEntityManager = currentEntityManager.get();
        if (activeEntityManager != null) {
            return operation.apply(activeEntityManager);
        }
        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            return operation.apply(entityManager);
        }
    }

    @Override
    public <T> T inTransaction(Supplier<T> operation) {
        if (currentEntityManager.get() != null) {
            return operation.get();
        }
        try (EntityManager entityManager = entityManagerFactory.createEntityManager()) {
            EntityTransaction transaction = entityManager.getTransaction();
            currentEntityManager.set(entityManager);
            try {
                transaction.begin();
                T result = operation.get();
                transaction.commit();
                return result;
            } catch (RuntimeException | Error exception) {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
                throw exception;
            } finally {
                currentEntityManager.remove();
            }
        }
    }

    @Override
    public void close() {
        if (entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
    }
}
