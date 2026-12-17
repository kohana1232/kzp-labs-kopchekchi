package src;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Спільний файловий рівень з явним UTF-8 і cause. */
final class StorageFiles {
    private StorageFiles() {
    }

    static void write(Path path, String text) throws DataStorageException {
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, text, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException exception) {
            throw new DataStorageException("Не вдалося записати файл: " + path, exception);
        }
    }

    static String read(Path path) throws DataStorageException {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException | SecurityException exception) {
            throw new DataStorageException("Не вдалося прочитати файл: " + path, exception);
        }
    }
}
