package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.preseason.Preseason;
import com.rndmodgames.futtoboru.engine.recruitment.Poaching;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * INV-01: the "no dead end" invariant fails with a named reason when a mandatory letter has no screen, a marked letter
 * has no action, the next action cannot be done, or an offer / approach / registration queue (AI clubs too) is stuck.
 */
class GameInvariantsNoDeadEndTest {

    private static final LocalDateTime TODAY = LocalDateTime.of(1888, 10, 6, 9, 0);
    private static final int CONTINUE = FuttoboruGameEngine.CONTINUE_GAME_ACTION;

    private static SaveGame game() {
        SaveGame game = new SaveGame();
        Club mine = new Club("Mine");
        mine.setId(1L);
        Club ai = new Club("Rivals");
        ai.setId(2L);
        List<Club> clubs = new ArrayList<>();
        clubs.add(mine);
        clubs.add(ai);
        game.setAllClubs(clubs);
        Person owner = new Person();
        owner.setId(9L);
        owner.setCurrentClubId(1L);
        game.setOwner(owner);
        game.setGameDate(TODAY);
        return game;
    }

    /** INV-01: a league draw screen finds its league in the game. */
    private static void withLeague(SaveGame game, long id) {
        League league = new League();
        league.setId(id);
        Authority fa = new Authority();
        fa.setLeagues(new ArrayList<>(List.of(league)));
        game.setMainAuthority(fa);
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

    private static void fails(String expected, Executable check) {
        AssertionError e = assertThrows(AssertionError.class, check);
        assertTrue(e.getMessage().contains(expected), e.getMessage());
        assertTrue(e.getMessage().startsWith("here: "), e.getMessage());
    }

    @Test
    void aSoundGamePasses() {
        SaveGame game = game();
        Message draw = letter(1, "LEAGUE_DRAW");
        draw.setIsMandatory(true);
        draw.setActionScreen(GameScreenId.LEAGUE_DRAW);
        draw.setActionData(30L);
        game.getAllMessages().add(draw);
        withLeague(game, 30L);
        Message invitation = ReplyMarks.mark(letter(2, FriendlyArranger.MESSAGE_INVITATION), TODAY.toLocalDate());
        invitation.setActionData(77L);
        game.getAllMessages().add(invitation);
        Offer due = new Offer(2L, 50L, Offer.PROFESSIONAL);
        due.setDue(TODAY); // answered later today is fine
        game.getOffers().add(due);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.DRAW_ACTION));
    }

    @Test
    void aMandatoryLetterWithoutAScreen() {
        SaveGame game = game();
        Message m = letter(3, "CUP_DRAW");
        m.setIsMandatory(true);
        game.getAllMessages().add(m);
        fails("mandatory letter 'Letter 3' (CUP_DRAW, id 3) opens no screen",
                () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
        m.setIsRead(true);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, CONTINUE), "a read one waits for nothing");
    }

    @Test
    void aMarkedLetterWithoutItsAction() {
        SaveGame game = game();
        Message approach = ReplyMarks.mark(letter(4, Poaching.MSG_APPROACH), TODAY.toLocalDate().plusDays(3));
        game.getAllMessages().add(approach);
        fails("needs a reply but the approach is not on record",
                () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
        Approach a = new Approach(2L, 1L, 10L, 600, TODAY.minusDays(2), TODAY.plusDays(3));
        a.setLetter(4L);
        game.getApproaches().add(a);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, CONTINUE));

        Message item = ReplyMarks.mark(letter(5, Preseason.MSG_PREFIX + "TRAINING"), TODAY.toLocalDate());
        game.getAllMessages().add(item);
        fails("the pre-season item opens no screen", () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
        item.setReplyBy(TODAY.minusDays(1));
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, CONTINUE), "a lapsed letter waits no more");

        Message invitation = ReplyMarks.mark(letter(6, FriendlyArranger.MESSAGE_INVITATION), null);
        game.getAllMessages().add(invitation);
        fails("the invitation names no match", () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
    }

    @Test
    void theNextActionCannotBeDone() {
        SaveGame game = game();
        fails("Continue waits on a draw but no draw letter can be opened",
                () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.DRAW_ACTION));
        Message later = letter(7, "LEAGUE_DRAW");
        later.setIsMandatory(true);
        later.setActionScreen(GameScreenId.LEAGUE_DRAW);
        later.setActionData(30L);
        withLeague(game, 30L);
        later.setScheduledDate(TODAY.plusDays(5));
        game.getScheduledMessages().add(later);
        fails("(the first is scheduled for 1888-10-11)",
                () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.DRAW_ACTION));
        later.setScheduledDate(TODAY);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.DRAW_ACTION),
                "delivered on the next Continue");

        fails("Mine has no match it can play today",
                () -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.MATCH_PREVIEW_ACTION));
        Match m = new Match();
        m.setId(40L);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(TODAY.withHour(15));
        game.getCurrentClub().getScheduledMatches().add(m);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, FuttoboruGameEngine.MATCH_PREVIEW_ACTION));
    }

    @Test
    void stuckQueuesOfAnyClub() {
        SaveGame game = game();
        Offer ai = new Offer(2L, 51L, Offer.PROFESSIONAL);
        ai.setId(8L);
        ai.setDue(TODAY.minusDays(1));
        game.getOffers().add(ai);
        fails("stuck queue: offer 8 of club 2", () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
        ai.setStatus(Offer.REFUSED);
        assertDoesNotThrow(() -> GameInvariants.noDeadEnd("here", game, CONTINUE));

        Approach a = new Approach(2L, 1L, 11L, 600, TODAY.minusDays(9), TODAY.minusDays(2));
        game.getApproaches().add(a);
        fails("stuck queue: approach", () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
        a.setStatus(Approach.STAYED);

        Registration r = new Registration(12L, 2L, 1888, TODAY.minusDays(20));
        r.setApproval(TODAY.minusDays(1));
        game.getRegistrations().add(r);
        fails("still pending after its day", () -> GameInvariants.noDeadEnd("here", game, CONTINUE));
    }
}
