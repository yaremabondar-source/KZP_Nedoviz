package ua.lpnu.kzp;

import java.nio.file.Path;

/**
 * Розібрані аргументи командного рядка.
 *
 * @param help    чи потрібно показати довідку
 * @param version чи потрібно показати версію
 * @param input   шлях до вхідного CSV-файла
 * @param output  шлях до файла звіту
 * @param findId  ідентифікатор посилки для пошуку з {@code Optional} у звіті (ЛР 4)
 */
public record CliOptions(boolean help, boolean version, Path input, Path output, String findId) {
    /** Вхідний файл за замовчуванням. */
    public static final Path DEFAULT_INPUT = Path.of("data", "input.csv");
    /** Файл звіту за замовчуванням. */
    public static final Path DEFAULT_OUTPUT = Path.of("out", "report.txt");
    /** Ідентифікатор для пошуку за замовчуванням. */
    public static final String DEFAULT_FIND_ID = "PX-004";

    /**
     * Розбирає аргументи простим порівнянням рядків.
     *
     * @param args аргументи з методу {@code main}
     * @return розібрані параметри
     * @throws IllegalArgumentException якщо аргумент невідомий або після ключа немає шляху
     */
    public static CliOptions parse(String[] args) {
        boolean help = false;
        boolean version = false;
        Path input = DEFAULT_INPUT;
        Path output = DEFAULT_OUTPUT;
        String findId = DEFAULT_FIND_ID;

        for (int index = 0; index < args.length; index++) {
            String arg = args[index];
            switch (arg) {
                case "--help", "-h" -> help = true;
                case "--version", "-v" -> version = true;
                case "--input" -> {
                    input = Path.of(valueAfter(args, index, arg));
                    index++;
                }
                case "--output" -> {
                    output = Path.of(valueAfter(args, index, arg));
                    index++;
                }
                case "--find" -> {
                    findId = valueAfter(args, index, arg);
                    index++;
                }
                default -> throw new IllegalArgumentException("невідомий аргумент " + arg);
            }
        }
        return new CliOptions(help, version, input, output, findId);
    }

    /**
     * Повертає текст довідки.
     *
     * @return довідка з переліком режимів запуску
     */
    public static String usage() {
        return String.format("Використання: java -jar kzp-parcels.jar [--help] [--version]"
                + " [--input <файл>] [--output <файл>] [--find <номер>]%n"
                + "  --help            показати цю довідку%n"
                + "  --version         показати версію програми%n"
                + "  --input <файл>    вхідний CSV (за замовчуванням %s)%n"
                + "  --output <файл>   файл звіту (за замовчуванням %s)%n"
                + "  --find <номер>    посилка для пошуку у звіті (за замовчуванням %s)%n",
                DEFAULT_INPUT, DEFAULT_OUTPUT, DEFAULT_FIND_ID);
    }

    /* Повертає значення, що стоїть після ключа, або повідомляє, що його немає. */
    private static String valueAfter(String[] args, int index, String key) {
        if (index + 1 >= args.length || args[index + 1].isBlank()) {
            throw new IllegalArgumentException("після " + key + " потрібно вказати значення");
        }
        return args[index + 1];
    }
}
