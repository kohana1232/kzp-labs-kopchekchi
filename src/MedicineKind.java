package src;

/**
 * Категорія лікарського препарату за умовами відпуску.
 * Лабораторна робота №3, варіант 11 — «Аптека».
 */
public enum MedicineKind {

    /** Препарат відпускається лише за рецептом лікаря. */
    PRESCRIPTION("рецептурний", true),

    /** Препарат вільного продажу, рецепт не потрібен. */
    FREE("безрецептурний", false);

    private final String label;
    private final boolean prescriptionRequired;

    /*
     * Конструктор enum викликається JVM один раз для кожної константи.
     */
    MedicineKind(String label, boolean prescriptionRequired) {
        this.label = label;
        this.prescriptionRequired = prescriptionRequired;
    }

    /**
     * Повертає текстове подання категорії для звіту.
     *
     * @return підпис категорії українською мовою
     */
    public String label() {
        return label;
    }

    /**
     * Повідомляє, чи потрібен рецепт для препаратів цієї категорії.
     *
     * @return {@code true}, якщо потрібен рецепт
     */
    public boolean isPrescriptionRequired() {
        return prescriptionRequired;
    }
}
