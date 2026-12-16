package com.rndmodgames.futtoboru.match.ecs.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Set;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.data.GameData;

/** E-02 S3: the per-match context and the anachronism guard on the shipped core table (4.7). */
@Tag("slow") // D111: 8 s, over the 2 s of a per-merge test
class AtmosphereContextTest {

    private static Match match(int type, LocalDateTime when) {
        Match m = new Match();
        m.setMatchType(type);
        m.setMatchDateTime(when);
        return m;
    }

    @Test
    void kindsAreComputedFromTheMatch() {
        LocalDateTime when = LocalDateTime.of(1889, 3, 2, 15, 0);
        assertEquals(Set.of("league"), AtmosphereContext.of(match(Match.LEAGUE_MATCH, when), "g", "england", 10000, 0).eventKinds());
        assertEquals(Set.of("friendly"), AtmosphereContext.of(match(Match.FRIENDLY_MATCH, when), "g", "england", 10000, 0).eventKinds());
        Match cup = match(Match.CUP_MATCH, when);
        cup.setRound(2);
        cup.setAttendance(1000);
        assertEquals(Set.of("cup"), AtmosphereContext.of(cup, "g", "england", 10000, 5).eventKinds());
        cup.setRound(4);
        assertEquals(Set.of("cup", "cup-tie-big"), AtmosphereContext.of(cup, "g", "england", 10000, 5).eventKinds());
        cup.setRound(1);
        cup.setAttendance(8500);
        assertTrue(AtmosphereContext.of(cup, "g", "england", 10000, 5).eventKinds().contains("cup-tie-big"));
    }

    @Test
    void exhibitionAndOccasionAreAddedAndKickOffFollowsTheMatch() {
        Match m = match(Match.FRIENDLY_MATCH, LocalDateTime.of(1889, 12, 2, 19, 30));
        m.setExhibition(new ExhibitionPlan("wells-light", 14, 800));
        AtmosphereContext c = AtmosphereContext.of(m, "gregory", "england", 5000, 0);
        assertEquals(Set.of("friendly", "exhibition"), c.eventKinds());
        assertEquals(LocalTime.of(19, 30), c.kickOff());
        m.setOccasion("gala");
        assertTrue(AtmosphereContext.of(m, "gregory", "england", 5000, 0).eventKinds().contains("gala"));
        assertNull(AtmosphereContext.of(match(Match.FRIENDLY_MATCH, LocalDateTime.of(1889, 3, 2, 15, 0)), "g", "england", 1, 0)
                .exhibition());
    }

    @Test
    void lampsOnlyForAnExhibitionFixtureOnTheShippedTable() {
        AtmosphereEra era = GameData.loadDefault().atmosphere();
        Match m = match(Match.FRIENDLY_MATCH, LocalDateTime.of(1889, 12, 2, 19, 30));
        assertFalse(AtmosphereContext.of(m, "g", "england", 5000, 0).allow(era, "pitch-lamps").allowed());
        m.setExhibition(new ExhibitionPlan("wells-light", 14, 800));
        assertTrue(AtmosphereContext.of(m, "g", "england", 5000, 0).allow(era, "pitch-lamps").allowed());
        assertTrue(AtmosphereContext.of(m, "g", "england", 5000, 0).allow(era, "whitewashed-ball").allowed());
        assertFalse(new AtmosphereContext(null, LocalTime.NOON, "england", Set.of("exhibition"), "g", null, null)
                .allow(era, "pitch-lamps").allowed());
    }

    /** 4.7: the anachronism guard, on the core pack only. */
    @Test
    void noAnachronismsInTheCoreTable() {
        AtmosphereEra era = GameData.loadDefault().atmosphere();
        assertFalse(era.rows().isEmpty());
        Set<String> never = Set.of("goal-toss-paper", "flares-smoke-bombs", "glowing-insects");
        for (AtmosphereEra.Row r : era.rows()) {
            assertFalse(never.contains(r.effect()) && r.active() && r.region().contains("england"),
                    r.id() + " is an anachronism in England");
            if (r.effect().equals("pitch-lamps") || r.effect().equals("lamp-moths")
                    || r.effect().equals("whitewashed-ball")) {
                assertEquals("exhibition", r.event(), r.id() + " must be exhibition only");
            }
            if (r.effect().equals("fireworks-display")) {
                assertTrue("ground-opening".equals(r.event()) || "gala".equals(r.event()), r.id());
            }
            assertTrue(r.to() == null || !r.from().isAfter(r.to()), r.id() + " from after to");
        }
        for (String never1 : never) {
            assertFalse(era.allow(never1, LocalDate.of(1890, 1, 1), "england", Set.of("league", "friendly")).allowed());
        }
    }
}
