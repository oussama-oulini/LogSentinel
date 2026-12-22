package ma.emsi.logsentinel.web.servlet;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.service.IncidentService;
import ma.emsi.logsentinel.service.IncidentTriageService;
import ma.emsi.logsentinel.service.TriageException;
import ma.emsi.logsentinel.service.dto.IncidentForm;
import ma.emsi.logsentinel.util.IncidentFilter;
import ma.emsi.logsentinel.web.Filters;
import ma.emsi.logsentinel.web.Flash;
import ma.emsi.logsentinel.web.Params;

/**
 * Incidents.
 *
 * <pre>
 * GET  /incidents                 list, filters and pagination
 * GET  /incidents/new             form to report an incident (admin)
 * POST /incidents/new
 * GET  /incidents/{id}            detail, events, notes and history
 * GET  /incidents/{id}/edit       edit form
 * POST /incidents/{id}/edit
 * POST /incidents/{id}/status     change status (status=...)
 * POST /incidents/{id}/assign     reassign (analystId=..., admin)
 * POST /incidents/{id}/delete     delete (admin)
 * POST /incidents/{id}/notes      add an investigation note (content=...)
 * POST /incidents/{id}/ai-triage  generate advisory Ollama triage
 * </pre>
 */
@WebServlet("/incidents/*")
public class IncidentServlet extends AppServlet {
    private static final ObjectMapper JSON = new ObjectMapper();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser user = currentUser(request);
        if (path.isEmpty()) {
            list(request, response, user);
        } else if (path.equals(List.of("new"))) {
            if (!user.isAdmin()) {
                throw new ForbiddenException("Administrator role is required");
            }
            showForm(request, response, new IncidentForm(), null);
        } else if (path.size() == 1) {
            detail(request, response, user, id(path.get(0)));
        } else if (path.size() == 2 && path.get(1).equals("edit")) {
            long id = id(path.get(0));
            Incident incident = incidents().findById(user, id);
            IncidentForm form =
                    new IncidentForm(
                            incident.getTitle(),
                            incident.getDescription(),
                            incident.getSeverity(),
                            incident.getSourceIp());
            showForm(request, response, form, id);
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
            IncidentForm form = readForm(request);
            form.setAnalystId(Params.optionalLong(request, "analystId"));
            try {
                Incident created = incidents().createManual(user, form);
                flash(request, Flash.success("Incident reported"));
                redirect(request, response, "/incidents/" + created.getId());
            } catch (ValidationException exception) {
                request.setAttribute("form", form);
                exposeFormChoices(request, user);
                renderInvalid(request, response, "incidents/form", exception);
            }
            return;
        }
        if (path.size() != 2) {
            throw notFound();
        }
        long id = id(path.get(0));
        String target = "/incidents/" + id;
        switch (path.get(1)) {
            case "ai-triage" -> triage(request, response, user, id);
            case "edit" -> {
                IncidentForm form = readForm(request);
                try {
                    incidents().update(user, id, form);
                    flash(request, Flash.success("Incident updated"));
                    redirect(request, response, target);
                } catch (ValidationException exception) {
                    request.setAttribute("form", form);
                    request.setAttribute("incidentId", id);
                    exposeFormChoices(request, user);
                    renderInvalid(request, response, "incidents/form", exception);
                }
            }
            case "status" -> {
                IncidentStatus status =
                        Params.optionalEnum(request, "status", IncidentStatus.class);
                perform(
                        request,
                        response,
                        target,
                        () -> {
                            incidents().changeStatus(user, id, status);
                            return "Status changed to " + status;
                        });
            }
            case "assign" -> {
                Long analystId = Params.optionalLong(request, "analystId");
                perform(
                        request,
                        response,
                        target,
                        () ->
                                "Incident reassigned to "
                                        + incidents()
                                                .reassign(user, id, analystId)
                                                .getAssignedAnalyst()
                                                .getUsername());
            }
            case "delete" ->
                    perform(
                            request,
                            response,
                            "/incidents",
                            () -> {
                                incidents().delete(user, id);
                                return "Incident #" + id + " deleted";
                            });
            case "notes" -> {
                String content = request.getParameter("content");
                perform(
                        request,
                        response,
                        target + "#notes",
                        () -> {
                            services().noteService().add(user, id, content);
                            return "Note added";
                        });
            }
            default -> throw notFound();
        }
    }

    private void triage(
            HttpServletRequest request, HttpServletResponse response, AppUser user, long incidentId)
            throws IOException {
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        Incident incident = incidents().findById(user, incidentId);
        try {
            IncidentTriageService.TriageResult result =
                    services().incidentTriageService().generate(incident);
            response.setStatus(HttpServletResponse.SC_OK);
            JSON.writeValue(response.getOutputStream(), result);
        } catch (TriageException exception) {
            response.setStatus(exception.getStatusCode());
            JSON.writeValue(response.getOutputStream(), Map.of("error", exception.getMessage()));
        }
    }

    private void list(HttpServletRequest request, HttpServletResponse response, AppUser user)
            throws ServletException, IOException {
        IncidentFilter filter = Filters.incidents(request, user);
        request.setAttribute("page", incidents().search(user, filter));
        exposeFormChoices(request, user);
        render(request, response, "incidents/list");
    }

    private void detail(
            HttpServletRequest request, HttpServletResponse response, AppUser user, long id)
            throws ServletException, IOException {
        Incident incident = incidents().findById(user, id);
        request.setAttribute("incident", incident);
        request.setAttribute("notes", services().noteService().listByIncident(user, id));
        request.setAttribute("history", incidents().history(user, id));
        request.setAttribute("nextStatuses", nextStatuses(incident, user));
        if (user.isAdmin()) {
            request.setAttribute("analysts", services().users().findActiveAnalysts());
        }
        render(request, response, "incidents/detail");
    }

    /** The statuses this user can move the incident to; RESOLVED also needs a note. */
    static List<IncidentStatus> nextStatuses(Incident incident, AppUser user) {
        return Arrays.stream(IncidentStatus.values())
                .filter(next -> incident.getStatus().canTransitionTo(next, incident.getSeverity()))
                .filter(next -> next != IncidentStatus.UNDER_REVIEW || user.isAdmin())
                .toList();
    }

    private void showForm(
            HttpServletRequest request,
            HttpServletResponse response,
            IncidentForm form,
            Long incidentId)
            throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("incidentId", incidentId);
        exposeFormChoices(request, currentUser(request));
        render(request, response, "incidents/form");
    }

    private void exposeFormChoices(HttpServletRequest request, AppUser user) {
        exposeChoices(request);
        if (user.isAdmin()) {
            request.setAttribute("analysts", services().users().findActiveAnalysts());
        }
    }

    private static IncidentForm readForm(HttpServletRequest request) {
        IncidentForm form = new IncidentForm();
        form.setTitle(Params.string(request, "title"));
        form.setDescription(Params.string(request, "description"));
        form.setSeverity(Params.optionalEnum(request, "severity", Severity.class));
        form.setSourceIp(Params.string(request, "sourceIp"));
        return form;
    }

    private IncidentService incidents() {
        return services().incidentService();
    }
}
