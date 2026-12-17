package src;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Спільна логіка метаданих для CSV та JSON; лише поля плоского класу. */
final class ExportFields {
    private ExportFields() {
    }

    static List<Field> of(Class<?> type) throws DataStorageException {
        try {
            List<Field> fields = Arrays.stream(type.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                    .filter(field -> !Modifier.isStatic(field.getModifiers()))
                    .sorted(Comparator.comparing(Field::getName))
                    .toList();
            if (fields.isEmpty()) {
                throw new DataStorageException("Немає анотованих полів: " + type.getName());
            }
            Set<String> headers = new HashSet<>();
            for (Field field : fields) {
                String header = name(field);
                if (header.isBlank() || !headers.add(header)) {
                    throw new DataStorageException("Порожній або повторний CSV-заголовок: " + header);
                }
                if (!field.trySetAccessible()) {
                    throw new IllegalAccessException(field.getName());
                }
            }
            return fields;
        } catch (IllegalAccessException | SecurityException exception) {
            throw new DataStorageException("Не вдалося відкрити поля " + type.getName(), exception);
        }
    }

    static String name(Field field) {
        return field.getAnnotation(CsvColumn.class).value();
    }

    static List<Object> values(List<Field> fields, Object item) throws DataStorageException {
        if (item == null) {
            throw new DataStorageException("Не можна експортувати null-запис");
        }
        List<Object> values = new ArrayList<>();
        try {
            for (Field field : fields) {
                values.add(field.get(item));
            }
            return values;
        } catch (IllegalAccessException | IllegalArgumentException | SecurityException exception) {
            throw new DataStorageException("Не вдалося прочитати анотовані поля", exception);
        }
    }
}
