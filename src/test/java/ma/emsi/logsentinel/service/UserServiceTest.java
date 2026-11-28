package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserDao userDao;
    @Mock
    private AuthService authService;
    @Mock
    private TransactionRunner transactions;

    private UserService service;
    private AppUser admin;

    @BeforeEach
    void setup() {
        service = new UserService(userDao, authService, transactions);
        admin = user(RoleName.ADMIN, 1L);
    }

    @Test
    void protectsLastActiveAdmin() {
        AppUser lastAdmin = user(RoleName.ADMIN, 1L);
        when(userDao.findById(1L)).thenReturn(Optional.of(lastAdmin));
        when(userDao.countActiveAdmins()).thenReturn(1L);

        assertThrows(BusinessRuleException.class,
                () -> service.disable(admin, 1L));
    }

    private AppUser user(RoleName roleName, Long id) {
        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(roleName.name().toLowerCase() + id);
        user.setActive(true);
        Role role = new Role();
        role.setName(roleName);
        role.setId(roleName == RoleName.ADMIN ? 1L : 2L);
        user.setRole(role);
        return user;
    }
}
