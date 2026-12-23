package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class ParcelStatisticsTest {
    private static final double DELTA = 0.0001;

    @Test
    void computesAllFourIndicators() {
        List<Parcel> records = List.of(
                Parcel.fromCsv("A;2.5;Львів;3;true"),
                Parcel.fromCsv("B;0.8;Київ;1;false"),
                Parcel.fromCsv("C;12.0;Одеса;5;true"));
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
        List<Parcel> records = List.of(
                Parcel.fromCsv("A;1;Львів;1;false"),
                Parcel.fromCsv("B;2;Львів;1;false"));
        assertEquals(1.5, ParcelStatistics.compute(records).averageWeight(), DELTA);
    }

    @Test
    void firstParcelWinsWhenMaxDaysAreEqual() {
        List<Parcel> records = List.of(
                Parcel.fromCsv("A;1;Львів;4;false"),
                Parcel.fromCsv("B;1;Львів;4;false"));
        assertEquals("A", ParcelStatistics.compute(records).maxDaysId());
    }

    @Test
    void emptyListGivesZeroWithoutDivisionByZero() {
        ParcelSummary summary = ParcelStatistics.compute(List.of());
        assertEquals(0, summary.count());
        assertEquals(0.0, summary.averageWeight(), DELTA);
        assertEquals(0, summary.expressCount());
    }

    @Test
    void costIsSummedPolymorphicallyAcrossSubtypes() {
        // A: звичайна, 40 + 12 × 2 = 64; B: експрес, (40 + 12 × 2) × 1.5 + 25 = 121.
        List<Parcel> records = List.of(
                Parcel.fromCsv("A;2;Львів;3;false"),
                Parcel.fromCsv("B;2;Київ;1;true"));
        CostSummary costs = ParcelStatistics.costs(records);

        assertEquals(185.0, costs.totalCost(), DELTA);
        assertEquals(121.0, costs.maxCost(), DELTA);
        assertEquals("B", costs.maxCostId());
    }
}
