package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Допоміжне незмінне значення варіанта 15: вага посилки та термін її доставлення.
 *
 * <p>Record автоматично отримує приватні {@code final} поля, канонічний конструктор,
 * методи доступу {@code weightKg()} і {@code deliveryDays()}, а також узгоджені
 * {@code equals}, {@code hashCode} і {@code toString}. Компактний конструктор
 * додає перевірку інваріантів, тому хибна пара значень не може існувати.</p>
 *
 * @param weightKg     вага, кг; скінченне число, більше за нуль
 * @param deliveryDays термін доставлення, днів; не від'ємний (0 – доставлення того ж дня)
 */
public record WeightDelivery(double weightKg, int deliveryDays) {
    /**
     * Перевіряє вагу й термін.
     *
     * @param weightKg     вага, кг
     * @param deliveryDays термін доставлення, днів
     * @throws IllegalArgumentException якщо вага не додатна або не скінченна, чи термін від'ємний
     */
    public WeightDelivery {
        if (!Double.isFinite(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException("вага (weightKg) має бути більшою за нуль");
        }
        if (deliveryDays < 0) {
            throw new IllegalArgumentException("термін доставлення (deliveryDays) не може бути від'ємним");
        }
    }

    /**
     * Повертає стисле подання для журналів і налагодження.
     *
     * @return наприклад {@code 2.50 кг / 3 дн.}
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%.2f кг / %d дн.", weightKg, deliveryDays);
    }
}
