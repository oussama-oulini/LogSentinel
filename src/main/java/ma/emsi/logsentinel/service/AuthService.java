package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.util.Validator;
import org.mindrot.jbcrypt.BCrypt;

public class AuthService {
    /** Hash of a random value, compared against when the username does not exist. */
    private static final String DUMMY_HASH =
            BCrypt.hashpw(java.util.UUID.randomUUID().toString(), BCrypt.gensalt());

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
        AppUser user = userDao.findByUsername(username).orElse(null);
        // Check a hash even for unknown users, so the response time does not reveal
        // which usernames exist.
        String hash = user == null ? DUMMY_HASH : user.getPasswordHash();
        boolean passwordMatches = BCrypt.checkpw(password, hash);
        if (user == null || !passwordMatches) {
            throw new ValidationException("Invalid username or password");
        }
        if (!user.isActive()) {
            throw new BusinessRuleException("Inactive users cannot log in");
        }
        return user;
    }
}
