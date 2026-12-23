package ua.lpnu.kzp;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

/**
 * Консольна програма для обліку доставлення посилок (варіант 15).
 *
 * <p>Читає записи з CSV-файла, відкидає хибні рядки з поясненням, обчислює
 * показники варіанта та виводить один і той самий звіт у консоль і у файл.</p>
 */
public final class Main {
    /** Код завершення при успішній роботі. */
    static final int EXIT_OK = 0;
    /** Код завершення при помилці аргументів, файла або відсутності коректних записів. */
    static final int EXIT_ERROR = 1;

    /* Забороняє створення екземплярів службового класу. */
    private Main() {
    }

    /**
     * Точка входу до програми.
     *
     * @param args аргументи командного рядка: {@code --help}, {@code --version},
     *             {@code --input <файл>}, {@code --output <файл>}
     */
    public static void main(String[] args) {
        enableUtf8Console();
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        int code = run(args, out, err);
        if (code != EXIT_OK) {
            System.exit(code);
        }
    }

    /*
     * Консоль Windows за замовчуванням використовує кодову сторінку 866 (або 1251), у якій
     * немає частини українських літер, тому UTF-8 вивід відображається «кракозябрами».
     * Якщо програму запущено в консолі Windows, перемикаємо її на UTF-8 (chcp 65001).
     * Коли вивід перенаправлено у файл чи програму запущено не у Windows, нічого не робимо.
     */
    private static void enableUtf8Console() {
        boolean windows = System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT)
                .startsWith("windows");
        if (!windows || System.console() == null) {
            return;
        }
        try {
            new ProcessBuilder("cmd", "/c", "chcp 65001 > nul")
                    .inheritIO()
                    .start()
                    .waitFor();
        } catch (IOException exception) {
            // Не вдалося змінити кодування консолі — продовжуємо роботу без цього.
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Виконує програму без виклику {@code System.exit}, щоб її можна було перевірити тестами.
     *
     * @param args аргументи командного рядка
     * @param out  потік для звичайного виводу
     * @param err  потік для повідомлень про помилки
     * @return код завершення: {@link #EXIT_OK} або {@link #EXIT_ERROR}
     */
    static int run(String[] args, PrintStream out, PrintStream err) {
        CliOptions options;
        try {
            options = CliOptions.parse(args);
        } catch (IllegalArgumentException exception) {
            err.printf("Помилка аргументів: %s%n", exception.getMessage());
            err.print(CliOptions.usage());
            return EXIT_ERROR;
        }

        if (options.help()) {
            out.print(CliOptions.usage());
            return EXIT_OK;
        }
        if (options.version()) {
            out.printf("%s%n", AppInfo.versionLine());
            return EXIT_OK;
        }
        return processFile(options.input(), options.output(), out, err);
    }

    /*
     * Послідовно виконує кроки: прочитати → перевірити → обчислити → сформувати звіт → вивести.
     * Кожен крок реалізовано в окремому класі; у ЛР 2 крок «перевірити» повертає об'єкти Parcel
     * замість масивів рядків, а решта кроків і формат звіту не змінилися.
     */
    private static int processFile(Path input, Path output, PrintStream out, PrintStream err) {
        List<String> lines;
        try {
            lines = FileReport.readLines(input);
        } catch (NoSuchFileException exception) {
            err.printf("Файл не знайдено: %s%n", input);
            return EXIT_ERROR;
        } catch (IOException exception) {
            err.printf("Не вдалося прочитати файл %s: %s%n", input, exception.getMessage());
            return EXIT_ERROR;
        }

        ParseResult parsed = ParcelParser.parse(lines);
        ParcelSummary summary = ParcelStatistics.compute(parsed.records());
        String report = ReportFormatter.format(input, summary, parsed.errors());

        out.print(report);
        try {
            FileReport.writeReport(output, report);
            out.printf("Звіт збережено у файл: %s%n", output);
        } catch (IOException exception) {
            err.printf("Не вдалося записати звіт у %s: %s%n", output, exception.getMessage());
            return EXIT_ERROR;
        }

        if (summary.count() == 0) {
            err.printf("У файлі немає жодного коректного запису.%n");
            return EXIT_ERROR;
        }
        return EXIT_OK;
    }
}
