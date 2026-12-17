package src;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvStorageTest {
    private static final String HEADER = "придатність,форма,назва,рецепт,ціна";
    private static final LocalDate DATE = LocalDate.of(2027, 2, 1);
    private static final MedicineRecord FIRST = new MedicineRecord("Парацетамол", "Таблетки",
            45.5, DATE, false);
    private static final MedicineRecord SPECIAL = new MedicineRecord("Вітамін, \"С\"\nдитячий",
            "Сироп", 79.5, DATE, true);

    @TempDir
    Path temp;

    private record OtherRecord(@CsvColumn("Назва") String label,
            @CsvColumn("Код") int id, String ignored) { }

    @Test
    void repositoryIsTypedAndSnapshotIsImmutable() {
        Repository<String> repository = new Repository<>();
        repository.add("А");
        List<String> snapshot = repository.all();
        repository.add("Б");
        assertEquals(List.of("А"), snapshot);
        assertEquals(List.of("А", "Б"), repository.all());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("В"));
        assertThrows(NullPointerException.class, () -> repository.add(null));
    }

    @Test
    void repositoryFindUsesSupertypePredicateAndPreservesOrder() {
        Repository<String> repository = new Repository<>();
        repository.add("ab");
        repository.add("c");
        repository.add("de");
        Predicate<CharSequence> lengthTwo = value -> value.length() == 2;
        assertEquals(List.of("ab", "de"), repository.find(lengthTwo));
        assertEquals(List.of(), new Repository<String>().find(lengthTwo));
    }

    @Test
    void runtimeAnnotationAndFieldTarget() throws Exception {
        assertEquals(RetentionPolicy.RUNTIME, CsvColumn.class.getAnnotation(Retention.class).value());
        assertEquals(List.of(ElementType.FIELD), List.of(CsvColumn.class.getAnnotation(Target.class).value()));
        assertEquals("придатність", MedicineRecord.class.getDeclaredField("expiresOn")
                .getAnnotation(CsvColumn.class).value());
    }

    @Test
    void exporterWorksWithAnotherTypeAndIgnoresUnannotatedField() throws Exception {
        Path path = temp.resolve("other.csv");
        new CsvExporter<>(OtherRecord.class).write(path, List.of(new OtherRecord("Інший", 7, "ignored")));
        assertEquals("Код,Назва\n7,Інший\n", Files.readString(path, StandardCharsets.UTF_8));
    }

    @Test
    void headerIsDeterministicAndEmptyExportCreatesHeader() throws Exception {
        Path path = temp.resolve("empty.csv");
        CsvExporter<MedicineRecord> exporter = new CsvExporter<>(MedicineRecord.class);
        assertEquals(List.of("придатність", "форма", "назва", "рецепт", "ціна"), exporter.header());
        exporter.write(path, List.of());
        assertEquals(HEADER + "\n", Files.readString(path, StandardCharsets.UTF_8));
        assertTrue(MedicineCsv.read(path).all().isEmpty());
    }

    @Test
    void roundTripPreservesAllFieldsOrderAndDuplicates() throws Exception {
        Path path = temp.resolve("meds.csv");
        MedicineRecord sameKey = new MedicineRecord(FIRST.name(), FIRST.form(), 123.0, DATE.plusDays(1), true);
        List<MedicineRecord> original = List.of(FIRST, SPECIAL, sameKey, FIRST);
        new CsvExporter<>(MedicineRecord.class).write(path, original);
        List<MedicineRecord> restored = MedicineCsv.read(path).all();
        assertEquals(original, restored);
        assertEquals(original.hashCode(), restored.hashCode());
        assertFalse(FIRST.equals(sameKey));
        assertEquals(3, restored.stream().filter(item -> item.name().equals(FIRST.name())
                && item.form().equals(FIRST.form())).count());
    }

    @Test
    void csvEscapesCommaQuotesAndMultilineAndPreservesUtf8() throws Exception {
        Path path = temp.resolve("unicode.csv");
        new CsvExporter<>(MedicineRecord.class).write(path, List.of(SPECIAL));
        String csv = Files.readString(path, StandardCharsets.UTF_8);
        assertTrue(csv.contains("\"Вітамін, \"\"С\"\"\nдитячий\""));
        assertEquals(3L, csv.lines().count());
        assertEquals(2, CsvParser.parseDocument(csv).size());
        assertEquals(List.of(SPECIAL), MedicineCsv.read(path).all());
        assertFalse(csv.contains("\r"));
    }

    @Test
    void parserHandlesCrlfPreservesEmbeddedCrLfAndTrailingEmptyFields() throws Exception {
        assertEquals(List.of(List.of("a", "b"), List.of("x\r\ny", "z")),
                CsvParser.parseDocument("a,b\r\n\"x\r\ny\",z\r\n"));
        assertEquals(List.of(List.of("", "quoted", ""), List.of("")),
                CsvParser.parseDocument(",\"quoted\",\r\n\n"));
        Path path = temp.resolve("crlf.csv");
        Files.writeString(path, HEADER + "\r\n2027-02-01,Сироп,\"А\r\nБ\",false,5.0\r\n",
                StandardCharsets.UTF_8);
        assertEquals("А\r\nБ", MedicineCsv.read(path).all().getFirst().name());
    }

    @Test
    void parserRejectsMalformedQuotesWithCause() {
        assertNotNull(assertThrows(DataStorageException.class,
                () -> CsvParser.parseDocument("\"незакрито")).getCause());
        assertNotNull(assertThrows(DataStorageException.class,
                () -> CsvParser.parseDocument("\"a\"x,b")).getCause());
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("a\"b,c"));
    }

    @Test
    void emptyPhysicalFileAndHeaderOnlyAreAccepted() throws Exception {
        Path path = temp.resolve("empty.csv");
        Files.writeString(path, "", StandardCharsets.UTF_8);
        assertEquals(List.of(), MedicineCsv.read(path).all());
        Files.writeString(path, HEADER, StandardCharsets.UTF_8);
        assertEquals(List.of(), MedicineCsv.read(path).all());
    }

    @Test
    void invalidHeaderOrColumnCountRejectsDocument() throws Exception {
        Path path = temp.resolve("bad.csv");
        Files.writeString(path, "wrong\n", StandardCharsets.UTF_8);
        assertThrows(DataStorageException.class, () -> MedicineCsv.read(path));
        Files.writeString(path, HEADER + "\n2027-02-01,Сироп,Назва,false\n", StandardCharsets.UTF_8);
        DataStorageException error = assertThrows(DataStorageException.class, () -> MedicineCsv.read(path));
        assertTrue(error.getMessage().contains("5"));
        assertNotNull(error.getCause());
    }

    @Test
    void invalidNumberHasOriginalCause() {
        DataStorageException error = assertThrows(DataStorageException.class, () ->
                MedicineRecord.fromCsv(List.of("2027-02-01", "Сироп", "Назва", "false", "abc")));
        assertTrue(error.getCause() instanceof NumberFormatException);
    }

    @Test
    void invalidDateBooleanAndInvariantRetainCause() {
        DataStorageException date = assertThrows(DataStorageException.class, () ->
                MedicineRecord.fromCsv(List.of("not-date", "Сироп", "Назва", "false", "5")));
        assertTrue(date.getCause() instanceof DateTimeParseException);
        DataStorageException bool = assertThrows(DataStorageException.class, () ->
                MedicineRecord.fromCsv(List.of("2027-02-01", "Сироп", "Назва", "maybe", "5")));
        assertTrue(bool.getCause() instanceof IllegalArgumentException);
        for (String number : List.of("-1", "NaN", "Infinity")) {
            assertThrows(DataStorageException.class, () ->
                    MedicineRecord.fromCsv(List.of("2027-02-01", "Сироп", "Назва", "false", number)));
        }
    }

    @Test
    void fileReadAndWriteFailuresRetainIoCause() throws Exception {
        DataStorageException read = assertThrows(DataStorageException.class,
                () -> MedicineCsv.read(temp.resolve("missing.csv")));
        assertTrue(read.getCause() instanceof IOException);
        Path parent = temp.resolve("file-not-directory");
        Files.writeString(parent, "x", StandardCharsets.UTF_8);
        DataStorageException write = assertThrows(DataStorageException.class,
                () -> new CsvExporter<>(MedicineRecord.class).write(parent.resolve("bad.csv"), List.of(FIRST)));
        assertTrue(write.getCause() instanceof IOException);
    }

    @Test
    void missingAnnotationsRejectedAndFileOverwritten() throws Exception {
        assertThrows(DataStorageException.class, () ->
                new CsvExporter<>(String.class).write(temp.resolve("bad.csv"), List.of("text")));
        Path path = temp.resolve("rewrite.csv");
        CsvExporter<MedicineRecord> exporter = new CsvExporter<>(MedicineRecord.class);
        exporter.write(path, List.of(FIRST, SPECIAL));
        exporter.write(path, List.of(FIRST));
        assertEquals(List.of(FIRST), MedicineCsv.read(path).all());
    }

    @Test
    void originalDomainConversionUsesFixedReferenceDate() {
        Medicine medicine = Medicine.create("Назва", "Форма", 5.0, 30, true);
        MedicineRecord converted = MedicineRecord.fromMedicine(medicine);
        assertEquals(LocalDate.of(2027, 1, 16), converted.expiresOn());
        assertEquals("Назва", converted.name());
        assertEquals("Форма", converted.form());
        assertTrue(converted.prescription());
        assertEquals(5.0, converted.price());
        assertEquals(30, medicine.getDaysToExpire());
    }

    @Test
    void jsonUsesSameMetadataAndEscapesControlCharacters() throws Exception {
        Path path = temp.resolve("meds.json");
        Exporter<MedicineRecord> exporter = new JsonExporter<>(MedicineRecord.class);
        exporter.write(path, List.of(SPECIAL));
        String json = Files.readString(path, StandardCharsets.UTF_8);
        assertTrue(json.contains("\"назва\":\"Вітамін, \\\"С\\\"\\nдитячий\""));
        assertTrue(json.contains("\"рецепт\":true"));
        assertTrue(json.contains("\"ціна\":79.5"));
    }

    @Test
    void fixturesAndCliStorageReportAreRoundTripVerified() throws Exception {
        Repository<MedicineRecord> records = MedicineCsv.read(Path.of("data", "medicine-records.csv"));
        assertEquals(7, records.all().size());
        Path csv = temp.resolve("roundtrip.csv");
        String result = Main.storageSection(records, csv, null);
        assertTrue(result.contains("Round-trip: true"));
        assertTrue(result.contains("CSV-записів із заголовком: 8"));
        assertTrue(result.contains("Фізичних CSV-рядків: 9"));
        assertEquals(records.all(), MedicineCsv.read(csv).all());
        assertTrue(MedicineCsv.read(Path.of("data", "medicine-records-empty.csv")).all().isEmpty());
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> MedicineCsv.read(Path.of("data", "medicine-records-invalid.csv")));
        assertTrue(error.getCause().getCause() instanceof NumberFormatException);
    }
}
