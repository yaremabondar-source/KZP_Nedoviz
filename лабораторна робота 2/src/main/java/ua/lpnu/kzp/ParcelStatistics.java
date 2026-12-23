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
     * <p>Формули не змінилися порівняно з ЛР 1; замість {@code Double.parseDouble(fields[...])}
     * значення читаються методами об'єкта.</p>
     *
     * @param records коректні посилки з {@link ParcelParser}
     * @return показники; для порожнього списку всі числа дорівнюють 0
     */
    public static ParcelSummary compute(List<Parcel> records) {
        int count = 0;
        double totalWeight = 0.0;
        int maxDays = 0;
        String maxDaysId = "";
        int expressCount = 0;

        for (Parcel parcel : records) {
            count++;
            totalWeight += parcel.getWeightKg();

            int days = parcel.getDeliveryDays();
            // Строга нерівність: при однаковому терміні залишається перша посилка з файла.
            if (count == 1 || days > maxDays) {
                maxDays = days;
                maxDaysId = parcel.getId();
            }
            if (parcel.isExpress()) {
                expressCount++;
            }
        }

        // Явне приведення не потрібне: totalWeight уже double. Порожній набір не ділимо на нуль.
        double averageWeight = count == 0 ? 0.0 : totalWeight / count;
        return new ParcelSummary(count, averageWeight, maxDays, maxDaysId, expressCount);
    }
}
