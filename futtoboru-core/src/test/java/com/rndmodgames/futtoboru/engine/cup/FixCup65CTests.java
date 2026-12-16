package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.CommitteeTestAccess;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** FIX-CUP65-C: the cup ceremony letters (CUP65-08), the review after the finals (09), the trainer review days (12). */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class FixCup65CTests extends BaseTest {

    @Test
    void drawLetterLeadsWithTheOwnTieAndASemiFinalGetsItsLine() {
        application.setSeed(1965L);
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club other = new Club("Rovers");
        other.setId(987654L);
        Competition cup = new Competition();
        cup.setName("The Cup");
        Message m = application.getGameEngine().getMessageManager().createCupDrawResultMessage(cup, mine, other,
                LocalDateTime.of(1966, 3, 26, 15, 0), LanguageModLoader.getValue("msg_round_semi_final"));
        assertNotNull(m);
        String text = m.getPlainTextMessage();
        assertTrue(text.contains("You are drawn at home to"), text);
        assertTrue(text.contains("semi-final"), text);
        assertTrue(text.contains("local paper"), text);
        Message away = application.getGameEngine().getMessageManager().createCupDrawResultMessage(cup, other, mine,
                null, LanguageModLoader.getValue("msg_round_third"));
        assertNotNull(away);
        assertTrue(away.getPlainTextMessage().contains("You are drawn away to"), away.getPlainTextMessage());
        assertFalse(away.getPlainTextMessage().contains("local paper"));
    }

    @Test
    void theWinnersLetterNamesScoreRunnerUpHonourAndPress() {
        Club a = new Club("Alpha");
        a.setId(1L);
        Club b = new Club("Beta");
        b.setId(2L);
        Match f = new Match();
        f.setHomeClubId(2L);
        f.setAwayClubId(1L);
        f.setHomeGoals(1);
        f.setAwayGoals(3);
        String score = CupCeremony.scoreLine(f, a, b);
        assertNotNull(score);
        assertTrue(score.contains("3-1"), score);
        Message m = CupCeremony.wonLetter("1965-66 Cup", a, b, score);
        String text = m.getPlainTextMessage();
        assertTrue(text.contains("honours list") && text.contains("local paper") && text.contains("3-1"), text);
        assertNull(CupCeremony.stageText(LanguageModLoader.getValue("msg_round_first"), "c", a, b, null, a));
    }

    @Test
    void theReviewWaitsForACupTieStillToPlayAndShowsATrophy() {
        Club c = new Club("Alpha");
        c.setId(1L);
        LocalDateTime today = LocalDateTime.of(1966, 5, 8, 9, 0);
        assertFalse(CommitteeTestAccess.finalsPending(c, today));
        Match fin = new Match();
        fin.setMatchType(Match.CUP_MATCH);
        fin.setIsPlayed(false);
        fin.setMatchDateTime(LocalDateTime.of(1966, 5, 14, 15, 0));
        c.setScheduledMatches(new ArrayList<>(java.util.List.of(fin)));
        assertTrue(CommitteeTestAccess.finalsPending(c, today));
        fin.setIsPlayed(true);
        assertFalse(CommitteeTestAccess.finalsPending(c, today));

        SaveGame game = new SaveGame();
        Competition cup = new Competition();
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(LocalDateTime.of(1965, 9, 1, 0, 0));
        e.setRunnersUpId(1L);
        cup.setEditions(new ArrayList<>(java.util.List.of(e)));
        game.setAllCups(new ArrayList<>(java.util.List.of(cup)));
        LocalDateTime from = LocalDateTime.of(1965, 4, 1, 0, 0);
        assertEquals(0, CommitteeTestAccess.trophyKind(game, c, from));
        e.setChampionsId(1L);
        assertEquals(1, CommitteeTestAccess.trophyKind(game, c, from));
    }
}
