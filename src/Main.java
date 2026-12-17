package src;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Лабораторні роботи №1–4. Варіант 11 — Аптека.
 * Читає CSV, виконує потокові запити до поліморфної колекції
 * та формує текстовий звіт зі збереженням попередніх показників.
 */
public class Main {
    private static final String EMPTY_REPORT = "Немає жодного коректного запису.";
    private static final String SEARCH_NAME = "Парацетамол";
    private static final String MISSING_NAME = "Невідомий препарат";

    /**
     * Головний метод програми.
     * @param args аргументи командного рядка
     */
    public static void main(String[] args) {
        Path input = Path.of("data", "input.csv");
        Path output = Path.of("out", "report.txt");

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--help":
                    printHelp();
                    return;
                case "--input":
                    if (i + 1 >= args.length) {
                        System.err.println("Не вказано шлях після --input");
                        return;
                    }
                    input = Path.of(args[++i]);
                    break;
                case "--output":
                    if (i + 1 >= args.length) {
                        System.err.println("Не вказано шлях після --output");
                        return;
                    }
                    output = Path.of(args[++i]);
                    break;
                default:
                    System.err.println("Невідомий параметр: " + args[i]);
                    printHelp();
                    return;
            }
        }

        try {
            List<Medicine> medicines = readData(input);
            if (medicines.isEmpty()) {
                System.out.println(EMPTY_REPORT);
                return;
            }
            String report = createReport(medicines)
                    + createAvailabilitySection(medicines)
                    + createStreamSection(medicines);
            System.out.print(report);
            saveReport(output, report);
            System.out.println("Звіт збережено: " + output);
        } catch (IOException | SecurityException e) {
            System.err.println("Помилка роботи з файлом: " + e.getMessage());
        }
    }

    /* Зберігає попереднє читання й діагностику некоректних CSV-рядків. */
    private static List<Medicine> readData(Path input) throws IOException {
        List<String> lines = Files.readAllLines(input, StandardCharsets.UTF_8);
        List<Medicine> medicines = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            try {
                medicines.add(Medicine.fromCsv(lines.get(i)));
            } catch (IllegalArgumentException e) {
                System.err.println("Рядок " + (i + 1) + ": " + e.getMessage());
            }
        }
        return medicines;
    }

    /**
     * Обчислює попередні показники ЛР №1–2 потоками.
     * @param medicines список препаратів
     * @return текст попереднього звіту; для порожнього списку — повідомлення
     */
    static String createReport(List<Medicine> medicines) {
        if (medicines.isEmpty()) {
            return EMPTY_REPORT + System.lineSeparator();
        }
        DoubleSummaryStatistics prices = MedicineQueries.priceStatistics(medicines);
        int minDays = medicines.stream().mapToInt(Medicine::getDaysToExpire)
                .min().orElse(0);
        long prescriptionCount = medicines.stream().filter(Medicine::isPrescription).count();
        return String.format(Locale.ROOT,
                "=== РЕЗУЛЬТАТИ: АПТЕКА ===%n"
                + "Кількість коректних записів: %d%n"
                + "Середня ціна: %.2f грн%n"
                + "Мінімум днів до завершення терміну: %d%n"
                + "Рецептурних препаратів: %d%n",
                prices.getCount(), prices.getAverage(), minDays, prescriptionCount);
    }

    /**
     * Зберігає розділ ЛР №3, замінюючи цикл на map, joining, average й distinct.
     * @param medicines список препаратів
     * @return текст розділу оцінки доступності
     */
    static String createAvailabilitySection(List<Medicine> medicines) {
        String lines = medicines.stream()
                .map(medicine -> String.format(Locale.ROOT, "%s (%s): %.2f%n",
                        medicine.getName(), medicine.getKind().label(),
                        medicine.availabilityScore()))
                .collect(Collectors.joining());
        double average = medicines.stream().mapToDouble(Medicine::availabilityScore)
                .average().orElse(0.0);
        return String.format(Locale.ROOT,
                "--- Оцінка доступності (ЛР №3) ---%n%s"
                + "Середня оцінка доступності: %.2f%n"
                + "Унікальних препаратів: %d%n",
                lines, average, MedicineQueries.uniqueCount(medicines));
    }

    /**
     * Форматує нові запити ЛР №4, не змішуючи форматування з обчисленнями.
     * @param medicines список препаратів
     * @return текст нового розділу
     */
    static String createStreamSection(List<Medicine> medicines) {
        DoubleSummaryStatistics prices = MedicineQueries.priceStatistics(medicines);
        String priceText = prices.getCount() == 0 ? "немає даних"
                : String.format(Locale.ROOT,
                        "кількість=%d, сума=%.2f, мін=%.2f, макс=%.2f, середня=%.2f грн",
                        prices.getCount(), prices.getSum(), prices.getMin(),
                        prices.getMax(), prices.getAverage());
        return String.format(Locale.ROOT,
                "--- Потокова обробка (ЛР №4) ---%n"
                + "Придатність до %d днів включно: %s%n"
                + "Назви: %s%n"
                + "Кількість за формою: %s%n"
                + "Статистика цін: %s%n"
                + "Top-%d за придатністю: %s%n"
                + "Пошук (%s): %s%n"
                + "Пошук (%s): %s%n"
                + "Групування за формою та категорією: %s%n",
                MedicineQueries.EXPIRY_THRESHOLD,
                formatExpiry(MedicineQueries.expiringSoon(medicines)),
                MedicineQueries.names(medicines),
                MedicineQueries.countByForm(medicines),
                priceText,
                MedicineQueries.TOP_LIMIT,
                formatExpiry(MedicineQueries.topByExpiry(medicines, MedicineQueries.TOP_LIMIT)),
                SEARCH_NAME, formatSearch(medicines, SEARCH_NAME),
                MISSING_NAME, formatSearch(medicines, MISSING_NAME),
                MedicineQueries.countByFormAndKind(medicines));
    }

    /* Форматує результат сортування або фільтра. */
    private static String formatExpiry(List<Medicine> medicines) {
        return medicines.stream()
                .map(medicine -> String.format(Locale.ROOT, "%s (%d дн.)",
                        medicine.getName(), medicine.getDaysToExpire()))
                .collect(Collectors.joining(", ", "[", "]"));
    }

    /* Явно повідомляє про відсутній результат пошуку. */
    private static String formatSearch(List<Medicine> medicines, String name) {
        return MedicineQueries.findByName(medicines, name)
                .map(Medicine::toString).orElse("не знайдено");
    }

    /* Записує звіт у UTF-8, створюючи батьківський каталог за потреби. */
    private static void saveReport(Path output, String report) throws IOException {
        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(output, report, StandardCharsets.UTF_8);
    }

    /* Виводить довідку. */
    private static void printHelp() {
        System.out.println("Лабораторна №4. Варіант 11 — Аптека.");
        System.out.println("Параметри:");
        System.out.println("  --help          Показати довідку");
        System.out.println("  --input ШЛЯХ    Вхідний CSV-файл");
        System.out.println("  --output ШЛЯХ   Файл результатів");
    }
}
