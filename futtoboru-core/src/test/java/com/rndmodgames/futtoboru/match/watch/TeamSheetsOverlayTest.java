package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.tables.player.PlayerDetailData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/** MATCH-UX-4: the live team sheets: a row a man for both sides, the condition falls as the match runs, a mark is a word and stars. */
@Tag("slow") // D111: 2.8 s, over the 2 s of a per-merge test
class TeamSheetsOverlayTest {

    private static final TeamSheetsOverlay.Source PLAIN = new TeamSheetsOverlay.Source() {
        @Override
        public boolean present(boolean home, int slot) {
            return slot < 10 || home; // the away side names ten men
        }

        @Override
        public String name(boolean home, int slot) {
            return (home ? "H" : "A") + slot;
        }

        @Override
        public String place(boolean home, int slot) {
            return "position_abbr_goalkeeper";
        }

        @Override
        public double condition(boolean home, int slot) {
            return 1.0 - slot / 20.0;
        }

        @Override
        public double mark(boolean home, int slot) {
            return slot == 9 ? 8.0 : 6.0;
        }

        @Override
        public String substitute(boolean home, int slot) {
            return home && slot == 4 ? "Sub" : null;
        }
    };

    @Test
    void bothSidesGetARowPerNamedManAndSubsAreMarked() {
        List<TeamSheetsOverlay.Row> home = TeamSheetsOverlay.rows(PLAIN, true);
        List<TeamSheetsOverlay.Row> away = TeamSheetsOverlay.rows(PLAIN, false);
        assertEquals(11, home.size());
        assertEquals(10, away.size());
        assertEquals("H0", home.get(0).name());
        assertTrue(home.get(4).subbed());
        assertEquals("Sub", home.get(4).substitute());
        assertNull(home.get(3).substitute());
    }

    @Test
    void aMarkIsAWordAndStarsAndTheBarColourFollowsTheCondition() {
        assertEquals("player_form_great", PlayerDetailData.markWord(8.0).key());
        PerceptionStars.Rating great = PlayerDetailData.markStars(8.0);
        assertTrue(great.seen() && great.lo() >= 9, "a great mark is four and a half or five stars");
        assertTrue(PlayerDetailData.markStars(4.0).lo() < great.lo());
        assertEquals("state.positive", TeamSheetsOverlay.conditionColor(0.9));
        assertEquals("state.warning", TeamSheetsOverlay.conditionColor(0.4));
        assertEquals("state.negative", TeamSheetsOverlay.conditionColor(0.1));
    }

    @Test
    void theStarsSpreadFollowsTheObserver() {
        TeamSheetsOverlay.Source doubtful = new TeamSheetsOverlay.Source() {
            @Override public boolean present(boolean home, int slot) { return slot == 0; }
            @Override public String name(boolean home, int slot) { return "X"; }
            @Override public String place(boolean home, int slot) { return "position_abbr_goalkeeper"; }
            @Override public double condition(boolean home, int slot) { return 1; }
            @Override public double mark(boolean home, int slot) { return 6.5; }
            @Override public String substitute(boolean home, int slot) { return null; }
            @Override public double spread(boolean home, int slot) { return home ? 0 : 6; }
        };
        TeamSheetsOverlay.Row own = TeamSheetsOverlay.rows(doubtful, true).get(0);
        TeamSheetsOverlay.Row theirs = TeamSheetsOverlay.rows(doubtful, false).get(0);
        PerceptionStars.Rating exact = PlayerDetailData.careerStars(own.mark(), own.spread());
        PerceptionStars.Rating wide = PlayerDetailData.careerStars(theirs.mark(), theirs.spread());
        PerceptionStars.Rating mild = PlayerDetailData.careerStars(theirs.mark(), 2);
        assertTrue(exact.exact(), "his own man at his own judgement: exact stars");
        assertTrue(wide.hi() - wide.lo() > mild.hi() - mild.lo() && !wide.exact(), "a poorer view is a wider range");
        assertEquals(0.0, TeamSheetsOverlay.rows(PLAIN, true).get(0).spread(), "a plain source knows every man");
    }

    @Test
    void conditionFallsOverTheMatch() {
        EcsMatchInput input = new EcsMatchInput("m1", new UniformPitch(Surface.DRY, PitchConditions.DRY));
        EcsMatchEngine.Live live = new EcsMatchEngine().start(input, RandomSource.seeded(1888L).fork("match:m1"));
        double before = 0;
        double after = 0;
        for (int slot = 1; slot < 11; slot++) {
            before += live.substitutes().reserveOf(Team.HOME, slot);
        }
        while (live.ticksDone() < live.totalTicks() / 2) {
            live.tick();
        }
        for (int slot = 1; slot < 11; slot++) {
            after += live.substitutes().reserveOf(Team.HOME, slot);
        }
        assertTrue(before > 0 && after < before, "the outfield men tire: " + before + " -> " + after);
        assertEquals(-1.0, live.substitutes().reserveOf(Team.HOME, 15), "no man at an empty place");
        assertEquals(-1, live.substitutes().benchOn(Team.HOME, 3));
    }
}
