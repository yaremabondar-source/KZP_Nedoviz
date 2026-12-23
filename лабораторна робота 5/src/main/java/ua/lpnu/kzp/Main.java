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
     *             {@code --input <файл>}, {@code --output <файл>}, {@code --find <номер>},
     *             {@code --csv <файл>}
     */
    public static void main(String[] args) {
        // Вивід завжди в UTF-8; у Windows консоль треба перемкнути командою chcp 65001 (див. run.cmd).
        PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        PrintStream err = new PrintStream(System.err, true, StandardCharsets.UTF_8);
        int code = run(args, out, err);
        if (code != EXIT_OK) {
            System.exit(code);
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
        return processFile(options, out, err);
    }

    /*
     * Послідовно виконує кроки: прочитати → перевірити → обчислити → сформувати звіт → вивести.
     * Кожен крок реалізовано в окремому класі. У ЛР 3 крок «перевірити» повертає поліморфні
     * об'єкти підтипів Parcel, а до звіту додано вартісні показники; у ЛР 4 – результати запитів
     * Stream API; у ЛР 5 посилки зберігаються в Repository і експортуються в CSV з перевіркою round-trip.
     */
    private static int processFile(CliOptions options, PrintStream out, PrintStream err) {
        Path input = options.input();
        Path output = options.output();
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
        // ЛР 5: замість прямого списку посилки зберігаються в типобезпечному сховищі.
        Repository<Parcel> repository = new Repository<>();
        repository.addAll(parsed.records());
        List<Parcel> parcels = repository.all();

        ParcelSummary summary = ParcelStatistics.compute(parcels);
        CostSummary costs = ParcelStatistics.costs(parcels);
        String report = ReportFormatter.format(input, summary, costs, parcels,
                options.findId(), parsed.errors());

        boolean storageFailed = false;
        if (summary.count() > 0) {
            try {
                report += ReportFormatter.formatStorage(
                        ParcelCsvStorage.saveAndVerify(repository, options.csv()));
            } catch (DataStorageException exception) {
                // Помилку не поглинаємо: вона потрапляє у звіт і в код завершення.
                report += ReportFormatter.formatStorageError(exception);
                storageFailed = true;
            }
        }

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
        if (storageFailed) {
            err.printf("Не вдалося зберегти посилки у CSV: %s%n", options.csv());
            return EXIT_ERROR;
        }
        return EXIT_OK;
    }
}
