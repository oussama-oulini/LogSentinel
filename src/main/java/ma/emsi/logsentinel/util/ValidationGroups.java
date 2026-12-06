package ma.emsi.logsentinel.util;

/** Bean Validation groups for constraints that only apply to some operations. */
public final class ValidationGroups {
    private ValidationGroups() {}

    /** Constraints checked only when a record is created, such as a required initial password. */
    public interface OnCreate {}
}
