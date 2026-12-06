package ma.emsi.logsentinel.export;

import java.io.IOException;
import java.io.Writer;
import java.util.List;

/**
 * Writes RFC 4180 CSV. Cells are quoted when needed, and a cell that a spreadsheet would run as a
 * formula (starting with {@code = + - @}, tab or carriage return) is prefixed with an apostrophe:
 * log lines come from attackers, so an export must not become a CSV-injection payload.
 */
public final class CsvExporter {
    /** Lets Excel detect UTF-8 when the file is double-clicked. */
    static final char BYTE_ORDER_MARK = '﻿';

    private CsvExporter() {}

    public static void write(ExportTable table, Writer out) throws IOException {
        out.write(BYTE_ORDER_MARK);
        writeRow(table.headers(), out);
        for (List<String> row : table.rows()) {
            writeRow(row, out);
        }
        out.flush();
    }

    private static void writeRow(List<String> cells, Writer out) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.write(',');
            }
            out.write(cell(cells.get(i)));
        }
        out.write("\r\n");
    }

    static String cell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        String safe = startsLikeFormula(value) ? "'" + value : value;
        boolean quote =
                safe.indexOf(',') >= 0
                        || safe.indexOf('"') >= 0
                        || safe.indexOf('\n') >= 0
                        || safe.indexOf('\r') >= 0
                        || !safe.equals(safe.strip());
        return quote ? '"' + safe.replace("\"", "\"\"") + '"' : safe;
    }

    private static boolean startsLikeFormula(String value) {
        char first = value.charAt(0);
        return first == '='
                || first == '+'
                || first == '-'
                || first == '@'
                || first == '\t'
                || first == '\r';
    }
}
