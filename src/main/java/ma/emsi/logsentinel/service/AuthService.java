package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.util.Validator;
import org.mindrot.jbcrypt.BCrypt;

public class AuthService {
    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    public String hashPassword(String password) {
        Validator.requireNotBlank(password, "Password");
        return BCrypt.hashpw(password, BCrypt.gensalt());
    }

    public AppUser login(String username, String password) {
        Validator.requireNotBlank(username, "Username");
        Validator.requireNotBlank(password, "Password");
        AppUser user = userDao.findByUsername(username)
                .orElseThrow(() -> new ValidationException("Invalid username or password"));
        if (!user.isActive()) {
            throw new BusinessRuleException("Inactive users cannot log in");
        }
        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            throw new ValidationException("Invalid username or password");
        }
        return user;
    }
}
