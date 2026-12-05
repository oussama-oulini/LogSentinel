package ma.emsi.logsentinel.dao;

import java.util.Optional;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.persistence.JpaPersistence;

public class JpaRoleDao extends AbstractJpaDao<Role, Long> implements RoleDao {
    public JpaRoleDao(JpaPersistence persistence) {
        super(persistence, Role.class);
    }

    @Override
    public Optional<Role> findByName(RoleName name) {
        return persistence.withEntityManager(
                entityManager ->
                        entityManager
                                .createQuery(
                                        "select role from Role role where role.name = :name",
                                        Role.class)
                                .setParameter("name", name)
                                .getResultStream()
                                .findFirst());
    }

    @Override
    public Role save(Role role) {
        throw new UnsupportedOperationException("Roles are fixed by the database migrations");
    }

    @Override
    public void delete(Long id) {
        throw new UnsupportedOperationException("Roles are fixed by the database migrations");
    }
}
