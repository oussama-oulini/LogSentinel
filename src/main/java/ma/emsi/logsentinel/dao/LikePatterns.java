package ma.emsi.logsentinel.dao;

import java.util.Locale;

/** Builds JPQL LIKE parameters, to be used with {@code lower(column) like :p escape '!'}. */
final class LikePatterns {
    private LikePatterns() {}

    /** Case-insensitive "contains" pattern with LIKE wildcards taken literally; null if blank. */
    static String contains(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        String escaped =
                keyword.strip()
                        .toLowerCase(Locale.ROOT)
                        .replace("!", "!!")
                        .replace("%", "!%")
                        .replace("_", "!_");
        return "%" + escaped + "%";
    }
}
