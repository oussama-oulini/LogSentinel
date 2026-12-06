package ma.emsi.logsentinel.service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.util.ValidationGroups;

/**
 * What an administrator submits to create or edit an account. It carries the plain password, which
 * never reaches the entity: the service stores only its BCrypt hash.
 */
public class UserForm {
    @NotBlank
    @Size(min = 3, max = 120)
    @Pattern(
            regexp = "[A-Za-z0-9._-]+",
            message = "may only contain letters, digits, dots, dashes and underscores")
    private String username;

    @NotBlank
    @Email
    @Size(max = 320)
    private String email;

    /** Required on creation; on update, blank keeps the current password. BCrypt reads 72 bytes. */
    @NotBlank(groups = ValidationGroups.OnCreate.class)
    @Size(min = 8, max = 72)
    private String password;

    @NotNull private RoleName role;

    private boolean active = true;

    public UserForm() {}

    public UserForm(String username, String email, String password, RoleName role) {
        setUsername(username);
        setEmail(email);
        setPassword(password);
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username == null ? null : username.strip();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? null : email.strip();
    }

    public String getPassword() {
        return password;
    }

    /** Blank means "unchanged" on update, so it is stored as null to skip the size check. */
    public void setPassword(String password) {
        this.password = password == null || password.isEmpty() ? null : password;
    }

    public RoleName getRole() {
        return role;
    }

    public void setRole(RoleName role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return "UserForm[username=" + username + ", email=" + email + ", role=" + role + "]";
    }
}
