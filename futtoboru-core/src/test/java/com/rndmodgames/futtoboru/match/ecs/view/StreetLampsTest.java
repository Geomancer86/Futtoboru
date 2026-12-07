package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

/** VIEW-LAMPS-ERA: the street lamp look by date, and a ground with and without lamp points. */
class StreetLampsTest {

    private static StreetLamps.Look at(int year) {
        return StreetLamps.shared().at(LocalDate.of(year, 11, 1));
    }

    private static int red(int rgb) {
        return rgb >> 16 & 0xFF;
    }

    private static int blue(int rgb) {
        return rgb & 0xFF;
    }

    @Test
    void gasIn1888IsSoftWarmYellowAndDim() {
        StreetLamps.Look l = at(1888);
        assertEquals(StreetLamps.Kind.GAS, l.kind());
        assertTrue(red(l.rgb()) > 0xE0 && blue(l.rgb()) < 0x90, "warm yellow");
        assertTrue(l.brightness() < at(1950).brightness(), "dimmer than electric");
    }

    @Test
    void electricIsWhiterFrom1925To1950() {
        for (int y : new int[] { 1925, 1950 }) {
            StreetLamps.Look l = at(y);
            assertEquals(StreetLamps.Kind.ELECTRIC, l.kind(), "year " + y);
            assertTrue(blue(l.rgb()) > blue(at(1888).rgb()), "whiter than gas");
        }
    }

    @Test
    void sodiumIsOrangeIn1965() {
        StreetLamps.Look l = at(1965);
        assertEquals(StreetLamps.Kind.SODIUM, l.kind());
        assertTrue(red(l.rgb()) > 0xE0 && (l.rgb() >> 8 & 0xFF) < 0xB0 && blue(l.rgb()) < 0x50, "orange");
    }

    @Test
    void noDateIsGasAndTheLookIsPure() {
        assertEquals(StreetLamps.GAS, StreetLamps.shared().at(null));
        assertEquals(StreetLamps.GAS, SkylineLamps.look(null));
        assertEquals(at(1965), SkylineLamps.look(LocalDateTime.of(1965, 12, 3, 15, 0)));
        assertEquals(StreetLamps.GAS, StreetLamps.GAS_ONLY.at(LocalDate.of(1965, 1, 1)));
    }

    @Test
    void aDayBeforeTheFirstRowIsGasAndAfterTheLastKeepsTheLast() {
        assertEquals(StreetLamps.Kind.GAS, StreetLamps.shared().at(LocalDate.of(1850, 1, 1)).kind());
        assertEquals(StreetLamps.Kind.SODIUM, StreetLamps.shared().at(LocalDate.of(2100, 1, 1)).kind());
    }

    @Test
    void badRowsAreRefused() {
        String ok = "{\"id\":\"a\",\"kind\":\"gas\",\"from\":1888,\"to\":1900,\"rgb\":\"FFD070\",\"brightness\":0.5}";
        assertEquals(1, StreetLamps.parse(List.of("{\"rows\":[" + ok + "]}")).rows().size());
        assertThrows(IllegalArgumentException.class, () -> StreetLamps.parse(List.of(
                "{\"rows\":[" + ok.replace("gas", "candle") + "]}")));
        assertThrows(IllegalArgumentException.class, () -> StreetLamps.parse(List.of(
                "{\"rows\":[" + ok.replace("FFD070", "orange") + "]}")));
        assertThrows(IllegalArgumentException.class, () -> StreetLamps.parse(List.of(
                "{\"rows\":[" + ok.replace("0.5", "0") + "]}")));
        String second = ok.replace("\"a\"", "\"b\"").replace("1888", "1899").replace("1900", "1950");
        assertThrows(IllegalArgumentException.class, () -> StreetLamps.parse(List.of(
                "{\"rows\":[" + ok + "," + second + "]}")));
    }

    @Test
    void aGroundWithLampPointsUsesThemAndOneWithoutKeepsTheGeneratedLayout() {
        GroundLamps lamps = GroundLamps.parse("{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"g-one\","
                + "\"lamps\":[[0.25,6],[0.75,9]]}]}", Set.of("g-one", "g-two"));
        GroundLamps.Points own = lamps.points("g-one");
        assertNotNull(own);
        assertNull(lamps.points("g-two"), "no entry: generated lamps");
        assertNull(lamps.points(null));
        int w = SkylineArt.WIDTH;
        assertEquals(2, own.size());
        assertEquals(w / 4, SkylineLamps.column(0, w, own));
        assertEquals(3 * w / 4, SkylineLamps.column(1, w, own));
        assertEquals(9, SkylineLamps.height(1, own));
        assertEquals(SkylineLamps.column(5, w), SkylineLamps.column(5, w, null));
        assertEquals(SkylineLamps.height(5), SkylineLamps.height(5, null));
    }

    @Test
    void badGroundLampFilesAreRefused() {
        Set<String> known = Set.of("g-one");
        assertThrows(IllegalArgumentException.class, () -> GroundLamps.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"nope\",\"lamps\":[[0.5,6]]}]}", known));
        assertThrows(IllegalArgumentException.class, () -> GroundLamps.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"g-one\",\"lamps\":[]}]}", known));
        assertThrows(IllegalArgumentException.class, () -> GroundLamps.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"g-one\",\"lamps\":[[1.5,6]]}]}", known));
        assertThrows(IllegalArgumentException.class, () -> GroundLamps.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"g-one\",\"lamps\":[[0.5,99]]}]}", known));
    }

    @Test
    void theShippedGroundLampFileLoads() {
        assertNotNull(GroundLamps.shared());
        for (String id : GroundLamps.shared().groundIds()) {
            assertNotNull(GroundLamps.shared().points(id));
        }
    }
}
