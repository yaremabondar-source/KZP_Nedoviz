package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

/**
 * Порівнює потокові реалізації ЛР 4 з цикловими реалізаціями ЛР 1–3 на одному наборі.
 *
 * <p>Циклові версії навмисно залишено лише в тестах як еталон: вони повторюють код
 * {@code ParcelStatistics} до рефакторингу.</p>
 */
class LoopEquivalenceTest {
    private static final double DELTA = 1e-9;

    private static final List<Parcel> PARCELS = ParcelParser.parse(List.of(
            "PX-001;2.5;Львів;3;true;30x20x10;IN_TRANSIT",
            "PX-002;0.8;Київ;1;false;20x15x5;DELIVERED",
            "PX-003;12.0;Івано-Франківськ;5;false;60x40x40;IN_TRANSIT",
            "PX-004;4.75;Одеса;2;true;40x30x20;ACCEPTED",
            "PX-005;1.2;Тернопіль;7;false;25x20x10;IN_TRANSIT",
            "PX-006;2.5;Львів;7;false;30x20x15;IN_TRANSIT",
            "PX-007;4.75;Київ;1;true;35x25x15;DELIVERED")).records();

    /* Цикл ЛР 1–3: чотири показники. */
    private static ParcelSummary loopSummary(List<Parcel> records) {
        int count = 0;
        double totalWeight = 0.0;
        int maxDays = 0;
        String maxDaysId = "";
        int expressCount = 0;
        for (Parcel parcel : records) {
            count++;
            totalWeight += parcel.getWeightKg();
            if (count == 1 || parcel.getDeliveryDays() > maxDays) {
                maxDays = parcel.getDeliveryDays();
                maxDaysId = parcel.getId();
            }
            if (parcel.isExpress()) {
                expressCount++;
            }
        }
        double average = count == 0 ? 0.0 : totalWeight / count;
        return new ParcelSummary(count, average, maxDays, maxDaysId, expressCount);
    }

    /* Цикл ЛР 3: вартість. */
    private static CostSummary loopCosts(List<Parcel> parcels) {
        double total = 0.0;
        double max = 0.0;
        String maxId = "";
        boolean first = true;
        for (Parcel parcel : parcels) {
            double cost = parcel.deliveryCost();
            total += cost;
            if (first || cost > max) {
                max = cost;
                maxId = parcel.getId();
                first = false;
            }
        }
        return new CostSummary(total, max, maxId);
    }

    @Test
    void summaryEqualsLoopImplementation() {
        ParcelSummary loop = loopSummary(PARCELS);
        ParcelSummary stream = ParcelStatistics.compute(PARCELS);
        assertEquals(loop.count(), stream.count());
        assertEquals(loop.averageWeight(), stream.averageWeight(), DELTA);
        assertEquals(loop.maxDays(), stream.maxDays());
        // PX-005 і PX-006 мають по 7 днів: і цикл, і потік залишають першу.
        assertEquals("PX-005", stream.maxDaysId());
        assertEquals(loop.maxDaysId(), stream.maxDaysId());
        assertEquals(loop.expressCount(), stream.expressCount());
    }

    @Test
    void costsEqualLoopImplementation() {
        CostSummary loop = loopCosts(PARCELS);
        CostSummary stream = ParcelStatistics.costs(PARCELS);
        assertEquals(loop.totalCost(), stream.totalCost(), DELTA);
        assertEquals(loop.maxCost(), stream.maxCost(), DELTA);
        assertEquals(loop.maxCostId(), stream.maxCostId());
    }

    @Test
    void emptyInputGivesSameResultAsLoop() {
        assertEquals(loopSummary(List.of()), ParcelStatistics.compute(List.of()));
        assertEquals(loopCosts(List.of()), ParcelStatistics.costs(List.of()));
    }

    @Test
    void filterAndGroupingEqualLoops() {
        List<String> loopInTransit = new ArrayList<>();
        Map<String, Long> loopCounts = new TreeMap<>();
        for (Parcel parcel : PARCELS) {
            if (parcel.getStatus() == ParcelStatus.IN_TRANSIT) {
                loopInTransit.add(parcel.getId());
            }
            loopCounts.merge(parcel.getCity(), 1L, Long::sum);
        }
        assertEquals(loopInTransit, ParcelQueries.inTransit(PARCELS).stream().map(Parcel::getId).toList());
        assertEquals(loopCounts, ParcelQueries.countByCity(PARCELS));
    }
}
