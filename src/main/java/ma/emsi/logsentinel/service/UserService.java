package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.Validator;

import java.time.Instant;

public class UserService {
    private final UserDao userDao;
    private final AuthService authService;
    private final TransactionRunner transactions;

    public UserService(UserDao userDao, AuthService authService, TransactionRunner transactions) {
        this.userDao = userDao;
        this.authService = authService;
        this.transactions = transactions;
    }

    public AppUser create(AppUser actor, AppUser user) {
        PermissionChecker.requireAdmin(actor);
        validateUser(user);
        if (userDao.existsByUsernameOrEmail(user.getUsername(), user.getEmail())) {
            throw new ValidationException("Username or email already exists");
        }
        user.setPasswordHash(authService.hashPassword(user.getPasswordHash()));
        user.setCreatedAt(Instant.now());
        return transactions.inTransaction(() -> userDao.save(user));
    }

    public AppUser update(AppUser actor, AppUser user) {
        PermissionChecker.requireAdmin(actor);
        validateUser(user);
        AppUser existing = userDao.findById(user.getId())
                .orElseThrow(() -> new NotFoundException("User not found"));
        existing.setUsername(user.getUsername());
        existing.setEmail(user.getEmail());
        existing.setRole(user.getRole());
        if (user.getPasswordHash() != null && !user.getPasswordHash().isBlank()) {
            existing.setPasswordHash(authService.hashPassword(user.getPasswordHash()));
        }
        return transactions.inTransaction(() -> userDao.save(existing));
    }

    public void disable(AppUser actor, Long userId) {
        PermissionChecker.requireAdmin(actor);
        AppUser user = userDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.isAdmin() && user.isActive() && userDao.countActiveAdmins() <= 1) {
            throw new BusinessRuleException("The last active Administrator cannot be disabled");
        }
        user.setActive(false);
        transactions.inTransaction(() -> userDao.save(user));
    }

    public void delete(AppUser actor, Long userId) {
        PermissionChecker.requireAdmin(actor);
        AppUser user = userDao.findById(userId)
                .orElseThrow(() -> new NotFoundException("User not found"));
        if (user.isAdmin() && user.isActive() && userDao.countActiveAdmins() <= 1) {
            throw new BusinessRuleException("The last active Administrator cannot be deleted");
        }
        transactions.inTransaction(() -> {
            userDao.delete(userId);
            return null;
        });
    }

    private void validateUser(AppUser user) {
        Validator.requireNonNull(user, "User");
        Validator.requireNotBlank(user.getUsername(), "Username");
        Validator.requireNotBlank(user.getEmail(), "Email");
        Validator.requireNonNull(user.getRole(), "Role");
        Role role = user.getRole();
        Validator.requireNonNull(role.getName(), "Role name");
    }
}
