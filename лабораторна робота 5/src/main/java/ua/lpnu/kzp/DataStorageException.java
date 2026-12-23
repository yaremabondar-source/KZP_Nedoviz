package ua.lpnu.kzp;

/**
 * Перевірюваний виняток зберігання: помилка формату CSV, файла або рефлексії.
 *
 * <p>Checked-виняток змушує викликача явно обробити збій збереження. Конструктор із
 * {@code cause} зберігає першопричину (наприклад, {@code IOException} чи
 * {@code IllegalArgumentException} валідації), щоб її не втратити під час діагностики.</p>
 */
public class DataStorageException extends Exception {
    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із повідомленням.
     *
     * @param message пояснення помилки
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням і першопричиною.
     *
     * @param message пояснення помилки
     * @param cause   виняток, що спричинив цю помилку
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
