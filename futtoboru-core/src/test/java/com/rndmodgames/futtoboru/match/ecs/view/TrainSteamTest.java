package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.system.data.GameData;

/** VIEW-STEAM: the train plume at a ground beside a railway; ground flag, era row, pure timing, wind drift. */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class TrainSteamTest {

    private static final String CREWE = "alexandra-recreation-ground";
    private static final AtmosphereEra ERA = GameData.loadDefault().atmosphere();
    private static final LocalDateTime SEPT = LocalDateTime.of(1888, 9, 8, 15, 30);

    private static ViewFrame frame(String ground, LocalDateTime when) {
        MatchViewer v = VfxParticlesTest.viewer(VfxParticlesTest.world(Surface.DRY, 0.0), when, 5L);
        v.setAtmosphere(new AtmosphereContext(when.toLocalDate(), LocalTime.of(15, 30), "england", Set.of("league"),
                ground, null, null), ERA);
        return v.view();
    }

    /** First match-clock second (step 1 s) from 0 with any puff. */
    private static double firstPlumeAt(long seed) {
        for (double t = 0; t < 7200; t++) {
            if (!TrainSteam.plume(seed, t, 0).isEmpty()) {
                return t;
            }
        }
        throw new AssertionError("no train in two hours for seed " + seed);
    }

    @Test
    void creweIsFlaggedAndOtherGroundsAreNot() {
        assertTrue(GroundRailways.shared().beside(CREWE));
        assertEquals("sourced", GroundRailways.shared().status(CREWE));
        assertFalse(GroundRailways.shared().beside("charterhouse-school-grounds"));
        assertFalse(GroundRailways.shared().beside(null));
    }

    @Test
    void badFlagFilesAreRefused() {
        Set<String> known = Set.of(CREWE);
        assertThrows(IllegalArgumentException.class, () -> GroundRailways.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"nowhere\",\"status\":\"sourced\"}]}", known));
        assertThrows(IllegalArgumentException.class, () -> GroundRailways.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"" + CREWE + "\",\"status\":\"maybe\"}]}", known));
    }

    @Test
    void noPlumeWithoutTheGroundFlag() {
        assertTrue(TrainSteam.active(frame(CREWE, SEPT)));
        assertFalse(TrainSteam.active(frame("charterhouse-school-grounds", SEPT)), "unflagged ground");
        assertFalse(TrainSteam.active(frame(null, SEPT)), "no ground");
    }

    @Test
    void theEraRowGatesIt() {
        assertFalse(TrainSteam.active(frame(CREWE, LocalDateTime.of(1888, 2, 4, 15, 30))), "before the row starts");
        ViewFrame none = frame(CREWE, SEPT);
        none.setAtmosphere(null, ERA);
        assertFalse(TrainSteam.active(none), "no context: default deny");
        none.setAtmosphere(AtmosphereContext.plain(LocalDate.of(1888, 9, 8), LocalTime.of(15, 30), "england"), AtmosphereEra.EMPTY);
        assertFalse(TrainSteam.active(none), "empty era table");
    }

    @Test
    void timingIsPureAndTrainsComeNowAndThen() {
        for (double t : new double[] { 0, 311.5, 1200, 2700, 5400 }) {
            assertEquals(TrainSteam.plume(7L, t, 1.5), TrainSteam.plume(7L, t, 1.5), "same minute, same plume");
        }
        double first = firstPlumeAt(7L);
        assertTrue(TrainSteam.plume(7L, first, 0).size() >= 1);
        int quiet = 0;
        for (double t = 0; t < 5400; t += 10) {
            if (TrainSteam.plume(7L, t, 0).isEmpty()) {
                quiet++;
            }
        }
        assertTrue(quiet > 150 && quiet < 540, "a plume now and then, not always: quiet samples " + quiet);
        assertFalse(TrainSteam.plume(7L, -5, 0).size() > 0);
    }

    @Test
    void anotherSeedHasAnotherTimetable() {
        assertTrue(firstPlumeAt(7L) != firstPlumeAt(8L) || firstPlumeAt(7L) != firstPlumeAt(9L));
    }

    @Test
    void theDriftFollowsTheWind() {
        double t = firstPlumeAt(7L) + 12;
        List<TrainSteam.Puff> calm = TrainSteam.plume(7L, t, TrainSteam.windPx(0));
        List<TrainSteam.Puff> east = TrainSteam.plume(7L, t, TrainSteam.windPx(4));
        List<TrainSteam.Puff> west = TrainSteam.plume(7L, t, TrainSteam.windPx(-4));
        assertEquals(calm.size(), east.size());
        for (int i = 0; i < calm.size(); i++) {
            assertEquals(0, calm.get(i).dx(), 1e-9);
            assertTrue(east.get(i).dx() > 0, "downwind to +x");
            assertTrue(west.get(i).dx() < 0, "downwind to -x");
            assertEquals(east.get(i).dx(), -west.get(i).dx(), 1e-9);
            assertEquals(calm.get(i).along(), east.get(i).along(), 1e-12, "the wind moves the plume, not the train");
        }
        assertEquals(0, TrainSteam.windPx(Double.NaN), "no wind reading is calm");
        // an older puff has drifted further
        TrainSteam.Puff a = east.get(0);
        TrainSteam.Puff b = east.get(east.size() - 1);
        assertTrue(Math.abs(a.dx()) >= Math.abs(b.dx()));
    }

    @Test
    void steamIsWhiterThanCoalSmokeAndPuffsFade() {
        assertTrue(brightness(TrainSteam.STEAM_RGB) > brightness(TrainSteam.COAL_RGB) + 60);
        boolean steam = false;
        boolean coal = false;
        for (double t = 0; t < 7200; t += 3) {
            for (TrainSteam.Puff p : TrainSteam.plume(7L, t, 0)) {
                steam |= p.steam();
                coal |= !p.steam();
                assertTrue(p.alpha() >= 0 && p.alpha() <= 1 && p.along() >= 0 && p.along() < 1);
            }
        }
        assertTrue(steam && coal, "both kinds appear over a match");
    }

    private static int brightness(int rgb) {
        return ((rgb >> 16 & 0xFF) + (rgb >> 8 & 0xFF) + (rgb & 0xFF)) / 3;
    }

    @Test
    void everyFlaggedGroundIsARealPackGround() {
        Set<String> real = GroundRailways.packGroundIds();
        assertTrue(GroundRailways.shared().groundIds().size() >= 8, "the flag file loaded");
        for (String id : GroundRailways.shared().groundIds()) {
            assertTrue(real.contains(id), "not a ground of any pack: " + id);
            assertTrue(GroundRailways.shared().status(id).equals("sourced")
                    || GroundRailways.shared().status(id).equals("placeholder"), id);
        }
        assertEquals("sourced", GroundRailways.shared().status("hyde-road"));
        assertEquals("placeholder", GroundRailways.shared().status("victoria-ground"));
    }

    @Test
    void fromAndToGateTheFlag() {
        GroundRailways r = GroundRailways.parse("{\"schemaVersion\":1,\"grounds\":["
                + "{\"ground\":\"a\",\"status\":\"sourced\",\"from\":1890,\"to\":1900},"
                + "{\"ground\":\"b\",\"status\":\"placeholder\"}]}", Set.of("a", "b"));
        assertFalse(r.beside("a", LocalDate.of(1889, 12, 31)), "before the line");
        assertTrue(r.beside("a", LocalDate.of(1890, 1, 1)));
        assertTrue(r.beside("a", LocalDate.of(1900, 12, 31)));
        assertFalse(r.beside("a", LocalDate.of(1901, 1, 1)), "after the ground or line");
        assertTrue(r.beside("b", LocalDate.of(1850, 1, 1)), "undated is always");
        assertTrue(r.beside("a", null), "no day: any");
        assertThrows(IllegalArgumentException.class, () -> GroundRailways.parse(
                "{\"schemaVersion\":1,\"grounds\":[{\"ground\":\"a\",\"status\":\"sourced\",\"from\":1900,\"to\":1890}]}",
                Set.of("a")));
    }

    @Test
    void noPlumeOutsideTheGroundsYears() {
        assertTrue(TrainSteam.active(frame("hyde-road", LocalDateTime.of(1894, 9, 8, 15, 30))));
        assertFalse(TrainSteam.active(frame("hyde-road", LocalDateTime.of(1893, 9, 9, 15, 30))), "before from");
    }
}
