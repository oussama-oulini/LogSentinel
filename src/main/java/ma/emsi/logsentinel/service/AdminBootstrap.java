package ma.emsi.logsentinel.service;

import java.time.Instant;
import java.util.Optional;
import ma.emsi.logsentinel.dao.RoleDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.service.dto.UserForm;
import ma.emsi.logsentinel.util.BeanValidator;
import ma.emsi.logsentinel.util.ValidationGroups;

/**
 * Creates the first administrator of an empty installation, so that someone can sign in and create
 * the other accounts. It never touches an installation that already has an active administrator.
 */
public class AdminBootstrap {
    private final UserDao userDao;
    private final RoleDao roleDao;
    private final AuthService authService;

    public AdminBootstrap(UserDao userDao, RoleDao roleDao, AuthService authService) {
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.authService = authService;
    }

    /**
     * Creates the administrator described by {@code form} when no active administrator exists and
     * the username and email are free. Returns the created account, or empty if nothing was done.
     */
    public Optional<AppUser> createFirstAdminIfMissing(UserForm form) {
        if (userDao.countActiveAdmins() > 0) {
            return Optional.empty();
        }
        form.setRole(RoleName.ADMIN);
        form.setActive(true);
        BeanValidator.validate(form, ValidationGroups.OnCreate.class);
        if (userDao.existsByUsernameOrEmail(form.getUsername(), form.getEmail())) {
            return Optional.empty();
        }
        AppUser admin = new AppUser();
        admin.setUsername(form.getUsername());
        admin.setEmail(form.getEmail().toLowerCase(java.util.Locale.ROOT));
        admin.setRole(
                roleDao.findByName(RoleName.ADMIN)
                        .orElseThrow(() -> new NotFoundException("Role not found: ADMIN")));
        admin.setActive(true);
        admin.setPasswordHash(authService.hashPassword(form.getPassword()));
        admin.setCreatedAt(Instant.now());
        BeanValidator.validate(admin);
        return Optional.of(userDao.save(admin));
    }
}
