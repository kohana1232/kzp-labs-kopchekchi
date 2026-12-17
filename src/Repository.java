package src;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/** Типобезпечне сховище з незалежними незмінними знімками.
 * @param <T> тип запису
 */
public final class Repository<T> {
    private final List<T> items = new ArrayList<>();

    /** Створює порожнє сховище. */
    public Repository() {
    }

    /** Додає ненульовий запис.
     * @param item запис
     */
    public void add(T item) {
        items.add(Objects.requireNonNull(item, "Запис не може бути null"));
    }

    /** Повертає незалежний незмінний знімок.
     * @return список записів у порядку додавання
     */
    public List<T> all() {
        return List.copyOf(items);
    }

    /** Відбирає записи за умовою.
     * @param condition предикат для T або супертипу
     * @return незмінний список збігів
     */
    public List<T> find(Predicate<? super T> condition) {
        return items.stream().filter(condition).toList();
    }
}
