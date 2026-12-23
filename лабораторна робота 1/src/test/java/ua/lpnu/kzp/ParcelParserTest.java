package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ParcelParserTest {

    @Test
    void validLineIsParsedAndNormalized() {
        String[] fields = ParcelParser.parseLine(" PX-1 ; 2.50 ;Львів; 3 ;TRUE");
        assertArrayEquals(new String[] {"PX-1", "2.5", "Львів", "3", "true"}, fields);
    }

    @Test
    void ukrainianTextIsKeptUnchanged() {
        String[] fields = ParcelParser.parseLine("ПОС-їжак;1.0;Івано-Франківськ;0;false");
        assertEquals("ПОС-їжак", fields[ParcelParser.ID]);
        assertEquals("Івано-Франківськ", fields[ParcelParser.CITY]);
    }

    @Test
    void blankLineIsRejected() {
        IllegalArgumentException error =
                assertThrows(IllegalArgumentException.class, () -> ParcelParser.parseLine("   "));
        assertEquals("порожній рядок", error.getMessage());
    }

    @Test
    void wrongFieldCountIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2.5;Львів;3"));
        assertTrue(error.getMessage().contains("очікується 5 полів"));
    }

    @Test
    void emptyLastFieldIsCountedAsField() {
        // split(";", -1) має повернути 5 полів, тому помилка – саме порожнє поле, а не кількість.
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2.5;Львів;3;"));
        assertTrue(error.getMessage().contains("порожнє поле"));
    }

    @Test
    void emptyRequiredTextIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2.5;;3;true"));
        assertTrue(error.getMessage().contains("місто"));
    }

    @Test
    void nonNumericValuesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;abc;Львів;3;true"));
        assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2.5;Львів;три;true"));
        assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;NaN;Львів;3;true"));
    }

    @Test
    void commaAsDecimalSeparatorIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2,5;Львів;3;true"));
    }

    @Test
    void negativeValuesAreRejected() {
        IllegalArgumentException weight = assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;-2.5;Львів;3;true"));
        assertTrue(weight.getMessage().contains("від'ємним"));
        IllegalArgumentException days = assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2.5;Львів;-3;true"));
        assertTrue(days.getMessage().contains("від'ємним"));
    }

    @Test
    void zeroWeightIsRejectedButZeroDaysIsAllowed() {
        assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;0;Львів;3;true"));
        assertEquals("0", ParcelParser.parseLine("PX-1;1;Львів;0;true")[ParcelParser.DAYS]);
    }

    @Test
    void invalidBooleanIsRejected() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ParcelParser.parseLine("PX-1;2.5;Львів;3;так"));
        assertTrue(error.getMessage().contains("true або false"));
    }

    @Test
    void parseKeepsGoodLinesAndReportsBadOnesWithLineNumbers() {
        List<String> lines = List.of(
                "﻿PX-1;2.5;Львів;3;true",
                "",
                "PX-2;x;Київ;1;false",
                "PX-3;1.5;Київ;1;false");
        ParseResult result = ParcelParser.parse(lines);

        assertEquals(2, result.records().size());
        assertEquals("PX-1", result.records().get(0)[ParcelParser.ID]);
        assertEquals(List.of(
                "Рядок 2: порожній рядок",
                "Рядок 3: поле вага (weightKg) має бути числом із крапкою, отримано \"x\""),
                result.errors());
    }
}
