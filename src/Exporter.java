package src;

import java.nio.file.Path;
import java.util.List;

/** Спільний контракт експорту плоских записів.
 * @param <T> тип запису
 */
public interface Exporter<T> {
    /** Записує записи в UTF-8.
     * @param path файл призначення
     * @param records записи
     * @throws DataStorageException якщо неможливо отримати або записати значення
     */
    void write(Path path, List<? extends T> records) throws DataStorageException;
}
