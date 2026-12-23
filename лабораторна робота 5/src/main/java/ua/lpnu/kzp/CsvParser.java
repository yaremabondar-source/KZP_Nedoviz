package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Документний CSV-парсер (RFC 4180): поля розділено комою, поле в лапках може містити
 * кому, подвоєну лапку {@code ""} і перенесення рядка.
 *
 * <p>{@code split(",")} тут не підходить: він розірвав би поле {@code "Київ, Оболонь"} на два,
 * а перенесення рядка всередині лапок прийняв би за кінець запису.</p>
 */
public final class CsvParser {
    /* Забороняє створення екземплярів службового класу. */
    private CsvParser() {
    }

    /**
     * Розбирає весь CSV-документ на записи й поля.
     *
     * @param text вміст файла; роздільник записів – {@code \n} або {@code \r\n}
     * @return незмінний список записів; кожен запис – незмінний список полів
     * @throws DataStorageException якщо лапки не закрито або після закритих лапок є зайвий символ
     */
    public static List<List<String>> parseDocument(String text) throws DataStorageException {
        if (text == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        // quoted – поточне поле всередині лапок; quoteClosed – лапки вже закрито, і далі
        // допустимі лише кома або кінець запису.
        boolean quoted = false;
        boolean quoteClosed = false;
        int start = !text.isEmpty() && text.charAt(0) == '﻿' ? 1 : 0;
        for (int index = start; index < text.length(); index++) {
            char symbol = text.charAt(index);
            if (quoted) {
                if (symbol == '"' && index + 1 < text.length() && text.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else if (symbol == '"') {
                    quoted = false;
                    quoteClosed = true;
                } else {
                    current.append(symbol);
                }
            } else if (symbol == '"' && current.length() == 0 && !quoteClosed) {
                quoted = true;
            } else if (symbol == ',') {
                fields.add(current.toString());
                current.setLength(0);
                quoteClosed = false;
            } else if (symbol == '\r' || symbol == '\n') {
                fields.add(current.toString());
                records.add(List.copyOf(fields));
                fields = new ArrayList<>();
                current.setLength(0);
                quoteClosed = false;
                if (symbol == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                    index++;
                }
            } else if (quoteClosed) {
                throw new DataStorageException("символ після закритих CSV-лапок у записі " + (records.size() + 1));
            } else {
                current.append(symbol);
            }
        }
        if (quoted) {
            throw new DataStorageException("незакриті CSV-лапки у записі " + (records.size() + 1));
        }
        if (!fields.isEmpty() || current.length() > 0) {
            fields.add(current.toString());
            records.add(List.copyOf(fields));
        }
        return List.copyOf(records);
    }
}
