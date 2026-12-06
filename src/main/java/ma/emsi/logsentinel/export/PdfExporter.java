package ma.emsi.logsentinel.export;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.HeaderFooter;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

/** Writes an {@link ExportTable} as a landscape A4 PDF report with a repeated header row. */
public final class PdfExporter {
    /** Very long cells (raw log lines) are cut so one row cannot fill several pages. */
    static final int MAX_CELL_LENGTH = 400;

    private static final Color HEADER_BACKGROUND = new Color(0x24, 0x57, 0xC5);
    private static final Color STRIPE = new Color(0xF2, 0xF4, 0xF7);
    private static final Color RULE = new Color(0xDD, 0xE2, 0xE8);

    private PdfExporter() {}

    /**
     * @param details lines printed under the title (generation date, author, filters)
     */
    public static void write(ExportTable table, List<String> details, OutputStream out)
            throws IOException {
        Document document = new Document(PageSize.A4.rotate(), 28, 28, 28, 36);
        try {
            PdfWriter.getInstance(document, out);
            document.addTitle(table.title());
            document.addCreator("LogSentinel");
            HeaderFooter footer =
                    new HeaderFooter(
                            new Phrase(
                                    "LogSentinel · " + table.title() + " · page ",
                                    FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY)),
                            true);
            footer.setBorder(Rectangle.NO_BORDER);
            footer.setAlignment(Element.ALIGN_RIGHT);
            document.setFooter(footer);
            document.open();

            document.add(
                    new Paragraph(
                            table.title(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16)));
            Font detailFont = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
            for (String line : details) {
                document.add(new Paragraph(line, detailFont));
            }
            document.add(new Paragraph(table.rows().size() + " row(s)", detailFont));
            document.add(new Paragraph(" "));

            PdfPTable pdfTable = new PdfPTable(table.widths());
            pdfTable.setWidthPercentage(100);
            pdfTable.setHeaderRows(1);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
            for (String header : table.headers()) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                cell.setBackgroundColor(HEADER_BACKGROUND);
                cell.setBorderColor(HEADER_BACKGROUND);
                cell.setPadding(4);
                pdfTable.addCell(cell);
            }
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 7.5f);
            int index = 0;
            for (List<String> row : table.rows()) {
                Color background = index++ % 2 == 1 ? STRIPE : Color.WHITE;
                for (String value : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(truncate(value), cellFont));
                    cell.setBackgroundColor(background);
                    cell.setBorderColor(RULE);
                    cell.setPadding(3);
                    pdfTable.addCell(cell);
                }
            }
            if (table.rows().isEmpty()) {
                PdfPCell empty =
                        new PdfPCell(new Phrase("No data matches these filters.", cellFont));
                empty.setColspan(table.headers().size());
                empty.setPadding(6);
                pdfTable.addCell(empty);
            }
            document.add(pdfTable);
        } catch (DocumentException exception) {
            throw new IOException("Could not build the PDF report", exception);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
    }

    static String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= MAX_CELL_LENGTH
                ? value
                : value.substring(0, MAX_CELL_LENGTH - 1) + "…";
    }
}
