package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ParcelStatisticsTest {
    private static final double DELTA = 0.0001;

    @Test
    void computesAllFourIndicators() {
        List<String[]> records = List.of(
                ParcelParser.parseLine("A;2.5;Львів;3;true"),
                ParcelParser.parseLine("B;0.8;Київ;1;false"),
                ParcelParser.parseLine("C;12.0;Одеса;5;true"));
        ParcelSummary summary = ParcelStatistics.compute(records);

        assertEquals(3, summary.count());
        assertEquals(5.1, summary.averageWeight(), DELTA);
        assertEquals(5, summary.maxDays());
        assertEquals("C", summary.maxDaysId());
        assertEquals(2, summary.expressCount());
    }

    @Test
    void averageIsNotTruncatedToInteger() {
        // 1 + 2 = 3, 3 / 2 = 1.5; цілочислове ділення дало б 1.
        List<String[]> records = List.of(
                ParcelParser.parseLine("A;1;Львів;1;false"),
                ParcelParser.parseLine("B;2;Львів;1;false"));
        assertEquals(1.5, ParcelStatistics.compute(records).averageWeight(), DELTA);
    }

    @Test
    void firstParcelWinsWhenMaxDaysAreEqual() {
        List<String[]> records = List.of(
                ParcelParser.parseLine("A;1;Львів;4;false"),
                ParcelParser.parseLine("B;1;Львів;4;false"));
        assertEquals("A", ParcelStatistics.compute(records).maxDaysId());
    }

    @Test
    void emptyListGivesZeroWithoutDivisionByZero() {
        ParcelSummary summary = ParcelStatistics.compute(List.of());
        assertEquals(0, summary.count());
        assertEquals(0.0, summary.averageWeight(), DELTA);
        assertEquals(0, summary.expressCount());
    }
}
