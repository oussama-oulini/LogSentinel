package ma.emsi.logsentinel.export;

import java.util.List;

/**
 * A titled table of text cells, the common input of the CSV and PDF exporters.
 *
 * @param widths relative column widths for the PDF layout, one per header
 */
public record ExportTable(
        String title, List<String> headers, float[] widths, List<List<String>> rows) {

    public ExportTable {
        if (widths.length != headers.size()) {
            throw new IllegalArgumentException("one width per column is required");
        }
        for (List<String> row : rows) {
            if (row.size() != headers.size()) {
                throw new IllegalArgumentException("every row needs one cell per column");
            }
        }
        headers = List.copyOf(headers);
        widths = widths.clone();
        rows = List.copyOf(rows);
    }
}
