package ma.emsi.logsentinel.parser;

import ma.emsi.logsentinel.model.SecurityLog;

import java.util.Optional;

public class LogParser {
    private final ParserRegistry registry;

    public LogParser(ParserRegistry registry) {
        this.registry = registry;
    }

    public Optional<SecurityLog> parse(String source, String line) {
        return registry.forSource(source).flatMap(parser -> parser.parse(line));
    }
}
