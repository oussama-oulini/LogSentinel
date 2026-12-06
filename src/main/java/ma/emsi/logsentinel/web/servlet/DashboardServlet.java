package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import ma.emsi.logsentinel.dao.StatsDao;
import ma.emsi.logsentinel.service.DashboardService;
import ma.emsi.logsentinel.web.ChartSpec;

/** GET /dashboard: key figures and charts, scoped to the user's role. */
@WebServlet("/dashboard")
public class DashboardServlet extends AppServlet {
    /** Must match chartjs.version in pom.xml (checked by DashboardServletTest). */
    static final String CHART_JS = "/webjars/chart.js/4.4.1/dist/chart.umd.js";

    static final List<String> SCRIPTS = List.of(CHART_JS, "/static/dashboard.js");

    private static final DateTimeFormatter DAY =
            DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH);

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        DashboardService.Dashboard dashboard =
                services().dashboardService().build(currentUser(request));
        request.setAttribute("dashboard", dashboard);
        request.setAttribute("trendChart", trend(dashboard).toJson());
        request.setAttribute(
                "statusChart", categories(dashboard.incidentsByStatus(), "Incidents", false));
        request.setAttribute(
                "severityChart",
                categories(dashboard.openBySeverity(), "Unresolved incidents", true));
        request.setAttribute("ipChart", top(dashboard.topSourceIps(), "Incidents"));
        request.setAttribute("ruleChart", top(dashboard.topRules(), "Security events"));
        request.setAttribute(
                "logTypeChart", categories(dashboard.logsByTypeLast7Days(), "Log lines", false));
        request.setAttribute("pageScripts", SCRIPTS);
        render(request, response, "dashboard");
    }

    static ChartSpec trend(DashboardService.Dashboard dashboard) {
        return new ChartSpec(
                "column",
                "Incidents created",
                dashboard.incidentsPerDay().stream().map(d -> DAY.format(d.day())).toList(),
                dashboard.incidentsPerDay().stream().map(DashboardService.DayCount::count).toList(),
                false);
    }

    static String categories(Map<? extends Enum<?>, Long> counts, String series, boolean ordinal) {
        return new ChartSpec(
                        "bar",
                        series,
                        counts.keySet().stream().map(Enum::name).toList(),
                        List.copyOf(counts.values()),
                        ordinal)
                .toJson();
    }

    static String top(List<StatsDao.Count> counts, String series) {
        return new ChartSpec(
                        "bar",
                        series,
                        counts.stream().map(StatsDao.Count::label).toList(),
                        counts.stream().map(StatsDao.Count::count).toList(),
                        false)
                .toJson();
    }
}
