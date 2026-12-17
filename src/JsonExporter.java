package src;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Додатковий JSON-експортер із тими самими анотованими полями.
 * @param <T> тип запису
 */
public final class JsonExporter<T> implements Exporter<T> {
    private final Class<T> type;

    /** Створює експортер.
     * @param type клас даних
     */
    public JsonExporter(Class<T> type) {
        this.type = type;
    }

    /** Записує масив об'єктів JSON.
     * @param path файл
     * @param records записи
     * @throws DataStorageException якщо експорт не вдався
     */
    @Override
    public void write(Path path, List<? extends T> records) throws DataStorageException {
        List<Field> fields = ExportFields.of(type);
        List<String> objects = new ArrayList<>();
        for (T item : records) {
            List<Object> values = ExportFields.values(fields, item);
            List<String> pairs = new ArrayList<>();
            for (int i = 0; i < fields.size(); i++) {
                pairs.add(quote(ExportFields.name(fields.get(i))) + ":" + json(values.get(i)));
            }
            objects.add("{" + String.join(",", pairs) + "}");
        }
        StorageFiles.write(path, "[" + String.join(",\n", objects) + "]\n");
    }

    private static String json(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Double number && !Double.isFinite(number)
                || value instanceof Float floating && !Float.isFinite(floating)) {
            return quote(value.toString());
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        return quote(value.toString());
    }

    private static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '"': result.append("\\\""); break;
                case '\\': result.append("\\\\"); break;
                case '\n': result.append("\\n"); break;
                case '\r': result.append("\\r"); break;
                case '\t': result.append("\\t"); break;
                default:
                    if (ch < 32) {
                        result.append(String.format(Locale.ROOT, "\\u%04x", (int) ch));
                    } else {
                        result.append(ch);
                    }
            }
        }
        return result.append('"').toString();
    }
}
