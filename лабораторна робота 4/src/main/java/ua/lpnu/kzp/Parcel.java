package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Спільний абстрактний тип посилки (варіант 15).
 *
 * <p>У ЛР 2 {@code Parcel} був єдиним класом-сутністю. У ЛР 3 спільні поля, інваріанти,
 * розбір CSV і {@code equals}/{@code hashCode} залишилися тут, а відмінна поведінка
 * винесена в підтипи {@link RegularParcel} і {@link ExpressParcel}: кожен по-своєму
 * реалізує поліморфні операції {@link #deliveryCost()} і {@link #guaranteedDays()}.
 * Код звіту працює зі спільним типом і не перевіряє, який підтип отримав.</p>
 *
 * <p>Ієрархія запечатана: інших підтипів, крім перелічених у {@code permits}, не буває,
 * тому компілятор може перевіряти вичерпність {@code switch} (див. {@link ParcelHandling}).</p>
 *
 * <p>Формат рядка CSV (ЛР 4): {@code id;weightKg;city;deliveryDays;express;dimensions;status},
 * наприклад {@code PX-001;2.5;Львів;3;true;30x20x10;IN_TRANSIT}. Ознака {@code express}
 * визначає підтип. Два останні поля додано, бо їх потребують запити варіанта 15 (фільтр
 * «у дорозі») і CSV-експорт ЛР 5. Рядки старого 5-польового формату ЛР 1–3 також
 * приймаються: для них габарити – {@link Dimensions#STANDARD_BOX}, стан – {@link ParcelStatus#ACCEPTED}.</p>
 */
public abstract sealed class Parcel permits RegularParcel, ExpressParcel {
    /** Базовий тариф за відправлення, грн. */
    public static final double BASE_FEE = 40.0;
    /** Тариф за кілограм ваги, грн. */
    public static final double PRICE_PER_KG = 12.0;

    /** Кількість полів у рядку CSV старого формату ЛР 1–3. */
    public static final int FIELD_COUNT = 5;
    /** Кількість полів у рядку CSV формату ЛР 4 (з габаритами й станом). */
    public static final int FULL_FIELD_COUNT = 7;
    /** Стан, який отримує посилка, створена без явного стану. */
    public static final ParcelStatus DEFAULT_STATUS = ParcelStatus.ACCEPTED;

    /* Десяткове число з крапкою, можливо зі знаком мінус (знак перевіряється окремо). */
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+(\\.\\d+)?");
    /* Ціле число, можливо зі знаком мінус. */
    private static final Pattern INTEGER = Pattern.compile("-?\\d+");

    private final String id;
    private final String city;
    private final WeightDelivery weightDelivery;
    private final DeliveryKind kind;
    private final Dimensions dimensions;
    private final ParcelStatus status;

    /**
     * Створює посилку з перевіркою спільних інваріантів. Викликається лише з підтипів.
     *
     * @param id             ідентифікатор посилки, не {@code null} і не порожній
     * @param city           місто призначення, не {@code null} і не порожнє
     * @param weightDelivery вага й термін (уже перевірені record-ом), не {@code null}
     * @param kind           вид доставлення, який задає підтип
     * @param dimensions     габарити, не {@code null}
     * @param status         стан посилки, не {@code null}
     * @throws NullPointerException     якщо аргумент дорівнює {@code null}
     * @throws IllegalArgumentException якщо текстове поле порожнє
     */
    protected Parcel(String id, String city, WeightDelivery weightDelivery, DeliveryKind kind,
            Dimensions dimensions, ParcelStatus status) {
        // Перевірки виконуються в аргументах this(...) – до створення об'єкта, тому
        // напівготовий екземпляр із хибним станом не з'являється навіть у підтипі.
        this(requireText(id, "ідентифікатор посилки (id)"),
                requireText(city, "місто (city)"),
                Objects.requireNonNull(weightDelivery, "weightDelivery не може бути null"),
                Objects.requireNonNull(kind, "вид доставлення не може бути null"),
                Objects.requireNonNull(dimensions, "габарити не можуть бути null"),
                Objects.requireNonNull(status, "статус не може бути null"),
                true);
    }

    /* Присвоює вже перевірені значення під час внутрішнього делегування. */
    private Parcel(String id, String city, WeightDelivery weightDelivery, DeliveryKind kind,
            Dimensions dimensions, ParcelStatus status, boolean validated) {
        this.id = id;
        this.city = city;
        this.weightDelivery = weightDelivery;
        this.kind = kind;
        this.dimensions = dimensions;
        this.status = status;
    }

    /**
     * Фабричний метод: єдине місце, де ознака {@code express} перетворюється на підтип.
     *
     * @param id             ідентифікатор посилки
     * @param city           місто призначення
     * @param weightDelivery вага й термін
     * @param express        чи є доставлення експрес
     * @return {@link ExpressParcel} або {@link RegularParcel}
     */
    public static Parcel create(String id, String city, WeightDelivery weightDelivery,
            boolean express) {
        return create(id, city, weightDelivery, express, Dimensions.STANDARD_BOX, DEFAULT_STATUS);
    }

    /**
     * Повний фабричний метод ЛР 4 з габаритами й станом.
     *
     * @param id             ідентифікатор посилки
     * @param city           місто призначення
     * @param weightDelivery вага й термін
     * @param express        чи є доставлення експрес
     * @param dimensions     габарити
     * @param status         стан посилки
     * @return {@link ExpressParcel} або {@link RegularParcel}
     */
    public static Parcel create(String id, String city, WeightDelivery weightDelivery,
            boolean express, Dimensions dimensions, ParcelStatus status) {
        if (express) {
            return new ExpressParcel(id, city, weightDelivery, dimensions, status);
        }
        return new RegularParcel(id, city, weightDelivery, dimensions, status);
    }

    /**
     * Фабричний метод з окремими вагою та терміном.
     *
     * @param id           ідентифікатор посилки
     * @param weightKg     вага, кг (&gt; 0)
     * @param city         місто призначення
     * @param deliveryDays термін доставлення, днів (&ge; 0)
     * @param express      чи є доставлення експрес
     * @return {@link ExpressParcel} або {@link RegularParcel}
     */
    public static Parcel create(String id, double weightKg, String city, int deliveryDays,
            boolean express) {
        return create(id, city, new WeightDelivery(weightKg, deliveryDays), express);
    }

    /**
     * Статичний фабричний метод: створює посилку з одного рядка CSV.
     *
     * <p>Сюди перенесено розбір і перевірку формату з {@code ParcelParser} ЛР 1. Метод
     * перевіряє структуру рядка й перетворює текст на числа, а інваріанти значень
     * перевіряють конструктор і {@link WeightDelivery}. Номер рядка до повідомлення додає
     * цикл читання в {@link ParcelParser#parse}, бо сам рядок свого номера не знає.</p>
     *
     * @param line рядок CSV без номера
     * @return перевірена посилка підтипу {@link RegularParcel} або {@link ExpressParcel}
     * @throws IllegalArgumentException якщо рядок хибний; повідомлення пояснює причину
     */
    public static Parcel fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        // -1 зберігає порожні поля в кінці рядка, інакше "a;b;" дало б лише 2 поля.
        String[] fields = line.split(";", -1);
        if (fields.length != FIELD_COUNT && fields.length != FULL_FIELD_COUNT) {
            throw new IllegalArgumentException(String.format(
                    "очікується %d полів (або %d з габаритами й статусом), отримано %d",
                    FIELD_COUNT, FULL_FIELD_COUNT, fields.length));
        }
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].strip();
        }

        String id = requireText(fields[0], "ідентифікатор посилки (id)");
        String city = requireText(fields[2], "місто (city)");
        double weight = parsePositiveDouble(fields[1], "вага (weightKg)");
        int days = parseNonNegativeInt(fields[3], "термін доставлення (deliveryDays)");
        boolean express = parseBoolean(fields[4], "експрес (express)");
        Dimensions dimensions = Dimensions.STANDARD_BOX;
        ParcelStatus status = DEFAULT_STATUS;
        if (fields.length == FULL_FIELD_COUNT) {
            dimensions = Dimensions.parse(requireText(fields[5], "габарити (dimensions)"));
            status = ParcelStatus.parse(requireText(fields[6], "статус (status)"));
        }
        return create(id, city, new WeightDelivery(weight, days), express, dimensions, status);
    }

    /**
     * Повертає будівник для створення посилки з іменованими полями.
     *
     * @return новий порожній будівник
     */
    public static Builder builder() {
        return new Builder();
    }

    /* Обов'язкове текстове поле не може бути null або порожнім; пробіли по краях прибираються. */
    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, () -> "поле " + name + " не може бути null");
        String stripped = value.strip();
        if (stripped.isEmpty()) {
            throw new IllegalArgumentException("порожнє поле " + name);
        }
        return stripped;
    }

    /* Вага має бути додатним числом із крапкою: 0, від'ємні значення, NaN і "2,5" відкидаються. */
    private static double parsePositiveDouble(String value, String name) {
        requireText(value, name);
        if (!DECIMAL.matcher(value).matches()) {
            throw new IllegalArgumentException(String.format(
                    "поле %s має бути числом із крапкою, отримано \"%s\"", name, value));
        }
        double number = Double.parseDouble(value);
        if (number < 0) {
            throw new IllegalArgumentException(String.format(
                    "поле %s не може бути від'ємним (%s)", name, value));
        }
        if (number == 0) {
            throw new IllegalArgumentException(String.format(
                    "поле %s має бути більшим за нуль", name));
        }
        return number;
    }

    /* Термін може бути 0 (доставлення в той самий день), але не від'ємним. */
    private static int parseNonNegativeInt(String value, String name) {
        requireText(value, name);
        if (!INTEGER.matcher(value).matches()) {
            throw new IllegalArgumentException(String.format(
                    "поле %s має бути цілим числом, отримано \"%s\"", name, value));
        }
        int number;
        try {
            number = Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            // Сюди потрапляє, наприклад, занадто велике число, яке не вміщується в int.
            throw new IllegalArgumentException(String.format(
                    "поле %s містить завелике число \"%s\"", name, value), exception);
        }
        if (number < 0) {
            throw new IllegalArgumentException(String.format(
                    "поле %s не може бути від'ємним (%s)", name, value));
        }
        return number;
    }

    /* Boolean.parseBoolean вважає будь-який текст false, тому значення перевіряємо явно. */
    private static boolean parseBoolean(String value, String name) {
        requireText(value, name);
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException(String.format(
                "поле %s має бути true або false, отримано \"%s\"", name, value));
    }

    /**
     * Повертає ідентифікатор посилки.
     *
     * @return ідентифікатор, наприклад {@code PX-001}
     */
    public final String getId() {
        return id;
    }

    /**
     * Повертає місто призначення.
     *
     * @return місто
     */
    public final String getCity() {
        return city;
    }

    /**
     * Повертає пару «вага – термін».
     *
     * @return незмінне значення {@link WeightDelivery}
     */
    public final WeightDelivery getWeightDelivery() {
        return weightDelivery;
    }

    /**
     * Повертає вагу посилки.
     *
     * @return вага, кг
     */
    public final double getWeightKg() {
        return weightDelivery.weightKg();
    }

    /**
     * Повертає термін доставлення.
     *
     * @return термін, днів
     */
    public final int getDeliveryDays() {
        return weightDelivery.deliveryDays();
    }

    /**
     * Повідомляє, чи є доставлення експрес.
     *
     * @return {@code true} для експрес-доставлення
     */
    public final boolean isExpress() {
        return kind == DeliveryKind.EXPRESS;
    }

    /**
     * Повертає вид доставлення.
     *
     * @return вид доставлення, який відповідає підтипу
     */
    public final DeliveryKind getKind() {
        return kind;
    }

    /**
     * Повертає габарити посилки.
     *
     * @return габарити, см
     */
    public final Dimensions getDimensions() {
        return dimensions;
    }

    /**
     * Повертає стан посилки.
     *
     * @return стан
     */
    public final ParcelStatus getStatus() {
        return status;
    }

    /**
     * Обчислює базову вартість, спільну для всіх видів доставлення.
     *
     * @return {@value #BASE_FEE} + {@value #PRICE_PER_KG} × вага, грн
     */
    protected final double baseCost() {
        return BASE_FEE + PRICE_PER_KG * getWeightKg();
    }

    /**
     * Поліморфна операція: вартість доставлення цієї посилки.
     *
     * @return вартість, грн
     */
    public abstract double deliveryCost();

    /**
     * Поліморфна операція: гарантований термін, який служба обіцяє клієнту.
     *
     * @return гарантований термін, днів
     */
    public abstract int guaranteedDays();

    /**
     * Порівнює посилки за підтипом та ідентифікатором.
     *
     * <p>Ідентифікатор однозначно визначає відправлення. {@code getClass()} не дає
     * вважати рівними звичайну й експрес-посилку з випадково однаковим ідентифікатором.</p>
     *
     * @param other інший об'єкт
     * @return {@code true}, якщо підтип та ідентифікатор збігаються
     */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Parcel parcel = (Parcel) other;
        return id.equals(parcel.id);
    }

    /**
     * Повертає хеш-код, узгоджений із {@link #equals(Object)}.
     *
     * @return хеш-код за підтипом та ідентифікатором
     */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), id);
    }

    /**
     * Повертає людиночитне подання посилки. Це не формат CSV: для збереження в файл
     * toString не використовується.
     *
     * @return наприклад {@code PX-001: Львів, 2.50 кг, 3 дн., експрес}
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s: %s, %.2f кг, %d дн., %s",
                id, city, getWeightKg(), getDeliveryDays(), kind.label());
    }

    /**
     * Будівник посилки (завдання із зірочкою).
     *
     * <p>Будівник лише накопичує значення; {@link #build()} передає їх у конструктор
     * {@link Parcel}, тому жодна перевірка не обходиться.</p>
     */
    public static final class Builder {
        private String id;
        private String city;
        private double weightKg;
        private int deliveryDays;
        private boolean express;
        private Dimensions dimensions = Dimensions.STANDARD_BOX;
        private ParcelStatus status = DEFAULT_STATUS;

        /* Створюється лише через Parcel.builder(). */
        private Builder() {
        }

        /**
         * Задає ідентифікатор.
         *
         * @param value ідентифікатор посилки
         * @return цей будівник
         */
        public Builder id(String value) {
            this.id = value;
            return this;
        }

        /**
         * Задає місто призначення.
         *
         * @param value місто
         * @return цей будівник
         */
        public Builder city(String value) {
            this.city = value;
            return this;
        }

        /**
         * Задає вагу.
         *
         * @param value вага, кг
         * @return цей будівник
         */
        public Builder weightKg(double value) {
            this.weightKg = value;
            return this;
        }

        /**
         * Задає термін доставлення.
         *
         * @param value термін, днів
         * @return цей будівник
         */
        public Builder deliveryDays(int value) {
            this.deliveryDays = value;
            return this;
        }

        /**
         * Задає ознаку експрес-доставлення.
         *
         * @param value {@code true} для експрес
         * @return цей будівник
         */
        public Builder express(boolean value) {
            this.express = value;
            return this;
        }

        /**
         * Задає габарити (за замовчуванням – {@link Dimensions#STANDARD_BOX}).
         *
         * @param value габарити
         * @return цей будівник
         */
        public Builder dimensions(Dimensions value) {
            this.dimensions = value;
            return this;
        }

        /**
         * Задає стан (за замовчуванням – {@link ParcelStatus#ACCEPTED}).
         *
         * @param value стан
         * @return цей будівник
         */
        public Builder status(ParcelStatus value) {
            this.status = value;
            return this;
        }

        /**
         * Створює посилку через фабричний метод і конструктор підтипу з усіма перевірками.
         *
         * @return перевірена посилка потрібного підтипу
         * @throws IllegalArgumentException якщо значення порушують інваріанти
         * @throws NullPointerException     якщо обов'язкове поле не задано
         */
        public Parcel build() {
            return create(id, city, new WeightDelivery(weightKg, deliveryDays), express,
                    dimensions, status);
        }
    }
}
