package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/*
 * Тести ЛР 2. Parcel став абстрактним, тому замість new Parcel(...) використовується фабрика
 * Parcel.create(...) з тими самими параметрами; усі перевірки збережено.
 */
/** Тести спільних правил {@link Parcel}, фабрик, record {@link WeightDelivery} і будівника. */
class ParcelTest {

    // ---- конструктор ----

    @Test
    void constructorAcceptsValidValues() {
        // Arrange + Act
        Parcel parcel = Parcel.create("PX-1", 2.5, "Львів", 3, true);
        // Assert
        assertEquals("PX-1", parcel.getId());
        assertEquals("Львів", parcel.getCity());
        assertEquals(2.5, parcel.getWeightKg());
        assertEquals(3, parcel.getDeliveryDays());
        assertTrue(parcel.isExpress());
    }

    @Test
    void constructorStripsSpacesAroundText() {
        Parcel parcel = Parcel.create("  PX-1 ", 1, " Київ ", 1, false);
        assertEquals("PX-1", parcel.getId());
        assertEquals("Київ", parcel.getCity());
    }

    @Test
    void constructorRejectsNullValues() {
        assertThrows(NullPointerException.class, () -> Parcel.create(null, 1, "Київ", 1, false));
        assertThrows(NullPointerException.class, () -> Parcel.create("PX-1", 1, null, 1, false));
        assertThrows(NullPointerException.class, () -> Parcel.create("PX-1", "Київ", null, false));
    }

    @Test
    void constructorRejectsBlankText() {
        IllegalArgumentException id = assertThrows(IllegalArgumentException.class,
                () -> Parcel.create("   ", 1, "Київ", 1, false));
        assertTrue(id.getMessage().contains("id"));
        IllegalArgumentException city = assertThrows(IllegalArgumentException.class,
                () -> Parcel.create("PX-1", 1, "", 1, false));
        assertTrue(city.getMessage().contains("місто"));
    }

    @Test
    void constructorRejectsInvalidNumbers() {
        assertThrows(IllegalArgumentException.class, () -> Parcel.create("PX-1", 0, "Київ", 1, false));
        assertThrows(IllegalArgumentException.class, () -> Parcel.create("PX-1", -1, "Київ", 1, false));
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.create("PX-1", Double.NaN, "Київ", 1, false));
        assertThrows(IllegalArgumentException.class, () -> Parcel.create("PX-1", 1, "Київ", -1, false));
    }

    @Test
    void constructorAcceptsBoundaryValues() {
        // Найменша додатна вага і нульовий термін (доставлення того ж дня).
        Parcel parcel = Parcel.create("PX-1", Double.MIN_VALUE, "Київ", 0, false);
        assertEquals(0, parcel.getDeliveryDays());
        assertTrue(parcel.getWeightKg() > 0);
    }

    // ---- fromCsv ----

    @Test
    void fromCsvCreatesEqualStateAsConstructor() {
        Parcel parsed = Parcel.fromCsv("PX-9;4.75;Одеса;2;true");
        Parcel built = Parcel.create("PX-9", 4.75, "Одеса", 2, true);
        assertEquals(built.toString(), parsed.toString());
        assertEquals(built.getWeightDelivery(), parsed.getWeightDelivery());
    }

    @Test
    void fromCsvRejectsWrongFieldCount() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;true;зайве"));
        // ЛР 4: допускається і 7-польовий формат, тому повідомлення називає обидва варіанти.
        assertEquals("очікується 5 полів (або 7 з габаритами й статусом), отримано 6", error.getMessage());
    }

    @Test
    void fromCsvRejectsWrongNumber() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;важка;Львів;3;true"));
        assertTrue(error.getMessage().contains("числом із крапкою"));
    }

    @Test
    void fromCsvRejectsInvariantViolation() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;0.0;Львів;3;true"));
        assertTrue(error.getMessage().contains("більшим за нуль"));
    }

    @Test
    void fromCsvRejectsNullLine() {
        assertThrows(IllegalArgumentException.class, () -> Parcel.fromCsv(null));
    }

    @Test
    void invalidLineIsNotAddedToResult() {
        ParseResult result = ParcelParser.parse(List.of("A;1;Київ;1;false", "B;-5;Київ;1;false"));
        assertEquals(1, result.records().size());
        assertEquals(1.0, ParcelStatistics.compute(result.records()).averageWeight(), 0.0001);
    }

    @Test
    void parseResultListsAreUnmodifiable() {
        ParseResult result = ParcelParser.parse(List.of("A;1;Київ;1;false"));
        assertThrows(UnsupportedOperationException.class, () -> result.records().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.errors().add("x"));
    }

    // ---- toString ----

    @Test
    void toStringUsesDotRegardlessOfLocale() {
        Parcel parcel = Parcel.create("PX-1", 2.5, "Львів", 3, true);
        assertEquals("PX-1: Львів, 2.50 кг, 3 дн., експрес", parcel.toString());
        assertEquals("PX-2: Київ, 0.80 кг, 1 дн., звичайна",
                Parcel.create("PX-2", 0.8, "Київ", 1, false).toString());
    }

    // ---- record WeightDelivery ----

    @Test
    void recordProvidesAccessorsAndValueEquality() {
        WeightDelivery first = new WeightDelivery(2.5, 3);
        WeightDelivery second = new WeightDelivery(2.5, 3);
        assertEquals(2.5, first.weightKg());
        assertEquals(3, first.deliveryDays());
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, new WeightDelivery(2.5, 4));
    }

    @Test
    void recordRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new WeightDelivery(0, 1));
        assertThrows(IllegalArgumentException.class, () -> new WeightDelivery(1, -1));
        assertThrows(IllegalArgumentException.class,
                () -> new WeightDelivery(Double.POSITIVE_INFINITY, 1));
    }

    @Test
    void recordToStringUsesRootLocale() {
        assertEquals("2.50 кг / 3 дн.", new WeightDelivery(2.5, 3).toString());
    }

    @Test
    void summaryRecordComparesByValue() {
        ParcelSummary first = new ParcelSummary(1, 2.0, 3, "A", 0);
        assertEquals(first, new ParcelSummary(1, 2.0, 3, "A", 0));
        assertEquals("A", first.maxDaysId());
    }

    // ---- будівник (завдання із зірочкою) ----

    @Test
    void builderCreatesParcel() {
        Parcel parcel = Parcel.builder()
                .id("PX-7").city("Рівне").weightKg(1.5).deliveryDays(2).express(false)
                .build();
        assertEquals("PX-7: Рівне, 1.50 кг, 2 дн., звичайна", parcel.toString());
        assertFalse(parcel.isExpress());
    }

    @Test
    void builderDoesNotBypassValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.builder().id("PX-7").city("Рівне").weightKg(-1).build());
        assertThrows(NullPointerException.class,
                () -> Parcel.builder().city("Рівне").weightKg(1).build());
    }
}
