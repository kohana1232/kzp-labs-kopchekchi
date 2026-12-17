package src;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

/** Незмінний плоский запис аптеки. Рівність record охоплює всі п'ять полів.
 * @param name назва
 * @param form форма
 * @param price ціна
 * @param expiresOn календарна дата закінчення придатності
 * @param prescription ознака рецепта
 */
public record MedicineRecord(
        @CsvColumn("назва") String name,
        @CsvColumn("форма") String form,
        @CsvColumn("ціна") double price,
        @CsvColumn("придатність") LocalDate expiresOn,
        @CsvColumn("рецепт") boolean prescription) {

    /** Перевіряє всі інваріанти без зміни значень. */
    public MedicineRecord {
        Objects.requireNonNull(name, "Назва не може бути null");
        Objects.requireNonNull(form, "Форма не може бути null");
        Objects.requireNonNull(expiresOn, "Дата не може бути null");
        if (name.isBlank() || form.isBlank()) {
            throw new IllegalArgumentException("Назва і форма не можуть бути порожніми");
        }
        if (!Double.isFinite(price) || price < 0) {
            throw new IllegalArgumentException("Ціна має бути невід'ємною і скінченною");
        }
    }

    /** Перетворює попередню модель, не змінюючи її.
     * @param medicine поліморфний препарат
     * @return запис із датою від фіксованої referenceDate
     */
    public static MedicineRecord fromMedicine(Medicine medicine) {
        return new MedicineRecord(medicine.getName(), medicine.getForm(), medicine.getPrice(),
                MedicineQueries.REFERENCE_DATE.plusDays(medicine.getDaysToExpire()),
                medicine.isPrescription());
    }

    /** Відновлює запис за порядком полів expiresOn, form, name, prescription, price.
     * @param fields поля одного вже розібраного CSV-запису
     * @return відновлений об'єкт
     * @throws DataStorageException у разі некоректного формату чи значення
     */
    public static MedicineRecord fromCsv(List<String> fields) throws DataStorageException {
        if (fields.size() != 5) {
            throw new DataStorageException("Очікується 5 полів, отримано " + fields.size());
        }
        try {
            String flag = fields.get(3);
            if (!"true".equals(flag) && !"false".equals(flag)) {
                throw new IllegalArgumentException("рецепт має бути true або false");
            }
            return new MedicineRecord(fields.get(2), fields.get(1),
                    Double.parseDouble(fields.get(4)), LocalDate.parse(fields.get(0)),
                    Boolean.parseBoolean(flag));
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            throw new DataStorageException("Некоректні значення MedicineRecord: "
                    + exception.getMessage(), exception);
        }
    }
}
