package ua.lpnu.kzp;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Позначає поле, яке експортується як стовпець CSV.
 *
 * <p>{@code RUNTIME} зберігає анотацію в байт-коді й робить її доступною рефлексії під час
 * виконання; {@code FIELD} дозволяє ставити її лише на поля. Сама анотація нічого не
 * експортує – її читає {@link CsvExporter}.</p>
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CsvColumn {
    /**
     * Повертає заголовок стовпця в CSV.
     *
     * @return назва стовпця, наприклад «номер»
     */
    String value();
}
