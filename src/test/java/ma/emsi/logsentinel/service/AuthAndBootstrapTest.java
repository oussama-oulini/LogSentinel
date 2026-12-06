package ma.emsi.logsentinel.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.emsi.logsentinel.dao.RoleDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.service.dto.UserForm;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mindrot.jbcrypt.BCrypt;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthAndBootstrapTest {
    @Mock private UserDao userDao;
    @Mock private RoleDao roleDao;

    @Test
    void logsInWithTheRightPasswordOnly() {
        AuthService auth = new AuthService(userDao);
        AppUser analyst = TestData.user(RoleName.ANALYST, 2L);
        analyst.setPasswordHash(BCrypt.hashpw("correct-horse", BCrypt.gensalt(4)));
        when(userDao.findByUsername("analyst2")).thenReturn(Optional.of(analyst));

        assertEquals(analyst, auth.login("analyst2", "correct-horse"));
        assertThrows(ValidationException.class, () -> auth.login("analyst2", "wrong"));
    }

    @Test
    void answersUnknownUsersLikeWrongPasswords() {
        AuthService auth = new AuthService(userDao);
        when(userDao.findByUsername("ghost")).thenReturn(Optional.empty());

        ValidationException error =
                assertThrows(ValidationException.class, () -> auth.login("ghost", "whatever"));

        assertEquals("Invalid username or password", error.getMessage());
    }

    @Test
    void revealsDisabledAccountOnlyAfterTheRightPassword() {
        AuthService auth = new AuthService(userDao);
        AppUser disabled = TestData.user(RoleName.ANALYST, 3L);
        disabled.setActive(false);
        disabled.setPasswordHash(BCrypt.hashpw("correct-horse", BCrypt.gensalt(4)));
        when(userDao.findByUsername("analyst3")).thenReturn(Optional.of(disabled));

        assertThrows(ValidationException.class, () -> auth.login("analyst3", "wrong"));
        assertThrows(BusinessRuleException.class, () -> auth.login("analyst3", "correct-horse"));
    }

    @Test
    void createsFirstAdminOnlyOnEmptyInstallation() {
        AuthService auth = new AuthService(userDao);
        AdminBootstrap bootstrap = new AdminBootstrap(userDao, roleDao, auth);
        when(userDao.countActiveAdmins()).thenReturn(0L);
        when(roleDao.findByName(RoleName.ADMIN))
                .thenReturn(Optional.of(TestData.role(RoleName.ADMIN)));
        when(userDao.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        AppUser admin =
                bootstrap
                        .createFirstAdminIfMissing(
                                new UserForm("admin", "Admin@Example.test", "a-long-secret", null))
                        .orElseThrow();

        assertTrue(admin.isAdmin());
        assertEquals("admin@example.test", admin.getEmail());
        assertTrue(BCrypt.checkpw("a-long-secret", admin.getPasswordHash()));
    }

    @Test
    void leavesExistingInstallationsAlone() {
        AdminBootstrap bootstrap = new AdminBootstrap(userDao, roleDao, new AuthService(userDao));
        when(userDao.countActiveAdmins()).thenReturn(1L);

        assertTrue(
                bootstrap
                        .createFirstAdminIfMissing(
                                new UserForm("admin", "admin@example.test", "a-long-secret", null))
                        .isEmpty());
        verify(userDao, never()).save(any());
    }

    @Test
    void refusesWeakBootstrapPassword() {
        AdminBootstrap bootstrap = new AdminBootstrap(userDao, roleDao, new AuthService(userDao));
        when(userDao.countActiveAdmins()).thenReturn(0L);

        assertThrows(
                ValidationException.class,
                () ->
                        bootstrap.createFirstAdminIfMissing(
                                new UserForm("admin", "admin@example.test", "short", null)));
    }
}
