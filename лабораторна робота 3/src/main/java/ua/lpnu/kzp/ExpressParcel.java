package ua.lpnu.kzp;

/** Посилка з експрес-доставленням. */
public final class ExpressParcel extends Parcel {
    /** Множник до базової вартості для експрес-доставлення. */
    public static final double EXPRESS_MULTIPLIER = 1.5;
    /** Фіксована надбавка за пріоритетну обробку, грн. */
    public static final double PRIORITY_FEE = 25.0;

    /**
     * Створює експрес-посилку.
     *
     * @param id             ідентифікатор посилки
     * @param city           місто призначення
     * @param weightDelivery вага й термін
     */
    public ExpressParcel(String id, String city, WeightDelivery weightDelivery) {
        super(id, city, weightDelivery, DeliveryKind.EXPRESS);
    }

    /**
     * Експрес-посилка коштує базовий тариф із множником і надбавкою.
     *
     * @return {@code (40 + 12 × вага) × 1.5 + 25}, грн
     */
    @Override
    public double deliveryCost() {
        return baseCost() * EXPRESS_MULTIPLIER + PRIORITY_FEE;
    }

    /**
     * Для експрес-посилки гарантується саме заявлений термін, без запасу.
     *
     * @return заявлений термін, днів
     */
    @Override
    public int guaranteedDays() {
        return getDeliveryDays();
    }
}
