package ua.lpnu.kzp;

import java.util.List;

/**
 * Результат розбору файла: коректні записи та повідомлення про пропущені рядки.
 *
 * <p>У цій роботі запис зберігається як масив рядків із уже перевіреними полями.
 * У лабораторній роботі № 2 масив буде замінено власним класом.</p>
 *
 * @param records коректні записи (кожен – масив полів у порядку з CSV)
 * @param errors  повідомлення у форматі «Рядок N: причина»
 */
public record ParseResult(List<String[]> records, List<String> errors) {
    /**
     * Створює незмінну копію переданих списків.
     *
     * @param records коректні записи
     * @param errors  повідомлення про помилки
     */
    public ParseResult {
        records = records.stream().map(String[]::clone).toList();
        errors = List.copyOf(errors);
    }

    /**
     * Повертає копії записів, щоб зовнішній код не змінив результат розбору.
     *
     * @return список коректних записів
     */
    @Override
    public List<String[]> records() {
        return records.stream().map(String[]::clone).toList();
    }
}
