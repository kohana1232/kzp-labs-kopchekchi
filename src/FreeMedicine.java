package src;

/**
 * Безрецептурний препарат вільного продажу.
 * Лабораторна робота №3, варіант 11 — «Аптека».
 */
public final class FreeMedicine extends Medicine {

    /** Найвища можлива оцінка: препарат доступний без обмежень. */
    private static final double MAX_SCORE = 100.0;

    /** Втрата балів доступності за кожну гривню ціни. */
    private static final double PRICE_PENALTY = 0.20;

    /**
     * Створює безрецептурний препарат.
     * Спільні поля перевіряє базовий клас {@link Medicine}.
     *
     * @param name назва препарату
     * @param form форма випуску
     * @param price ціна, грн
     * @param daysToExpire днів до завершення терміну придатності
     */
    public FreeMedicine(String name, String form, double price,
                        int daysToExpire) {
        super(name, form, price, daysToExpire, MedicineKind.FREE);
    }

    /**
     * Оцінює доступність безрецептурного препарату:
     * {@code max(0, 100 - 0.20 * ціна)}.
     *
     * @return оцінка доступності, від 0 до 100
     */
    @Override
    public double availabilityScore() {
        return Math.max(0.0, MAX_SCORE - PRICE_PENALTY * getPrice());
    }
}
