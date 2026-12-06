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
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.service.dto.UserForm;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock private UserDao userDao;
    @Mock private RoleDao roleDao;
    @Mock private AuthService authService;

    private UserService service;
    private AppUser admin;

    @BeforeEach
    void setup() {
        service = new UserService(userDao, roleDao, authService, TestData.directTransactions());
        admin = TestData.user(RoleName.ADMIN, 1L);
    }

    @Test
    void protectsLastActiveAdmin() {
        AppUser lastAdmin = TestData.user(RoleName.ADMIN, 1L);
        when(userDao.findById(1L)).thenReturn(Optional.of(lastAdmin));
        when(userDao.countActiveAdmins()).thenReturn(1L);

        assertThrows(BusinessRuleException.class, () -> service.disable(admin, 1L));
    }

    @Test
    void createsUserWithHashedPasswordAndStoredRole() {
        UserForm form =
                new UserForm(" alice ", "Alice@Example.TEST", "s3cret-pass", RoleName.ANALYST);
        when(userDao.existsByUsernameOrEmail("alice", "alice@example.test")).thenReturn(false);
        when(roleDao.findByName(RoleName.ANALYST))
                .thenReturn(Optional.of(TestData.role(RoleName.ANALYST)));
        when(authService.hashPassword("s3cret-pass")).thenReturn("$2a$10$hashed");
        when(userDao.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        AppUser created = service.create(admin, form);

        assertEquals("alice", created.getUsername());
        assertEquals("alice@example.test", created.getEmail());
        assertEquals("$2a$10$hashed", created.getPasswordHash());
        assertEquals(RoleName.ANALYST, created.getRole().getName());
        assertTrue(created.isActive());
    }

    @Test
    void rejectsInvalidFormWithFieldErrors() {
        UserForm form = new UserForm("al", "nope", "short", null);

        ValidationException error =
                assertThrows(ValidationException.class, () -> service.create(admin, form));

        assertTrue(
                error.getFieldErrors()
                        .keySet()
                        .containsAll(java.util.Set.of("username", "email", "password", "role")));
        verify(userDao, never()).save(any());
    }

    @Test
    void requiresPasswordOnCreation() {
        UserForm form = new UserForm("alice", "alice@example.test", "", RoleName.ANALYST);

        ValidationException error =
                assertThrows(ValidationException.class, () -> service.create(admin, form));

        assertTrue(error.getFieldErrors().containsKey("password"));
    }

    @Test
    void keepsPasswordWhenUpdateLeavesItBlank() {
        AppUser analyst = TestData.user(RoleName.ANALYST, 2L);
        when(userDao.findById(2L)).thenReturn(Optional.of(analyst));
        when(roleDao.findByName(RoleName.ANALYST))
                .thenReturn(Optional.of(TestData.role(RoleName.ANALYST)));
        when(userDao.save(any(AppUser.class))).thenAnswer(call -> call.getArgument(0));

        AppUser updated =
                service.update(
                        admin,
                        2L,
                        new UserForm("analyst2", "new@example.test", "", RoleName.ANALYST));

        assertEquals("$2a$10$hash", updated.getPasswordHash());
        assertEquals("new@example.test", updated.getEmail());
        verify(authService, never()).hashPassword(any());
    }

    @Test
    void refusesDemotingLastAdmin() {
        when(userDao.findById(1L)).thenReturn(Optional.of(admin));
        when(userDao.countActiveAdmins()).thenReturn(1L);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        service.update(
                                admin,
                                1L,
                                new UserForm(
                                        "admin1", "admin1@example.test", null, RoleName.ANALYST)));
    }

    @Test
    void refusesDeletingUserWithHistory() {
        AppUser analyst = TestData.user(RoleName.ANALYST, 2L);
        when(userDao.findById(2L)).thenReturn(Optional.of(analyst));
        when(userDao.hasActivity(2L)).thenReturn(true);

        assertThrows(BusinessRuleException.class, () -> service.delete(admin, 2L));
        verify(userDao, never()).delete(any());
    }

    @Test
    void refusesDeletingOwnAccount() {
        when(userDao.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(BusinessRuleException.class, () -> service.delete(admin, 1L));
    }

    @Test
    void letsAnalystReadOnlyOwnAccount() {
        AppUser analyst = TestData.user(RoleName.ANALYST, 2L);
        when(userDao.findById(2L)).thenReturn(Optional.of(analyst));

        assertEquals(analyst, service.findById(analyst, 2L));
        assertThrows(ForbiddenException.class, () -> service.findById(analyst, 1L));
        assertThrows(ForbiddenException.class, () -> service.findAll(analyst));
    }

    @Test
    void reEnablesDisabledAccount() {
        AppUser analyst = TestData.user(RoleName.ANALYST, 2L);
        analyst.setActive(false);
        when(userDao.findById(2L)).thenReturn(Optional.of(analyst));
        when(userDao.save(analyst)).thenReturn(analyst);

        assertTrue(service.enable(admin, 2L).isActive());
    }
}
