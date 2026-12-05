package ma.emsi.logsentinel.dao;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.util.Page;

public interface IncidentDao extends GenericDao<Incident, Long> {
    long countOpenByAnalyst(Long analystId);

    Optional<Incident> findOpenForIpAndRule(String ipAddress, Long ruleId, Instant from);

    List<Incident> findByAssignedAnalyst(Long analystId);

    /**
     * One page of incidents matching {@code filter}, newest first. The events collection of the
     * returned incidents is not loaded; use {@link #findById} for the detail view.
     */
    Page<Incident> search(IncidentFilter filter);
}
