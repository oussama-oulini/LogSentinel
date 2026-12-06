package ma.emsi.logsentinel.web.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import ma.emsi.logsentinel.export.CsvExporter;
import ma.emsi.logsentinel.export.ExportTable;
import ma.emsi.logsentinel.export.ExportTables;
import ma.emsi.logsentinel.export.PdfExporter;
import ma.emsi.logsentinel.model.AppUser;
import ma.emsi.logsentinel.web.Filters;
import ma.emsi.logsentinel.web.ViewFunctions;

/**
 * Downloads, with the same filters as the list pages:
 *
 * <pre>
 * GET /export/incidents.csv | incidents.pdf   (analysts get their own incidents only)
 * GET /export/logs.csv      | logs.pdf
 * </pre>
 *
 * Each export holds at most 10,000 rows, newest first.
 */
@WebServlet("/export/*")
public class ExportServlet extends AppServlet {
    private static final DateTimeFormatter FILE_STAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd-HHmm").withZone(ZoneOffset.UTC);

    private final Clock clock = Clock.systemUTC();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        List<String> path = segments(request);
        if (path.size() != 1) {
            throw notFound();
        }
        AppUser user = currentUser(request);
        ExportTable table =
                switch (path.get(0)) {
                    case "incidents.csv", "incidents.pdf" ->
                            ExportTables.incidents(
                                    services()
                                            .incidentService()
                                            .exportList(user, Filters.incidents(request, user)));
                    case "logs.csv", "logs.pdf" ->
                            ExportTables.logs(
                                    services()
                                            .logService()
                                            .exportList(
                                                    user,
                                                    Filters.logs(request, 0, 1),
                                                    Filters.logType(request),
                                                    Filters.severity(request)));
                    default -> throw notFound();
                };
        Instant now = clock.instant();
        String name = path.get(0).substring(0, path.get(0).indexOf('.'));
        if (path.get(0).endsWith(".csv")) {
            sendCsv(response, table, name + "-" + FILE_STAMP.format(now) + ".csv");
        } else {
            List<String> details = details(request, user, now);
            sendPdf(response, table, details, name + "-" + FILE_STAMP.format(now) + ".pdf");
        }
    }

    static List<String> details(HttpServletRequest request, AppUser user, Instant now) {
        List<String> filters = Filters.describe(request);
        return List.of(
                "Generated "
                        + ViewFunctions.datetime(now)
                        + " by "
                        + user.getUsername()
                        + " ("
                        + user.getRole().getName()
                        + ")",
                "Scope: "
                        + (user.isAdmin() ? "all records" : "incidents assigned to you; all logs"),
                "Filters: " + (filters.isEmpty() ? "none" : String.join(", ", filters)));
    }

    /** Built in memory first, so a failure still produces a proper error page. */
    private static void sendCsv(HttpServletResponse response, ExportTable table, String fileName)
            throws IOException {
        StringWriter csv = new StringWriter();
        CsvExporter.write(table, csv);
        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        download(response, "text/csv; charset=UTF-8", fileName, bytes);
    }

    private static void sendPdf(
            HttpServletResponse response, ExportTable table, List<String> details, String fileName)
            throws IOException {
        ByteArrayOutputStream pdf = new ByteArrayOutputStream();
        PdfExporter.write(table, details, pdf);
        download(response, "application/pdf", fileName, pdf.toByteArray());
    }

    private static void download(
            HttpServletResponse response, String contentType, String fileName, byte[] body)
            throws IOException {
        response.setContentType(contentType);
        // The file name is built from fixed words and a timestamp, so it needs no escaping.
        response.setHeader("Content-Disposition", "attachment; filename=\"" + fileName + "\"");
        response.setContentLength(body.length);
        response.getOutputStream().write(body);
    }
}
