package ua.lpnu.kzp;

import java.nio.file.Path;
import java.util.List;

/**
 * Зберігає посилки зі сховища в CSV і перевіряє round-trip (ЛР 5).
 *
 * <p>Тут поєднуються предметні частини (перетворення {@link Parcel} → {@link ParcelRecord},
 * розбір {@link ParcelRecord#fromCsv}) з універсальними {@link CsvExporter} і {@link CsvImporter}.</p>
 */
public final class ParcelCsvStorage {
    /* Забороняє створення екземплярів службового класу. */
    private ParcelCsvStorage() {
    }

    /**
     * Перетворює посилки сховища на плоскі записи варіанта.
     *
     * @param repository сховище посилок
     * @return незмінний список записів у порядку сховища
     */
    public static List<ParcelRecord> records(Repository<Parcel> repository) {
        return repository.all().stream().map(ParcelRecord::from).toList();
    }

    /**
     * Записує посилки у CSV, читає файл назад і порівнює початкові й відновлені записи.
     *
     * @param repository сховище посилок
     * @param file       шлях до CSV
     * @return підсумок збереження
     * @throws DataStorageException якщо запис або читання неможливі
     */
    public static StorageResult saveAndVerify(Repository<Parcel> repository, Path file)
            throws DataStorageException {
        List<ParcelRecord> original = records(repository);
        CsvExporter.write(file, ParcelRecord.class, original);
        List<ParcelRecord> restored = CsvImporter.read(file, ParcelRecord.class, ParcelRecord::fromCsv);
        return new StorageResult(file, CsvExporter.header(ParcelRecord.class), original.size(),
                restored.size(), original.equals(restored));
    }
}
