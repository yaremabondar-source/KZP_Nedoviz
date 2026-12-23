package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Тести п'яти запитів Stream API, пошуку з Optional і дворівневого групування. */
class ParcelQueriesTest {
    private static final double DELTA = 0.0001;

    /*
     * Контрольний набір ЛР 4: 7 посилок. Дубльовані міста (Львів, Київ), однакові ваги для
     * перевірки другого критерію (2.5 і 4.75), усі три стани, 7 > 5 записів для усікання top-5.
     */
    private static final List<Parcel> PARCELS = List.of(
            Parcel.fromCsv("PX-001;2.5;Львів;3;true;30x20x10;IN_TRANSIT"),
            Parcel.fromCsv("PX-002;0.8;Київ;1;false;20x15x5;DELIVERED"),
            Parcel.fromCsv("PX-003;12.0;Івано-Франківськ;5;false;60x40x40;IN_TRANSIT"),
            Parcel.fromCsv("PX-004;4.75;Одеса;2;true;40x30x20;ACCEPTED"),
            Parcel.fromCsv("PX-005;1.2;Тернопіль;7;false;25x20x10;IN_TRANSIT"),
            Parcel.fromCsv("PX-006;2.5;Львів;4;false;30x20x15;IN_TRANSIT"),
            Parcel.fromCsv("PX-007;4.75;Київ;1;true;35x25x15;DELIVERED"));

    /* Ідентифікатори посилок для зручного порівняння. */
    private static List<String> ids(List<Parcel> parcels) {
        return parcels.stream().map(Parcel::getId).toList();
    }

    // ---- 1. filter ----

    @Test
    void inTransitKeepsOnlyParcelsInTransitInInputOrder() {
        assertEquals(List.of("PX-001", "PX-003", "PX-005", "PX-006"), ids(ParcelQueries.inTransit(PARCELS)));
    }

    @Test
    void filterBoundaryOtherStatusesAreExcluded() {
        // Межа фільтра: стан порівнюється точно, ACCEPTED і DELIVERED не потрапляють до результату.
        assertEquals(List.of("PX-004"), ids(ParcelQueries.withStatus(PARCELS, ParcelStatus.ACCEPTED)));
        assertEquals(List.of("PX-002", "PX-007"), ids(ParcelQueries.withStatus(PARCELS, ParcelStatus.DELIVERED)));
    }

    @Test
    void filterWithoutMatchesGivesEmptyList() {
        List<Parcel> delivered = ParcelQueries.withStatus(PARCELS, ParcelStatus.DELIVERED);
        assertTrue(ParcelQueries.inTransit(delivered).isEmpty());
    }

    // ---- 2. map ----

    @Test
    void citiesAreMappedDistinctAndSorted() {
        assertEquals(List.of("Івано-Франківськ", "Київ", "Львів", "Одеса", "Тернопіль"),
                ParcelQueries.cities(PARCELS));
    }

    // ---- 3. groupingBy ----

    @Test
    void countByCityGroupsDuplicatesWithStableKeyOrder() {
        Map<String, Long> counts = ParcelQueries.countByCity(PARCELS);
        assertEquals(Map.of("Івано-Франківськ", 1L, "Київ", 2L, "Львів", 2L, "Одеса", 1L, "Тернопіль", 1L),
                counts);
        assertEquals(List.of("Івано-Франківськ", "Київ", "Львів", "Одеса", "Тернопіль"),
                new ArrayList<>(counts.keySet()));
    }

    // ---- 4. статистика ----

    @Test
    void weightStatisticsSummarizesAllValues() {
        DoubleSummaryStatistics stats = ParcelQueries.weightStatistics(PARCELS);
        assertEquals(7, stats.getCount());
        assertEquals(28.5, stats.getSum(), DELTA);
        assertEquals(28.5 / 7, stats.getAverage(), DELTA);
        assertEquals(0.8, stats.getMin(), DELTA);
        assertEquals(12.0, stats.getMax(), DELTA);
    }

    @Test
    void weightStatisticsOfEmptyInput() {
        DoubleSummaryStatistics stats = ParcelQueries.weightStatistics(List.of());
        assertEquals(0, stats.getCount());
        assertEquals(0.0, stats.getAverage(), DELTA);
        assertEquals(Double.POSITIVE_INFINITY, stats.getMin());
        assertEquals(Double.NEGATIVE_INFINITY, stats.getMax());
    }

    // ---- 5. top-N ----

    @Test
    void heaviestUsesWeightDescendingThenIdAscendingAndTruncates() {
        // PX-004/PX-007 і PX-001/PX-006 мають однакову вагу – порядок визначає другий критерій.
        // PX-005 і PX-002 не потрапляють до top-5.
        assertEquals(List.of("PX-003", "PX-004", "PX-007", "PX-001", "PX-006"),
                ids(ParcelQueries.heaviest(PARCELS, 5)));
    }

    @Test
    void heaviestBoundaryN() {
        assertTrue(ParcelQueries.heaviest(PARCELS, 0).isEmpty());
        assertEquals(List.of("PX-003"), ids(ParcelQueries.heaviest(PARCELS, 1)));
        assertEquals(7, ParcelQueries.heaviest(PARCELS, 100).size());
        assertThrows(IllegalArgumentException.class, () -> ParcelQueries.heaviest(PARCELS, -1));
    }

    @Test
    void comparatorSecondCriterionIsAscending() {
        Parcel a = Parcel.create("A", 2.0, "Київ", 1, false);
        Parcel b = Parcel.create("B", 2.0, "Київ", 1, false);
        assertTrue(ParcelQueries.HEAVIEST_FIRST.compare(a, b) < 0, "при рівній вазі A перед B");
    }

    // ---- Optional ----

    @Test
    void findByIdReturnsPresentResult() {
        Optional<Parcel> found = ParcelQueries.findById(PARCELS, " PX-004 ");
        assertTrue(found.isPresent());
        assertEquals("Одеса", found.get().getCity());
    }

    @Test
    void findByIdReturnsEmptyForMissingOrBlankKey() {
        assertTrue(ParcelQueries.findById(PARCELS, "PX-999").isEmpty());
        assertTrue(ParcelQueries.findById(PARCELS, "").isEmpty());
        assertTrue(ParcelQueries.findById(PARCELS, null).isEmpty());
        assertEquals("не знайдено",
                ParcelQueries.findById(PARCELS, "PX-999").map(Parcel::getId).orElse("не знайдено"));
    }

    @Test
    void findByIdReturnsFirstOfDuplicateKeys() {
        List<Parcel> withDuplicate = List.of(
                Parcel.create("D", 1.0, "Київ", 1, false),
                Parcel.create("D", 2.0, "Львів", 1, true));
        assertEquals("Київ", ParcelQueries.findById(withDuplicate, "D").orElseThrow().getCity());
    }

    // ---- порожній вхід для всіх запитів ----

    @Test
    void allQueriesHandleEmptyInput() {
        List<Parcel> empty = List.of();
        assertTrue(ParcelQueries.inTransit(empty).isEmpty());
        assertTrue(ParcelQueries.cities(empty).isEmpty());
        assertTrue(ParcelQueries.countByCity(empty).isEmpty());
        assertTrue(ParcelQueries.heaviest(empty, 5).isEmpty());
        assertTrue(ParcelQueries.findById(empty, "PX-001").isEmpty());
        assertTrue(ParcelQueries.countByCityAndStatus(empty).isEmpty());
    }

    // ---- відсутність побічних ефектів ----

    @Test
    void queriesDoNotModifyInputCollection() {
        List<Parcel> input = new ArrayList<>(PARCELS);
        List<Parcel> before = List.copyOf(input);

        ParcelQueries.heaviest(input, 3);
        ParcelQueries.inTransit(input);
        ParcelQueries.countByCity(input);

        assertEquals(before, input);
        assertSame(before.get(0), input.get(0));
    }

    @Test
    void resultsAreUnmodifiable() {
        List<Parcel> top = ParcelQueries.heaviest(PARCELS, 3);
        assertThrows(UnsupportedOperationException.class, () -> top.add(PARCELS.get(0)));
    }

    // ---- завдання із зірочкою ----

    @Test
    void twoLevelGroupingByCityAndStatus() {
        Map<String, Map<ParcelStatus, Long>> grouped = ParcelQueries.countByCityAndStatus(PARCELS);
        assertEquals(Map.of(ParcelStatus.IN_TRANSIT, 2L), grouped.get("Львів"));
        assertEquals(Map.of(ParcelStatus.DELIVERED, 2L), grouped.get("Київ"));
        assertEquals(5, grouped.size());
    }
}
