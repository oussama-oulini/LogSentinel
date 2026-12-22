package ma.emsi.logsentinel.web;

import jakarta.servlet.ServletContext;
import java.time.Clock;
import ma.emsi.logsentinel.dao.JpaEventDao;
import ma.emsi.logsentinel.dao.JpaHistoryDao;
import ma.emsi.logsentinel.dao.JpaIncidentDao;
import ma.emsi.logsentinel.dao.JpaLogDao;
import ma.emsi.logsentinel.dao.JpaNoteDao;
import ma.emsi.logsentinel.dao.JpaRoleDao;
import ma.emsi.logsentinel.dao.JpaRuleDao;
import ma.emsi.logsentinel.dao.JpaStatsDao;
import ma.emsi.logsentinel.dao.JpaUserDao;
import ma.emsi.logsentinel.dao.UserDao;
import ma.emsi.logsentinel.detection.RuleEvaluatorRegistry;
import ma.emsi.logsentinel.parser.ParserRegistry;
import ma.emsi.logsentinel.persistence.JpaPersistence;
import ma.emsi.logsentinel.service.AdminBootstrap;
import ma.emsi.logsentinel.service.AuthService;
import ma.emsi.logsentinel.service.DashboardService;
import ma.emsi.logsentinel.service.DetectionEngine;
import ma.emsi.logsentinel.service.IncidentService;
import ma.emsi.logsentinel.service.IncidentTriageService;
import ma.emsi.logsentinel.service.LogService;
import ma.emsi.logsentinel.service.NoteService;
import ma.emsi.logsentinel.service.RuleService;
import ma.emsi.logsentinel.service.UserService;
import ma.emsi.logsentinel.util.HistoryHelper;

/**
 * Every service of the application, built once at startup and shared by all servlets. The services
 * are stateless, so sharing them between request threads is safe.
 */
public record AppServices(
        UserDao users,
        AuthService auth,
        UserService userService,
        RuleService ruleService,
        LogService logService,
        IncidentService incidentService,
        IncidentTriageService incidentTriageService,
        NoteService noteService,
        DashboardService dashboardService,
        AdminBootstrap adminBootstrap) {

    public static final String ATTRIBUTE = AppServices.class.getName();

    /** Wires the DAOs and services on top of one shared persistence unit. */
    public static AppServices create(JpaPersistence persistence) {
        JpaUserDao userDao = new JpaUserDao(persistence);
        JpaRoleDao roleDao = new JpaRoleDao(persistence);
        JpaRuleDao ruleDao = new JpaRuleDao(persistence);
        JpaLogDao logDao = new JpaLogDao(persistence);
        JpaEventDao eventDao = new JpaEventDao(persistence);
        JpaIncidentDao incidentDao = new JpaIncidentDao(persistence);
        JpaNoteDao noteDao = new JpaNoteDao(persistence);
        JpaHistoryDao historyDao = new JpaHistoryDao(persistence);

        AuthService auth = new AuthService(userDao);
        IncidentService incidents =
                new IncidentService(
                        incidentDao, userDao, noteDao, new HistoryHelper(historyDao), persistence);
        DetectionEngine engine =
                new DetectionEngine(
                        ruleDao,
                        logDao,
                        eventDao,
                        new RuleEvaluatorRegistry(),
                        incidents,
                        persistence);
        return new AppServices(
                userDao,
                auth,
                new UserService(userDao, roleDao, auth, persistence),
                new RuleService(ruleDao),
                new LogService(logDao, new ParserRegistry(), engine, persistence),
                incidents,
                IncidentTriageService.fromEnvironment(),
                new NoteService(noteDao, incidentDao),
                new DashboardService(new JpaStatsDao(persistence), Clock.systemUTC()),
                new AdminBootstrap(userDao, roleDao, auth));
    }

    public static AppServices from(ServletContext context) {
        AppServices services = (AppServices) context.getAttribute(ATTRIBUTE);
        if (services == null) {
            throw new IllegalStateException("LogSentinel services are not initialized");
        }
        return services;
    }
}
