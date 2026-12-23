package ua.lpnu.kzp;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Габарити посилки в сантиметрах (додано в ЛР 4).
 *
 * <p>У CSV записуються як {@code ДxШxВ}, наприклад {@code 30x20x10}. Record
 * автоматично отримує узгоджені {@code equals}/{@code hashCode}.</p>
 *
 * @param lengthCm довжина, см (&gt; 0)
 * @param widthCm  ширина, см (&gt; 0)
 * @param heightCm висота, см (&gt; 0)
 */
public record Dimensions(int lengthCm, int widthCm, int heightCm) {
    /**
     * Стандартна коробка відділення. Підставляється, коли посилку створено без габаритів:
     * у програмному коді або з рядка старого 5-польового формату ЛР 1–3.
     */
    public static final Dimensions STANDARD_BOX = new Dimensions(30, 20, 10);

    /* Три додатні цілі числа, розділені латинською або кириличною «х». */
    private static final Pattern FORMAT = Pattern.compile("(\\d{1,4})[xXхХ](\\d{1,4})[xXхХ](\\d{1,4})");

    /**
     * Перевіряє, що всі виміри додатні.
     *
     * @param lengthCm довжина, см
     * @param widthCm  ширина, см
     * @param heightCm висота, см
     * @throws IllegalArgumentException якщо хоча б один вимір не більший за нуль
     */
    public Dimensions {
        if (lengthCm <= 0 || widthCm <= 0 || heightCm <= 0) {
            throw new IllegalArgumentException("габарити (dimensions) мають бути більшими за нуль");
        }
    }

    /**
     * Розбирає габарити з рядка {@code ДxШxВ}.
     *
     * @param text текст із CSV
     * @return перевірені габарити
     * @throws IllegalArgumentException якщо формат хибний
     */
    public static Dimensions parse(String text) {
        Matcher matcher = FORMAT.matcher(text == null ? "" : text.strip());
        if (!matcher.matches()) {
            throw new IllegalArgumentException(String.format(
                    "поле габарити (dimensions) має формат ДxШxВ, отримано \"%s\"", text));
        }
        return new Dimensions(Integer.parseInt(matcher.group(1)),
                Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(3)));
    }

    /**
     * Обчислює об'єм.
     *
     * @return об'єм, см³
     */
    public long volumeCm3() {
        return (long) lengthCm * widthCm * heightCm;
    }

    /**
     * Повертає габарити у форматі CSV.
     *
     * @return рядок {@code ДxШxВ}
     */
    @Override
    public String toString() {
        return lengthCm + "x" + widthCm + "x" + heightCm;
    }
}
