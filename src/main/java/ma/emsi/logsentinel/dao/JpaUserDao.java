package ma.emsi.logsentinel.dao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.persistence.JpaPersistence;

public class JpaUserDao extends AbstractJpaDao<AppUser, Long> implements UserDao {
    public JpaUserDao(JpaPersistence persistence) {
        super(persistence, AppUser.class);
    }

    @Override
    public Optional<AppUser> findByUsername(String username) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select user from AppUser user join fetch user.role "
                                                + "where user.username = :username",
                                        AppUser.class)
                                .setParameter("username", username)
                                .getResultStream()
                                .findFirst());
    }

    @Override
    public Optional<AppUser> findByEmail(String email) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select user from AppUser user join fetch user.role "
                                                + "where user.email = :email",
                                        AppUser.class)
                                .setParameter("email", email)
                                .getResultStream()
                                .findFirst());
    }

    @Override
    public List<AppUser> findActiveAdmins() {
        return findActiveByRole(RoleName.ADMIN);
    }

    @Override
    public List<AppUser> findActiveAnalysts() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select user from AppUser user join fetch user.role "
                                                + "where user.active = true and user.role.name = :role "
                                                + "order by user.username",
                                        AppUser.class)
                                .setParameter("role", RoleName.ANALYST)
                                .getResultList());
    }

    @Override
    public boolean existsByUsernameOrEmail(String username, String email) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                        .createQuery(
                                                "select count(user) from AppUser user "
                                                        + "where user.username = :username or user.email = :email",
                                                Long.class)
                                        .setParameter("username", username)
                                        .setParameter("email", email)
                                        .getSingleResult()
                                > 0);
    }

    @Override
    public long countActiveAdmins() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select count(user) from AppUser user "
                                                + "where user.active = true and user.role.name = :role",
                                        Long.class)
                                .setParameter("role", RoleName.ADMIN)
                                .getSingleResult());
    }

    @Override
    public boolean existsByUsernameOrEmailExcept(String username, String email, Long excludedId) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                        .createQuery(
                                                "select count(user) from AppUser user "
                                                        + "where (user.username = :username or user.email = :email) "
                                                        + "and user.id <> :excludedId",
                                                Long.class)
                                        .setParameter("username", username)
                                        .setParameter("email", email)
                                        .setParameter("excludedId", excludedId)
                                        .getSingleResult()
                                > 0);
    }

    @Override
    public boolean hasActivity(Long userId) {
        return persistence.withEntityManager(
                entityManager ->
                        count(
                                                entityManager,
                                                "select count(incident) from Incident incident"
                                                        + " where incident.assignedAnalyst.id = :id",
                                                userId)
                                        > 0
                                || count(
                                                entityManager,
                                                "select count(note) from InvestigationNote note"
                                                        + " where note.author.id = :id",
                                                userId)
                                        > 0);
    }

    @Override
    public List<AppUser> findAll() {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select user from AppUser user join fetch user.role "
                                                + "order by user.username",
                                        AppUser.class)
                                .getResultList());
    }

    @Override
    public AppUser save(AppUser user) {
        return persistence.inTransaction(
                () ->
                        persistence.withEntityManager(
                                entityManager -> {
                                    if (user.getId() == null && user.getCreatedAt() == null) {
                                        user.setCreatedAt(Instant.now());
                                    }
                                    if (user.getRole() != null && user.getRole().getId() != null) {
                                        user.setRole(
                                                entityManager.getReference(
                                                        Role.class, user.getRole().getId()));
                                    }
                                    return persistOrMerge(entityManager, user);
                                }));
    }

    private List<AppUser> findActiveByRole(RoleName role) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select user from AppUser user join fetch user.role "
                                                + "where user.active = true and user.role.name = :role",
                                        AppUser.class)
                                .setParameter("role", role)
                                .getResultList());
    }
}
