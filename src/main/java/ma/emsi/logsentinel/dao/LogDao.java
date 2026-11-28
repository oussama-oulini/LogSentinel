package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.util.SearchCriteria;

import java.time.Instant;
import java.util.List;

public interface LogDao extends CreateOnlyDao<SecurityLog, Long> {
    List<SecurityLog> search(SearchCriteria criteria, LogType type, Severity severity);

    long countFailedLoginsPerIp(String ipAddress, Instant from, Instant to);

    void deleteById(Long id);
}
