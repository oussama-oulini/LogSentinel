package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.AppUser;

import java.util.List;
import java.util.Optional;

public interface UserDao extends GenericDao<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);

    Optional<AppUser> findByEmail(String email);

    List<AppUser> findActiveAdmins();

    List<AppUser> findActiveAnalysts();

    boolean existsByUsernameOrEmail(String username, String email);

    long countActiveAdmins();
}
