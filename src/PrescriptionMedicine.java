package src;

/**
 * Рецептурний препарат: відпускається лише за рецептом лікаря.
 * Лабораторна робота №3, варіант 11 — «Аптека».
 */
public final class PrescriptionMedicine extends Medicine {

    /** Найвища можлива оцінка: рецепт обмежує доступність удвічі. */
    private static final double MAX_SCORE = 50.0;

    /** Втрата балів доступності за кожну гривню ціни. */
    private static final double PRICE_PENALTY = 0.25;

    /**
     * Створює рецептурний препарат.
     * Спільні поля перевіряє базовий клас {@link Medicine}.
     *
     * @param name назва препарату
     * @param form форма випуску
     * @param price ціна, грн
     * @param daysToExpire днів до завершення терміну придатності
     */
    public PrescriptionMedicine(String name, String form, double price,
                                int daysToExpire) {
        super(name, form, price, daysToExpire, MedicineKind.PRESCRIPTION);
    }

    /**
     * Оцінює доступність рецептурного препарату:
     * {@code max(0, 50 - 0.25 * ціна)}.
     *
     * @return оцінка доступності, від 0 до 50
     */
    @Override
    public double availabilityScore() {
        return Math.max(0.0, MAX_SCORE - PRICE_PENALTY * getPrice());
    }
}
