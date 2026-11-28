package ma.emsi.logsentinel.parser;

import ma.emsi.logsentinel.model.SecurityLog;

import java.util.Optional;

@FunctionalInterface
public interface LogLineParser {
    Optional<SecurityLog> parse(String line);
}
