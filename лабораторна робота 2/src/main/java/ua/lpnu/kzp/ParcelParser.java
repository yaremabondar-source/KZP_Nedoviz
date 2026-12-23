package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Читає всі рядки файла й перетворює коректні на об'єкти {@link Parcel}.
 *
 * <p>У ЛР 2 правила розбору одного рядка перенесено у фабричний метод
 * {@link Parcel#fromCsv(String)}; тут залишився лише цикл, який знає номер рядка,
 * перехоплює помилку саме цього рядка й продовжує обробку. Правила не дублюються.</p>
 */
public final class ParcelParser {
    /* Позначка порядку байтів, яку додають деякі редактори Windows на початку UTF-8 файла. */
    private static final char BOM = '﻿';

    /* Забороняє створення екземплярів службового класу. */
    private ParcelParser() {
    }

    /**
     * Розбирає всі рядки файла.
     *
     * @param lines рядки вхідного файла
     * @return коректні посилки та повідомлення про пропущені рядки
     */
    public static ParseResult parse(List<String> lines) {
        List<Parcel> records = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (index == 0 && !line.isEmpty() && line.charAt(0) == BOM) {
                line = line.substring(1);
            }
            int lineNumber = index + 1;
            try {
                // Об'єкт додається до списку лише після успішного завершення всіх перевірок.
                records.add(Parcel.fromCsv(line));
            } catch (IllegalArgumentException exception) {
                // Рядок пропускаємо, але обов'язково пояснюємо причину.
                errors.add(String.format("Рядок %d: %s", lineNumber, exception.getMessage()));
            }
        }
        return new ParseResult(records, errors);
    }
}
