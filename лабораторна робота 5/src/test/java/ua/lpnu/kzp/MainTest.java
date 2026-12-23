package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MainTest {
    @TempDir
    Path tempDir;

    private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

    private String out() {
        return outBytes.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return errBytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void helpPrintsUsage() {
        assertEquals(Main.EXIT_OK, Main.run(new String[] {"--help"}, out, err));
        assertTrue(out().contains("--input"));
    }

    @Test
    void versionPrintsVersionLine() {
        assertEquals(Main.EXIT_OK, Main.run(new String[] {"--version"}, out, err));
        assertTrue(out().contains("збірка"));
    }

    @Test
    void unknownArgumentIsAnError() {
        assertEquals(Main.EXIT_ERROR, Main.run(new String[] {"--bad"}, out, err));
        assertTrue(err().contains("невідомий аргумент"));
    }

    @Test
    void missingPathAfterInputIsAnError() {
        assertEquals(Main.EXIT_ERROR, Main.run(new String[] {"--input"}, out, err));
    }

    @Test
    void writesSameReportToConsoleAndFile() throws IOException {
        Path input = tempDir.resolve("input.csv");
        Path output = tempDir.resolve("out").resolve("report.txt");
        Files.writeString(input, String.join("\n",
                "PX-1;2.5;Львів;3;true",
                "PX-2;1.5;Київ;6;false",
                "PX-3;-1;Одеса;2;true"), StandardCharsets.UTF_8);

        int code = Main.run(new String[] {"--input", input.toString(), "--output", output.toString(),
            "--csv", tempDir.resolve("t.csv").toString()}, out, err);

        assertEquals(Main.EXIT_OK, code);
        String report = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(out().startsWith(report));
        assertTrue(report.contains("2.00"), "середня вага має форматуватися з крапкою");
        assertTrue(report.contains("Рядок 3"));
        assertTrue(report.contains("PX-2"), "посилка з найбільшим терміном має бути у звіті");
        // Розділ ЛР 3: PX-1 експрес (40 + 12 × 2.5) × 1.5 + 25 = 130; PX-2 звичайна 40 + 18 = 58.
        assertTrue(report.contains("Загальна вартість доставлення, грн"));
        assertTrue(report.contains("188.00"), "сума поліморфних вартостей 130 + 58");
        assertTrue(report.contains("пріоритетна"));
    }

    @Test
    void controlInputKeepsLab1Indicators() throws IOException {
        // Контрольний файл ЛР 1 після перебудови на класи дає ті самі показники.
        Path output = tempDir.resolve("control.txt");
        int code = Main.run(new String[] {"--input", "data/lab3-control.csv", "--output", output.toString(),
            "--csv", tempDir.resolve("c3.csv").toString()}, out, err);
        assertEquals(Main.EXIT_OK, code);
        String report = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(report.contains(String.format("%-38s %12s", "Коректних записів", 5)));
        assertTrue(report.contains(String.format("%-38s %12s", "Середня вага, кг", "4.25")));
        assertTrue(report.contains(String.format("%-38s %12s", "  (посилка)", "PX-005")));
        assertTrue(report.contains(String.format("%-38s %12s", "Кількість експрес-доставлень", 2)));
        assertTrue(report.contains("Пропущено рядків: 7"));
    }

    @Test
    void reportContainsStreamQueriesAndOptionalSearch() throws IOException {
        Path output = tempDir.resolve("queries.txt");
        // Контрольний набір ЛР 4 (у data/input.csv ЛР 5 додано ще одну посилку).
        int code = Main.run(new String[] {"--input", "data/lab4-control.csv", "--output", output.toString(),
            "--find", "PX-999", "--csv", tempDir.resolve("q.csv").toString()}, out, err);
        assertEquals(Main.EXIT_OK, code);
        String report = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(report.contains("1. У дорозі (filter): 4 – PX-001, PX-003, PX-005, PX-006"));
        assertTrue(report.contains("сума 28.50"));
        assertTrue(report.contains("Пошук «PX-999» (Optional): не знайдено"));
    }

    @Test
    void lab3ControlFileKeepsLab3Indicators() throws IOException {
        // Контрольний файл ЛР 1–3 у 5-польовому форматі дає ті самі показники, що й у ЛР 3.
        Path output = tempDir.resolve("lab3.txt");
        int code = Main.run(new String[] {"--input", "data/lab3-control.csv", "--output", output.toString(),
            "--csv", tempDir.resolve("c3.csv").toString()}, out, err);
        assertEquals(Main.EXIT_OK, code);
        String report = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(report.contains(String.format("%-38s %12s", "Коректних записів", 5)));
        assertTrue(report.contains(String.format("%-38s %12s", "Середня вага, кг", "4.25")));
        assertTrue(report.contains(String.format("%-38s %12s", "Загальна вартість доставлення, грн", "588.50")));
    }

    @Test
    void parcelsAreExportedToCsvWithRoundTrip() throws IOException {
        Path output = tempDir.resolve("report.txt");
        Path csv = tempDir.resolve("export").resolve("parcels.csv");
        int code = Main.run(new String[] {"--input", "data/input.csv", "--output", output.toString(),
            "--csv", csv.toString()}, out, err);
        assertEquals(Main.EXIT_OK, code);
        String report = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(report.contains("Заголовок: місто,габарити,статус,номер,вага"));
        assertTrue(report.contains("Записано: 8, відновлено: 8"));
        assertTrue(report.contains("Round-trip: так"));
        assertTrue(Files.readString(csv, StandardCharsets.UTF_8).contains("\"Київ, \"\"Оболонь\"\"\""));
    }

    @Test
    void csvWriteErrorGivesNonZeroExitCodeAndCause() throws IOException {
        Path blocker = Files.writeString(tempDir.resolve("blocker.txt"), "x");
        int code = Main.run(new String[] {"--input", "data/input.csv", "--output",
            tempDir.resolve("r.txt").toString(), "--csv", blocker.resolve("p.csv").toString()}, out, err);
        assertEquals(Main.EXIT_ERROR, code);
        assertTrue(out().contains("Збереження CSV: помилка"));
        assertTrue(err().contains("Не вдалося зберегти посилки у CSV"));
    }

    @Test
    void lab4ControlFileKeepsLab4Indicators() throws IOException {
        Path output = tempDir.resolve("lab4.txt");
        int code = Main.run(new String[] {"--input", "data/lab4-control.csv", "--output", output.toString(),
            "--csv", tempDir.resolve("c.csv").toString()}, out, err);
        assertEquals(Main.EXIT_OK, code);
        String report = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(report.contains(String.format("%-38s %12s", "Коректних записів", 7)));
        assertTrue(report.contains("сума 28.50"));
        assertTrue(report.contains(String.format("%-38s %12s", "Загальна вартість доставлення, грн", "829.00")));
    }

    @Test
    void fileWithoutValidRecordsIsReported() throws IOException {
        Path input = tempDir.resolve("bad.csv");
        Path output = tempDir.resolve("report.txt");
        Files.writeString(input, "\n;;;;\n", StandardCharsets.UTF_8);

        int code = Main.run(new String[] {"--input", input.toString(), "--output", output.toString(),
            "--csv", tempDir.resolve("t.csv").toString()}, out, err);

        assertEquals(Main.EXIT_ERROR, code);
        assertTrue(err().contains("немає жодного коректного запису"));
        assertTrue(Files.readString(output, StandardCharsets.UTF_8).contains("Пропущено рядків: 2"));
    }

    @Test
    void missingInputFileIsReported() {
        Path missing = tempDir.resolve("missing.csv");
        assertEquals(Main.EXIT_ERROR, Main.run(new String[] {"--input", missing.toString()}, out, err));
        assertTrue(err().contains("Файл не знайдено"));
    }
}
