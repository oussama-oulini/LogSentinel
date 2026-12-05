package ma.emsi.logsentinel.export;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import ma.emsi.logsentinel.model.Incident;
import ma.emsi.logsentinel.model.IncidentStatus;
import ma.emsi.logsentinel.model.LogType;
import ma.emsi.logsentinel.model.RoleName;
import ma.emsi.logsentinel.model.SecurityLog;
import ma.emsi.logsentinel.model.Severity;
import ma.emsi.logsentinel.support.TestData;
import org.junit.jupiter.api.Test;

class ExportersTest {
    @Test
    void quotesCellsOnlyWhenNeeded() {
        assertEquals("plain", CsvExporter.cell("plain"));
        assertEquals("\"a,b\"", CsvExporter.cell("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", CsvExporter.cell("say \"hi\""));
        assertEquals("\"two\nlines\"", CsvExporter.cell("two\nlines"));
        assertEquals("", CsvExporter.cell(null));
    }

    @Test
    void neutralizesSpreadsheetFormulas() {
        assertEquals(
                "'=HYPERLINK(\"x\")",
                CsvExporter.cell("=HYPERLINK(\"x\")")
                        .replace("\"\"", "\"")
                        .replaceAll("^\"|\"$", ""));
        assertEquals("'+cmd", CsvExporter.cell("+cmd"));
        assertEquals("'@SUM(A1)", CsvExporter.cell("@SUM(A1)"));
        assertEquals("'-1+1", CsvExporter.cell("-1+1"));
    }

    @Test
    void writesHeaderRowsWithBomAndCrlf() throws Exception {
        StringWriter out = new StringWriter();
        CsvExporter.write(ExportTables.incidents(List.of(incident())), out);

        String csv = out.toString();
        assertTrue(csv.startsWith("﻿ID,Title,Severity,Status,"));
        assertTrue(csv.contains("\r\n7,\"Brute force, SSH\",HIGH,OPEN,203.0.113.7,analyst2,"));
        assertTrue(csv.contains(",2026-12-05 10:15:30Z,"));
    }

    @Test
    void writesAPdfDocument() throws Exception {
        SecurityLog log = new SecurityLog();
        log.setId(1L);
        log.setType(LogType.LOGIN_FAILED);
        log.setSeverity(Severity.MEDIUM);
        log.setSourceIp("203.0.113.7");
        log.setSource("SSH");
        log.setRawLine("x".repeat(5_000));
        log.setOccurredAt(Instant.parse("2026-12-05T10:15:30Z"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        PdfExporter.write(ExportTables.logs(List.of(log)), List.of("Generated for a test"), out);

        String head = new String(out.toByteArray(), 0, 5, StandardCharsets.ISO_8859_1);
        assertEquals("%PDF-", head);
        assertTrue(out.size() > 500);
    }

    @Test
    void writesAPdfEvenWithoutRows() throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfExporter.write(ExportTables.incidents(List.of()), List.of(), out);
        assertTrue(out.size() > 0);
    }

    @Test
    void truncatesVeryLongCells() {
        String cut = PdfExporter.truncate("y".repeat(1_000));
        assertEquals(PdfExporter.MAX_CELL_LENGTH, cut.length());
        assertTrue(cut.endsWith("…"));
    }

    @Test
    void rejectsRowsOfTheWrongWidth() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ExportTable(
                                "t", List.of("a", "b"), new float[] {1, 1}, List.of(List.of("x"))));
    }

    private static Incident incident() {
        Incident incident = new Incident();
        incident.setId(7L);
        incident.setTitle("Brute force, SSH");
        incident.setSeverity(Severity.HIGH);
        incident.setStatus(IncidentStatus.OPEN);
        incident.setSourceIp("203.0.113.7");
        incident.setAssignedAnalyst(TestData.user(RoleName.ANALYST, 2L));
        incident.setCreatedAt(Instant.parse("2026-12-05T10:15:30Z"));
        return incident;
    }
}
