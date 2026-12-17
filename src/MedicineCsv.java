package src;

import java.nio.file.Path;
import java.util.List;

/** Предметний імпорт: формат і типи MedicineRecord. */
public final class MedicineCsv {
    private MedicineCsv() {
    }

    /** Читає UTF-8, перевіряє заголовок та відновлює типобезпечне сховище.
     * @param path вхідний CSV
     * @return сховище відновлених записів
     * @throws DataStorageException при помилці файлу, формату або значень
     */
    public static Repository<MedicineRecord> read(Path path) throws DataStorageException {
        String csv = StorageFiles.read(path);
        if (csv.startsWith("\uFEFF")) {
            csv = csv.substring(1);
        }
        List<List<String>> rows = CsvParser.parseDocument(csv);
        Repository<MedicineRecord> repository = new Repository<>();
        if (rows.isEmpty()) {
            return repository;
        }
        if (!rows.getFirst().equals(new CsvExporter<>(MedicineRecord.class).header())) {
            throw new DataStorageException("Некоректний CSV-заголовок: " + path);
        }
        for (int i = 1; i < rows.size(); i++) {
            try {
                repository.add(MedicineRecord.fromCsv(rows.get(i)));
            } catch (DataStorageException exception) {
                throw new DataStorageException("CSV-запис " + (i + 1) + ": "
                        + exception.getMessage(), exception);
            }
        }
        return repository;
    }
}
