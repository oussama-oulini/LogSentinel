package ma.emsi.logsentinel.dao;

import java.util.Optional;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;

public interface RoleDao extends ReadOnlyDao<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
