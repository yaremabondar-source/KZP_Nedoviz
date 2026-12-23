package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/*
 * Тести ЛР 1, перенесені на модель ЛР 2. Розбір одного рядка переїхав у Parcel.fromCsv,
 * тому замість ParcelParser.parseLine викликається фабричний метод, а замість порівняння
 * масиву String[] перевіряються методи читання об'єкта. Усі перевірки збережено.
 */
class ParcelParserTest {

    @Test
    void validLineIsParsedAndNormalized() {
        Parcel parcel = Parcel.fromCsv(" PX-1 ; 2.50 ;Львів; 3 ;TRUE");
        assertEquals("PX-1", parcel.getId());
        assertEquals(2.5, parcel.getWeightKg());
        assertEquals("Львів", parcel.getCity());
        assertEquals(3, parcel.getDeliveryDays());
        assertTrue(parcel.isExpress());
    }

    @Test
    void ukrainianTextIsKeptUnchanged() {
        Parcel parcel = Parcel.fromCsv("ПОС-їжак;1.0;Івано-Франківськ;0;false");
        assertEquals("ПОС-їжак", parcel.getId());
        assertEquals("Івано-Франківськ", parcel.getCity());
    }

    @Test
    void blankLineIsRejected() {
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> Parcel.fromCsv("   "));
        assertEquals("порожній рядок", error.getMessage());
    }

    @Test
    void wrongFieldCountIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3"));
        assertTrue(error.getMessage().contains("очікується 5 полів"));
    }

    @Test
    void emptyLastFieldIsCountedAsField() {
        // split(";", -1) має повернути 5 полів, тому помилка – саме порожнє поле, а не кількість.
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;"));
        assertTrue(error.getMessage().contains("порожнє поле"));
    }

    @Test
    void emptyRequiredTextIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;;3;true"));
        assertTrue(error.getMessage().contains("місто"));
    }

    @Test
    void nonNumericValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;abc;Львів;3;true"));
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;три;true"));
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;NaN;Львів;3;true"));
    }

    @Test
    void commaAsDecimalSeparatorIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2,5;Львів;3;true"));
    }

    @Test
    void negativeValuesAreRejected() {
        IllegalArgumentException weight = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;-2.5;Львів;3;true"));
        assertTrue(weight.getMessage().contains("від'ємним"));
        IllegalArgumentException days = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;-3;true"));
        assertTrue(days.getMessage().contains("від'ємним"));
    }

    @Test
    void zeroWeightIsRejectedButZeroDaysIsAllowed() {
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;0;Львів;3;true"));
        assertEquals(0, Parcel.fromCsv("PX-1;1;Львів;0;true").getDeliveryDays());
    }

    @Test
    void invalidBooleanIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;так"));
        assertTrue(error.getMessage().contains("true або false"));
    }

    @Test
    void parseKeepsGoodLinesAndReportsBadOnesWithLineNumbers() {
        List<String> lines = List.of(
                "\uFEFFPX-1;2.5;Львів;3;true",
                "",
                "PX-2;x;Київ;1;false",
                "PX-3;1.5;Київ;1;false");
        ParseResult result = ParcelParser.parse(lines);

        assertEquals(2, result.records().size());
        assertEquals("PX-1", result.records().get(0).getId());
        assertEquals(List.of(
                "Рядок 2: порожній рядок",
                "Рядок 3: поле вага (weightKg) має бути числом із крапкою, отримано \"x\""),
                result.errors());
    }
}
