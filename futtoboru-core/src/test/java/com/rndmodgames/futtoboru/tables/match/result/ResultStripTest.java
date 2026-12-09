package com.rndmodgames.futtoboru.tables.match.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;

/** REV65-09: the strip's lines for a league match (place, gap, stake, next) and a cup match (the tie's state). */
class ResultStripTest extends BaseTest {

    private EngineTestWorld world;
    private Club me;
    private Match played;

    @BeforeEach
    void world() {
        GameOptions.reset();
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        world.game.setSeed(1888L);
        int[] points = { 10, 6, 5, 1 };
        String[] names = { "Preston", "Everton", "Aston Villa", "Stoke" };
        for (int i = 0; i < 4; i++) {
            Club c = world.club(i);
            c.setName(names[i]);
            c.setMatchesPlayed(5);
            c.setPoints(points[i]);
            c.setGoalsScored(10 - i);
            c.setGoalsConceded(i + 1);
        }
        me = world.club(1);
        played = world.leagueMatch(me, world.club(2));
        played.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        EngineTestWorld.score(played, 2, 0);
        Match next = world.leagueMatch(world.club(0), me);
        next.setMatchDateTime(LocalDateTime.of(1888, 10, 13, 15, 0));
    }

    @Test
    void aLeagueMatchTellsPlaceGapAndTheNextMatch() {
        ResultStrip.Lines lines = ResultStrip.of(world.game, me, played, Futtoboru.randomOf(application));
        assertTrue(lines.place().contains("2 of 4"), lines.place());
        assertTrue(lines.gap().contains("4 points behind Preston"), lines.gap());
        assertTrue(lines.gap().contains("1 point ahead of Aston Villa"), lines.gap());
        assertNotNull(lines.stake());
        assertTrue(lines.next().contains("Preston") && lines.next().contains("away"), lines.next());
        assertNull(lines.cup());
    }

    @Test
    void aMatchOfAnotherClubSaysNothing() {
        assertTrue(ResultStrip.of(world.game, world.club(3), played, Futtoboru.randomOf(application)).all().isEmpty());
    }

    @Test
    void theStarsFollowTheShareOfTheTable() {
        assertEquals(5, ResultStrip.starsOf(1, 10));
        assertEquals(3, ResultStrip.starsOf(5, 10));
        assertEquals(1, ResultStrip.starsOf(10, 10));
    }

    /** the first-round tie of {@code me}, played with {@code me} winning or losing */
    private Match playTie(EngineTestWorld.Cup cup, boolean win) {
        Match tie = cup.matches.stream()
                .filter(m -> m.getRound() == 1 && (me.getId().equals(m.getHomeClubId()) || me.getId().equals(m.getAwayClubId())))
                .findFirst().orElseThrow();
        boolean home = me.getId().equals(tie.getHomeClubId());
        EngineTestWorld.score(tie, home == win ? 3 : 1, home == win ? 1 : 3);
        tie.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 0));
        return tie;
    }

    @Test
    void aCupMatchNamesTheRound() {
        EngineTestWorld.Cup cup = world.cup(List.of(world.club(0), me, world.club(2), world.club(3)));
        Match tie = playTie(cup, true);
        ResultStrip.Lines lines = ResultStrip.of(world.game, me, tie, Futtoboru.randomOf(application));
        assertNotNull(lines.cup());
        assertTrue(lines.cup().startsWith("Test Cup, ") && lines.cup().contains(": your club goes through"), lines.cup());
        assertTrue(lines.cup().contains(com.rndmodgames.localization.LanguageModLoader.getValue("msg_round_semi_final")),
                lines.cup());
    }

    @Test
    void aWonFinalSaysTheCupIsWon() {
        EngineTestWorld.Cup cup = world.cup(List.of(world.club(0), me));
        ResultStrip.Lines lines = ResultStrip.of(world.game, me, playTie(cup, true), Futtoboru.randomOf(application));
        assertEquals("Test Cup: your club has won the cup.", lines.cup());
    }

    @Test
    void aLostFinalSaysRunnersUp() {
        EngineTestWorld.Cup cup = world.cup(List.of(world.club(0), me));
        ResultStrip.Lines lines = ResultStrip.of(world.game, me, playTie(cup, false), Futtoboru.randomOf(application));
        assertEquals("Test Cup: your club are the runners-up.", lines.cup());
    }
}
