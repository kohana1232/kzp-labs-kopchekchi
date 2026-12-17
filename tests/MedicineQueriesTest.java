package src;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Перевіряє запити ЛР №4 і еквівалентність попередньому звіту. */
class MedicineQueriesTest {
    private static final double DELTA = 1e-9;
    private final List<Medicine> medicines = List.of(
            Medicine.create("Бета", "Таблетки", 10, 30, false),
            Medicine.create("Альфа", "Капсули", 20, 30, true),
            Medicine.create("Гамма", "Таблетки", 30, 29, false),
            Medicine.create("Дельта", "Капсули", 40, 31, true),
            Medicine.create("Епсилон", "Сироп", 50, 0, false),
            Medicine.create("Альфа", "Капсули", 60, 40, true),
            Medicine.create("Зета", "Таблетки", 70, 60, false));

    @Test
    void filtersExpiryBoundaryInclusively() {
        assertEquals(List.of("Бета", "Альфа", "Гамма", "Епсилон"),
                MedicineQueries.names(MedicineQueries.expiringSoon(medicines)));
    }

    @Test
    void mapsNamesInInputOrderIncludingDuplicates() {
        assertEquals(List.of("Бета", "Альфа", "Гамма", "Дельта", "Епсилон", "Альфа", "Зета"),
                MedicineQueries.names(medicines));
    }

    @Test
    void groupsByFormAndCountsRecords() {
        Map<String, Long> groups = MedicineQueries.countByForm(medicines);
        assertEquals(Map.of("Таблетки", 3L, "Капсули", 3L, "Сироп", 1L), groups);
        assertEquals(List.of("Капсули", "Сироп", "Таблетки"), List.copyOf(groups.keySet()));
    }

    @Test
    void summarizesAllPrices() {
        DoubleSummaryStatistics stats = MedicineQueries.priceStatistics(medicines);
        assertEquals(7L, stats.getCount());
        assertEquals(280, stats.getSum(), DELTA);
        assertEquals(10, stats.getMin(), DELTA);
        assertEquals(70, stats.getMax(), DELTA);
        assertEquals(40, stats.getAverage(), DELTA);
    }

    @Test
    void ordersByNearestExpiryThenNameBeforeLimit() {
        assertEquals(List.of("Епсилон", "Гамма", "Альфа", "Бета", "Дельта"),
                MedicineQueries.names(MedicineQueries.topByExpiry(medicines, 5)));
        assertSame(medicines.get(1), MedicineQueries.topByExpiry(medicines, 5).get(2));
    }

    @Test
    void handlesZeroAndOversizedLimit() {
        assertTrue(MedicineQueries.topByExpiry(medicines, 0).isEmpty());
        assertEquals(7, MedicineQueries.topByExpiry(medicines, 20).size());
    }

    @Test
    void rejectsNegativeLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> MedicineQueries.topByExpiry(medicines, -1));
    }

    @Test
    void findsFirstDuplicateByName() {
        assertSame(medicines.get(1), MedicineQueries.findByName(medicines, "Альфа").orElseThrow());
        assertTrue(MedicineQueries.findByName(medicines, "Немає").isEmpty());
    }

    @Test
    void countsUniqueUsingPreviousEqualityContract() {
        assertEquals(6L, MedicineQueries.uniqueCount(medicines));
        assertEquals(2L, MedicineQueries.uniqueCount(List.of(
                Medicine.create("Альфа", "Капсули", 20, 30, true),
                Medicine.create("Альфа", "Капсули", 20, 30, false))));
    }

    @Test
    void handlesEmptyInputAndMissingSearchWithoutSpecialNumbersInReport() {
        List<Medicine> empty = List.of();
        assertTrue(MedicineQueries.expiringSoon(empty).isEmpty());
        assertTrue(MedicineQueries.names(empty).isEmpty());
        assertTrue(MedicineQueries.countByForm(empty).isEmpty());
        assertTrue(MedicineQueries.topByExpiry(empty, 5).isEmpty());
        assertTrue(MedicineQueries.findByName(empty, "Альфа").isEmpty());
        assertEquals(0L, MedicineQueries.uniqueCount(empty));
        assertTrue(MedicineQueries.countByFormAndKind(empty).isEmpty());
        DoubleSummaryStatistics stats = MedicineQueries.priceStatistics(empty);
        assertEquals(0L, stats.getCount());
        assertEquals(0.0, stats.getSum(), DELTA);
        assertEquals(Double.POSITIVE_INFINITY, stats.getMin());
        assertEquals(Double.NEGATIVE_INFINITY, stats.getMax());
        String section = Main.createStreamSection(empty);
        assertTrue(section.contains("немає даних"));
        assertTrue(section.contains("не знайдено"));
        assertFalse(section.contains("Infinity"));
        assertFalse(section.contains("NaN"));
    }

    @Test
    void queriesDoNotMutateInput() {
        List<Medicine> input = new ArrayList<>(medicines);
        List<Medicine> before = List.copyOf(input);
        MedicineQueries.expiringSoon(input);
        MedicineQueries.names(input);
        MedicineQueries.countByForm(input);
        MedicineQueries.priceStatistics(input);
        MedicineQueries.topByExpiry(input, 5);
        MedicineQueries.findByName(input, "Альфа");
        MedicineQueries.uniqueCount(input);
        MedicineQueries.countByFormAndKind(input);
        assertEquals(before.size(), input.size());
        for (int i = 0; i < before.size(); i++) {
            assertSame(before.get(i), input.get(i));
        }
    }

    @Test
    void groupsOnTwoLevels() {
        assertEquals(Map.of(
                "Капсули", Map.of(MedicineKind.PRESCRIPTION, 3L),
                "Таблетки", Map.of(MedicineKind.FREE, 3L),
                "Сироп", Map.of(MedicineKind.FREE, 1L)),
                MedicineQueries.countByFormAndKind(medicines));
    }

    @Test
    void boundaryCsvMatchesFixture() throws IOException {
        List<Medicine> data = Files.readAllLines(Path.of("data", "stream-boundaries.csv"))
                .stream().map(Medicine::fromCsv).toList();
        assertEquals(medicines.size(), data.size());
        for (int i = 0; i < data.size(); i++) {
            assertEquals(medicines.get(i).toString(), data.get(i).toString());
        }
    }

    @Test
    void previousControlReportsMatchLegacyLoops() throws IOException {
        // На контрольних файлах порівнюються повні текстові розділи, а не лише кількість.
        for (String file : List.of("input.csv", "duplicates.csv", "stream-boundaries.csv")) {
            List<Medicine> input = Files.readAllLines(Path.of("data", file))
                    .stream().map(Medicine::fromCsv).toList();
            assertEquals(legacyReport(input), Main.createReport(input));
            assertEquals(legacyAvailability(input), Main.createAvailabilitySection(input));
        }
    }

    @Test
    void fullControlSectionContainsNewQueries() throws IOException {
        List<Medicine> input = Files.readAllLines(Path.of("data", "input.csv"))
                .stream().map(Medicine::fromCsv).toList();
        String report = Main.createStreamSection(input);
        assertTrue(report.contains("Азитроміцин (30 дн.)"));
        assertTrue(report.contains("{Капсули=2, Таблетки=4}"));
        assertTrue(report.contains("сума=571.00"));
        assertTrue(report.contains("середня=95.17"));
        assertTrue(report.contains("Пошук (Невідомий препарат): не знайдено"));
    }

    /* Еталон обчислення показників до рефакторингу. */
    private static String legacyReport(List<Medicine> input) {
        double total = 0;
        int min = Integer.MAX_VALUE;
        int prescriptions = 0;
        for (Medicine medicine : input) {
            total += medicine.getPrice();
            ExpiryPrescription info = new ExpiryPrescription(
                    medicine.getDaysToExpire(), medicine.isPrescription());
            min = Math.min(min, info.daysToExpire());
            if (info.prescription()) {
                prescriptions++;
            }
        }
        return String.format(Locale.ROOT,
                "=== РЕЗУЛЬТАТИ: АПТЕКА ===%n"
                + "Кількість коректних записів: %d%n"
                + "Середня ціна: %.2f грн%n"
                + "Мінімум днів до завершення терміну: %d%n"
                + "Рецептурних препаратів: %d%n",
                input.size(), total / input.size(), min, prescriptions);
    }

    /* Еталон розділу з ЛР №3. */
    private static String legacyAvailability(List<Medicine> input) {
        StringBuilder section = new StringBuilder(
                String.format(Locale.ROOT, "--- Оцінка доступності (ЛР №3) ---%n"));
        double totalScore = 0;
        for (Medicine medicine : input) {
            double score = medicine.availabilityScore();
            totalScore += score;
            section.append(String.format(Locale.ROOT, "%s (%s): %.2f%n",
                    medicine.getName(), medicine.getKind().label(), score));
        }
        section.append(String.format(Locale.ROOT,
                "Середня оцінка доступності: %.2f%n"
                + "Унікальних препаратів: %d%n",
                totalScore / input.size(), new HashSet<>(input).size()));
        return section.toString();
    }
}
