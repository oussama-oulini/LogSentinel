package ma.emsi.logsentinel.parser;

import java.util.Locale;
import java.util.Optional;

public class ParserRegistry {
    public Optional<LogLineParser> forSource(String source) {
        if (source == null) {
            return Optional.empty();
        }
        return switch (source.toLowerCase(Locale.ROOT)) {
            case "ssh", "auth" -> Optional.of(new SshAuthLogParser());
            case "apache", "access" -> Optional.of(new ApacheLogParser());
            default -> Optional.empty();
        };
    }
}
