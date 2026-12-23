package ua.lpnu.kzp;

import com.sun.jna.Library;
import com.sun.jna.Native;

/**
 * Перемикає консоль Windows на кодову сторінку UTF-8.
 *
 * <p>За замовчуванням консоль Windows використовує CP866, де немає літери «І», тому
 * UTF-8-вивід програми відображався кракозябрами. Команда {@code chcp} у дочірньому
 * процесі не допомагає: Java запускає його з окремою прихованою консоллю. Тому кодову
 * сторінку змінюємо викликом WinAPI безпосередньо з цього процесу.</p>
 */
final class WindowsConsole {
    /** Номер кодової сторінки UTF-8 у Windows. */
    private static final int CP_UTF8 = 65001;

    /* Мінімальний опис потрібних функцій kernel32.dll. */
    private interface Kernel32 extends Library {
        boolean SetConsoleOutputCP(int codePage);

        boolean SetConsoleCP(int codePage);
    }

    /* Забороняє створення екземплярів службового класу. */
    private WindowsConsole() {
    }

    /**
     * Вмикає UTF-8 у консолі, якщо програма працює у Windows і вивід іде в консоль.
     * Будь-яка помилка ігнорується – тоді текст виводиться як раніше.
     */
    static void enableUtf8() {
        String os = System.getProperty("os.name", "");
        if (!os.startsWith("Windows") || System.console() == null) {
            return;
        }
        try {
            Kernel32 kernel32 = Native.load("kernel32", Kernel32.class);
            kernel32.SetConsoleOutputCP(CP_UTF8);
            kernel32.SetConsoleCP(CP_UTF8);
        } catch (LinkageError error) {
            // JNA недоступна на цій платформі – залишаємо кодування консолі без змін.
        }
    }
}
