package ua.lpnu.kzp;

/**
 * Обчислені показники варіанта 15.
 *
 * @param count          кількість коректних записів
 * @param averageWeight  середня вага посилки, кг (0, якщо записів немає)
 * @param maxDays        найбільший термін доставлення, днів (0, якщо записів немає)
 * @param maxDaysId      ідентифікатор посилки з найбільшим терміном (порожній, якщо записів немає)
 * @param expressCount   кількість експрес-доставлень
 */
public record ParcelSummary(int count, double averageWeight, int maxDays, String maxDaysId,
        int expressCount) {
}
