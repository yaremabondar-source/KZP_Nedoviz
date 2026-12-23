package ua.lpnu.kzp;

import java.util.List;

/**
 * Результат розбору файла: коректні посилки та повідомлення про пропущені рядки.
 *
 * <p>У ЛР 1 записи зберігалися як масиви {@code String[]} і доводилося копіювати кожен
 * масив. Тепер {@link Parcel} незмінний, тому достатньо незмінної копії самого списку:
 * {@code List.copyOf} захищає від додавання/видалення елементів ззовні.</p>
 *
 * @param records коректні посилки в порядку файла
 * @param errors  повідомлення у форматі «Рядок N: причина»
 */
public record ParseResult(List<Parcel> records, List<String> errors) {
    /**
     * Створює незмінні копії переданих списків.
     *
     * @param records коректні посилки
     * @param errors  повідомлення про помилки
     */
    public ParseResult {
        records = List.copyOf(records);
        errors = List.copyOf(errors);
    }
}
