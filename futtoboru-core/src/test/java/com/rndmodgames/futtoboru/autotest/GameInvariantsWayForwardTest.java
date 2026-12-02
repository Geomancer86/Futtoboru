package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.FixtureOffer;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.UnrestRequest;
import com.rndmodgames.futtoboru.data.jobs.JobOpening;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * INV-01, the positive half: at a stop where Continue does not move the day, some other legal action must (a draw
 * that can be made, an answerable mandatory letter, play short, the Job Board for a dismissed secretary, the word at
 * the interval). A planted dead end fails with the date, the club and the unread letters. AI clubs' queues
 * (fixture offers, unrest requests, discipline cases) never wait past their day.
 */
class GameInvariantsWayForwardTest {

    private static final LocalDateTime TODAY = LocalDateTime.of(1888, 10, 6, 9, 0);
    /** Continue pressed, the day stopped by a draw: only another action can move it */
    private static final GameInvariants.Stop BLOCKED =
            new GameInvariants.Stop(FuttoboruGameEngine.DRAW_ACTION, true, null);

    private static SaveGame game() {
        SaveGame game = new SaveGame();
        Club mine = new Club("Mine");
        mine.setId(1L);
        Club ai = new Club("Rivals");
        ai.setId(2L);
        Club third = new Club("Others");
        third.setId(3L);
        game.setAllClubs(new ArrayList<>(List.of(mine, ai, third)));
        Person owner = new Person();
        owner.setId(9L);
        owner.setCurrentClubId(1L);
        game.setOwner(owner);
        game.setGameDate(TODAY);
        return game;
    }

    private static Message letter(long id, String type) {
        Message m = new Message();
        m.setId(id);
        m.setTitle("Letter " + id);
        m.setMessageType(type);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    private static Match match(long id, long home, long away) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(home);
        m.setAwayClubId(away);
        m.setMatchDateTime(TODAY.withHour(15));
        return m;
    }

    private static void fails(String expected, Executable check) {
        AssertionError e = assertThrows(AssertionError.class, check);
        assertTrue(e.getMessage().contains(expected), e.getMessage());
    }

    /** A cup with one edition of id {@code editionId}. */
    private static void cup(SaveGame game, long editionId) {
        CompetitionEdition ed = new CompetitionEdition();
        ed.setId(editionId);
        Competition cup = new Competition();
        cup.setId(70L);
        cup.setEditions(new ArrayList<>(List.of(ed)));
        game.setAllCups(new ArrayList<>(List.of(cup)));
    }

    @Test
    void aPlantedDeadEndFails() {
        SaveGame game = game();
        Message draw = letter(1, "CUP_DRAW"); // mandatory, unread, and no action at all
        draw.setIsMandatory(true);
        game.getAllMessages().add(draw);
        AssertionError e = assertThrows(AssertionError.class, () -> GameInvariants.wayForward("here", game, BLOCKED));
        String msg = e.getMessage();
        assertTrue(msg.startsWith("here: dead end: nothing moves the day forward on 1888-10-06 at Mine"), msg);
        assertTrue(msg.contains("'Letter 1' (CUP_DRAW, id 1) mandatory -> null"), msg);
        assertTrue(msg.contains("the day is stopped by a draw"), msg);
        // the same letter fails the per-letter check as well
        fails("opens no screen", () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.DRAW_ACTION));
    }

    @Test
    void anUnknownOrUnshownScreenIsNoWay() {
        SaveGame game = game();
        Message m = letter(2, "CUP_DRAW");
        m.setIsMandatory(true);
        m.setActionScreen(GameScreenId.NONE); // a saved number no screen has
        game.getAllMessages().add(m);
        fails("opens no screen", () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.CONTINUE_GAME_ACTION));
        m.setActionScreen(GameScreenId.WORLD);
        fails("a screen the game does not show",
                () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.CONTINUE_GAME_ACTION));
        fails("nothing moves the day forward", () -> GameInvariants.wayForward("here", game, BLOCKED));
    }

    @Test
    void aDrawThatCanBeMadeIsTheWay() {
        SaveGame game = game();
        Message draw = letter(3, "CUP_DRAW");
        draw.setIsMandatory(true);
        draw.setActionScreen(GameScreenId.CUP_DRAW);
        draw.setActionData(71L);
        draw.setScheduledDate(TODAY.plusDays(2));
        game.getScheduledMessages().add(draw); // the DRAW button delivers it
        fails("opens the cup draw of edition 71, not in the game",
                () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.DRAW_ACTION));
        fails("nothing moves the day forward", () -> GameInvariants.wayForward("here", game, BLOCKED));
        cup(game, 71L);
        assertDoesNotThrow(() -> GameInvariants.wayForward("here", game, BLOCKED));
        assertTrue(GameInvariants.waysForward(game, BLOCKED).get(0).startsWith("the DRAW button"));

        game.getScheduledMessages().clear();
        game.getAllMessages().add(draw); // delivered, unread
        assertTrue(GameInvariants.waysForward(game, BLOCKED).get(0).startsWith("the draw 'Letter 3'"));
    }

    @Test
    void continueAndPlayMatchShort() {
        SaveGame game = game();
        assertDoesNotThrow(() -> GameInvariants.wayForward("here", game,
                new GameInvariants.Stop(FuttoboruGameEngine.CONTINUE_GAME_ACTION, false, null)));
        GameInvariants.Stop matchDay = new GameInvariants.Stop(FuttoboruGameEngine.MATCH_PREVIEW_ACTION, false, null);
        fails("nothing moves the day forward", () -> GameInvariants.wayForward("here", game, matchDay));
        game.getCurrentClub().getScheduledMatches().add(match(40L, 1L, 2L));
        // no fit man at all: the sheet still plays short (G-01 kickOff), nothing refuses it
        assertTrue(GameInvariants.waysForward(game, matchDay).contains("Play match (short)"),
                GameInvariants.waysForward(game, matchDay).toString());
    }

    @Test
    void aDismissedSecretaryHasTheJobBoard() {
        SaveGame game = game();
        game.getOwner().setCurrentClubId(null);
        fails("at no club", () -> GameInvariants.wayForward("here", game, BLOCKED));
        JobOpening post = new JobOpening();
        post.setId(80L);
        post.setClubId(2L);
        post.setApplicationDeadline(TODAY.plusDays(10));
        game.getActiveJobOpenings().add(post);
        assertDoesNotThrow(() -> GameInvariants.wayForward("here", game, BLOCKED));
        post.setApplicationDeadline(TODAY.minusDays(1));
        fails("at no club", () -> GameInvariants.wayForward("here", game, BLOCKED));
    }

    @Test
    void theIntervalWaitsForAnAnswerableWord() {
        SaveGame game = game();
        Match others = match(41L, 2L, 3L);
        fails("nothing moves the day forward", () -> GameInvariants.wayForward("here", game,
                new GameInvariants.Stop(FuttoboruGameEngine.CONTINUE_GAME_ACTION, true, others)));
        Match mine = match(42L, 2L, 1L);
        assertTrue(GameInvariants.waysForward(game,
                new GameInvariants.Stop(FuttoboruGameEngine.CONTINUE_GAME_ACTION, true, mine))
                .contains("the word at the interval"));
        mine.setHomeClubId(99L); // a side the game does not know
        fails("nothing moves the day forward", () -> GameInvariants.wayForward("here", game,
                new GameInvariants.Stop(FuttoboruGameEngine.CONTINUE_GAME_ACTION, true, mine)));
    }

    @Test
    void aiQueuesNeverWaitPastTheirDay() {
        SaveGame game = game();
        int cont = FuttoboruGameEngine.CONTINUE_GAME_ACTION;
        FixtureOffer offer = new FixtureOffer();
        offer.setMatchId(50L);
        offer.setFromClubId(2L);
        offer.setToClubId(1L);
        offer.setAnswerBy(TODAY.minusDays(1));
        game.getFixtureOffers().add(offer);
        fails("stuck queue: the fixture offer of match 50 from club 2", () -> GameInvariants.noDeadEnd("here", game, cont));
        offer.setStatus(FixtureOffer.LAPSED);

        UnrestRequest u = new UnrestRequest();
        u.setClubId(3L);
        u.setReplyBy(TODAY.minusDays(1));
        game.getUnrestRequests().add(u);
        fails("stuck queue: an unrest request at club 3", () -> GameInvariants.noDeadEnd("here", game, cont));
        u.setReplyBy(TODAY);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, cont), "answered by today is fine");

        DisciplineCase c = new DisciplineCase();
        c.setClubId(2L);
        c.setReplyBy(TODAY.minusDays(3));
        game.getDisciplineCases().add(c);
        fails("stuck queue: a discipline case at club 2", () -> GameInvariants.noDeadEnd("here", game, cont));
    }
}
