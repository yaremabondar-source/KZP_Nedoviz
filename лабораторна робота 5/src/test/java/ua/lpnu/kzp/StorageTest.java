package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Тести ЛР 5: Repository, @CsvColumn, експортер, парсер, імпорт, round-trip і помилки. */
class StorageTest {
    private static final String HEADER = "місто,габарити,статус,номер,вага";

    @TempDir
    Path tempDir;

    /* П'ять коректних записів, один з комою й лапками в місті. */
    private static List<ParcelRecord> sample() {
        return List.of(
                new ParcelRecord("PX-001", 2.5, new Dimensions(30, 20, 10), "Львів", ParcelStatus.IN_TRANSIT),
                new ParcelRecord("PX-002", 0.8, new Dimensions(20, 15, 5), "Київ", ParcelStatus.DELIVERED),
                new ParcelRecord("PX-003", 12.0, new Dimensions(60, 40, 40), "Івано-Франківськ",
                        ParcelStatus.IN_TRANSIT),
                new ParcelRecord("PX-004", 4.75, new Dimensions(40, 30, 20), "Одеса", ParcelStatus.ACCEPTED),
                new ParcelRecord("PX-008", 1.0, new Dimensions(20, 20, 20), "Київ, \"Оболонь\"",
                        ParcelStatus.ACCEPTED));
    }

    // ---- Repository<T> ----

    @Test
    void repositoryStoresAndFindsByPredicate() {
        Repository<Parcel> repository = new Repository<>();
        repository.add(Parcel.create("A", 1, "Київ", 1, true));
        repository.add(Parcel.create("B", 2, "Львів", 1, false));
        assertEquals(2, repository.size());
        assertEquals(1, repository.find(parcel -> parcel.getKind() == DeliveryKind.EXPRESS).size());
        // Predicate<? super T>: умова для Object теж підходить.
        Predicate<Object> any = item -> true;
        assertEquals(2, repository.find(any).size());
    }

    @Test
    void repositorySnapshotIsUnmodifiableAndIndependent() {
        Repository<String> repository = new Repository<>();
        repository.add("перший");
        List<String> snapshot = repository.all();
        repository.add("другий");
        assertEquals(List.of("перший"), snapshot);
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("x"));
    }

    @Test
    void repositoryRejectsNullItemAndCondition() {
        Repository<String> repository = new Repository<>();
        assertThrows(NullPointerException.class, () -> repository.add(null));
        assertThrows(NullPointerException.class, () -> repository.find(null));
    }

    // ---- @CsvColumn ----

    @Test
    void annotationIsRuntimeAndFieldOnly() throws NoSuchFieldException {
        assertEquals(RetentionPolicy.RUNTIME, CsvColumn.class.getAnnotation(Retention.class).value());
        assertEquals(List.of(ElementType.FIELD), List.of(CsvColumn.class.getAnnotation(Target.class).value()));
        CsvColumn column = ParcelRecord.class.getDeclaredField("trackingNumber").getAnnotation(CsvColumn.class);
        assertNotNull(column);
        assertEquals("номер", column.value());
    }

    // ---- експортер ----

    @Test
    void headerIsSortedByJavaFieldName() throws DataStorageException {
        assertEquals(List.of("місто", "габарити", "статус", "номер", "вага"), CsvExporter.header(ParcelRecord.class));
    }

    @Test
    void escapeHandlesCommaQuotesAndNewlines() {
        assertEquals("Львів", CsvExporter.escape("Львів"));
        assertEquals("\"Київ, Оболонь\"", CsvExporter.escape("Київ, Оболонь"));
        assertEquals("\"Київ, \"\"Оболонь\"\"\"", CsvExporter.escape("Київ, \"Оболонь\""));
        assertEquals("\"рядок 1\nрядок 2\"", CsvExporter.escape("рядок 1\nрядок 2"));
        assertEquals("", CsvExporter.escape(null));
    }

    @Test
    void exportWritesHeaderAndEscapedRowsInUtf8() throws Exception {
        Path file = tempDir.resolve("nested").resolve("parcels.csv");
        CsvExporter.write(file, ParcelRecord.class, sample());
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        assertEquals(HEADER, lines.get(0));
        assertEquals("Львів,30x20x10,IN_TRANSIT,PX-001,2.5", lines.get(1));
        assertEquals("\"Київ, \"\"Оболонь\"\"\",20x20x20,ACCEPTED,PX-008,1.0", lines.get(5));
    }

    /* Довільний клас для перевірки універсальності експортера: успадковане поле, static, null. */
    static class Base {
        @CsvColumn("a_base")
        private final String base = "основа";
    }

    /* Підклас із власними полями. */
    static final class Sample extends Base {
        @CsvColumn("static")
        private static final String IGNORED = "x";
        @CsvColumn("z_count")
        private final int count;
        @CsvColumn("b_note")
        private final String note;
        private final String notExported = "не експортується";

        Sample(int count, String note) {
            this.count = count;
            this.note = note;
        }
    }

    @Test
    void exporterWorksWithArbitraryClassIncludingSuperclassAndNull() throws DataStorageException {
        String csv = CsvExporter.toCsv(Sample.class, List.of(new Sample(3, null)));
        List<String> lines = csv.lines().toList();
        // Поля сортуються за Java-іменем: base, count, note; static і неанотовані не експортуються.
        assertEquals("a_base,z_count,b_note", lines.get(0));
        assertEquals("основа,3,", lines.get(1));
        assertFalse(csv.contains("не експортується"));
        assertFalse(csv.contains("static"));
    }

    @Test
    void exporterRejectsClassWithoutColumnsAndNullRecord() {
        assertThrows(DataStorageException.class, () -> CsvExporter.toCsv(String.class, List.of("x")));
        List<ParcelRecord> withNull = new ArrayList<>(sample());
        withNull.add(null);
        assertThrows(DataStorageException.class, () -> CsvExporter.toCsv(ParcelRecord.class, withNull));
    }

    // ---- парсер ----

    @Test
    void parserHandlesQuotesCommasNewlinesAndCrlf() throws DataStorageException {
        List<List<String>> rows = CsvParser.parseDocument("a,\"b, c\",\"d \"\"e\"\"\"\r\n\"рядок 1\nрядок 2\",,x\n");
        assertEquals(List.of(List.of("a", "b, c", "d \"e\""), List.of("рядок 1\nрядок 2", "", "x")), rows);
    }

    @Test
    void parserRejectsBrokenQuotes() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("a,\"незакрито\n"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"a\"b,c\n"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(null));
    }

    // ---- round-trip ----

    @Test
    void roundTripRestoresEqualRecords() throws Exception {
        Path file = tempDir.resolve("roundtrip.csv");
        CsvExporter.write(file, ParcelRecord.class, sample());
        List<ParcelRecord> restored = CsvImporter.read(file, ParcelRecord.class, ParcelRecord::fromCsv);
        assertEquals(sample(), restored);
        assertEquals("PX-008", restored.get(4).trackingNumber());
        assertEquals("Київ, \"Оболонь\"", restored.get(4).city());
    }

    @Test
    void roundTripPreservesMultilineField() throws Exception {
        List<ParcelRecord> original = List.of(new ParcelRecord("PX-M", 1.5, new Dimensions(10, 10, 10),
                "Львів\nвул. Городоцька, 1", ParcelStatus.IN_TRANSIT));
        Path file = tempDir.resolve("multiline.csv");
        CsvExporter.write(file, ParcelRecord.class, original);
        assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("\"Львів\nвул. Городоцька, 1\""));
        assertEquals(original, CsvImporter.read(file, ParcelRecord.class, ParcelRecord::fromCsv));
    }

    @Test
    void storageSavesRepositoryAndVerifiesRoundTrip() throws Exception {
        Repository<Parcel> repository = new Repository<>();
        repository.addAll(ParcelParser.parse(List.of(
                "PX-1;2.5;Львів;3;true;30x20x10;IN_TRANSIT",
                "PX-2;1.0;Київ, \"Оболонь\";1;false;20x20x20;ACCEPTED")).records());
        StorageResult result = ParcelCsvStorage.saveAndVerify(repository, tempDir.resolve("p.csv"));
        assertEquals(2, result.exported());
        assertEquals(2, result.restored());
        assertTrue(result.roundTrip());
        assertEquals(List.of("місто", "габарити", "статус", "номер", "вага"), result.header());
    }

    // ---- порожні дані ----

    @Test
    void emptyExportContainsOnlyHeaderAndImportsAsEmptyList() throws Exception {
        Path file = tempDir.resolve("empty.csv");
        CsvExporter.write(file, ParcelRecord.class, List.of());
        assertEquals(List.of(HEADER), Files.readAllLines(file, StandardCharsets.UTF_8));
        assertTrue(CsvImporter.read(file, ParcelRecord.class, ParcelRecord::fromCsv).isEmpty());
        // Той самий порожній CSV збережено в репозиторії як data/empty-export.csv.
        assertTrue(CsvImporter.read(Path.of("data", "empty-export.csv"), ParcelRecord.class,
                ParcelRecord::fromCsv).isEmpty());
    }

    @Test
    void completelyEmptyFileIsRejected() {
        assertThrows(DataStorageException.class,
                () -> CsvImporter.parse("", ParcelRecord.class, ParcelRecord::fromCsv));
    }

    // ---- помилки ----

    @Test
    void wrongHeaderIsRejected() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.parse("номер,вага\nPX-1,2.5\n", ParcelRecord.class, ParcelRecord::fromCsv));
        assertTrue(error.getMessage().contains("заголовок"));
    }

    @Test
    void wrongFieldCountIsRejected() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.parse(HEADER + "\nЛьвів,30x20x10,IN_TRANSIT,PX-1\n",
                        ParcelRecord.class, ParcelRecord::fromCsv));
        assertEquals("запис 2: очікується 5 полів, отримано 4", error.getMessage());
    }

    @Test
    void wrongNumberKeepsCause() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.parse(HEADER + "\nЛьвів,30x20x10,IN_TRANSIT,PX-1,важка\n",
                        ParcelRecord.class, ParcelRecord::fromCsv));
        assertTrue(error.getMessage().startsWith("запис 2:"));
        // Ланцюжок причин: DataStorageException (рядок) → DataStorageException (поле) → NumberFormatException.
        assertInstanceOf(NumberFormatException.class, error.getCause().getCause());
    }

    @Test
    void wrongEnumAndDimensionsAreRejected() {
        assertThrows(DataStorageException.class, () -> ParcelRecord.fromCsv(Map.of("номер", "PX-1",
                "вага", "1.0", "габарити", "30x20x10", "місто", "Київ", "статус", "LOST")));
        assertThrows(DataStorageException.class, () -> ParcelRecord.fromCsv(Map.of("номер", "PX-1",
                "вага", "1.0", "габарити", "30x20", "місто", "Київ", "статус", "ACCEPTED")));
        assertThrows(DataStorageException.class, () -> ParcelRecord.fromCsv(Map.of("номер", "PX-1")));
    }

    @Test
    void invalidRecordValuesAreRejectedByModel() {
        assertThrows(IllegalArgumentException.class,
                () -> new ParcelRecord(" ", 1, Dimensions.STANDARD_BOX, "Київ", ParcelStatus.ACCEPTED));
        assertThrows(IllegalArgumentException.class,
                () -> new ParcelRecord("A", 0, Dimensions.STANDARD_BOX, "Київ", ParcelStatus.ACCEPTED));
        assertThrows(NullPointerException.class,
                () -> new ParcelRecord("A", 1, null, "Київ", ParcelStatus.ACCEPTED));
    }

    @Test
    void missingFileErrorKeepsIoCause() {
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvImporter.read(tempDir.resolve("немає.csv"), ParcelRecord.class, ParcelRecord::fromCsv));
        assertInstanceOf(NoSuchFileException.class, error.getCause());
    }

    @Test
    void writeErrorKeepsIoCause() throws Exception {
        // Шлях, батьківський «каталог» якого насправді є файлом, записати неможливо.
        Path blocker = Files.writeString(tempDir.resolve("file.txt"), "x");
        DataStorageException error = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(blocker.resolve("out.csv"), ParcelRecord.class, sample()));
        assertNotNull(error.getCause());
    }

    @Test
    void recordEqualityAndConversionFromParcel() {
        Parcel parcel = Parcel.fromCsv("PX-1;2.5;Львів;3;true;30x20x10;IN_TRANSIT");
        ParcelRecord record = ParcelRecord.from(parcel);
        assertEquals(new ParcelRecord("PX-1", 2.5, new Dimensions(30, 20, 10), "Львів", ParcelStatus.IN_TRANSIT),
                record);
        assertEquals(record.hashCode(), ParcelRecord.from(parcel).hashCode());
        assertFalse(record.equals(new ParcelRecord("PX-1", 2.6, new Dimensions(30, 20, 10), "Львів",
                ParcelStatus.IN_TRANSIT)));
        assertEquals("PX-1 (Львів, 2.50 кг, 30x20x10, IN_TRANSIT)", record.toString());
    }
}
