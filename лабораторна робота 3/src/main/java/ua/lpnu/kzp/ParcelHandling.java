package ua.lpnu.kzp;

/**
 * Завдання із зірочкою: обробка запечатаної ієрархії через {@code switch} із
 * зіставленням зі зразком.
 *
 * <p>Тут {@code switch} повертає лише текст про спосіб обробки у відділенні – це
 * властивість подання, а не формула. Вартість і термін залишаються поліморфними
 * методами підтипів і в {@code switch} не дублюються.</p>
 *
 * <p>Оскільки {@link Parcel} оголошено {@code sealed ... permits RegularParcel, ExpressParcel},
 * компілятор знає всі підтипи: гілка {@code default} не потрібна, а якщо додати третій
 * дозволений підтип і забути нову гілку, код не скомпілюється.</p>
 */
public final class ParcelHandling {
    /** Вага, починаючи з якої звичайна посилка вважається важкою, кг. */
    public static final double HEAVY_WEIGHT_KG = 10.0;

    /* Забороняє створення екземплярів службового класу. */
    private ParcelHandling() {
    }

    /**
     * Повертає підпис способу обробки посилки у відділенні.
     *
     * @param parcel посилка будь-якого дозволеного підтипу
     * @return підпис черги, наприклад «пріоритетна» або «загальна, важка»
     */
    public static String queueLabel(Parcel parcel) {
        return switch (parcel) {
            // Охоронна умова when уточнює гілку для конкретного підтипу.
            case ExpressParcel express when express.getDeliveryDays() == 0 -> "пріоритетна, того ж дня";
            case ExpressParcel express -> "пріоритетна";
            case RegularParcel regular when regular.getWeightKg() >= HEAVY_WEIGHT_KG -> "загальна, важка";
            case RegularParcel regular -> "загальна";
        };
    }
}
