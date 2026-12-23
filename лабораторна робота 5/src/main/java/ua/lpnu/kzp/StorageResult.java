package ua.lpnu.kzp;

import java.nio.file.Path;
import java.util.List;

/**
 * Результат збереження посилок у CSV і зворотного читання (ЛР 5).
 *
 * @param file      шлях до CSV-файла
 * @param header    фактичний заголовок CSV
 * @param exported  скільки записів записано
 * @param restored  скільки записів відновлено
 * @param roundTrip чи рівні початковий і відновлений списки за {@code equals}
 */
public record StorageResult(Path file, List<String> header, int exported, int restored,
        boolean roundTrip) {
    /**
     * Створює результат із незмінною копією заголовка.
     *
     * @param file      шлях до CSV
     * @param header    заголовок
     * @param exported  записано
     * @param restored  відновлено
     * @param roundTrip чи збіглися списки
     */
    public StorageResult {
        header = List.copyOf(header);
    }
}
