package ua.lpnu.kzp;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Формує текст звіту. Один і той самий текст виводиться в консоль і записується у файл,
 * тому логіка форматування не дублюється.
 *
 * <p>Перша частина звіту (показники ЛР 1–2) не змінилася. У ЛР 3 після неї додано розділ із
 * поліморфним розрахунком вартості та гарантованого терміну кожної посилки.</p>
 */
public final class ReportFormatter {
    /* Ширина колонки з назвою показника. */
    private static final String ROW = "%-38s %12s%n";
    /* Рядок таблиці посилок: ідентифікатор, вид, місто, вага, вартість, гарантія, черга. */
    private static final String PARCEL_ROW = "  %-8s %-9s %-17s %7.2f %9.2f %5d  %s%n";

    /* Забороняє створення екземплярів службового класу. */
    private ReportFormatter() {
    }

    /**
     * Створює звіт за показниками, посилками та списком пропущених рядків.
     *
     * @param input   вхідний файл (для заголовка)
     * @param summary показники ЛР 1–2
     * @param costs   поліморфні вартісні показники ЛР 3
     * @param parcels коректні посилки для таблиці вартостей
     * @param errors  повідомлення про пропущені рядки
     * @return текст звіту з роздільниками рядків поточної ОС
     */
    public static String format(Path input, ParcelSummary summary, CostSummary costs,
            List<? extends Parcel> parcels, List<String> errors) {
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
            appendPolymorphicSection(report, costs, parcels);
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

    /*
     * Розділ ЛР 3. Цикл працює зі спільним типом Parcel: deliveryCost() і guaranteedDays()
     * викликаються однаково для всіх посилок, а реалізацію обирає JVM за фактичним підтипом.
     */
    private static void appendPolymorphicSection(StringBuilder report, CostSummary costs,
            List<? extends Parcel> parcels) {
        report.append(String.format(Locale.ROOT, ROW, "Загальна вартість доставлення, грн",
                String.format(Locale.ROOT, "%.2f", costs.totalCost())));
        report.append(String.format(Locale.ROOT, ROW, "Найвища вартість доставлення, грн",
                String.format(Locale.ROOT, "%.2f", costs.maxCost())));
        report.append(String.format(Locale.ROOT, "%-38s %12s%n", "  (посилка)", costs.maxCostId()));

        report.append(String.format(Locale.ROOT, "%nВартість і гарантований термін:%n"));
        report.append(String.format(Locale.ROOT, "  %-8s %-9s %-17s %7s %9s %5s  %s%n",
                "Посилка", "Вид", "Місто", "Вага", "Вартість", "Дн.", "Черга"));
        for (Parcel parcel : parcels) {
            report.append(String.format(Locale.ROOT, PARCEL_ROW,
                    parcel.getId(), parcel.getKind().label(), parcel.getCity(),
                    parcel.getWeightKg(), parcel.deliveryCost(), parcel.guaranteedDays(),
                    ParcelHandling.queueLabel(parcel)));
        }
    }
}
