package com.rndmodgames.futtoboru.screens;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.Comparator;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.TieRules;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.tables.competitions.CupDetailScreenTable;
import com.rndmodgames.futtoboru.tables.competitions.CupPlayoffsTable;
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.tables.match.result.MatchResultScreenTable;

/**
 * POL-11, headless at 1280x720 and 2560x1440: a two-legged cup tie shows its first leg and the aggregate in the match
 * preview of the second leg, how a level tie was settled in the result, and the same on the cup page and its bracket.
 * The tie is built into the 1888 autumn save: the club's next match becomes the second leg of a tie whose first leg
 * (2-1) is played, the rules a test block of two legs and the toss of a coin.
 */
@Tag("slow")
class TieLinesLayoutTest extends SaveScreenHarness {

    private static final int[][] WINDOWS = { { 1280, 720 }, { 2560, 1440 } };

    private Competition cup;
    private Match leg1;
    private Match leg2;

    @AfterEach
    void clearRules() {
        TieRules.testBlocks(null, null);
    }

    /** the club's next match made the second leg of a tie of a test cup, the first leg played 2-1 */
    private void twoLeggedTie() {
        game.setTieRules(TieRules.DATED);
        TieRules.testBlocks("test-tie-cup", "[{\"from\":\"1888-89\",\"legs\":2,\"tie\":[\"COIN_TOSS\"]}]");
        Club mine = game.getCurrentClub();
        leg2 = mine.getScheduledMatches().stream()
                .filter(m -> m != null && m.getMatchDateTime() != null && !Boolean.TRUE.equals(m.getIsPlayed()))
                .min(Comparator.comparing(Match::getMatchDateTime)).orElseThrow();
        Club home = game.getClubById(leg2.getHomeClubId());
        Club away = game.getClubById(leg2.getAwayClubId());

        cup = new Competition();
        cup.setId(game.getIdAllocator().nextId());
        cup.setName("Test Cup");
        cup.setDataId("test-tie-cup");
        cup.setCompetitionType(Competition.COMPETITION_CUP);
        CompetitionEdition edition = new CompetitionEdition();
        edition.setId(game.getIdAllocator().nextId());
        edition.setName("Test Cup 1888-89");
        edition.setStartDate(LocalDateTime.of(1888, 9, 1, 0, 0));
        edition.setEndDate(LocalDateTime.of(1889, 5, 1, 0, 0));
        edition.getParticipantClubsIds().add(home.getId());
        edition.getParticipantClubsIds().add(away.getId());
        cup.getEditions().add(edition);
        game.getAllCups().add(cup);

        leg1 = new Match();
        leg1.setId(game.getIdAllocator().nextId());
        leg1.setMatchType(Match.CUP_MATCH);
        leg1.setCompetitionId(cup.getId());
        leg1.setCompetitionEditionId(edition.getId());
        leg1.setRound(1);
        leg1.setBracketPosition(1);
        leg1.setBracketPath("R1M1");
        leg1.setHomeClubId(away.getId());
        leg1.setAwayClubId(home.getId());
        leg1.setMatchDateTime(leg2.getMatchDateTime().minusDays(7));
        leg1.setHomeGoals(2);
        leg1.setAwayGoals(1);
        leg1.setIsPlayed(true);
        leg1.setIsAccepted(true);
        away.getPlayedMatches().add(leg1);
        home.getPlayedMatches().add(leg1);

        leg2.setMatchType(Match.CUP_MATCH);
        leg2.setCompetitionId(cup.getId());
        leg2.setCompetitionEditionId(edition.getId());
        leg2.setRound(1);
        leg2.setBracketPosition(1);
        leg2.setBracketPath("R1M1L2");
        leg2.setParentMatch1Id(leg1.getId());
        game.setGameDate(leg2.getMatchDateTime().toLocalDate().atTime(8, 0));
    }

    private static String say(Actor a) {
        return ((Label) a).getText().toString();
    }

    @Test
    void thePreviewOfASecondLegShowsTheFirstLegAndTheAggregate() {
        for (int[] w : WINDOWS) {
            loadTheSave();
            twoLeggedTie();
            openScreen(w[0], w[1]);
            screen.menuManager.showMatchPreview(leg2);
            frame();
            String where = "preview " + w[0] + "x" + w[1];
            Actor line = find(MatchPreviewScreenTable.TIE_LINE_NAME);
            assertNotNull(line, where + ": the tie line");
            String t = say(line);
            Club first = game.getClubById(leg1.getHomeClubId());
            assertTrue(t.startsWith("First leg: " + first.getName() + " 2-1 "), where + ": " + t);
            assertTrue(t.contains("aggregate 2-1"), where + ": " + t);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void theResultOfAnAggregateWinShowsTheAggregate() {
        for (int[] w : WINDOWS) {
            loadTheSave();
            twoLeggedTie();
            // side A (leg 1's home side) leads 2-1 and the second leg is drawn 1-1: 3-2 on aggregate
            leg2.setHomeGoals(1);
            leg2.setAwayGoals(1);
            leg2.setIsPlayed(true);
            openScreen(w[0], w[1]);
            screen.menuManager.showMatchResult(leg2);
            frame();
            String where = "result " + w[0] + "x" + w[1];
            Actor line = find(MatchResultScreenTable.TIE_LINE_NAME);
            assertNotNull(line, where + ": the tie line");
            String t = say(line);
            assertTrue(t.endsWith(" won 3-2 on aggregate"), where + ": " + t);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void theResultOfATieLevelOnAggregateShowsTheCoin() {
        for (int[] w : WINDOWS) {
            loadTheSave();
            twoLeggedTie();
            // side A (leg 1's home side) leads 2-1; the second leg's home side (side B) wins it 1-0: 2-2 on aggregate
            leg2.setHomeGoals(1);
            leg2.setAwayGoals(0);
            leg2.setIsPlayed(true);
            openScreen(w[0], w[1]);
            screen.menuManager.showMatchResult(leg2);
            frame();
            String where = "result " + w[0] + "x" + w[1];
            Actor line = find(MatchResultScreenTable.TIE_LINE_NAME);
            assertNotNull(line, where + ": the tie line");
            String t = say(line);
            assertTrue(t.startsWith("Level on aggregate (2-2); ") && t.endsWith("won on the toss of a coin"),
                    where + ": " + t);
            assertFits(where);
            noErrors(where);
        }
    }

    @Test
    void theCupPageAndItsBracketShowTheAggregate() {
        for (int[] w : WINDOWS) {
            loadTheSave();
            twoLeggedTie();
            leg2.setHomeGoals(1);
            leg2.setAwayGoals(0);
            leg2.setIsPlayed(true);
            openScreen(w[0], w[1]);
            screen.menuManager.setSelectedCup(cup);
            screen.menuManager.setActiveMainScreen(GameScreenId.CUP_DETAIL);
            frame();
            String where = "cup page " + w[0] + "x" + w[1];
            Actor line = find(CupDetailScreenTable.TIE_LINE_NAME);
            assertNotNull(line, where + ": the tie line under the second leg");
            assertTrue(say(line).startsWith("Level on aggregate (2-2); ") && say(line).endsWith("won on the toss of a coin"), where + ": " + say(line));
            assertFits(where);
            screen.menuManager.setActiveMainScreen(GameScreenId.CUP_PLAYOFFS);
            frame();
            where = "bracket " + w[0] + "x" + w[1];
            Actor card = find(CupPlayoffsTable.TIE_LINE_NAME);
            assertNotNull(card, where + ": the tie line in the second leg's card");
            assertTrue(say(card).contains("won on the toss of a coin"), where + ": " + say(card));
            assertFits(where);
            noErrors(where);
        }
    }
}
