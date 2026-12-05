package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.service.UserService;
import ma.emsi.logsentinel.service.dto.UserForm;
import ma.emsi.logsentinel.web.Flash;
import ma.emsi.logsentinel.web.Params;

/**
 * Account management, under {@code /admin} (administrators only, see {@code AdminFilter}).
 *
 * <pre>
 * GET  /admin/users                 list
 * GET  /admin/users/new             form
 * POST /admin/users/new
 * GET  /admin/users/{id}/edit       form
 * POST /admin/users/{id}/edit
 * POST /admin/users/{id}/enable | disable | delete
 * </pre>
 */
@WebServlet("/admin/users/*")
public class UserServlet extends AppServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser actor = currentUser(request);
        if (path.isEmpty()) {
            request.setAttribute("users", users().findAll(actor));
            render(request, response, "users/list");
        } else if (path.equals(List.of("new"))) {
            UserForm form = new UserForm();
            form.setRole(RoleName.ANALYST);
            showForm(request, response, form, null);
        } else if (path.size() == 2 && path.get(1).equals("edit")) {
            long id = id(path.get(0));
            AppUser user = users().findById(actor, id);
            UserForm form =
                    new UserForm(
                            user.getUsername(), user.getEmail(), null, user.getRole().getName());
            form.setActive(user.isActive());
            showForm(request, response, form, id);
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser actor = currentUser(request);
        if (path.equals(List.of("new"))) {
            save(request, response, actor, null);
            return;
        }
        if (path.size() != 2) {
            throw notFound();
        }
        long id = id(path.get(0));
        switch (path.get(1)) {
            case "edit" -> save(request, response, actor, id);
            case "enable" ->
                    perform(
                            request,
                            response,
                            "/admin/users",
                            () ->
                                    "Account "
                                            + users().enable(actor, id).getUsername()
                                            + " enabled");
            case "disable" ->
                    perform(
                            request,
                            response,
                            "/admin/users",
                            () -> {
                                users().disable(actor, id);
                                return "Account disabled";
                            });
            case "delete" ->
                    perform(
                            request,
                            response,
                            "/admin/users",
                            () -> {
                                users().delete(actor, id);
                                return "Account deleted";
                            });
            default -> throw notFound();
        }
    }

    private void save(
            HttpServletRequest request, HttpServletResponse response, AppUser actor, Long id)
            throws ServletException, IOException {
        UserForm form = new UserForm();
        form.setUsername(Params.string(request, "username"));
        form.setEmail(Params.string(request, "email"));
        form.setPassword(Params.raw(request, "password"));
        form.setRole(Params.optionalEnum(request, "role", RoleName.class));
        form.setActive(Params.flag(request, "active"));
        try {
            if (id == null) {
                users().create(actor, form);
                flash(request, Flash.success("Account " + form.getUsername() + " created"));
            } else {
                users().update(actor, id, form);
                flash(request, Flash.success("Account " + form.getUsername() + " updated"));
            }
            redirect(request, response, "/admin/users");
        } catch (ValidationException exception) {
            // The password is never sent back to the browser.
            form.setPassword(null);
            request.setAttribute("form", form);
            request.setAttribute("userId", id);
            exposeChoices(request);
            renderInvalid(request, response, "users/form", exception);
        }
    }

    private void showForm(
            HttpServletRequest request, HttpServletResponse response, UserForm form, Long id)
            throws ServletException, IOException {
        request.setAttribute("form", form);
        request.setAttribute("userId", id);
        exposeChoices(request);
        render(request, response, "users/form");
    }

    private UserService users() {
        return services().userService();
    }
}
