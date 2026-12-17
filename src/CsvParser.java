package src;

import java.util.ArrayList;
import java.util.List;

/** Строгий документний CSV-парсер з підтримкою multiline і CRLF. */
public final class CsvParser {
    private enum State { START, TEXT, QUOTED, AFTER_QUOTE }

    private CsvParser() {
    }

    /** Розбирає документ у логічні записи, а не фізичні рядки.
     * @param csv повний текст файлу
     * @return незмінні списки полів і записів
     * @throws DataStorageException при некоректній структурі лапок
     */
    public static List<List<String>> parseDocument(String csv) throws DataStorageException {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        State state = State.START;
        for (int i = 0; i < csv.length(); i++) {
            char ch = csv.charAt(i);
            if (state == State.QUOTED) {
                if (ch == '"') {
                    state = State.AFTER_QUOTE;
                } else {
                    field.append(ch);
                }
                continue;
            }
            if (state == State.AFTER_QUOTE && ch == '"') {
                field.append('"');
                state = State.QUOTED;
                continue;
            }
            if (ch == ',' || ch == '\r' || ch == '\n') {
                row.add(field.toString());
                field.setLength(0);
                state = State.START;
                if (ch != ',') {
                    rows.add(List.copyOf(row));
                    row.clear();
                    if (ch == '\r' && i + 1 < csv.length() && csv.charAt(i + 1) == '\n') {
                        i++;
                    }
                }
                continue;
            }
            if (ch == '"' && state == State.START) {
                state = State.QUOTED;
            } else if (ch == '"' || state == State.AFTER_QUOTE) {
                throw invalid("Неочікуваний символ у CSV, позиція " + (i + 1));
            } else {
                field.append(ch);
                state = State.TEXT;
            }
        }
        if (state == State.QUOTED) {
            throw invalid("Незакриті лапки у CSV");
        }
        if (!row.isEmpty() || state != State.START) {
            row.add(field.toString());
            rows.add(List.copyOf(row));
        }
        return List.copyOf(rows);
    }

    private static DataStorageException invalid(String message) {
        return new DataStorageException(message, new IllegalArgumentException(message));
    }
}
