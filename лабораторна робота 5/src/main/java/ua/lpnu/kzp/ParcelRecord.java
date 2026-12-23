package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Плоский запис посилки для CSV-експорту (варіант 15).
 *
 * <p>Поля й назви стовпців задано варіантом: номер, вага, габарити, місто, статус;
 * ключ round-trip – {@code trackingNumber}. Клас відповідає лише за власну валідацію та
 * розбір рядка; як саме його поля потрапляють у CSV, вирішує універсальний {@link CsvExporter}.</p>
 *
 * <p>Порядок стовпців визначається сортуванням Java-імен полів:
 * {@code city, dimensions, status, trackingNumber, weightKg} → «місто,габарити,статус,номер,вага».</p>
 */
public final class ParcelRecord {
    @CsvColumn("номер")
    private final String trackingNumber;

    @CsvColumn("вага")
    private final double weightKg;

    @CsvColumn("габарити")
    private final Dimensions dimensions;

    @CsvColumn("місто")
    private final String city;

    @CsvColumn("статус")
    private final ParcelStatus status;

    /**
     * Створює перевірений запис.
     *
     * @param trackingNumber номер посилки, не порожній
     * @param weightKg       вага, кг, скінченна й більша за нуль
     * @param dimensions     габарити, не {@code null}
     * @param city           місто, не порожнє (може містити кому, лапки, перенесення рядка)
     * @param status         стан, не {@code null}
     * @throws IllegalArgumentException якщо текст порожній або вага некоректна
     * @throws NullPointerException     якщо габарити чи стан дорівнюють {@code null}
     */
    public ParcelRecord(String trackingNumber, double weightKg, Dimensions dimensions, String city,
            ParcelStatus status) {
        if (trackingNumber == null || trackingNumber.isBlank()) {
            throw new IllegalArgumentException("номер посилки не може бути порожнім");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("місто не може бути порожнім");
        }
        if (!Double.isFinite(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException("вага має бути більшою за нуль");
        }
        this.trackingNumber = trackingNumber;
        this.weightKg = weightKg;
        this.dimensions = Objects.requireNonNull(dimensions, "габарити не можуть бути null");
        this.city = city;
        this.status = Objects.requireNonNull(status, "статус не може бути null");
    }

    /**
     * Створює запис для експорту з посилки поліморфної моделі.
     *
     * @param parcel посилка будь-якого підтипу
     * @return плоский запис з полями варіанта
     */
    public static ParcelRecord from(Parcel parcel) {
        return new ParcelRecord(parcel.getId(), parcel.getWeightKg(), parcel.getDimensions(),
                parcel.getCity(), parcel.getStatus());
    }

    /**
     * Предметний розбір одного рядка CSV за назвами стовпців.
     *
     * @param row значення за назвами стовпців («номер», «вага», …)
     * @return перевірений запис
     * @throws DataStorageException якщо число, габарити або стан хибні; причина – у {@code getCause()}
     */
    public static ParcelRecord fromCsv(Map<String, String> row) throws DataStorageException {
        Objects.requireNonNull(row, "рядок не може бути null");
        String number = required(row, "номер");
        String weight = required(row, "вага");
        String dims = required(row, "габарити");
        String place = required(row, "місто");
        String state = required(row, "статус");
        try {
            return new ParcelRecord(number, Double.parseDouble(weight), Dimensions.parse(dims), place,
                    ParcelStatus.parse(state));
        } catch (IllegalArgumentException exception) {
            // NumberFormatException – підклас IllegalArgumentException, тому хибне число теж тут.
            throw new DataStorageException("некоректні дані посилки: " + exception.getMessage(), exception);
        }
    }

    /* Значення стовпця або виняток, якщо стовпця немає в рядку. */
    private static String required(Map<String, String> row, String column) throws DataStorageException {
        String value = row.get(column);
        if (value == null) {
            throw new DataStorageException("немає стовпця «" + column + "»");
        }
        return value;
    }

    /**
     * Повертає номер посилки (ключ round-trip).
     *
     * @return номер
     */
    public String trackingNumber() {
        return trackingNumber;
    }

    /**
     * Повертає вагу.
     *
     * @return вага, кг
     */
    public double weightKg() {
        return weightKg;
    }

    /**
     * Повертає габарити.
     *
     * @return габарити
     */
    public Dimensions dimensions() {
        return dimensions;
    }

    /**
     * Повертає місто.
     *
     * @return місто
     */
    public String city() {
        return city;
    }

    /**
     * Повертає стан.
     *
     * @return стан
     */
    public ParcelStatus status() {
        return status;
    }

    /**
     * Порівнює записи за всіма полями: round-trip має відновити кожне значення.
     *
     * @param other інший об'єкт
     * @return {@code true}, якщо всі поля рівні
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ParcelRecord record)) {
            return false;
        }
        return Double.compare(weightKg, record.weightKg) == 0
                && trackingNumber.equals(record.trackingNumber)
                && dimensions.equals(record.dimensions)
                && city.equals(record.city)
                && status == record.status;
    }

    /**
     * Повертає хеш-код, узгоджений з {@link #equals(Object)}.
     *
     * @return хеш-код за всіма полями
     */
    @Override
    public int hashCode() {
        return Objects.hash(trackingNumber, weightKg, dimensions, city, status);
    }

    /**
     * Повертає подання для налагодження.
     *
     * @return наприклад {@code PX-001 (Львів, 2.50 кг, 30x20x10, IN_TRANSIT)}
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s (%s, %.2f кг, %s, %s)",
                trackingNumber, city, weightKg, dimensions, status);
    }
}
