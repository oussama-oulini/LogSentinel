package ma.emsi.logsentinel.web;

import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.util.SearchCriteria;

/**
 * Reads the search filters of the incident and log pages. The list pages and the exports use the
 * same parameters, so an export always contains what the page showed (without pagination).
 */
public final class Filters {
    private static final Set<String> NOT_FILTERS = Set.of("page", "size");

    private Filters() {}

    /** {@code status, severity, analystId (admins only), ip, q, from, to, page, size}. */
    public static IncidentFilter incidents(HttpServletRequest request, AppUser user) {
        return new IncidentFilter(
                Params.optionalEnum(request, "status", IncidentStatus.class),
                Params.optionalEnum(request, "severity", Severity.class),
                user.isAdmin() ? Params.optionalLong(request, "analystId") : null,
                Params.string(request, "ip"),
                Params.string(request, "q"),
                Params.dayStart(request, "from"),
                Params.dayEnd(request, "to"),
                Params.intOrDefault(request, "page", 0),
                Params.intOrDefault(request, "size", 20));
    }

    /** {@code q, ip, from, to}; the type and severity are read separately. */
    public static SearchCriteria logs(HttpServletRequest request, int page, int size) {
        return new SearchCriteria(
                Params.string(request, "q"),
                Params.string(request, "ip"),
                Params.dayStart(request, "from"),
                Params.dayEnd(request, "to"),
                page,
                size);
    }

    public static LogType logType(HttpServletRequest request) {
        return Params.optionalEnum(request, "type", LogType.class);
    }

    public static Severity severity(HttpServletRequest request) {
        return Params.optionalEnum(request, "severity", Severity.class);
    }

    /** {@code name=value} for every non-empty filter parameter, for report headers. */
    public static List<String> describe(HttpServletRequest request) {
        List<String> parts = new ArrayList<>();
        request.getParameterMap().keySet().stream()
                .sorted()
                .filter(name -> !NOT_FILTERS.contains(name))
                .forEach(
                        name -> {
                            String value = Params.string(request, name);
                            if (value != null) {
                                parts.add(name + "=" + value);
                            }
                        });
        return parts;
    }
}
