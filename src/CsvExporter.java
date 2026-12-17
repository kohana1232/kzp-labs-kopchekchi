package src;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/** Універсальний CSV-експортер без залежності від предметної області.
 * @param <T> тип плоского класу
 */
public final class CsvExporter<T> implements Exporter<T> {
    private final Class<T> type;

    /** Визначає тип навіть для порожнього набору.
     * @param type клас записів
     */
    public CsvExporter(Class<T> type) {
        this.type = type;
    }

    /** Повертає назви стовпців у порядку Java-імен полів.
     * @return заголовок як список
     * @throws DataStorageException якщо метадані некоректні
     */
    public List<String> header() throws DataStorageException {
        return ExportFields.of(type).stream().map(ExportFields::name).toList();
    }

    /** Екранує коми, лапки та перенесення рядка.
     * @param value текст поля
     * @return CSV-представлення
     */
    public static String escape(String value) {
        if (value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /** Записує заголовок і рядки з LF та явним UTF-8.
     * @param path файл
     * @param records записи
     * @throws DataStorageException якщо експорт не вдався
     */
    @Override
    public void write(Path path, List<? extends T> records) throws DataStorageException {
        List<Field> fields = ExportFields.of(type);
        StringBuilder csv = new StringBuilder(fields.stream()
                .map(ExportFields::name).map(CsvExporter::escape)
                .collect(Collectors.joining(","))).append('\n');
        for (T item : records) {
            csv.append(ExportFields.values(fields, item).stream()
                    .map(value -> value == null ? "" : String.valueOf(value))
                    .map(CsvExporter::escape).collect(Collectors.joining(","))).append('\n');
        }
        StorageFiles.write(path, csv.toString());
    }
}
