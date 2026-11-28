package ma.emsi.logsentinel.util;

import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;

public final class PermissionChecker {
    private PermissionChecker() {
    }

    public static void requireAdmin(AppUser user) {
        requireUser(user);
        if (!user.isAdmin()) {
            throw new ForbiddenException("Administrator role is required");
        }
    }

    public static void requireOwnerOrAdmin(AppUser user, Incident incident) {
        requireUser(user);
        Validator.requireNonNull(incident, "Incident");
        boolean owner = incident.getAssignedAnalyst() != null
                && incident.getAssignedAnalyst().getId() != null
                && incident.getAssignedAnalyst().getId().equals(user.getId());
        if (!user.isAdmin() && !owner) {
            throw new ForbiddenException("Only the assigned analyst or an administrator can act on this incident");
        }
    }

    public static void requireUser(AppUser user) {
        Validator.requireNonNull(user, "User");
        if (!user.isActive()) {
            throw new ForbiddenException("Inactive users cannot perform actions");
        }
    }
}
