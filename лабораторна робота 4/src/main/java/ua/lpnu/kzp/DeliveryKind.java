package ua.lpnu.kzp;

/**
 * Вид доставлення посилки.
 *
 * <p>Множина видів відома наперед, тому замість довільного тексту чи прапорця
 * {@code boolean} використовується enum. Поле {@code label} – лише підпис для звіту,
 * а не ідентифікатор: значення порівнюються через {@code ==}.</p>
 */
public enum DeliveryKind {
    /** Звичайне доставлення. */
    REGULAR("звичайна"),
    /** Експрес-доставлення. */
    EXPRESS("експрес");

    private final String label;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    DeliveryKind(String label) {
        this.label = label;
    }

    /**
     * Повертає підпис виду доставлення для звіту.
     *
     * @return український підпис, наприклад «експрес»
     */
    public String label() {
        return label;
    }

    /**
     * Визначає вид доставлення за ознакою {@code express} із вхідного CSV.
     *
     * @param express значення поля {@code express}
     * @return {@link #EXPRESS} для {@code true}, інакше {@link #REGULAR}
     */
    public static DeliveryKind fromExpressFlag(boolean express) {
        return express ? EXPRESS : REGULAR;
    }
}
