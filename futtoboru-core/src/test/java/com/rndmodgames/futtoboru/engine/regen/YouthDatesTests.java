package com.rndmodgames.futtoboru.engine.regen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Boy;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.RegenProfile;
import com.rndmodgames.futtoboru.data.recruitment.PoolRegion;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** RG-19: the youth dates switch: the era gate per region and year, sourced-only mode, the save and the boy's note. */
class YouthDatesTests extends BaseTest {

    private static RegenProfile template(int i) {
        RegenProfile r = new RegenProfile();
        r.setId("A:old-" + i);
        r.setSource(RegenProfile.RECORD);
        r.setLabel("Template " + i);
        r.setCountry("england");
        r.setBirthArea("lancashire");
        r.setEra(1880);
        r.setPosition(Position.RIGHT_WING.name());
        TreeMap<String, Double> shape = new TreeMap<>();
        String[] attrs = RegenProfiles.SHAPE_ATTRIBUTES;
        for (int k = 0; k < attrs.length; k++) {
            shape.put(attrs[k], (double) ((k * 7) % 11 - 5));
        }
        shape.put("speed", 6.0);
        r.setShape(shape);
        r.setPeakR(0.8);
        r.setPeakAge(26);
        r.setTemperament(80.0);
        r.setConstitution(20.0);
        r.setFame(50);
        r.setPersonDataId("old-" + i);
        return r;
    }

    private static SaveGame game() {
        SaveGame g = new SaveGame();
        List<RegenProfile> pool = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            pool.add(template(i));
        }
        g.setRegenProfiles(pool);
        return g;
    }

    private static PoolRegion region(String id, int size) {
        return new PoolRegion(id, 1L, id, "england", "england-other", List.of(), List.of(), size, 1, List.of(),
                List.of(), List.of(), new TreeMap<>(), new PoolRegion.Upbringing("x", new TreeMap<>(), 0.0), List.of());
    }

    private static int intake(SaveGame g, int year, List<PoolRegion> regions, List<Club> clubs) {
        for (RegenProfile r : g.getRegenProfiles()) {
            r.setLastRegenSeason(null);
        }
        return YouthIntake.intake(g, LocalDateTime.of(year, 5, 1, 0, 0), RandomSource.seeded(5L), regions, clubs,
                new Regens.Door(g.getRegenProfiles(), new HashSet<>(), WorldMode.DEFAULT), YouthIntake.entries(),
                YouthIntake.sourcedOnly(g));
    }

    @Test
    void placeholderDatesAreOnByDefaultAndOlderSavesReadTheDefault() {
        SaveGame g = game();
        assertFalse(YouthIntake.sourcedOnly(g));
        assertFalse(YouthIntake.sourcedOnly(null));
        assertFalse(WorldOptions.nonDefault(g).containsKey(WorldOptions.YOUTH_DATES), "the default leaves no mark");
        WorldOptions.recordYouthDates(g, false);
        assertFalse(g.getWorld().containsKey(WorldOptions.YOUTH_DATES));
        var e = YouthIntake.entries();
        assertTrue(YouthIntake.open(e, "sheffield", 1889, YouthIntake.sourcedOnly(g)));
        assertTrue(YouthIntake.open(e, "london", 1892, YouthIntake.sourcedOnly(g)));
        assertFalse(YouthIntake.open(e, "liverpool", 1903, false));
        assertTrue(YouthIntake.open(e, "liverpool", 1904, YouthIntake.sourcedOnly(g)), "elsewhere 1904 on by default");
    }

    @Test
    void sourcedOnlyOpensOnlySheffieldAndLondon() {
        SaveGame g = game();
        WorldOptions.recordYouthDates(g, true);
        assertTrue(YouthIntake.sourcedOnly(g));
        assertEquals("sourced", WorldOptions.nonDefault(g).get(WorldOptions.YOUTH_DATES));
        var e = YouthIntake.entries();
        assertTrue(YouthIntake.openIn(g, region("sheffield", 10), 1900));
        assertTrue(YouthIntake.openIn(g, region("london", 10), 1900));
        assertFalse(YouthIntake.openIn(g, region("liverpool", 10), 1950));
        assertFalse(YouthIntake.open(e, "liverpool", 1950, true));
        List<PoolRegion> regions = List.of(region("sheffield", 300), region("liverpool", 300));
        assertTrue(intake(g, 1950, regions, List.of()) > 0);
        for (Boy b : g.getBoys()) {
            assertFalse(b.isPlaceholderDate(), "a sourced region's boy is not marked");
        }
        SaveGame on = game();
        intake(on, 1950, List.of(region("liverpool", 300)), List.of());
        assertFalse(on.getBoys().isEmpty(), "with placeholder dates the elsewhere region notes boys");
        for (Boy b : on.getBoys()) {
            assertTrue(b.isPlaceholderDate(), "a placeholder-date boy says so");
        }
        SaveGame off = game();
        WorldOptions.recordYouthDates(off, true);
        assertEquals(0, intake(off, 1950, List.of(region("liverpool", 300)), List.of()));
    }

    @Test
    void aiClubsInAPlaceholderRegionGetNoListInSourcedOnlyMode() {
        PoolRegion any = null;
        for (PoolRegion r : DatabaseLoader.getInstance().getRecruitmentData().getPools().values()) {
            if (!r.clubs().isEmpty() && !"sheffield".equals(r.dataId()) && !"london".equals(r.dataId())) {
                any = r;
                break;
            }
        }
        assertNotNull(any);
        List<Club> clubs = new ArrayList<>();
        for (int i = 0; i < Math.min(3, any.clubs().size()); i++) {
            Club c = new Club();
            c.setId(9100L + i);
            c.setDataId(any.clubs().get(i));
            clubs.add(c);
        }
        SaveGame on = game();
        assertEquals(clubs.size(), intake(on, 1930, List.of(), clubs));
        for (Boy b : on.getBoys()) {
            assertTrue(b.isPlaceholderDate());
        }
        SaveGame sourced = game();
        WorldOptions.recordYouthDates(sourced, true);
        assertEquals(0, intake(sourced, 1930, List.of(), clubs), "no placeholder region, no AI lists");
    }

    @Test
    void theOptionSurvivesASaveRoundTrip() {
        SaveGame g = game();
        WorldOptions.recordYouthDates(g, true);
        LoadResult back = SaveCodec.decode(SaveCodec.encode(g, "RG-19", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertTrue(back.isLoaded(), back.toString());
        assertTrue(YouthIntake.sourcedOnly(back.getGame()));
        SaveGame plain = game();
        LoadResult back2 = SaveCodec.decode(SaveCodec.encode(plain, "RG-19", LocalDateTime.of(2000, 1, 1, 0, 0)));
        assertFalse(YouthIntake.sourcedOnly(back2.getGame()), "an older save reads the default");
    }
}
