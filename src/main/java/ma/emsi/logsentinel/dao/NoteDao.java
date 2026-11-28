package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.InvestigationNote;

import java.util.List;

public interface NoteDao extends GenericDao<InvestigationNote, Long> {
    List<InvestigationNote> findByIncident(Long incidentId);

    boolean existsForIncident(Long incidentId);
}
