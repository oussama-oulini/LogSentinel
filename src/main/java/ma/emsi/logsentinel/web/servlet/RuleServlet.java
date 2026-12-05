package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.DetectionRule;
import ma.emsi.logsentinel.model.RuleType;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.service.RuleService;
import ma.emsi.logsentinel.web.Flash;
import ma.emsi.logsentinel.web.Params;

/**
 * Detection rules: every user can read them, administrators manage them.
 *
 * <pre>
 * GET  /rules                   list
 * GET  /rules/new               form (admin)
 * POST /rules/new
 * GET  /rules/{id}/edit         form (admin)
 * POST /rules/{id}/edit
 * POST /rules/{id}/enable | disable | delete
 * </pre>
 */
@WebServlet("/rules/*")
public class RuleServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser user = currentUser(request);
        if (path.isEmpty()) {
            request.setAttribute("rules", rules().findAll(user));
            render(request, response, "rules/list");
        } else if (path.equals(List.of("new"))) {
            requireAdmin(user);
            DetectionRule rule = new DetectionRule();
            rule.setEnabled(true);
            rule.setThreshold(1);
            rule.setTimeWindowMinutes(10);
            showForm(request, response, rule);
        } else if (path.size() == 2 && path.get(1).equals("edit")) {
            requireAdmin(user);
            showForm(request, response, rules().findById(user, id(path.get(0))));
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser user = currentUser(request);
        if (path.equals(List.of("new"))) {
            save(request, response, user, null);
            return;
        }
        if (path.size() != 2) {
            throw notFound();
        }
        long id = id(path.get(0));
        switch (path.get(1)) {
            case "edit" -> save(request, response, user, id);
            case "enable", "disable" -> {
                boolean enabled = path.get(1).equals("enable");
                perform(
                        request,
                        response,
                        "/rules",
                        () ->
                                "Rule \""
                                        + rules().setEnabled(user, id, enabled).getName()
                                        + "\" "
                                        + (enabled ? "enabled" : "disabled"));
            }
            case "delete" ->
                    perform(
                            request,
                            response,
                            "/rules",
                            () -> {
                                rules().delete(user, id);
                                return "Rule deleted";
                            });
            default -> throw notFound();
        }
    }

    private void save(
            HttpServletRequest request, HttpServletResponse response, AppUser user, Long id)
            throws ServletException, IOException {
        DetectionRule rule = readForm(request);
        try {
            if (id == null) {
                rules().create(user, rule);
                flash(request, Flash.success("Rule created"));
            } else {
                rules().update(user, id, rule);
                flash(request, Flash.success("Rule updated"));
            }
            redirect(request, response, "/rules");
        } catch (ValidationException exception) {
            rule.setId(id);
            request.setAttribute("rule", rule);
            exposeChoices(request);
            renderInvalid(request, response, "rules/form", exception);
        }
    }

    private void showForm(
            HttpServletRequest request, HttpServletResponse response, DetectionRule rule)
            throws ServletException, IOException {
        request.setAttribute("rule", rule);
        exposeChoices(request);
        render(request, response, "rules/form");
    }

    private static DetectionRule readForm(HttpServletRequest request) {
        DetectionRule rule = new DetectionRule();
        rule.setName(Params.string(request, "name"));
        rule.setType(Params.optionalEnum(request, "type", RuleType.class));
        rule.setSeverity(Params.optionalEnum(request, "severity", Severity.class));
        rule.setThreshold(Params.intOrDefault(request, "threshold", 0));
        rule.setTimeWindowMinutes(Params.intOrDefault(request, "timeWindowMinutes", 0));
        rule.setPattern(Params.string(request, "pattern"));
        rule.setEnabled(Params.flag(request, "enabled"));
        return rule;
    }

    private static void requireAdmin(AppUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Administrator role is required");
        }
    }

    private RuleService rules() {
        return services().ruleService();
    }
}
