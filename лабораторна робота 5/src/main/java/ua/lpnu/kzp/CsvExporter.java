package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Універсальний рефлексивний експортер у CSV.
 *
 * <p>Експортер не знає жодного предметного класу: він бере поля, позначені {@link CsvColumn},
 * з будь-якого класу та його суперкласів, сортує їх за Java-іменем (детермінований порядок
 * стовпців), а назви стовпців читає з анотації. Значення перетворюються на текст через
 * {@code String.valueOf} ({@code null} – порожнє поле) і екрануються за правилами CSV.</p>
 */
public final class CsvExporter {
    /*
     * Завдання із зірочкою: кеш списку полів для класу. Рефлексивний пошук і trySetAccessible
     * виконуються один раз на клас, а не для кожного експорту.
     */
    private static final Map<Class<?>, List<Field>> FIELD_CACHE = new ConcurrentHashMap<>();

    /* Забороняє створення екземплярів службового класу. */
    private CsvExporter() {
    }

    /**
     * Повертає назви стовпців CSV для класу в порядку експорту.
     *
     * @param type клас записів
     * @return назви стовпців з {@link CsvColumn#value()}
     * @throws DataStorageException якщо клас не має анотованих полів або до поля немає доступу
     */
    public static List<String> header(Class<?> type) throws DataStorageException {
        return columns(type).stream().map(field -> field.getAnnotation(CsvColumn.class).value()).toList();
    }

    /**
     * Формує CSV-текст: рядок заголовка й по рядку на кожен запис.
     *
     * <p>{@code Class<T>} передається окремо, бо з порожнього списку тип елементів дізнатися
     * неможливо, а заголовок потрібен і для порожнього експорту.</p>
     *
     * @param <T>     тип записів
     * @param type    клас записів
     * @param records записи
     * @return CSV із роздільником рядків поточної ОС
     * @throws DataStorageException якщо клас без анотованих полів, список містить {@code null} або поле недоступне
     */
    public static <T> String toCsv(Class<T> type, List<? extends T> records) throws DataStorageException {
        Objects.requireNonNull(type, "Тип не може бути null");
        Objects.requireNonNull(records, "Записи не можуть бути null");
        List<Field> fields = columns(type);
        StringBuilder csv = new StringBuilder();
        csv.append(header(type).stream().map(CsvExporter::escape).collect(Collectors.joining(",")))
                .append(System.lineSeparator());
        for (T record : records) {
            if (record == null) {
                throw new DataStorageException("список записів містить null");
            }
            List<String> values = new ArrayList<>(fields.size());
            for (Field field : fields) {
                try {
                    values.add(escape(String.valueOf(valueOrEmpty(field.get(record)))));
                } catch (IllegalAccessException exception) {
                    throw new DataStorageException("не вдалося прочитати поле " + field.getName(), exception);
                }
            }
            csv.append(String.join(",", values)).append(System.lineSeparator());
        }
        return csv.toString();
    }

    /**
     * Записує записи у файл CSV у кодуванні UTF-8, створюючи каталог за потреби.
     *
     * @param <T>     тип записів
     * @param path    шлях до файла
     * @param type    клас записів
     * @param records записи
     * @throws DataStorageException якщо експорт або запис файла неможливий; причина – у {@code getCause()}
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        String csv = toCsv(type, records);
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("не вдалося записати CSV у " + path, exception);
        }
    }

    /**
     * Екранує одне значення: якщо в ньому є кома, лапка або перенесення рядка, значення
     * береться в лапки, а внутрішні лапки подвоюються.
     *
     * @param text значення
     * @return значення, безпечне для CSV
     */
    public static String escape(String text) {
        String value = text == null ? "" : text;
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }

    /* null-значення поля експортується як порожній рядок. */
    private static Object valueOrEmpty(Object value) {
        return value == null ? "" : value;
    }

    /* Анотовані нестатичні поля класу та суперкласів, відсортовані за Java-іменем; з кешем. */
    private static List<Field> columns(Class<?> type) throws DataStorageException {
        Objects.requireNonNull(type, "Тип не може бути null");
        List<Field> cached = FIELD_CACHE.get(type);
        if (cached != null) {
            return cached;
        }
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class;
                current = current.getSuperclass()) {
            // getDeclaredFields повертає й приватні поля, на відміну від getFields.
            Arrays.stream(current.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                    .filter(field -> !Modifier.isStatic(field.getModifiers()))
                    .forEach(fields::add);
        }
        if (fields.isEmpty()) {
            throw new DataStorageException("клас " + type.getSimpleName() + " не має полів з @CsvColumn");
        }
        fields.sort(Comparator.comparing(Field::getName));
        for (Field field : fields) {
            // trySetAccessible повертає false замість винятку, якщо модульна система забороняє доступ.
            if (!field.trySetAccessible()) {
                throw new DataStorageException("немає доступу до поля " + field.getName());
            }
        }
        List<Field> result = List.copyOf(fields);
        // Якщо інший потік встиг закешувати список раніше, повертаємо саме його.
        List<Field> previous = FIELD_CACHE.putIfAbsent(type, result);
        return previous != null ? previous : result;
    }
}
