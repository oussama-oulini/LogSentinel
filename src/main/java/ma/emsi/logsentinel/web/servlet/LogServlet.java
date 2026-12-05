package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import ma.emsi.logsentinel.exception.ForbiddenException;
import ma.emsi.logsentinel.exception.ValidationException;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.service.LogService;
import ma.emsi.logsentinel.util.SearchCriteria;
import ma.emsi.logsentinel.web.Params;

/**
 * Security logs.
 *
 * <pre>
 * GET  /logs                 search (q, ip, type, severity, from, to, page)
 * GET  /logs/import          upload form (admin)
 * POST /logs/import          multipart: file, source=ssh|apache (admin)
 * POST /logs/{id}/delete     (admin)
 * </pre>
 */
@WebServlet("/logs/*")
@MultipartConfig(
        maxFileSize = LogServlet.MAX_FILE_SIZE,
        maxRequestSize = LogServlet.MAX_FILE_SIZE + 64 * 1024)
public class LogServlet extends AppServlet {
    static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    static final int PAGE_SIZE = 50;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser user = currentUser(request);
        if (path.isEmpty()) {
            search(request, response);
        } else if (path.equals(List.of("import"))) {
            requireAdmin(user);
            render(request, response, "logs/import");
        } else {
            throw notFound();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        List<String> path = segments(request);
        AppUser user = currentUser(request);
        if (path.equals(List.of("import"))) {
            importFile(request, response, user);
        } else if (path.size() == 2 && path.get(1).equals("delete")) {
            long id = id(path.get(0));
            perform(
                    request,
                    response,
                    "/logs",
                    () -> {
                        logs().deleteLog(user, id);
                        return "Log #" + id + " deleted";
                    });
        } else {
            throw notFound();
        }
    }

    private void search(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        int page = Math.max(0, Params.intOrDefault(request, "page", 0));
        SearchCriteria criteria =
                new SearchCriteria(
                        Params.string(request, "q"),
                        Params.string(request, "ip"),
                        Params.dayStart(request, "from"),
                        Params.dayEnd(request, "to"),
                        page,
                        PAGE_SIZE);
        List<SecurityLog> found =
                logs().search(
                                criteria,
                                Params.optionalEnum(request, "type", LogType.class),
                                Params.optionalEnum(request, "severity", Severity.class));
        request.setAttribute("logs", found);
        request.setAttribute("pageNumber", page);
        // A full page may be followed by more results (there is no count query for logs).
        request.setAttribute("hasNext", found.size() == PAGE_SIZE);
        exposeChoices(request);
        render(request, response, "logs/list");
    }

    private void importFile(HttpServletRequest request, HttpServletResponse response, AppUser user)
            throws ServletException, IOException {
        requireAdmin(user);
        Part file;
        try {
            file = request.getPart("file");
        } catch (IllegalStateException tooLarge) {
            throw new ValidationException("The file is larger than 10 MB");
        }
        String source = Params.string(request, "source");
        if (file == null || file.getSize() == 0) {
            renderInvalid(
                    request,
                    response,
                    "logs/import",
                    new ValidationException("Choose a non-empty log file"));
            return;
        }
        Path temporary = Files.createTempFile("logsentinel-import-", ".log");
        try {
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, temporary, StandardCopyOption.REPLACE_EXISTING);
            }
            perform(
                    request,
                    response,
                    "/logs",
                    () -> {
                        LogService.ImportResult result = logs().importFile(user, temporary, source);
                        return "Imported "
                                + result.logs().size()
                                + " log lines ("
                                + result.skippedLines()
                                + " unrecognized), "
                                + result.events().size()
                                + " security events raised";
                    });
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void requireAdmin(AppUser user) {
        if (!user.isAdmin()) {
            throw new ForbiddenException("Administrator role is required");
        }
    }

    private LogService logs() {
        return services().logService();
    }
}
