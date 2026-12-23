package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Читає CSV, створений {@link CsvExporter}, і відновлює об'єкти через предметний розбір.
 *
 * <p>Імпортер універсальний: він перевіряє заголовок за анотаціями класу, а перетворення
 * рядка на об'єкт доручає предметному {@link RowMapper} (наприклад, {@link ParcelRecord#fromCsv}).</p>
 */
public final class CsvImporter {
    /* Забороняє створення екземплярів службового класу. */
    private CsvImporter() {
    }

    /**
     * Перетворює один розібраний рядок CSV («назва стовпця → значення») на об'єкт.
     *
     * @param <T> тип об'єкта
     */
    @FunctionalInterface
    public interface RowMapper<T> {
        /**
         * Створює об'єкт із полів рядка.
         *
         * @param row значення за назвами стовпців
         * @return перевірений об'єкт
         * @throws DataStorageException якщо значення хибні
         */
        T map(Map<String, String> row) throws DataStorageException;
    }

    /**
     * Читає файл у UTF-8 і відновлює всі записи.
     *
     * @param <T>    тип записів
     * @param path   шлях до CSV
     * @param type   клас записів (для перевірки заголовка)
     * @param mapper предметний розбір рядка
     * @return незмінний список відновлених записів у порядку файла
     * @throws DataStorageException якщо файл неможливо прочитати, заголовок не збігається,
     *                              кількість полів хибна або значення некоректне
     */
    public static <T> List<T> read(Path path, Class<T> type, RowMapper<? extends T> mapper)
            throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        String text;
        try {
            text = Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("не вдалося прочитати CSV " + path, exception);
        }
        return parse(text, type, mapper);
    }

    /**
     * Відновлює записи з CSV-тексту.
     *
     * @param <T>    тип записів
     * @param text   вміст CSV
     * @param type   клас записів
     * @param mapper предметний розбір рядка
     * @return незмінний список записів
     * @throws DataStorageException якщо CSV хибний
     */
    public static <T> List<T> parse(String text, Class<T> type, RowMapper<? extends T> mapper)
            throws DataStorageException {
        List<String> expected = CsvExporter.header(type);
        List<List<String>> rows = CsvParser.parseDocument(text);
        if (rows.isEmpty()) {
            throw new DataStorageException("CSV порожній: немає навіть рядка заголовка");
        }
        if (!rows.get(0).equals(expected)) {
            throw new DataStorageException("заголовок CSV " + rows.get(0) + " не збігається з " + expected);
        }
        List<T> result = new ArrayList<>();
        for (int index = 1; index < rows.size(); index++) {
            List<String> row = rows.get(index);
            int recordNumber = index + 1;
            if (row.size() != expected.size()) {
                throw new DataStorageException(String.format("запис %d: очікується %d полів, отримано %d",
                        recordNumber, expected.size(), row.size()));
            }
            Map<String, String> byName = new LinkedHashMap<>();
            for (int column = 0; column < expected.size(); column++) {
                byName.put(expected.get(column), row.get(column));
            }
            try {
                result.add(mapper.map(byName));
            } catch (DataStorageException exception) {
                throw new DataStorageException("запис " + recordNumber + ": " + exception.getMessage(),
                        exception);
            }
        }
        return List.copyOf(result);
    }
}
