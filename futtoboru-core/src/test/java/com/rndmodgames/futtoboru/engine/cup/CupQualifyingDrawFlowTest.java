package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.ScreenHarness;
import com.rndmodgames.futtoboru.tables.draw.CupDrawScreenTable;

/**
 * FIX-CUPDRAW: a seeded 1888-89 game (manager at Preston, exempt) had no FA Cup tie drawn from the cup's opening in
 * October to January: the qualifying round was drawn with the first round proper on the first draw day. Now the
 * qualifying round is drawn when the cup opens and played on an autumn midweek cup date, AI clubs and all; the
 * exempt club sees its draw when it enters, in January; the draw screen with nothing to draw says when the next is.
 */
@Tag("slow")
class CupQualifyingDrawFlowTest extends ScreenHarness {

    @Test
    void aSeeded1888GameHasDrawnFaCupTiesByMidNovemberAndPrestonSeesItsDrawInJanuary() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        playUntil(game, LocalDate.of(1888, 11, 15));

        CompetitionEdition edition = faCupEdition(game);
        assertNotNull(edition, "the FA Cup is open");
        List<Match> round1 = ties(game, edition, 1);
        assertFalse(round1.isEmpty(), "the qualifying round is drawn by mid-November");
        assertEquals(1, edition.getQualifyingRounds());
        LocalDate firstDraw = SeasonCalendar.forSeason(1888).cupFirstDraw();
        List<Long> inQualifying = new ArrayList<>();
        for (Match m : round1) {
            assertNotNull(m.getHomeClubId());
            assertNotNull(m.getAwayClubId());
            LocalDate d = m.getMatchDateTime().toLocalDate();
            assertEquals(DayOfWeek.WEDNESDAY, d.getDayOfWeek(), "a midweek qualifying tie: " + d);
            assertTrue(d.isAfter(LocalDate.of(1888, 10, 6)) && d.isBefore(firstDraw), "played in the autumn: " + d);
            inQualifying.add(m.getHomeClubId());
            inQualifying.add(m.getAwayClubId());
        }
        for (String club : new String[] { "bolton-wanderers", "everton", "stoke" }) {
            Long id = DatabaseLoader.getInstance().getClubByDataId(club).getId();
            assertTrue(inQualifying.contains(id), club + " (an AI club out of the data list) plays the qualifying round");
        }
        Club preston = game.getCurrentClub();
        assertTrue(edition.getExemptClubsIds().contains(preston.getId()), "Preston is exempt");
        assertEquals(Integer.valueOf(1), edition.getDrawnRounds(), "the first round proper waits for January");
        assertFalse(hasCupDrawMessage(game), "no draw screen for a club not in the qualifying draw");

        // the draw screen with nothing to draw: one line with the next draw's day, not a blank panel
        CupDrawScreenTable screen = new CupDrawScreenTable(application);
        screen.setCompetitionEdition(edition);
        Stage stage = stage();
        place(stage, SIZES[0], screen);
        String text = screen.text();
        assertTrue(text.contains(CupDrawScreenTable.nextDrawText(firstDraw)), "the next draw's line: " + text);
        assertEquals(firstDraw, com.rndmodgames.futtoboru.engine.AuthorityManager.nextDrawDay(game,
                faCup(game), edition, game.getGameDate().toLocalDate()));

        // January: the first round proper is drawn and Preston, entering now, sees it
        playUntil(game, firstDraw.plusDays(1));
        assertEquals(Integer.valueOf(2), edition.getDrawnRounds(), "the first round proper drawn on " + firstDraw);
        assertTrue(hasCupDrawMessage(game), "the exempt club sees its draw when it enters");
        boolean prestonDrawn = false;
        for (Match m : ties(game, edition, 2)) {
            prestonDrawn |= preston.getId().equals(m.getHomeClubId()) || preston.getId().equals(m.getAwayClubId());
        }
        assertTrue(prestonDrawn, "Preston has a first round proper tie");
    }

    /** Plays day by day (the draws read as the player does) until the game date reaches {@code day} */
    private static void playUntil(SaveGame game, LocalDate day) {
        for (int i = 0; i < 400 && game.getGameDate().toLocalDate().isBefore(day); i++) {
            NewGameFixture.play(application, game, 1, true);
        }
        assertFalse(game.getGameDate().toLocalDate().isBefore(day), "reached " + day);
    }

    private static Competition faCup(SaveGame game) {
        for (Competition c : game.getAllCups()) {
            if ("fa-cup".equals(c.getDataId())) {
                return c;
            }
        }
        return null;
    }

    private static CompetitionEdition faCupEdition(SaveGame game) {
        Competition cup = faCup(game);
        if (cup == null) {
            return null;
        }
        for (CompetitionEdition e : cup.getEditions()) {
            if (e.getStartDate() != null && e.getStartDate().getYear() == 1888) {
                return e;
            }
        }
        return null;
    }

    /** The ties of a round, scheduled or played, each once (replays aside) */
    private static List<Match> ties(SaveGame game, CompetitionEdition edition, int round) {
        List<Match> out = new ArrayList<>();
        for (Club c : game.getAllClubs()) {
            for (List<Match> list : java.util.Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                for (Match m : list == null ? List.<Match>of() : list) {
                    if (m != null && edition.getId().equals(m.getCompetitionEditionId()) && m.getRound() != null
                            && m.getRound() == round && !m.getBracketPath().endsWith("R") && !out.contains(m)) {
                        out.add(m);
                    }
                }
            }
        }
        return out;
    }

    private static boolean hasCupDrawMessage(SaveGame game) {
        for (Message m : game.getAllMessages()) {
            if ("CUP_DRAW".equals(m.getMessageType())) {
                return true;
            }
        }
        return false;
    }
}
