package ua.lpnu.kzp;

/** Посилка зі звичайним доставленням. */
public final class RegularParcel extends Parcel {
    /** Запас днів, який служба додає до заявленого терміну звичайної посилки. */
    public static final int BUFFER_DAYS = 2;

    /**
     * Створює звичайну посилку.
     *
     * @param id             ідентифікатор посилки
     * @param city           місто призначення
     * @param weightDelivery вага й термін
     */
    public RegularParcel(String id, String city, WeightDelivery weightDelivery) {
        // Спочатку базовий клас перевіряє спільні поля; власних полів підтип не має.
        super(id, city, weightDelivery, DeliveryKind.REGULAR);
    }

    /**
     * Звичайна посилка коштує базовий тариф.
     *
     * @return {@code 40 + 12 × вага}, грн
     */
    @Override
    public double deliveryCost() {
        return baseCost();
    }

    /**
     * Для звичайної посилки служба гарантує заявлений термін із запасом.
     *
     * @return заявлений термін + {@value #BUFFER_DAYS} дні
     */
    @Override
    public int guaranteedDays() {
        return getDeliveryDays() + BUFFER_DAYS;
    }
}
