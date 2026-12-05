package ma.emsi.logsentinel.dao;

import java.util.List;
import java.util.Optional;
import ma.emsi.logsentinel.model.AppUser;

public interface UserDao extends GenericDao<AppUser, Long> {
    Optional<AppUser> findByUsername(String username);

    Optional<AppUser> findByEmail(String email);

    List<AppUser> findActiveAdmins();

    List<AppUser> findActiveAnalysts();

    boolean existsByUsernameOrEmail(String username, String email);

    /** Same check, ignoring the account {@code excludedId} (the one being edited). */
    boolean existsByUsernameOrEmailExcept(String username, String email, Long excludedId);

    /** True when incidents are assigned to the user or notes were written by them. */
    boolean hasActivity(Long userId);

    long countActiveAdmins();
}
