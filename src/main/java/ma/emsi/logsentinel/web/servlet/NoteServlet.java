package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.InvestigationNote;
import ma.emsi.logsentinel.web.Params;

/**
 * Investigation notes (adding one goes through {@code /incidents/{id}/notes}).
 *
 * <pre>
 * POST /notes/{id}/edit     content=...
 * POST /notes/{id}/delete
 * </pre>
 */
@WebServlet("/notes/*")
public class NoteServlet extends AppServlet {

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        List<String> path = segments(request);
        if (path.size() != 2) {
            throw notFound();
        }
        AppUser user = currentUser(request);
        long noteId = id(path.get(0));
        // Only used to choose the page to return to; the service checks access to the note.
        Long incidentId = Params.optionalLong(request, "incidentId");
        String target =
                incidentId != null && incidentId > 0
                        ? "/incidents/" + incidentId + "#notes"
                        : "/incidents";
        switch (path.get(1)) {
            case "edit" -> {
                String content = request.getParameter("content");
                perform(
                        request,
                        response,
                        target,
                        () -> {
                            InvestigationNote note =
                                    services().noteService().edit(user, noteId, content);
                            return "Note #" + note.getId() + " updated";
                        });
            }
            case "delete" ->
                    perform(
                            request,
                            response,
                            target,
                            () -> {
                                services().noteService().delete(user, noteId);
                                return "Note deleted";
                            });
            default -> throw notFound();
        }
    }
}
