package ua.lpnu.kzp;

import java.util.List;

/** Обчислює показники варіанта 15 для вже перевірених записів. */
public final class ParcelStatistics {
    /* Забороняє створення екземплярів службового класу. */
    private ParcelStatistics() {
    }

    /**
     * Обчислює чотири показники: кількість записів, середню вагу,
     * найбільший термін доставлення та кількість експрес-доставлень.
     *
     * @param records коректні записи з {@link ParcelParser}
     * @return показники; для порожнього списку всі числа дорівнюють 0
     */
    public static ParcelSummary compute(List<String[]> records) {
        int count = 0;
        double totalWeight = 0.0;
        int maxDays = 0;
        String maxDaysId = "";
        int expressCount = 0;

        for (String[] fields : records) {
            count++;
            totalWeight += Double.parseDouble(fields[ParcelParser.WEIGHT]);

            int days = Integer.parseInt(fields[ParcelParser.DAYS]);
            // Строга нерівність: при однаковому терміні залишається перша посилка з файла.
            if (count == 1 || days > maxDays) {
                maxDays = days;
                maxDaysId = fields[ParcelParser.ID];
            }
            if (Boolean.parseBoolean(fields[ParcelParser.EXPRESS])) {
                expressCount++;
            }
        }

        // Явне приведення не потрібне: totalWeight уже double. Порожній набір не ділимо на нуль.
        double averageWeight = count == 0 ? 0.0 : totalWeight / count;
        return new ParcelSummary(count, averageWeight, maxDays, maxDaysId, expressCount);
    }
}
