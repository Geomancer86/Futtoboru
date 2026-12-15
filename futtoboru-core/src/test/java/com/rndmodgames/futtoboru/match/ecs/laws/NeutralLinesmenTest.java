package com.rndmodgames.futtoboru.match.ecs.laws;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * MATCHREV-06 (REV65-06): neutral linesmen (the era's {@code rules.officialsAppointment} NEUTRAL) lean to no club, so
 * their flags show no home/away lean over many calls; club linesmen (1891 on) still lean to their club.
 */
class NeutralLinesmenTest {

    private static final Adjudicator.Noise OFFSIDE = new Adjudicator.Noise(0.4, 0.03, 0.05, 1.5);

    /** The officials the engine spawns for 1891 laws, neutral or club linesmen. */
    private static OfficialComponent[] spawned(boolean neutral) {
        PhysicsParams p = Laws.params(1891);
        p.laws.officialsNeutral = neutral;
        MatchWorld w = Laws.world(p, 3);
        Entity ball = Laws.ball(w, 0, 0, 45);
        Entity[] crew = Officials.spawn(w, Laws.PITCH, Laws.state(ball).ends());
        OfficialComponent[] o = new OfficialComponent[3];
        for (int i = 0; i < 3; i++) {
            o[i] = crew[i].getComponent(OfficialComponent.class);
        }
        // the referee mid-field, each linesman on his touchline in his own half
        o[0].x = -20;
        o[0].y = 10;
        o[1].x = -25;
        o[1].y = -37;
        o[2].x = 25;
        o[2].y = 37;
        return o;
    }

    /**
     * Over seeded close calls at the away linesman's end (he flags): upheld home appeals minus upheld away appeals of
     * the same evidence with the same draws, so only a lean can tell them apart.
     */
    private static int lean(OfficialComponent[] o, int[] flagLeans) {
        int diff = 0;
        for (int k = 0; k < 2000; k++) {
            double e = ((k % 41) - 20) * 0.01;
            double x = 25;
            double y = 30;
            for (Team t : Team.values()) {
                LawRecord r = new LawRecord();
                boolean given = new Adjudicator(RandomSource.seeded(9000 + k).fork("officials:noise")).judge(o, 3,
                        true, r, t.ordinal(), e, OFFSIDE, x, y, x - e);
                diff += given ? (t == Team.HOME ? 1 : -1) : 0;
                flagLeans[0] += r.flagLeanDecided ? 1 : 0;
            }
        }
        return diff;
    }

    @Test
    void aNeutralCrewShowsNoLeanWhileAClubCrewStillLeans() {
        OfficialComponent[] neutral = spawned(true);
        assertEquals(0, neutral[1].partisanship, 0);
        assertEquals(0, neutral[2].partisanship, 0);
        assertEquals(Team.HOME, neutral[1].clubTeam(), "a neutral linesman keeps his side of the ground");
        int[] neutralFlags = { 0 };
        assertEquals(0, lean(neutral, neutralFlags), "no home/away lean in a neutral crew's calls");
        assertEquals(0, neutralFlags[0], "no flag lean ever decides a neutral crew's call");

        OfficialComponent[] club = spawned(false);
        assertTrue(club[1].partisanship > 0);
        int[] clubFlags = { 0 };
        int clubLean = lean(club, clubFlags);
        assertTrue(clubLean < 0, "the away club's linesman leans against home appeals: " + clubLean);
        assertTrue(clubFlags[0] > 0, "a club linesman's lean decides a close call now and then: " + clubFlags[0]);
    }

    @Test
    void theEraSaysWhenTheLinesmenAreNeutral() {
        EraProfile era = EraProfile.loadDefault();
        assertFalse(new PhysicsParams().withEra(era.at(LocalDate.of(1891, 9, 5)), 1891).laws.officialsNeutral,
                "club linesmen in 1891");
        assertTrue(new PhysicsParams().withEra(era.at(LocalDate.of(1965, 9, 4)), 1965).laws.officialsNeutral,
                "neutral linesmen by 1965");
    }
}
