package src;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Перевіряє сумісність звіту лабораторної роботи №3
 * з показниками лабораторних робіт №1 і №2.
 */
class MainReportTest {

    /* Зчитує коректні препарати з контрольного файлу data/input.csv. */
    private static List<Medicine> readControlData() throws IOException {
        List<Medicine> medicines = new ArrayList<>();
        for (String line : Files.readAllLines(
                Path.of("data", "input.csv"), StandardCharsets.UTF_8)) {
            medicines.add(Medicine.fromCsv(line));
        }
        return medicines;
    }

    /* Попередні чотири показники звіту не змінилися. */
    @Test
    void previousReportIsUnchanged() throws IOException {
        String expected = String.format(
            "=== РЕЗУЛЬТАТИ: АПТЕКА ===%n"
            + "Кількість коректних записів: 6%n"
            + "Середня ціна: 95.17 грн%n"
            + "Мінімум днів до завершення терміну: 30%n"
            + "Рецептурних препаратів: 2%n");

        assertEquals(expected, Main.createReport(readControlData()));
    }

    /* Новий розділ містить оцінки доступності та кількість унікальних. */
    @Test
    void availabilitySectionUsesPolymorphicScores() throws IOException {
        String section = Main.createAvailabilitySection(readControlData());

        assertTrue(section.contains("Парацетамол (безрецептурний): 90.90"));
        assertTrue(section.contains("Амоксицилін (рецептурний): 20.00"));
        assertTrue(section.contains("Середня оцінка доступності: 62.05"));
        assertTrue(section.contains("Унікальних препаратів: 6"));
    }
}
