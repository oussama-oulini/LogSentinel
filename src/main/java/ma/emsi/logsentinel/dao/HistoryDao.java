package ma.emsi.logsentinel.dao;

import java.util.List;
import ma.emsi.logsentinel.model.IncidentHistory;

public interface HistoryDao extends CreateOnlyDao<IncidentHistory, Long> {
    /** The audit trail of one incident, oldest change first. */
    List<IncidentHistory> findByIncident(Long incidentId);
}
