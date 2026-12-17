package src;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Чисті потокові запити для аптеки (варіант 11, ЛР №4).
 * Вхідний список і його елементи не змінюються.
 */
public final class MedicineQueries {
    /** Зафіксована дата, від якої задані відносні терміни у контрольних CSV. */
    public static final LocalDate REFERENCE_DATE = LocalDate.of(2026, 12, 17);
    /** Межа відбору, включно з останнім днем. */
    public static final int EXPIRY_THRESHOLD = 30;
    /** Розмір top-N за умовою методички. */
    public static final int TOP_LIMIT = 5;

    private MedicineQueries() {
    }

    /**
     * Відбирає препарати з терміном придатності від 0 до 30 днів включно.
     * @param medicines вхідний список
     * @return відібрані препарати в початковому порядку
     */
    public static List<Medicine> expiringSoon(List<Medicine> medicines) {
        return medicines.stream()
                .filter(medicine -> medicine.getDaysToExpire() <= EXPIRY_THRESHOLD)
                .toList();
    }

    /**
     * Перетворює препарати на назви без вилучення дублікатів.
     * @param medicines вхідний список
     * @return назви в початковому порядку
     */
    public static List<String> names(List<Medicine> medicines) {
        return medicines.stream().map(Medicine::getName).toList();
    }

    /**
     * Групує записи за наявною формою випуску (не за рецептурністю).
     * @param medicines вхідний список
     * @return карта форма → кількість записів, ключі впорядковані
     */
    public static Map<String, Long> countByForm(List<Medicine> medicines) {
        return medicines.stream().collect(Collectors.groupingBy(
                Medicine::getForm, TreeMap::new, Collectors.counting()));
    }

    /**
     * Обчислює кількість, суму, мінімум, максимум і середнє цін.
     * @param medicines вхідний список
     * @return зведена статистика; count == 0 для порожнього входу
     */
    public static DoubleSummaryStatistics priceStatistics(List<Medicine> medicines) {
        return medicines.stream().collect(Collectors.summarizingDouble(Medicine::getPrice));
    }

    /**
     * Вибирає найближчі терміни придатності за зростанням, при рівності — назву.
     * @param medicines вхідний список
     * @param limit максимальна кількість елементів
     * @return перші limit записів після повного сортування
     * @throws IllegalArgumentException якщо limit від'ємний
     */
    public static List<Medicine> topByExpiry(List<Medicine> medicines, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("Ліміт не може бути від'ємним");
        }
        Comparator<Medicine> byExpiryAndName = Comparator
                .comparingInt(Medicine::getDaysToExpire)
                .thenComparing(Medicine::getName);
        return medicines.stream().sorted(byExpiryAndName).limit(limit).toList();
    }

    /**
     * Шукає перший запис за точною назвою, з урахуванням регістру.
     * @param medicines вхідний список
     * @param name назва препарату
     * @return знайдений препарат або Optional.empty()
     */
    public static Optional<Medicine> findByName(List<Medicine> medicines, String name) {
        Objects.requireNonNull(name, "Назва не може бути null");
        return medicines.stream()
                .filter(medicine -> medicine.getName().equals(name))
                .findFirst();
    }

    /**
     * Рахує унікальні препарати за контрактом equals/hashCode ЛР №3.
     * @param medicines вхідний список
     * @return кількість унікальних препаратів
     */
    public static long uniqueCount(List<Medicine> medicines) {
        return medicines.stream().distinct().count();
    }

    /**
     * Зірочка: групує за формою та категорією препарату.
     * @param medicines вхідний список
     * @return дворівнева карта кількостей за формою й enum
     */
    public static Map<String, Map<MedicineKind, Long>> countByFormAndKind(
            List<Medicine> medicines) {
        return medicines.stream().collect(Collectors.groupingBy(
                Medicine::getForm, TreeMap::new,
                Collectors.groupingBy(Medicine::getKind, TreeMap::new, Collectors.counting())));
    }
}
