package com.cs7.hcm.employment.report;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream.AppendMode;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType0Font;

/**
 * Draws the vacation balance report: a table on A4 pages, with its header repeated on each. A row is split
 * between pages only if it is higher than a whole page. Sizes are in points.
 */
final class VacationBalanceReportPdf implements AutoCloseable {

    record Row(String fullName, String positions, String departments, int days) {}

    // Comes with PDFBox and has Ukrainian letters, unlike the standard PDF fonts.
    private static final String FONT = "/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final PDRectangle PAGE = PDRectangle.A4;
    private static final float MARGIN = 48;
    private static final float TITLE_SIZE = 16;
    private static final float TEXT_SIZE = 10;
    private static final float LINE_HEIGHT = 13;
    private static final float PADDING = 5;
    private static final List<String> HEADER = List.of("№", "Працівник", "Посада", "Підрозділ", "Залишок, днів");
    // Together as wide as the page without its margins.
    private static final float[] WIDTHS = {28, 144, 122, 127, 78};

    private final PDDocument document = new PDDocument();
    private final PDFont font;
    private PDPageContentStream content;
    private float y;

    private VacationBalanceReportPdf() throws IOException {
        try (InputStream file = PDDocument.class.getResourceAsStream(FONT)) {
            font = PDType0Font.load(document, file);
        }
    }

    static byte[] render(List<Row> rows, LocalDate date) {
        try (VacationBalanceReportPdf pdf = new VacationBalanceReportPdf()) {
            return pdf.draw(rows, date);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private byte[] draw(List<Row> rows, LocalDate date) throws IOException {
        String title = "Залишки відпусток працівників";
        document.getDocumentInformation().setTitle(title);
        document.getDocumentCatalog().setLanguage("uk-UA");

        startPage();
        y -= TITLE_SIZE;
        text(title, TITLE_SIZE, MARGIN, y);
        y -= 20;
        text("Станом на " + DATE.format(date), TEXT_SIZE, MARGIN, y);
        y -= 16;

        if (rows.isEmpty()) {
            y -= LINE_HEIGHT;
            text("Немає працівників із невикористаними днями відпустки", TEXT_SIZE, MARGIN, y);
        } else {
            tableRow(HEADER, true);
            int number = 1;
            for (Row row : rows) {
                tableRow(
                        List.of(
                                String.valueOf(number++), row.fullName(), row.positions(), row.departments(),
                                String.valueOf(row.days())),
                        false);
            }
        }
        content.close();
        numberPages();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.save(out);
        return out.toByteArray();
    }

    private void startPage() throws IOException {
        if (content != null) content.close();
        PDPage page = new PDPage(PAGE);
        document.addPage(page);
        content = new PDPageContentStream(document, page);
        content.setLineWidth(0.5f);
        y = PAGE.getHeight() - MARGIN;
    }

    private void tableRow(List<String> values, boolean header) throws IOException {
        List<List<String>> cells = new ArrayList<>();
        int lines = 1;
        for (int i = 0; i < WIDTHS.length; i++) {
            List<String> cell = wrap(values.get(i), WIDTHS[i] - 2 * PADDING);
            cells.add(cell);
            lines = Math.max(lines, cell.size());
        }
        // The header takes one line of its own.
        int linesOnNewPage = linesThatFit(PAGE.getHeight() - 2 * MARGIN - LINE_HEIGHT - 2 * PADDING);
        int drawn = 0;
        while (drawn < lines) {
            int left = lines - drawn;
            int fit = linesThatFit(y - MARGIN);
            if (!header && (fit < 1 || left > fit && left <= linesOnNewPage)) {
                startPage();
                tableRow(HEADER, true);
                continue;
            }
            int count = header ? left : Math.min(left, fit);
            drawCells(cells, drawn, count, header);
            drawn += count;
        }
    }

    private static int linesThatFit(float height) {
        return (int) ((height - 2 * PADDING) / LINE_HEIGHT);
    }

    /** Draws the given lines of a row; a cell that has fewer stays empty below them. */
    private void drawCells(List<List<String>> cells, int from, int count, boolean header) throws IOException {
        float height = count * LINE_HEIGHT + 2 * PADDING;
        float x = MARGIN;
        for (int i = 0; i < WIDTHS.length; i++) {
            if (header) {
                content.setNonStrokingColor(0.92f);
                content.addRect(x, y - height, WIDTHS[i], height);
                content.fill();
                content.setNonStrokingColor(0f);
            }
            content.addRect(x, y - height, WIDTHS[i], height);
            content.stroke();
            float baseline = y - PADDING - TEXT_SIZE;
            for (String line : cells.get(i).stream().skip(from).limit(count).toList()) {
                text(line, TEXT_SIZE, x + PADDING, baseline);
                baseline -= LINE_HEIGHT;
            }
            x += WIDTHS[i];
        }
        y -= height;
    }

    // Done last, when their total is known.
    private void numberPages() throws IOException {
        int total = document.getNumberOfPages();
        for (int i = 0; i < total; i++) {
            content = new PDPageContentStream(document, document.getPage(i), AppendMode.APPEND, true, true);
            String label = "Сторінка " + (i + 1) + " з " + total;
            text(label, 8, PAGE.getWidth() - MARGIN - width(label, 8), MARGIN / 2);
            content.close();
        }
    }

    private void text(String value, float size, float x, float baseline) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.newLineAtOffset(x, baseline);
        content.showText(value);
        content.endText();
    }

    /** Splits between words, and inside a word only if it does not fit on a line by itself. */
    private List<String> wrap(String value, float maxWidth) throws IOException {
        List<String> lines = new ArrayList<>();
        String line = "";
        for (String word : printable(value).split(" ")) {
            String joined = line.isEmpty() ? word : line + " " + word;
            if (width(joined, TEXT_SIZE) <= maxWidth) {
                line = joined;
                continue;
            }
            if (!line.isEmpty()) lines.add(line);
            line = "";
            for (int c : word.codePoints().toArray()) {
                String longer = line + Character.toString(c);
                if (width(longer, TEXT_SIZE) > maxWidth) {
                    lines.add(line);
                    longer = Character.toString(c);
                }
                line = longer;
            }
        }
        lines.add(line);
        return lines;
    }

    private float width(String value, float size) throws IOException {
        return font.getStringWidth(value) / 1000 * size;
    }

    // One unusual character in a name must not make the whole report fail.
    private String printable(String value) throws IOException {
        StringBuilder result = new StringBuilder();
        for (int c : value.codePoints().toArray()) {
            if (Character.isWhitespace(c)) {
                result.append(' ');
                continue;
            }
            String character = Character.toString(c);
            try {
                font.encode(character);
                result.append(character);
            } catch (IllegalArgumentException e) {
                result.append('?');
            }
        }
        return result.toString();
    }

    @Override
    public void close() throws IOException {
        document.close();
    }
}
