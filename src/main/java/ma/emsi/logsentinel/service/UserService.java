package ma.emsi.logsentinel.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import ma.emsi.logsentinel.dao.RoleDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import ma.emsi.logsentinel.service.dto.UserForm;
import ma.emsi.logsentinel.util.BeanValidator;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.ValidationGroups;
import ma.emsi.logsentinel.util.Validator;

/** Account management, reserved to administrators except reading one's own account. */
public class UserService {
    private final UserDao userDao;
    private final RoleDao roleDao;
    private final AuthService authService;
    private final TransactionRunner transactions;

    public UserService(
            UserDao userDao,
            RoleDao roleDao,
            AuthService authService,
            TransactionRunner transactions) {
        this.userDao = userDao;
        this.roleDao = roleDao;
        this.authService = authService;
        this.transactions = transactions;
    }

    public List<AppUser> findAll(AppUser actor) {
        PermissionChecker.requireAdmin(actor);
        return userDao.findAll();
    }

    /** Administrators can read any account, other users only their own. */
    public AppUser findById(AppUser actor, Long userId) {
        PermissionChecker.requireUser(actor);
        if (!actor.isAdmin() && !actor.getId().equals(userId)) {
            throw new ForbiddenException("Users can only view their own account");
        }
        return requireUser(userId);
    }

    public AppUser create(AppUser actor, UserForm form) {
        PermissionChecker.requireAdmin(actor);
        BeanValidator.validate(form, ValidationGroups.OnCreate.class);
        return transactions.inTransaction(
                () -> {
                    String username = form.getUsername().strip();
                    String email = normalizeEmail(form.getEmail());
                    if (userDao.existsByUsernameOrEmail(username, email)) {
                        throw new ValidationException("Username or email already exists");
                    }
                    AppUser user = new AppUser();
                    user.setUsername(username);
                    user.setEmail(email);
                    user.setRole(requireRole(form.getRole()));
                    user.setActive(form.isActive());
                    user.setPasswordHash(authService.hashPassword(form.getPassword()));
                    user.setCreatedAt(Instant.now());
                    BeanValidator.validate(user);
                    return userDao.save(user);
                });
    }

    /** Updates the account; a blank password keeps the current one. */
    public AppUser update(AppUser actor, Long userId, UserForm form) {
        PermissionChecker.requireAdmin(actor);
        BeanValidator.validate(form);
        return transactions.inTransaction(
                () -> {
                    AppUser existing = requireUser(userId);
                    String username = form.getUsername().strip();
                    String email = normalizeEmail(form.getEmail());
                    if (userDao.existsByUsernameOrEmailExcept(username, email, userId)) {
                        throw new ValidationException("Username or email already exists");
                    }
                    boolean losesAdminRights =
                            existing.isAdmin()
                                    && existing.isActive()
                                    && (form.getRole() != RoleName.ADMIN || !form.isActive());
                    if (losesAdminRights) {
                        requireAnotherActiveAdmin();
                    }
                    existing.setUsername(username);
                    existing.setEmail(email);
                    existing.setRole(requireRole(form.getRole()));
                    existing.setActive(form.isActive());
                    if (form.getPassword() != null) {
                        existing.setPasswordHash(authService.hashPassword(form.getPassword()));
                    }
                    BeanValidator.validate(existing);
                    return userDao.save(existing);
                });
    }

    public AppUser enable(AppUser actor, Long userId) {
        PermissionChecker.requireAdmin(actor);
        AppUser user = requireUser(userId);
        user.setActive(true);
        return transactions.inTransaction(() -> userDao.save(user));
    }

    public void disable(AppUser actor, Long userId) {
        PermissionChecker.requireAdmin(actor);
        AppUser user = requireUser(userId);
        if (user.isAdmin() && user.isActive()) {
            requireAnotherActiveAdmin();
        }
        user.setActive(false);
        transactions.inTransaction(() -> userDao.save(user));
    }

    /**
     * Deletes an account that has no history. Accounts with assigned incidents or notes are kept
     * for traceability and must be disabled instead.
     */
    public void delete(AppUser actor, Long userId) {
        PermissionChecker.requireAdmin(actor);
        AppUser user = requireUser(userId);
        if (user.getId().equals(actor.getId())) {
            throw new BusinessRuleException("Administrators cannot delete their own account");
        }
        if (user.isAdmin() && user.isActive()) {
            requireAnotherActiveAdmin();
        }
        if (userDao.hasActivity(userId)) {
            throw new BusinessRuleException(
                    "This user has incidents or notes; disable the account instead");
        }
        transactions.inTransaction(
                () -> {
                    userDao.delete(userId);
                    return null;
                });
    }

    private void requireAnotherActiveAdmin() {
        if (userDao.countActiveAdmins() <= 1) {
            throw new BusinessRuleException(
                    "The last active Administrator cannot be disabled, demoted or deleted");
        }
    }

    private AppUser requireUser(Long userId) {
        Validator.requirePositive(userId == null ? 0 : userId, "User id");
        return userDao.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
    }

    private Role requireRole(RoleName name) {
        return roleDao.findByName(name)
                .orElseThrow(() -> new NotFoundException("Role not found: " + name));
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }
}
