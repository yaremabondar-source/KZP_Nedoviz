package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Тести розширеного формату ЛР 4: габарити, стан і сумісність зі старим форматом. */
class FormatV2Test {

    @Test
    void sevenFieldLineIsParsed() {
        Parcel parcel = Parcel.fromCsv("PX-1;2.5;Львів;3;true; 40x30x20 ; in_transit ");
        assertEquals(new Dimensions(40, 30, 20), parcel.getDimensions());
        assertSame(ParcelStatus.IN_TRANSIT, parcel.getStatus());
        assertSame(DeliveryKind.EXPRESS, parcel.getKind());
    }

    @Test
    void fiveFieldLineGetsDefaults() {
        Parcel parcel = Parcel.fromCsv("PX-1;2.5;Львів;3;false");
        assertEquals(Dimensions.STANDARD_BOX, parcel.getDimensions());
        assertSame(ParcelStatus.ACCEPTED, parcel.getStatus());
    }

    @Test
    void emptyDimensionsOrStatusAreRejected() {
        IllegalArgumentException dims = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;true;;IN_TRANSIT"));
        assertTrue(dims.getMessage().contains("габарити"));
        IllegalArgumentException status = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;true;30x20x10;"));
        assertTrue(status.getMessage().contains("статус"));
    }

    @Test
    void invalidDimensionsAndStatusAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;true;30x20;IN_TRANSIT"));
        IllegalArgumentException status = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("PX-1;2.5;Львів;3;true;30x20x10;LOST"));
        assertTrue(status.getMessage().contains("ACCEPTED, IN_TRANSIT, DELIVERED"));
    }

    @Test
    void dimensionsParseAndPrintBack() {
        Dimensions dimensions = Dimensions.parse("30х20х10");
        assertEquals("30x20x10", dimensions.toString());
        assertEquals(6000, dimensions.volumeCm3());
        assertThrows(IllegalArgumentException.class, () -> Dimensions.parse("30x0x10"));
        assertThrows(IllegalArgumentException.class, () -> new Dimensions(-1, 2, 3));
    }

    @Test
    void statusLabelsAndParsing() {
        assertEquals("у дорозі", ParcelStatus.IN_TRANSIT.label());
        assertSame(ParcelStatus.DELIVERED, ParcelStatus.parse("delivered"));
        assertThrows(IllegalArgumentException.class, () -> ParcelStatus.parse(null));
    }

    @Test
    void builderAndConstructorsAcceptNewFields() {
        Parcel built = Parcel.builder().id("B").city("Київ").weightKg(1).express(true)
                .dimensions(new Dimensions(10, 10, 10)).status(ParcelStatus.DELIVERED).build();
        assertSame(ParcelStatus.DELIVERED, built.getStatus());
        Parcel regular = new RegularParcel("R", "Київ", new WeightDelivery(1, 1));
        assertSame(Parcel.DEFAULT_STATUS, regular.getStatus());
        assertThrows(NullPointerException.class, () -> new ExpressParcel("E", "Київ",
                new WeightDelivery(1, 1), null, ParcelStatus.ACCEPTED));
    }
}
