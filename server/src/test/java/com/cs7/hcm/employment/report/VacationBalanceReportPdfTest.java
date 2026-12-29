package com.cs7.hcm.employment.report;

import static org.assertj.core.api.Assertions.assertThat;

import com.cs7.hcm.employment.report.VacationBalanceReportPdf.Row;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

class VacationBalanceReportPdfTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 28);

    /** The text of each page. */
    private static List<String> pages(List<Row> rows) throws IOException {
        try (PDDocument document = Loader.loadPDF(VacationBalanceReportPdf.render(rows, DATE))) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String[] pages = new String[document.getNumberOfPages()];
            for (int i = 0; i < pages.length; i++) {
                stripper.setStartPage(i + 1);
                stripper.setEndPage(i + 1);
                pages[i] = stripper.getText(document);
            }
            return List.of(pages);
        }
    }

    @Test
    void showsNamesPositionsDepartmentsAndDays() throws IOException {
        List<String> pages = pages(List.of(new Row("Ґалаґан Єва Іллівна", "Інженер", "Деканат", 14)));

        assertThat(pages).singleElement().asString()
                .contains("Залишки відпусток працівників", "Станом на 28.12.2026", "Працівник", "Посада", "Підрозділ")
                .containsPattern("1 +Ґалаґан Єва Іллівна +Інженер +Деканат +14")
                .contains("Сторінка 1 з 1");
    }

    @Test
    void repeatsTheHeaderOnEveryPage() throws IOException {
        List<String> pages = pages(IntStream.rangeClosed(1, 100).mapToObj(i -> new Row("Особа" + i, "Посада", "Деканат", i)).toList());

        assertThat(pages).hasSizeGreaterThan(1).allSatisfy(page -> assertThat(page).contains("Залишок, днів"));
        assertThat(pages.getLast()).contains("Особа100", "Сторінка " + pages.size() + " з " + pages.size());
    }

    @Test
    void wrapsLongText() throws IOException {
        String text = pages(List.of(new Row("Я".repeat(255), "провідний фахівець ".repeat(13).strip(), "Деканат", 1))).getFirst();

        assertThat(text.chars().filter(c -> c == 'Я').count()).isEqualTo(255);
        assertThat(text.split("провідний", -1)).hasSize(14);
    }

    @Test
    void movesARowThatDoesNotFitToTheNextPage() throws IOException {
        String positions = "посада ".repeat(100).strip();
        List<String> pages = pages(IntStream.rangeClosed(1, 12).mapToObj(i -> new Row("Особа" + i, positions, "Деканат", i)).toList());

        assertThat(pages).hasSizeGreaterThan(1).allSatisfy(page ->
                assertThat(count(page, "посада")).isEqualTo(100 * count(page, "Особа")));
    }

    @Test
    void splitsARowHigherThanAPage() throws IOException {
        List<String> pages = pages(List.of(
                new Row("Перша", "посада ".repeat(1000).strip(), "Деканат", 7), new Row("Друга", "Лікар", "Деканат", 8)));

        assertThat(pages).hasSizeGreaterThan(1).allSatisfy(page ->
                assertThat(page).contains("Залишок, днів", "посада"));
        // Text below the edge of the page would still be extracted, so look at how much each page holds.
        assertThat(pages).allSatisfy(page -> assertThat(page.lines().count()).isLessThan(62));
        assertThat(pages.stream().mapToInt(page -> count(page, "посада")).sum()).isEqualTo(1000);
        assertThat(pages.getFirst()).contains("Перша");
        assertThat(pages.getLast()).contains("Друга");
    }

    private static int count(String text, String part) {
        return text.split(part, -1).length - 1;
    }

    @Test
    void replacesCharactersThatTheFontDoesNotHave() throws IOException {
        assertThat(pages(List.of(new Row("Лі 李\nОлена", "Лікар", "Деканат", 2))).getFirst()).contains("Лі ? Олена");
    }

    @Test
    void saysWhenThereIsNobodyToShow() throws IOException {
        assertThat(pages(List.of())).singleElement().asString()
                .contains("Немає працівників із невикористаними днями відпустки")
                .doesNotContain("Посада");
    }
}
