package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/** C2-10: a cup on dated tie rules is played through {@link CupBracketManager} (two legs, replays, the coin). */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TieRulesBracketTests extends BaseTest {

    private EngineTestWorld world;
    private MatchResultRecorder recorder;
    private EngineTestWorld.Cup cup;

    @BeforeEach
    void setUp() {
        world = new EngineTestWorld(application, 4);
        recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        world.game.setTieRules(TieRules.DATED);
        cup = world.cup(world.clubs);
        cup.competition.setDataId("test-tie-cup");
    }

    @AfterEach
    void clear() {
        TieRules.testBlocks(null, null);
    }

    /** The next match of the tie after {@code prev} (a replay or second leg), or null. */
    private Match next(Match prev) {
        for (Club c : world.game.getAllClubs()) {
            List<Match> all = new ArrayList<>(c.getScheduledMatches());
            all.addAll(c.getPlayedMatches());
            for (Match m : all) {
                if (prev.getId().equals(m.getParentMatch1Id()) && CupBracketManager.isFollowUp(m)) {
                    return m;
                }
            }
        }
        return null;
    }

    private void play(Match m, int home, int away) {
        EngineTestWorld.score(m, home, away);
        recorder.record(m);
    }

    @Test
    void twoLegsGoOnAggregateAndAwayGoals() {
        TieRules.testBlocks("test-tie-cup", "[{\"from\":\"1888-89\",\"legs\":2,\"awayGoalsFrom\":\"1888-89\","
                + "\"tie\":[\"AWAY_GOALS\",\"PLAYOFF_NEUTRAL\"]}]");
        Match sf1 = cup.byPath("R1M1");
        Match sf2 = cup.byPath("R1M2");
        Match fin = cup.byPath("R2M1");
        play(sf1, 1, 0);
        assertNull(fin.getHomeClubId(), "one leg played: nobody through");
        Match leg2 = next(sf1);
        assertNotNull(leg2, "second leg scheduled");
        assertEquals("R1M1L2", leg2.getBracketPath());
        assertEquals(sf1.getAwayClubId(), leg2.getHomeClubId(), "home and away swapped");
        play(leg2, 1, 1); // 2-1 on aggregate to sf1's home side
        assertEquals(sf1.getHomeClubId(), fin.getHomeClubId());

        play(sf2, 2, 1);
        Match sf2leg2 = next(sf2);
        play(sf2leg2, 1, 0); // 2-2 on aggregate; sf2's away side scored once away, its home side none
        assertEquals(sf2.getAwayClubId(), fin.getAwayClubId(), "through on away goals");

        play(fin, 0, 0);
        Match finLeg2 = next(fin);
        play(finLeg2, 0, 0);
        Match playoff = next(finLeg2);
        assertNotNull(playoff, "level on aggregate and away goals: a play-off");
        assertNull(cup.edition.getChampionsId());
        play(playoff, 0, 2);
        assertEquals(playoff.getAwayClubId(), cup.edition.getChampionsId());
    }

    @Test
    void replaysThenTheCoinFinishTheCup() {
        TieRules.testBlocks("test-tie-cup", "[{\"from\":\"1888-89\",\"tie\":[\"REPLAY:SWAP\",\"REPLAY:SAME\","
                + "\"COIN_TOSS\"]}]");
        Match sf1 = cup.byPath("R1M1");
        play(sf1, 1, 1);
        Match r1 = next(sf1);
        assertEquals(sf1.getAwayClubId(), r1.getHomeClubId(), "first replay at the other ground");
        play(r1, 2, 2);
        Match r2 = next(r1);
        assertEquals("R1M1RR", r2.getBracketPath());
        assertEquals(r1.getHomeClubId(), r2.getHomeClubId(), "second replay at the same ground");
        play(r2, 0, 1); // decided in the second replay
        Match fin = cup.byPath("R2M1");
        assertEquals(r2.getAwayClubId(), fin.getHomeClubId(), "the second replay's winner fills the tie's slot");

        play(cup.byPath("R1M2"), 3, 0);
        play(fin, 1, 1);
        play(next(fin), 0, 0);
        Match last = next(next(fin));
        play(last, 2, 2);
        assertNull(next(last), "no third replay");
        assertNotNull(cup.edition.getChampionsId(), "the coin finishes the cup");
        assertTrue(cup.edition.getChampionsId().equals(fin.getHomeClubId())
                || cup.edition.getChampionsId().equals(fin.getAwayClubId()));
    }

    @Test
    void theFlagAndExtraTimeSurviveASave() {
        Match sf1 = cup.byPath("R1M1");
        sf1.setExtraTime(Boolean.TRUE);
        String text = com.rndmodgames.futtoboru.system.save.SaveCodec.encode(world.game, "c2-10",
                java.time.LocalDateTime.of(1888, 9, 2, 12, 0));
        com.rndmodgames.futtoboru.system.save.LoadResult loaded = com.rndmodgames.futtoboru.system.save.SaveCodec
                .decode(text);
        assertNotNull(loaded.getGame());
        assertEquals(TieRules.DATED, loaded.getGame().getTieRules());
        boolean found = false;
        for (Club c : loaded.getGame().getAllClubs()) {
            for (Match m : c.getScheduledMatches()) {
                if (sf1.getId().equals(m.getId())) {
                    found = Boolean.TRUE.equals(m.getExtraTime());
                }
            }
        }
        assertTrue(found, "extra time kept");
    }
}
