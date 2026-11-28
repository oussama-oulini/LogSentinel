package ma.emsi.logsentinel.service;

import ma.emsi.logsentinel.dao.LogDao;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.parser.ParserRegistry;
import ma.emsi.logsentinel.util.PermissionChecker;
import ma.emsi.logsentinel.util.SearchCriteria;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class LogService {
    private final LogDao logDao;
    private final ParserRegistry parserRegistry;

    public LogService(LogDao logDao, ParserRegistry parserRegistry) {
        this.logDao = logDao;
        this.parserRegistry = parserRegistry;
    }

    public List<SecurityLog> importFile(AppUser admin, Path path, String source) {
        PermissionChecker.requireAdmin(admin);
        try {
            var parser = parserRegistry.forSource(source)
                    .orElseThrow(() -> new IllegalArgumentException("Unsupported log source: " + source));
            List<SecurityLog> logs = Files.readAllLines(path).stream()
                    .map(parser::parse)
                    .flatMap(java.util.Optional::stream)
                    .toList();
            logs.forEach(logDao::save);
            return logs;
        } catch (java.io.IOException exception) {
            throw new ma.emsi.logsentinel.exception.AppException(
                    "Could not read log file", exception);
        }
    }

    public List<SecurityLog> search(SearchCriteria criteria,
                                    LogType type, Severity severity) {
        return logDao.search(criteria, type, severity);
    }

    public void deleteLog(AppUser admin, Long logId) {
        PermissionChecker.requireAdmin(admin);
        logDao.deleteById(logId);
    }
}
