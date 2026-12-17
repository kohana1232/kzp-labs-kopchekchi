package src;

/** Контекстна перевірювана помилка формату, файлу або рефлексії. */
public final class DataStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    /** Створює помилку.
     * @param message опис операції
     */
    public DataStorageException(String message) {
        super(message);
    }

    /** Створює помилку зі збереженням першопричини.
     * @param message опис операції
     * @param cause першопричина
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
