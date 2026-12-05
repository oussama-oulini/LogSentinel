package ma.emsi.logsentinel.util;

import java.time.Instant;
import ma.emsi.logsentinel.dao.HistoryDao;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentHistory;
import ma.emsi.logsentinel.model.IncidentStatus;

public class HistoryHelper {
    private final HistoryDao historyDao;

    public HistoryHelper(HistoryDao historyDao) {
        this.historyDao = historyDao;
    }

    public void record(
            Incident incident,
            IncidentStatus previous,
            IncidentStatus next,
            AppUser changedBy,
            String comment) {
        IncidentHistory history = new IncidentHistory();
        history.setIncident(incident);
        history.setPreviousStatus(previous);
        history.setNewStatus(next);
        history.setChangedBy(changedBy == null ? "" : changedBy.getUsername());
        history.setComment(comment == null ? "" : comment);
        history.setChangedAt(Instant.now());
        historyDao.save(history);
    }

    public java.util.List<IncidentHistory> findByIncident(Long incidentId) {
        return historyDao.findByIncident(incidentId);
    }
}
