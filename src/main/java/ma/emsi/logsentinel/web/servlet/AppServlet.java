package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import ma.emsi.logsentinel.exception.BusinessRuleException;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.NotFoundException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.web.AppServices;
import ma.emsi.logsentinel.web.Flash;
import ma.emsi.logsentinel.web.WebAttributes;

/** Shared plumbing for the application servlets: rendering, redirects, flash messages, routing. */
public abstract class AppServlet extends HttpServlet {

    /** A state-changing action whose outcome is reported with a flash message. */
    @FunctionalInterface
    protected interface Action {
        String run() throws IOException;
    }

    protected AppServices services() {
        return AppServices.from(getServletContext());
    }

    /** The signed-in user, set by the authentication filter. */
    protected static AppUser currentUser(HttpServletRequest request) {
        AppUser user = (AppUser) request.getAttribute(WebAttributes.CURRENT_USER);
        if (user == null) {
            throw new ForbiddenException("Authentication is required");
        }
        return user;
    }

    protected static void render(
            HttpServletRequest request, HttpServletResponse response, String view)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(request, response);
    }

    protected static void redirect(
            HttpServletRequest request, HttpServletResponse response, String path)
            throws IOException {
        response.sendRedirect(request.getContextPath() + path);
    }

    protected static void flash(HttpServletRequest request, Flash flash) {
        request.getSession().setAttribute(WebAttributes.FLASH, flash);
    }

    /**
     * Runs {@code action} then redirects to {@code target} (post/redirect/get). A refused business
     * rule or invalid input becomes an error message on the next page; missing records and
     * permission errors propagate to the error filter.
     */
    protected static void perform(
            HttpServletRequest request, HttpServletResponse response, String target, Action action)
            throws IOException {
        try {
            flash(request, Flash.success(action.run()));
        } catch (ValidationException | BusinessRuleException exception) {
            flash(request, Flash.error(exception.getMessage()));
        }
        redirect(request, response, target);
    }

    /** Re-displays a form with the messages of a failed validation, as HTTP 400. */
    protected static void renderInvalid(
            HttpServletRequest request,
            HttpServletResponse response,
            String view,
            ValidationException exception)
            throws ServletException, IOException {
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        request.setAttribute("error", exception.getMessage());
        request.setAttribute("fieldErrors", exception.getFieldErrors());
        render(request, response, view);
    }

    /** Makes the enum values available to the views for select boxes. */
    protected static void exposeChoices(HttpServletRequest request) {
        request.setAttribute("severities", ma.emsi.logsentinel.model.Severity.values());
        request.setAttribute("statuses", ma.emsi.logsentinel.model.IncidentStatus.values());
        request.setAttribute("ruleTypes", ma.emsi.logsentinel.model.RuleType.values());
        request.setAttribute("logTypes", ma.emsi.logsentinel.model.LogType.values());
        request.setAttribute("roles", ma.emsi.logsentinel.model.RoleName.values());
    }

    /** The path segments after the servlet mapping: {@code /12/edit} gives {@code [12, edit]}. */
    protected static List<String> segments(HttpServletRequest request) {
        String path = request.getPathInfo();
        if (path == null || path.equals("/")) {
            return List.of();
        }
        return List.of(path.substring(1).split("/", -1));
    }

    /** Parses an identifier from the URL; anything else means the page does not exist. */
    protected static long id(String segment) {
        try {
            long id = Long.parseLong(segment);
            if (id > 0) {
                return id;
            }
        } catch (NumberFormatException ignored) {
            // Falls through to 404.
        }
        throw new NotFoundException("Page not found");
    }

    protected static NotFoundException notFound() {
        return new NotFoundException("Page not found");
    }
}
