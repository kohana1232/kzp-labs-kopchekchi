package src;

import java.util.Locale;
import java.util.Objects;

/**
 * Спільний абстрактний тип лікарського препарату аптеки.
 * Лабораторна робота №3, варіант 11 — «Аптека».
 *
 * <p>Містить спільні для всіх препаратів поля та інваріанти.
 * Конкретну оцінку доступності визначають підтипи
 * {@link PrescriptionMedicine} і {@link FreeMedicine}.</p>
 */
public abstract class Medicine {

    /** Кількість полів у CSV-рядку. */
    private static final int CSV_FIELDS = 5;

    private final String name;
    private final String form;
    private final double price;
    private final int daysToExpire;
    private final MedicineKind kind;

    /**
     * Створює препарат і перевіряє спільні інваріанти.
     * Викликається лише з конструкторів підтипів через {@code super(...)}.
     *
     * @param name назва препарату
     * @param form форма випуску
     * @param price ціна, грн
     * @param daysToExpire днів до завершення терміну придатності
     * @param kind категорія препарату
     */
    protected Medicine(String name, String form, double price,
                       int daysToExpire, MedicineKind kind) {

        Objects.requireNonNull(name, "Назва не може бути null");
        Objects.requireNonNull(form, "Форма не може бути null");
        Objects.requireNonNull(kind, "Категорія не може бути null");

        if (name.isBlank() || form.isBlank()) {
            throw new IllegalArgumentException(
                "Назва та форма не можуть бути порожніми"
            );
        }

        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException(
                "Ціна має бути невід'ємним скінченним числом"
            );
        }

        if (daysToExpire < 0) {
            throw new IllegalArgumentException(
                "Термін придатності не може бути від'ємним"
            );
        }

        this.name = name.trim();
        this.form = form.trim();
        this.price = price;
        this.daysToExpire = daysToExpire;
        this.kind = kind;
    }

    /**
     * Створює препарат потрібного підтипу за ознакою рецептурності.
     * Це єдине місце, де вхідна ознака перетворюється на конкретний підтип.
     *
     * @param name назва препарату
     * @param form форма випуску
     * @param price ціна, грн
     * @param daysToExpire днів до завершення терміну придатності
     * @param prescription чи потрібен рецепт
     * @return рецептурний або безрецептурний препарат
     */
    public static Medicine create(String name, String form, double price,
                                  int daysToExpire, boolean prescription) {
        if (prescription) {
            return new PrescriptionMedicine(name, form, price, daysToExpire);
        }
        return new FreeMedicine(name, form, price, daysToExpire);
    }

    /**
     * Створює препарат із CSV-рядка формату
     * {@code name;form;price;daysToExpire;prescription}.
     *
     * @param line CSV-рядок із п'ятьма полями
     * @return об'єкт відповідного підтипу
     */
    public static Medicine fromCsv(String line) {
        Objects.requireNonNull(line, "Рядок не може бути null");

        String[] fields = line.split(";", -1);

        if (fields.length != CSV_FIELDS) {
            throw new IllegalArgumentException(
                "Очікується рівно 5 полів"
            );
        }

        String prescriptionText = fields[4].trim();

        if (!"true".equalsIgnoreCase(prescriptionText)
                && !"false".equalsIgnoreCase(prescriptionText)) {
            throw new IllegalArgumentException(
                "prescription має бути true або false"
            );
        }

        try {
            return create(
                fields[0].trim(),
                fields[1].trim(),
                Double.parseDouble(fields[2].trim()),
                Integer.parseInt(fields[3].trim()),
                Boolean.parseBoolean(prescriptionText)
            );
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                "Некоректний формат числа", e
            );
        }
    }

    /**
     * Обчислює оцінку доступності препарату для покупця
     * за шкалою від 0 до 100. Кожен підтип реалізує власне правило.
     *
     * @return оцінка доступності, від 0 до 100
     */
    public abstract double availabilityScore();

    /**
     * Повертає назву препарату.
     *
     * @return назва
     */
    public final String getName() {
        return name;
    }

    /**
     * Повертає форму випуску.
     *
     * @return форма випуску
     */
    public final String getForm() {
        return form;
    }

    /**
     * Повертає ціну.
     *
     * @return ціна, грн
     */
    public final double getPrice() {
        return price;
    }

    /**
     * Повертає кількість днів до завершення терміну придатності.
     *
     * @return кількість днів
     */
    public final int getDaysToExpire() {
        return daysToExpire;
    }

    /**
     * Повертає категорію препарату.
     *
     * @return категорія
     */
    public final MedicineKind getKind() {
        return kind;
    }

    /**
     * Повертає ознаку рецептурності, визначену категорією.
     *
     * @return {@code true}, якщо потрібен рецепт
     */
    public final boolean isPrescription() {
        return kind.isPrescriptionRequired();
    }

    /**
     * Порівнює препарати за конкретним підтипом, назвою та формою випуску.
     *
     * @param other об'єкт для порівняння
     * @return {@code true}, якщо препарати логічно рівні
     */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Medicine medicine = (Medicine) other;
        return name.equals(medicine.name) && form.equals(medicine.form);
    }

    /**
     * Повертає хеш-код, узгоджений із {@link #equals(Object)}.
     *
     * @return хеш-код
     */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), name, form);
    }

    /**
     * Повертає текстове представлення препарату.
     *
     * @return інформація про препарат
     */
    @Override
    public String toString() {
        return String.format(
            Locale.ROOT,
            "%s (%s): %.2f грн, %d днів, рецепт: %s",
            name, form, price, daysToExpire, isPrescription()
        );
    }
}
