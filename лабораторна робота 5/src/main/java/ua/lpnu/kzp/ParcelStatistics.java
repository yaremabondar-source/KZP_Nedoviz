package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Optional;
import java.util.function.BinaryOperator;

/**
 * Обчислює показники варіанта 15 для вже перевірених посилок.
 *
 * <p>У ЛР 4 цикли {@code for} з ЛР 1–3 замінено потоковими конвеєрами. Формули, порядок
 * вибору при рівних значеннях і результат для порожнього набору не змінилися – це
 * перевіряє {@code LoopEquivalenceTest}, який порівнює потоки з цикловою реалізацією.</p>
 */
public final class ParcelStatistics {
    /* Забороняє створення екземплярів службового класу. */
    private ParcelStatistics() {
    }

    /**
     * Обчислює чотири показники ЛР 1: кількість записів, середню вагу,
     * найбільший термін доставлення та кількість експрес-доставлень.
     *
     * @param records коректні посилки з {@link ParcelParser}
     * @return показники; для порожнього списку всі числа дорівнюють 0
     */
    public static ParcelSummary compute(List<? extends Parcel> records) {
        DoubleSummaryStatistics weights = ParcelQueries.weightStatistics(records);
        // getAverage() повертає 0.0 для порожнього набору – ділення на нуль неможливе.
        double averageWeight = weights.getAverage();

        Optional<? extends Parcel> longest = firstMax(records, Comparator.comparingInt(Parcel::getDeliveryDays));
        int maxDays = longest.map(Parcel::getDeliveryDays).orElse(0);
        String maxDaysId = longest.map(Parcel::getId).orElse("");

        // Порівняння enum через ==: кожна константа існує в одному екземплярі.
        int expressCount = (int) records.stream()
                .filter(parcel -> parcel.getKind() == DeliveryKind.EXPRESS)
                .count();

        return new ParcelSummary((int) weights.getCount(), averageWeight, maxDays, maxDaysId,
                expressCount);
    }

    /**
     * Обчислює поліморфні показники ЛР 3: загальну й найвищу вартість доставлення.
     *
     * <p>{@code mapToDouble(Parcel::deliveryCost)} викликає метод через спільний тип:
     * формулу обирає JVM за фактичним підтипом.</p>
     *
     * @param parcels коректні посилки
     * @return вартісні показники; для порожнього списку – нулі й порожній ідентифікатор
     */
    public static CostSummary costs(List<? extends Parcel> parcels) {
        double total = parcels.stream().mapToDouble(Parcel::deliveryCost).sum();
        Optional<? extends Parcel> mostExpensive =
                firstMax(parcels, Comparator.comparingDouble(Parcel::deliveryCost));
        return new CostSummary(total,
                mostExpensive.map(Parcel::deliveryCost).orElse(0.0),
                mostExpensive.map(Parcel::getId).orElse(""));
    }

    /*
     * Повертає перший із максимальних елементів. BinaryOperator.maxBy залишає лівий аргумент
     * при рівності, тому, як і строга нерівність у циклі ЛР 1, перемагає перша посилка з файла.
     */
    private static <T extends Parcel> Optional<T> firstMax(List<T> parcels,
            Comparator<? super T> comparator) {
        return parcels.stream().reduce(BinaryOperator.maxBy(comparator));
    }
}
