package ua.lpnu.kzp;

/** Посилка зі звичайним доставленням. */
public final class RegularParcel extends Parcel {
    /** Запас днів, який служба додає до заявленого терміну звичайної посилки. */
    public static final int BUFFER_DAYS = 2;

    /**
     * Створює звичайну посилку в стандартній коробці зі станом «прийнято».
     *
     * @param id             ідентифікатор посилки
     * @param city           місто призначення
     * @param weightDelivery вага й термін
     * @see Dimensions#STANDARD_BOX
     */
    public RegularParcel(String id, String city, WeightDelivery weightDelivery) {
        this(id, city, weightDelivery, Dimensions.STANDARD_BOX, Parcel.DEFAULT_STATUS);
    }

    /**
     * Створює посилку з габаритами й станом (ЛР 4).
     *
     * @param id             ідентифікатор посилки
     * @param city           місто призначення
     * @param weightDelivery вага й термін
     * @param dimensions     габарити
     * @param status         стан посилки
     */
    public RegularParcel(String id, String city, WeightDelivery weightDelivery, Dimensions dimensions,
            ParcelStatus status) {
        super(id, city, weightDelivery, DeliveryKind.REGULAR, dimensions, status);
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
