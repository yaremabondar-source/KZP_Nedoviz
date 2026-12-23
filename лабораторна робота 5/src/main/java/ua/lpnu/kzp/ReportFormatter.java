package ua.lpnu.kzp;

import java.nio.file.Path;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Формує текст звіту. Один і той самий текст виводиться в консоль і записується у файл,
 * тому логіка форматування не дублюється.
 *
 * <p>Перша частина звіту (показники ЛР 1–2) не змінилася. У ЛР 3 після неї додано розділ із
 * поліморфним розрахунком вартості та гарантованого терміну кожної посилки, у ЛР 4 – розділ
 * із результатами запитів Stream API. Обчислення виконує {@link ParcelQueries}; тут лише
 * форматування.</p>
 */
public final class ReportFormatter {
    /** Скільки посилок показувати в top-N. */
    public static final int TOP_N = 5;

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
     * @param parcels коректні посилки для таблиці вартостей і запитів
     * @param findId  ідентифікатор для демонстрації пошуку з {@code Optional}
     * @param errors  повідомлення про пропущені рядки
     * @return текст звіту з роздільниками рядків поточної ОС
     */
    public static String format(Path input, ParcelSummary summary, CostSummary costs,
            List<? extends Parcel> parcels, String findId, List<String> errors) {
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
            appendQueriesSection(report, parcels, findId);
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

    /*
     * Розділ ЛР 4: результати п'яти запитів Stream API, пошуку з Optional і дворівневого групування.
     */
    private static void appendQueriesSection(StringBuilder report, List<? extends Parcel> parcels,
            String findId) {
        report.append(String.format(Locale.ROOT, "%nЗапити Stream API:%n"));

        List<Parcel> inTransit = ParcelQueries.inTransit(parcels);
        report.append(String.format(Locale.ROOT, "  1. У дорозі (filter): %d – %s%n",
                inTransit.size(), joinIds(inTransit)));

        report.append(String.format(Locale.ROOT, "  2. Міста (map): %s%n",
                String.join(", ", ParcelQueries.cities(parcels))));

        report.append(String.format(Locale.ROOT, "  3. Кількість за містом (groupingBy):%n"));
        for (Map.Entry<String, Long> entry : ParcelQueries.countByCity(parcels).entrySet()) {
            report.append(String.format(Locale.ROOT, "       %-20s %3d%n", entry.getKey(), entry.getValue()));
        }

        DoubleSummaryStatistics weights = ParcelQueries.weightStatistics(parcels);
        report.append(String.format(Locale.ROOT,
                "  4. Вага (summarizingDouble): кількість %d, сума %.2f, середня %.2f, мін %.2f, макс %.2f кг%n",
                weights.getCount(), weights.getSum(), weights.getAverage(),
                weights.getMin(), weights.getMax()));

        report.append(String.format(Locale.ROOT, "  5. Top-%d найважчих (вага за спаданням, номер за зростанням):%n",
                TOP_N));
        List<Parcel> top = ParcelQueries.heaviest(parcels, TOP_N);
        for (int place = 0; place < top.size(); place++) {
            Parcel parcel = top.get(place);
            report.append(String.format(Locale.ROOT, "       %d. %-8s %6.2f кг  %s%n",
                    place + 1, parcel.getId(), parcel.getWeightKg(), parcel.getCity()));
        }

        String found = ParcelQueries.findById(parcels, findId)
                .map(Parcel::toString)
                .orElse("не знайдено");
        report.append(String.format(Locale.ROOT, "  Пошук «%s» (Optional): %s%n", findId, found));

        report.append(String.format(Locale.ROOT, "  Місто × стан (дворівневе групування):%n"));
        ParcelQueries.countByCityAndStatus(parcels).forEach((city, byStatus) ->
                report.append(String.format(Locale.ROOT, "       %-20s %s%n", city,
                        byStatus.entrySet().stream()
                                .map(entry -> entry.getKey().label() + " " + entry.getValue())
                                .collect(Collectors.joining(", ")))));
    }

    /* Ідентифікатори посилок через кому або риска, якщо список порожній. */
    private static String joinIds(List<? extends Parcel> parcels) {
        if (parcels.isEmpty()) {
            return "—";
        }
        return parcels.stream().map(Parcel::getId).collect(Collectors.joining(", "));
    }

    /**
     * Формує розділ ЛР 5 про збереження в CSV.
     *
     * @param storage результат збереження та round-trip
     * @return текст розділу
     */
    public static String formatStorage(StorageResult storage) {
        StringBuilder text = new StringBuilder();
        text.append(String.format(Locale.ROOT, "%nЗбереження CSV (Repository<T> + @CsvColumn):%n"));
        text.append(String.format(Locale.ROOT, "  Файл: %s%n", storage.file()));
        text.append(String.format(Locale.ROOT, "  Заголовок: %s%n", String.join(",", storage.header())));
        text.append(String.format(Locale.ROOT, "  Записано: %d, відновлено: %d%n",
                storage.exported(), storage.restored()));
        text.append(String.format(Locale.ROOT, "  Round-trip: %s%n",
                storage.roundTrip() ? "так, списки рівні" : "НІ, списки відрізняються"));
        return text.toString();
    }

    /**
     * Формує розділ ЛР 5, якщо збереження не вдалося.
     *
     * @param error виняток збереження
     * @return текст розділу з повідомленням і першопричиною
     */
    public static String formatStorageError(DataStorageException error) {
        String cause = error.getCause() == null ? "" : " (причина: " + error.getCause().getMessage() + ")";
        return String.format(Locale.ROOT, "%nЗбереження CSV: помилка – %s%s%n", error.getMessage(), cause);
    }
}
