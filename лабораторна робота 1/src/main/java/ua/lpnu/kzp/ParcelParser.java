package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Читає та перевіряє записи про посилки.
 *
 * <p>Формат рядка: {@code id;weightKg;city;deliveryDays;express}, наприклад
 * {@code PX-001;2.5;Львів;3;true}. Хибний рядок не зупиняє обробку: до списку
 * помилок додається номер рядка та причина пропуску.</p>
 */
public final class ParcelParser {
    /** Кількість полів у рядку. */
    public static final int FIELD_COUNT = 5;
    /** Індекс поля ідентифікатора посилки. */
    public static final int ID = 0;
    /** Індекс поля ваги, кг. */
    public static final int WEIGHT = 1;
    /** Індекс поля міста призначення. */
    public static final int CITY = 2;
    /** Індекс поля терміну доставлення, днів. */
    public static final int DAYS = 3;
    /** Індекс поля ознаки експрес-доставлення. */
    public static final int EXPRESS = 4;

    /* Десяткове число з крапкою, можливо зі знаком мінус (знак перевіряється окремо). */
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+(\\.\\d+)?");
    /* Ціле число, можливо зі знаком мінус. */
    private static final Pattern INTEGER = Pattern.compile("-?\\d+");
    /* Позначка порядку байтів, яку додають деякі редактори Windows на початку UTF-8 файла. */
    private static final char BOM = '﻿';

    /* Забороняє створення екземплярів службового класу. */
    private ParcelParser() {
    }

    /**
     * Розбирає всі рядки файла.
     *
     * @param lines рядки вхідного файла
     * @return коректні записи та повідомлення про пропущені рядки
     */
    public static ParseResult parse(List<String> lines) {
        List<String[]> records = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (index == 0 && !line.isEmpty() && line.charAt(0) == BOM) {
                line = line.substring(1);
            }
            int lineNumber = index + 1;
            try {
                records.add(parseLine(line));
            } catch (IllegalArgumentException exception) {
                // Рядок пропускаємо, але обов'язково пояснюємо причину.
                errors.add(String.format("Рядок %d: %s", lineNumber, exception.getMessage()));
            }
        }
        return new ParseResult(records, errors);
    }

    /**
     * Перевіряє один рядок і повертає його поля без зайвих пробілів.
     *
     * @param line рядок CSV
     * @return масив із {@value #FIELD_COUNT} перевірених полів
     * @throws IllegalArgumentException якщо рядок хибний; повідомлення пояснює причину
     */
    public static String[] parseLine(String line) {
        if (line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        // -1 зберігає порожні поля в кінці рядка, інакше "a;b;" дало б лише 2 поля.
        String[] fields = line.split(";", -1);
        if (fields.length != FIELD_COUNT) {
            throw new IllegalArgumentException(String.format(
                    "очікується %d полів, отримано %d", FIELD_COUNT, fields.length));
        }
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].strip();
        }

        requireText(fields[ID], "ідентифікатор посилки (id)");
        requireText(fields[CITY], "місто (city)");
        double weight = parsePositiveDouble(fields[WEIGHT], "вага (weightKg)");
        int days = parseNonNegativeInt(fields[DAYS], "термін доставлення (deliveryDays)");
        boolean express = parseBoolean(fields[EXPRESS], "експрес (express)");

        // Зберігаємо нормалізовані значення, щоб статистика не залежала від запису у файлі.
        fields[WEIGHT] = Double.toString(weight);
        fields[DAYS] = Integer.toString(days);
        fields[EXPRESS] = Boolean.toString(express);
        return fields;
    }

    /* Порожнє обов'язкове текстове поле робить запис хибним. */
    private static void requireText(String value, String name) {
        if (value.isEmpty()) {
            throw new IllegalArgumentException("порожнє поле " + name);
        }
    }

    /* Вага має бути додатним числом із крапкою: 0, від'ємні значення, NaN і "2,5" відкидаються. */
    private static double parsePositiveDouble(String value, String name) {
        requireText(value, name);
        if (!DECIMAL.matcher(value).matches()) {
            throw new IllegalArgumentException(String.format(
                    "поле %s має бути числом із крапкою, отримано \"%s\"", name, value));
        }
        double number = Double.parseDouble(value);
        if (number < 0) {
            throw new IllegalArgumentException(String.format(
                    "поле %s не може бути від'ємним (%s)", name, value));
        }
        if (number == 0) {
            throw new IllegalArgumentException(String.format(
                    "поле %s має бути більшим за нуль", name));
        }
        return number;
    }

    /* Термін може бути 0 (доставлення в той самий день), але не від'ємним. */
    private static int parseNonNegativeInt(String value, String name) {
        requireText(value, name);
        if (!INTEGER.matcher(value).matches()) {
            throw new IllegalArgumentException(String.format(
                    "поле %s має бути цілим числом, отримано \"%s\"", name, value));
        }
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            // Сюди потрапляє, наприклад, занадто велике число, яке не вміщується в int.
            throw new IllegalArgumentException(String.format(
                    "поле %s містить завелике число \"%s\"", name, value), exception);
        }
        if (number < 0) {
            throw new IllegalArgumentException(String.format(
                    "поле %s не може бути від'ємним (%s)", name, value));
        }
        return number;
    }

    /* Boolean.parseBoolean вважає будь-який текст false, тому значення перевіряємо явно. */
    private static boolean parseBoolean(String value, String name) {
        requireText(value, name);
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException(String.format(
                "поле %s має бути true або false, отримано \"%s\"", name, value));
    }
}
