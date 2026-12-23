package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Клас-сутність «посилка» (варіант 15).
 *
 * <p>Замість масиву {@code String[]} із ЛР 1 кожен запис зберігається як незмінний об'єкт
 * з приватними {@code final} полями. Усі інваріанти перевіряє конструктор, тому
 * об'єкт із хибним станом створити неможливо – ні напряму, ні через {@link #fromCsv(String)},
 * ні через {@link Builder}. Сеттерів немає: посилка, прочитана з файла, не змінюється.</p>
 *
 * <p>Формат рядка CSV: {@code id;weightKg;city;deliveryDays;express},
 * наприклад {@code PX-001;2.5;Львів;3;true}.</p>
 */
public final class Parcel {
    /** Кількість полів у рядку CSV. */
    public static final int FIELD_COUNT = 5;

    /* Десяткове число з крапкою, можливо зі знаком мінус (знак перевіряється окремо). */
    private static final Pattern DECIMAL = Pattern.compile("-?\\d+(\\.\\d+)?");
    /* Ціле число, можливо зі знаком мінус. */
    private static final Pattern INTEGER = Pattern.compile("-?\\d+");

    private final String id;
    private final String city;
    private final WeightDelivery weightDelivery;
    private final boolean express;

    /**
     * Створює посилку з перевіркою всіх інваріантів.
     *
     * @param id             ідентифікатор посилки, не {@code null} і не порожній
     * @param city           місто призначення, не {@code null} і не порожнє
     * @param weightDelivery вага й термін (уже перевірені record-ом), не {@code null}
     * @param express        чи є доставлення експрес
     * @throws NullPointerException     якщо {@code id}, {@code city} або {@code weightDelivery} дорівнюють {@code null}
     * @throws IllegalArgumentException якщо текстове поле порожнє
     */
    public Parcel(String id, String city, WeightDelivery weightDelivery, boolean express) {
        this.id = requireText(id, "ідентифікатор посилки (id)");
        this.city = requireText(city, "місто (city)");
        this.weightDelivery = Objects.requireNonNull(weightDelivery, "weightDelivery не може бути null");
        this.express = express;
    }

    /**
     * Зручний конструктор з окремими вагою та терміном.
     *
     * @param id           ідентифікатор посилки
     * @param weightKg     вага, кг (&gt; 0)
     * @param city         місто призначення
     * @param deliveryDays термін доставлення, днів (&ge; 0)
     * @param express      чи є доставлення експрес
     */
    public Parcel(String id, double weightKg, String city, int deliveryDays, boolean express) {
        this(id, city, new WeightDelivery(weightKg, deliveryDays), express);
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
     * @return перевірена посилка
     * @throws IllegalArgumentException якщо рядок хибний; повідомлення пояснює причину
     */
    public static Parcel fromCsv(String line) {
        if (line == null || line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        // -1 зберігає порожні поля в кінці рядка, інакше "a;b;" дало б лише 2 поля.
        String[] fields = line.split(";", -1);
        if (fields.length != FIELD_COUNT) {
            throw new IllegalArgumentException(String.format(
                    "очікується %d полів, отримано %d", FIELD_COUNT, fields.length));
        }
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].strip();
        }

        String id = requireText(fields[0], "ідентифікатор посилки (id)");
        String city = requireText(fields[2], "місто (city)");
        double weight = parsePositiveDouble(fields[1], "вага (weightKg)");
        int days = parseNonNegativeInt(fields[3], "термін доставлення (deliveryDays)");
        boolean express = parseBoolean(fields[4], "експрес (express)");
        return new Parcel(id, city, new WeightDelivery(weight, days), express);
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
    public String getId() {
        return id;
    }

    /**
     * Повертає місто призначення.
     *
     * @return місто
     */
    public String getCity() {
        return city;
    }

    /**
     * Повертає пару «вага – термін».
     *
     * @return незмінне значення {@link WeightDelivery}
     */
    public WeightDelivery getWeightDelivery() {
        return weightDelivery;
    }

    /**
     * Повертає вагу посилки.
     *
     * @return вага, кг
     */
    public double getWeightKg() {
        return weightDelivery.weightKg();
    }

    /**
     * Повертає термін доставлення.
     *
     * @return термін, днів
     */
    public int getDeliveryDays() {
        return weightDelivery.deliveryDays();
    }

    /**
     * Повідомляє, чи є доставлення експрес.
     *
     * @return {@code true} для експрес-доставлення
     */
    public boolean isExpress() {
        return express;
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
                id, city, getWeightKg(), getDeliveryDays(), express ? "експрес" : "звичайна");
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
         * Створює посилку через звичайний конструктор з усіма перевірками.
         *
         * @return перевірена посилка
         * @throws IllegalArgumentException якщо значення порушують інваріанти
         * @throws NullPointerException     якщо обов'язкове поле не задано
         */
        public Parcel build() {
            return new Parcel(id, weightKg, city, deliveryDays, express);
        }
    }
}
