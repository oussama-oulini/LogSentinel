package ma.emsi.logsentinel.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import ma.emsi.logsentinel.dao.LogDao;
import ma.emsi.logsentinel.exception.AppException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.parser.LogLineParser;
import ma.emsi.logsentinel.parser.ParserRegistry;
import ma.emsi.logsentinel.persistence.TransactionRunner;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.SearchCriteria;
import ma.emsi.logsentinel.util.Validator;

public class LogService {
    private final LogDao logDao;
    private final ParserRegistry parserRegistry;
    private final DetectionEngine detectionEngine;
    private final TransactionRunner transactions;

    public LogService(
            LogDao logDao,
            ParserRegistry parserRegistry,
            DetectionEngine detectionEngine,
            TransactionRunner transactions) {
        this.logDao = logDao;
        this.parserRegistry = parserRegistry;
        this.detectionEngine = detectionEngine;
        this.transactions = transactions;
    }

    /** What one import stored and which security events it raised. */
    public record ImportResult(
            List<SecurityLog> logs, List<SecurityEvent> events, int skippedLines) {}

    /**
     * Parses a log file, stores every recognized line and runs the detection rules on each one, in
     * the order the lines occurred. The import is atomic: if any step fails, nothing is kept.
     */
    public ImportResult importFile(AppUser admin, Path path, String source) {
        PermissionChecker.requireAdmin(admin);
        Validator.requireNonNull(path, "Log file");
        LogLineParser parser =
                parserRegistry
                        .forSource(source)
                        .orElseThrow(
                                () -> new ValidationException("Unsupported log source: " + source));
        List<String> lines;
        try {
            // Invalid UTF-8 bytes in an uploaded file become U+FFFD instead of failing the import.
            lines = new String(Files.readAllBytes(path), StandardCharsets.UTF_8).lines().toList();
        } catch (IOException exception) {
            throw new AppException("Could not read log file", exception);
        }

        List<SecurityLog> parsed = new ArrayList<>();
        int skipped = 0;
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            Optional<SecurityLog> log = parser.parse(line);
            if (log.isPresent()) {
                parsed.add(log.get());
            } else {
                skipped++;
            }
        }
        // Time-window rules count earlier logs, so evaluate in chronological order.
        parsed.sort(Comparator.comparing(SecurityLog::getOccurredAt));
        int skippedLines = skipped;

        return transactions.inTransaction(
                () -> {
                    List<SecurityEvent> events = new ArrayList<>();
                    for (SecurityLog log : parsed) {
                        logDao.save(log);
                        events.addAll(detectionEngine.evaluate(log));
                    }
                    return new ImportResult(List.copyOf(parsed), List.copyOf(events), skippedLines);
                });
    }

    public List<SecurityLog> search(SearchCriteria criteria, LogType type, Severity severity) {
        return logDao.search(criteria, type, severity);
    }

    public static final int MAX_EXPORT_ROWS = 10_000;

    /** Logs matching the criteria (its page is ignored), newest first, for CSV/PDF export. */
    public List<SecurityLog> exportList(
            AppUser user, SearchCriteria criteria, LogType type, Severity severity) {
        PermissionChecker.requireUser(user);
        SearchCriteria all =
                criteria == null
                        ? new SearchCriteria(null, null, null, null, 0, MAX_EXPORT_ROWS)
                        : new SearchCriteria(
                                criteria.keyword(),
                                criteria.ipAddress(),
                                criteria.from(),
                                criteria.to(),
                                0,
                                MAX_EXPORT_ROWS);
        return logDao.search(all, type, severity);
    }

    public void deleteLog(AppUser admin, Long logId) {
        PermissionChecker.requireAdmin(admin);
        logDao.deleteById(logId);
    }
}
