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
    public static ParcelSummary compute(List<? extends Parcel> records) {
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
            // Порівняння enum через ==: кожна константа існує в одному екземплярі.
            if (parcel.getKind() == DeliveryKind.EXPRESS) {
                expressCount++;
            }
        }

        // Явне приведення не потрібне: totalWeight уже double. Порожній набір не ділимо на нуль.
        double averageWeight = count == 0 ? 0.0 : totalWeight / count;
        return new ParcelSummary(count, averageWeight, maxDays, maxDaysId, expressCount);
    }

    /**
     * Обчислює поліморфні показники ЛР 3: загальну й найвищу вартість доставлення.
     *
     * <p>Цикл викликає {@link Parcel#deliveryCost()} через спільний тип: формулу обирає
     * JVM за фактичним підтипом, тому тут немає ні {@code instanceof}, ні {@code switch}.</p>
     *
     * @param parcels коректні посилки
     * @return вартісні показники; для порожнього списку – нулі й порожній ідентифікатор
     */
    public static CostSummary costs(List<? extends Parcel> parcels) {
        double total = 0.0;
        double max = 0.0;
        String maxId = "";
        boolean first = true;
        for (Parcel parcel : parcels) {
            double cost = parcel.deliveryCost();
            total += cost;
            // Строга нерівність: при однаковій вартості залишається перша посилка з файла.
            if (first || cost > max) {
                max = cost;
                maxId = parcel.getId();
                first = false;
            }
        }
        return new CostSummary(total, max, maxId);
    }
}
