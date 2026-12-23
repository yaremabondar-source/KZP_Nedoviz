package ua.lpnu.kzp;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Відомості про версію програми.
 *
 * <p>Значення підставляє Maven під час збірки у файл {@code app.properties}:
 * версію береться з {@code pom.xml}, а номер збірки – з параметра {@code build.number}
 * (у GitHub Actions це номер запуску workflow, локально – {@code local}).</p>
 */
public final class AppInfo {
    /** Назва ресурсу з метаданими збірки. */
    private static final String RESOURCE = "/ua/lpnu/kzp/app.properties";

    /* Забороняє створення екземплярів службового класу. */
    private AppInfo() {
    }

    /**
     * Формує рядок для режиму {@code --version}.
     *
     * @return наприклад, {@code kzp-parcels 1.4.0 (збірка 12)}
     */
    public static String versionLine() {
        Properties properties = load();
        return String.format("%s %s (збірка %s)",
                properties.getProperty("name", "kzp-parcels"),
                properties.getProperty("version", "невідома"),
                properties.getProperty("build", "local"));
    }

    /* Читає ресурс; якщо його немає (наприклад, запуск без Maven), повертає порожні властивості. */
    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream stream = AppInfo.class.getResourceAsStream(RESOURCE)) {
            if (stream != null) {
                properties.load(stream);
            }
        } catch (IOException exception) {
            // Версія не є критичною для роботи програми, тому залишаємо значення за замовчуванням.
            properties.clear();
        }
        return properties;
    }
}
