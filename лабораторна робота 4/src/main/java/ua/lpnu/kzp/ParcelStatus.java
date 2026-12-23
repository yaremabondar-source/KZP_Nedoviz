package ua.lpnu.kzp;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

/** Стан посилки в процесі доставлення (додано в ЛР 4). */
public enum ParcelStatus {
    /** Посилку прийнято у відділенні. */
    ACCEPTED("прийнято"),
    /** Посилка перебуває в дорозі. */
    IN_TRANSIT("у дорозі"),
    /** Посилку доставлено отримувачу. */
    DELIVERED("доставлено");

    private final String label;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    ParcelStatus(String label) {
        this.label = label;
    }

    /**
     * Повертає підпис стану для звіту.
     *
     * @return український підпис, наприклад «у дорозі»
     */
    public String label() {
        return label;
    }

    /**
     * Розбирає стан із тексту CSV без урахування регістру й пробілів по краях.
     *
     * @param text машинна назва стану, наприклад {@code IN_TRANSIT}
     * @return відповідна константа
     * @throws IllegalArgumentException якщо такого стану немає
     */
    public static ParcelStatus parse(String text) {
        String normalized = text == null ? "" : text.strip().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(status -> status.name().equals(normalized))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(String.format(
                        "поле статус (status) має бути одним із %s, отримано \"%s\"", allowed(), text)));
    }

    /* Перелік допустимих назв для повідомлення про помилку. */
    private static String allowed() {
        return Arrays.stream(values()).map(Enum::name).collect(Collectors.joining(", "));
    }
}
