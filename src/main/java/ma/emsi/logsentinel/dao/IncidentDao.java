package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface IncidentDao extends GenericDao<Incident, Long> {
    long countOpenByAnalyst(Long analystId);

    Optional<Incident> findOpenForIpAndRule(String ipAddress, Long ruleId, Instant from);

    List<Incident> findByAssignedAnalyst(Long analystId);
}
