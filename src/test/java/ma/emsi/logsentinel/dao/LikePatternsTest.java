package ma.emsi.logsentinel.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class LikePatternsTest {
    @Test
    void buildsCaseInsensitiveContainsPattern() {
        assertEquals("%failed password%", LikePatterns.contains("  Failed Password "));
    }

    @Test
    void escapesLikeWildcards() {
        assertEquals("%100!%!_ok!!%", LikePatterns.contains("100%_ok!"));
    }

    @Test
    void ignoresBlankKeyword() {
        assertNull(LikePatterns.contains(" "));
        assertNull(LikePatterns.contains(null));
    }
}
