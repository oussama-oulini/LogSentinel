package ma.emsi.logsentinel.model;

public enum IncidentStatus {
    OPEN,
    IN_PROGRESS,
    UNDER_REVIEW,
    RESOLVED;

    public boolean canTransitionTo(IncidentStatus next, Severity severity) {
        if (this == next) {
            return false;
        }
        if (next == UNDER_REVIEW) {
            return this == IN_PROGRESS && severity == Severity.CRITICAL;
        }
        if (next == IN_PROGRESS) {
            return this == OPEN;
        }
        if (next == RESOLVED) {
            // CRITICAL incidents must go through UNDER_REVIEW before resolution.
            return (this == IN_PROGRESS && severity != Severity.CRITICAL)
                    || (this == UNDER_REVIEW && severity == Severity.CRITICAL);
        }
        return false;
    }
}
