package ma.emsi.logsentinel.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentHistory;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.InvestigationNote;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.Role;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.model.SecurityEvent;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.persistence.JpaPersistence;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.util.Page;
import ma.emsi.logsentinel.util.SearchCriteria;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

@EnabledIfEnvironmentVariable(named = "LOGSENTINEL_TEST_DATABASE", matches = "true")
class JpaDaoPostgresTest {
    @Test
    void persistsEntitiesAndRunsCustomQueries() {
        try (JpaPersistence persistence = JpaPersistence.fromEnvironment()) {
            String suffix = UUID.randomUUID().toString();
            // The database is shared between runs, so every value this test queries by is unique.
            String ip = uniqueDocumentationIp();
            JpaUserDao users = new JpaUserDao(persistence);
            JpaRuleDao rules = new JpaRuleDao(persistence);
            JpaLogDao logs = new JpaLogDao(persistence);
            JpaEventDao events = new JpaEventDao(persistence);
            JpaIncidentDao incidents = new JpaIncidentDao(persistence);
            JpaNoteDao notes = new JpaNoteDao(persistence);
            JpaHistoryDao history = new JpaHistoryDao(persistence);

            AppUser analyst = new AppUser();
            analyst.setUsername("analyst-" + suffix);
            analyst.setEmail(suffix + "@example.test");
            analyst.setPasswordHash("test-hash");
            analyst.setRole(new Role(2L, RoleName.ANALYST));
            analyst.setActive(true);
            analyst.setCreatedAt(Instant.now());
            analyst = users.save(analyst);

            DetectionRule rule = new DetectionRule();
            rule.setName("test-rule-" + suffix);
            rule.setType(RuleType.THRESHOLD_COUNT);
            rule.setSeverity(Severity.HIGH);
            rule.setThreshold(3);
            rule.setTimeWindowMinutes(10);
            // Disabled: the database is shared, and an enabled test rule would fire on real
            // imports.
            rule.setEnabled(false);
            rule.setCreatedAt(Instant.now());
            rule = rules.save(rule);

            SecurityLog log = new SecurityLog();
            log.setType(LogType.LOGIN_FAILED);
            log.setSeverity(Severity.MEDIUM);
            log.setSourceIp(ip);
            log.setRawLine("test failed login " + suffix);
            log.setSource("integration-test");
            log.setUsername("test-user");
            log.setDescription("failed login");
            log.setOccurredAt(Instant.now());
            log.setImportedAt(Instant.now());
            log = logs.save(log);

            assertEquals(
                    1,
                    logs.search(
                                    new SearchCriteria(null, ip, null, null, 0, 10),
                                    LogType.LOGIN_FAILED,
                                    Severity.MEDIUM)
                            .size());
            assertEquals(
                    1,
                    logs.search(
                                    new SearchCriteria("FAILED Login", ip, null, null, 0, 10),
                                    null,
                                    null)
                            .size());
            assertEquals(
                    0,
                    logs.search(
                                    new SearchCriteria("failed%login", ip, null, null, 0, 10),
                                    null,
                                    null)
                            .size());
            assertEquals(
                    1,
                    logs.countFailedLoginsPerIp(
                            ip, Instant.now().minusSeconds(10), Instant.now().plusSeconds(10)));

            SecurityEvent event = new SecurityEvent();
            event.setRule(rule);
            event.setSourceIp(ip);
            event.setSeverity(Severity.HIGH);
            event.setDetectedAt(Instant.now());
            event.setDescription("test detection");
            event.setEvidenceLogs(Set.of(log));
            event = events.save(event);

            Incident incident = new Incident();
            incident.setTitle("test incident " + suffix);
            incident.setDescription("integration test");
            incident.setSeverity(Severity.HIGH);
            incident.setStatus(IncidentStatus.OPEN);
            incident.setAssignedAnalyst(analyst);
            incident.setRule(rule);
            incident.setSourceIp(ip);
            incident.setCreatedAt(Instant.now());
            incident.getEvents().add(event);
            incident = incidents.save(incident);

            Incident found =
                    incidents
                            .findOpenForIpAndRule(ip, rule.getId(), Instant.now().minusSeconds(60))
                            .orElseThrow();
            assertEquals(incident.getId(), found.getId());
            assertEquals(1, found.getEvents().size());
            assertEquals(1, incidents.countOpenByAnalyst(analyst.getId()));

            InvestigationNote note = new InvestigationNote();
            note.setIncident(found);
            note.setAuthor(analyst);
            note.setContent("investigation note");
            notes.save(note);
            assertTrue(notes.existsForIncident(found.getId()));

            IncidentHistory entry = new IncidentHistory();
            entry.setIncident(found);
            entry.setPreviousStatus(null);
            entry.setNewStatus(IncidentStatus.OPEN);
            entry.setChangedBy(analyst.getUsername());
            entry.setComment("created");
            entry.setChangedAt(Instant.now());
            IncidentHistory savedEntry = history.save(entry);
            assertTrue(
                    history.findAll().stream()
                            .anyMatch(item -> item.getId().equals(savedEntry.getId())));

            Page<Incident> page =
                    incidents.search(
                            new IncidentFilter(
                                    IncidentStatus.OPEN,
                                    null,
                                    analyst.getId(),
                                    ip,
                                    "TEST INCIDENT",
                                    null,
                                    null,
                                    0,
                                    10));
            assertEquals(1, page.totalElements());
            assertEquals(incident.getId(), page.content().get(0).getId());
            assertTrue(users.hasActivity(analyst.getId()));
            assertTrue(rules.isReferenced(rule.getId()));
            assertTrue(new JpaRoleDao(persistence).findByName(RoleName.ADMIN).isPresent());

            // Regression: an incident read in one request and saved in another (as the web
            // layer does for a status change) must not touch its events' lazy evidence logs.
            Incident detached = incidents.findById(incident.getId()).orElseThrow();
            detached.setStatus(IncidentStatus.IN_PROGRESS);
            incidents.save(detached);
            Incident reloaded = incidents.findById(incident.getId()).orElseThrow();
            assertEquals(IncidentStatus.IN_PROGRESS, reloaded.getStatus());
            assertEquals(1, reloaded.getEvents().size());

            Long eventId = event.getId();
            incidents.delete(incident.getId());
            assertTrue(incidents.findById(incident.getId()).isEmpty());
            assertTrue(events.findById(eventId).orElseThrow().getIncident() == null);
            assertTrue(notes.findByIncident(found.getId()).isEmpty());
        }
    }

    /** An address in the IPv6 documentation range 2001:db8::/32, random enough per run. */
    private static String uniqueDocumentationIp() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        return String.format(
                "2001:db8:%x:%x:%x::1",
                random.nextInt(0x10000), random.nextInt(0x10000), random.nextInt(0x10000));
    }
}
