package ua.lpnu.kzp;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Формує текст звіту. Один і той самий текст виводиться в консоль і записується у файл,
 * тому логіка форматування не дублюється.
 */
public final class ReportFormatter {
    /* Ширина колонки з назвою показника. */
    private static final String ROW = "%-38s %12s%n";

    /* Забороняє створення екземплярів службового класу. */
    private ReportFormatter() {
    }

    /**
     * Створює звіт за показниками та списком пропущених рядків.
     *
     * @param input   вхідний файл (для заголовка)
     * @param summary обчислені показники
     * @param errors  повідомлення про пропущені рядки
     * @return текст звіту з роздільниками рядків поточної ОС
     */
    public static String format(Path input, ParcelSummary summary, List<String> errors) {
        StringBuilder report = new StringBuilder();
        // Locale.ROOT гарантує крапку як десятковий роздільник на будь-якій ОС.
        report.append(String.format(Locale.ROOT, "Звіт: доставлення посилок (варіант 15)%n"));
        report.append(String.format(Locale.ROOT, "Вхідний файл: %s%n%n", input));
        report.append(String.format(Locale.ROOT, ROW, "Показник", "Значення"));
        report.append(String.format(Locale.ROOT, ROW, "Коректних записів", summary.count()));

        if (summary.count() > 0) {
            report.append(String.format(Locale.ROOT, ROW, "Середня вага, кг",
                    String.format(Locale.ROOT, "%.2f", summary.averageWeight())));
            report.append(String.format(Locale.ROOT, ROW, "Найбільший термін доставлення, дн.",
                    summary.maxDays()));
            report.append(String.format(Locale.ROOT, "%-38s %12s%n", "  (посилка)",
                    summary.maxDaysId()));
            report.append(String.format(Locale.ROOT, ROW, "Кількість експрес-доставлень",
                    summary.expressCount()));
        } else {
            report.append(String.format(Locale.ROOT,
                    "Немає жодного коректного запису, показники не обчислено.%n"));
        }

        report.append(String.format(Locale.ROOT, "%nПропущено рядків: %d%n", errors.size()));
        for (String error : errors) {
            report.append(String.format(Locale.ROOT, "  %s%n", error));
        }
        return report.toString();
    }
}
