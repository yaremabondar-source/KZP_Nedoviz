package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Тести ЛР 3: підтипи, enum, поліморфна поведінка, рівність і запечатана ієрархія. */
class PolymorphismTest {
    private static final double DELTA = 0.0001;

    /* Звичайна посилка з коректними даними. */
    private static RegularParcel regular(String id, double weight) {
        return new RegularParcel(id, "Львів", new WeightDelivery(weight, 3));
    }

    /* Експрес-посилка з коректними даними. */
    private static ExpressParcel express(String id, double weight) {
        return new ExpressParcel(id, "Київ", new WeightDelivery(weight, 1));
    }

    // ---- базовий тип відхиляє неправильний спільний стан у кожному підтипі ----

    @Test
    void baseTypeRejectsInvalidCommonStateInBothSubtypes() {
        WeightDelivery ok = new WeightDelivery(1, 1);
        assertThrows(IllegalArgumentException.class, () -> new RegularParcel(" ", "Київ", ok));
        assertThrows(IllegalArgumentException.class, () -> new ExpressParcel("A", "", ok));
        assertThrows(NullPointerException.class, () -> new RegularParcel("A", "Київ", null));
        assertThrows(NullPointerException.class, () -> new ExpressParcel(null, "Київ", ok));
    }

    // ---- кожен підтип приймає коректні поля й задає власний вид ----

    @Test
    void subtypesAcceptValidFieldsAndSetOwnKind() {
        Parcel r = regular("R-1", 2.0);
        Parcel e = express("E-1", 2.0);
        assertEquals("R-1", r.getId());
        assertSame(DeliveryKind.REGULAR, r.getKind());
        assertSame(DeliveryKind.EXPRESS, e.getKind());
        assertTrue(e.isExpress());
    }

    @Test
    void factoryAndFromCsvChooseSubtypeByExpressFlag() {
        assertInstanceOf(ExpressParcel.class, Parcel.fromCsv("A;1;Київ;1;true"));
        assertInstanceOf(RegularParcel.class, Parcel.fromCsv("A;1;Київ;1;false"));
        assertInstanceOf(ExpressParcel.class, Parcel.create("A", 1, "Київ", 1, true));
        assertInstanceOf(RegularParcel.class, Parcel.builder().id("A").city("Київ").weightKg(1).build());
    }

    // ---- поліморфний метод дає різні результати для різних підтипів ----

    @Test
    void subtypesCalculateCostDifferently() {
        Parcel r = regular("A", 2.0);
        Parcel e = express("B", 2.0);
        // Звичайна: 40 + 12 × 2 = 64. Експрес: 64 × 1.5 + 25 = 121.
        assertEquals(64.0, r.deliveryCost(), DELTA);
        assertEquals(121.0, e.deliveryCost(), DELTA);
        assertNotEquals(r.deliveryCost(), e.deliveryCost());
    }

    @Test
    void subtypesCalculateGuaranteedDaysDifferently() {
        WeightDelivery same = new WeightDelivery(1, 3);
        assertEquals(5, new RegularParcel("A", "Львів", same).guaranteedDays());
        assertEquals(3, new ExpressParcel("B", "Львів", same).guaranteedDays());
    }

    @Test
    void boundaryValuesWorkInSubtypes() {
        // Нульовий термін: експрес гарантує 0 днів, звичайна – 2 дні запасу.
        WeightDelivery sameDay = new WeightDelivery(Double.MIN_VALUE, 0);
        assertEquals(0, new ExpressParcel("A", "Київ", sameDay).guaranteedDays());
        assertEquals(2, new RegularParcel("B", "Київ", sameDay).guaranteedDays());
        assertEquals(Parcel.BASE_FEE, new RegularParcel("B", "Київ", sameDay).deliveryCost(), DELTA);
    }

    @Test
    void polymorphicCollectionIsProcessedThroughBaseType() {
        List<Parcel> parcels = List.of(regular("A", 2.0), express("B", 2.0), regular("C", 1.0));
        CostSummary costs = ParcelStatistics.costs(parcels);
        assertEquals(64.0 + 121.0 + 52.0, costs.totalCost(), DELTA);
        assertEquals(121.0, costs.maxCost(), DELTA);
        assertEquals("B", costs.maxCostId());
    }

    @Test
    void costsOfEmptyListAreZero() {
        assertEquals(new CostSummary(0.0, 0.0, ""), ParcelStatistics.costs(List.of()));
    }

    // ---- enum ----

    @Test
    void deliveryKindHasLabelsAndMapsExpressFlag() {
        assertEquals("експрес", DeliveryKind.EXPRESS.label());
        assertEquals("звичайна", DeliveryKind.REGULAR.label());
        assertSame(DeliveryKind.EXPRESS, DeliveryKind.fromExpressFlag(true));
        assertSame(DeliveryKind.REGULAR, DeliveryKind.fromExpressFlag(false));
        assertEquals(List.of(DeliveryKind.REGULAR, DeliveryKind.EXPRESS), List.of(DeliveryKind.values()));
        assertSame(DeliveryKind.EXPRESS, DeliveryKind.valueOf("EXPRESS"));
    }

    // ---- рівність ----

    @Test
    void equalObjectsHaveSameHashCode() {
        Parcel first = regular("PX-1", 1.0);
        Parcel second = regular("PX-1", 5.0);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void equalObjectsHaveOneSetEntry() {
        Set<Parcel> parcels = new HashSet<>();
        parcels.add(regular("PX-1", 1.0));
        parcels.add(regular("PX-1", 1.0));
        parcels.add(regular("PX-2", 1.0));
        assertEquals(2, parcels.size());
    }

    @Test
    void differentSubtypesWithSameIdAreNotEqual() {
        Parcel r = regular("PX-1", 1.0);
        Parcel e = express("PX-1", 1.0);
        assertNotEquals(r, e);
        assertEquals(2, new HashSet<>(List.of(r, e)).size());
    }

    @Test
    void parcelWorksAsHashMapKey() {
        Map<Parcel, String> notes = new HashMap<>();
        notes.put(express("E-7", 1.0), "крихке");
        assertEquals("крихке", notes.get(express("E-7", 3.0)));
    }

    @Test
    void equalsHandlesNullAndOtherTypes() {
        Parcel parcel = regular("A", 1.0);
        assertNotEquals(null, parcel);
        assertNotEquals("A", parcel);
        assertEquals(parcel, parcel);
    }

    // ---- запечатана ієрархія і switch ----

    @Test
    void sealedSwitchCoversEverySubtype() {
        assertEquals("пріоритетна", ParcelHandling.queueLabel(express("A", 1.0)));
        assertEquals("загальна", ParcelHandling.queueLabel(regular("B", 1.0)));
        assertEquals("загальна, важка", ParcelHandling.queueLabel(regular("C", 12.0)));
        assertEquals("пріоритетна, того ж дня", ParcelHandling.queueLabel(
                new ExpressParcel("D", "Київ", new WeightDelivery(1, 0))));
    }

    @Test
    void sealedHierarchyPermitsOnlyTwoSubtypes() {
        assertTrue(Parcel.class.isSealed());
        assertEquals(2, Parcel.class.getPermittedSubclasses().length);
    }
}
