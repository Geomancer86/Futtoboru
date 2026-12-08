package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.EngineTestWorld;
import com.rndmodgames.futtoboru.engine.finances.ClubBooksTests;
import com.rndmodgames.futtoboru.engine.messages.ResultsDigest;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;

/**
 * FIX-LINDEBT3 (D31): an AI committee on bare books scratches an away cup tie whose fare it cannot meet; the home club
 * goes through on a walkover. A club with the money travels, a home tie is never scratched, and the player's club is
 * only warned.
 */
@Tag("slow")
class CupScratchTests extends BaseTest {

    private static final LocalDate DAY = ClubBooksTests.MAY_DAY;

    private EngineTestWorld world;
    private MatchResultRecorder recorder;
    private EngineTestWorld.Cup cup;
    private Match tie;
    private Club home;
    private Club away;
    private final List<Message> letters = new ArrayList<>();

    @BeforeEach
    void setUp() {
        application.setSeed(1888L);
        world = new EngineTestWorld(application, 4);
        recorder = new MatchResultRecorder(application, world.engine.getMessageManager());
        cup = world.cup(world.clubs);
        for (Match m : cup.matches) {
            m.setMatchDateTime(DAY.atTime(15, 0));
        }
        tie = cup.byPath("R1M1");
        home = world.game.getClubById(tie.getHomeClubId());
        away = world.game.getClubById(tie.getAwayClubId());
        for (Club c : world.clubs) { // a year of books that paid its way, money in hand
            ClubBooksTests.booked(c, 50, 0, 4, 1);
            c.setClubBalance(new BigDecimal("50"));
        }
    }

    /** a year that lost far more than the men were paid, ending in debt: the books carry no wage, no cash left */
    private static void broke(Club club) {
        club.getFinancialHistory().clear();
        ClubBooksTests.booked(club, 0, -400, 5, 0);
        club.setClubBalance(new BigDecimal("-400"));
    }

    private List<CupScratch.Scratch> morning() {
        return CupScratch.daily(world.game, DAY, TravelRules.CODE, recorder::recordWalkover, letters::add);
    }

    @Test
    void aBareBooksAiClubScratchesAnUnaffordableAwayTieAndTheOtherGoesThrough() {
        broke(away);
        BigDecimal fare = CupScratch.fare(TravelRules.CODE, world.game, tie, home, away);
        assertTrue(fare.signum() > 0, "the journey costs money");
        assertTrue(CupScratch.cannotMeet(away, fare, DAY));

        List<CupScratch.Scratch> out = morning();

        assertEquals(1, out.size(), "only the broke visitors scratch: " + out);
        assertEquals(away, out.get(0).scratched());
        assertEquals(home, out.get(0).through());
        assertTrue(tie.getIsPlayed(), "the tie is settled");
        assertEquals(home.getId(), tie.getWalkoverClubId());
        assertNull(tie.getAwayTravelPence(), "no journey made, no fare booked");
        assertEquals(0, new BigDecimal("-400").compareTo(away.getClubBalance()), "nothing spent");
        Match next = cup.byPath("R2M1");
        assertTrue(home.getId().equals(next.getHomeClubId()) || home.getId().equals(next.getAwayClubId()),
                "the walkover sends the home club into the next round");
        assertFalse(away.getScheduledMatches().contains(tie));
        assertTrue(away.getPlayedMatches().contains(tie));
        String how = TieText.lineOf(world.game, tie, cup.matches, null);
        assertTrue(how.contains(home.getName()) && how.contains(away.getName()) && !how.contains("{"),
                "the preview, result and cup page say why: " + how);
        // the news: a line in the week's results digest, in words
        String digest = null;
        for (Message m : world.game.getAllMessages()) {
            if (ResultsDigest.isDigest(m)) {
                digest = m.getPlainTextMessage();
            }
        }
        assertTrue(digest != null && digest.contains(away.getName() + " scratched") && digest.contains(home.getName())
                && !digest.contains("{"), "why line in the digest: " + digest);
    }

    @Test
    void aClubWithMeansTravels() {
        assertTrue(morning().isEmpty(), "books that paid their way: everyone travels");
        broke(away);
        away.setClubBalance(new BigDecimal("500")); // bare books, but the cash for the fare
        assertTrue(morning().isEmpty(), "the fare is met from the cash in hand");
        assertFalse(Boolean.TRUE.equals(tie.getIsPlayed()));
        assertNull(tie.getWalkoverClubId());
    }

    @Test
    void homeTiesAreNeverScratched() {
        broke(home);
        assertTrue(morning().isEmpty(), "the home club makes no journey");
        assertFalse(Boolean.TRUE.equals(tie.getIsPlayed()));
    }

    @Test
    void thePlayersClubIsWarnedNeverScratched() {
        broke(away);
        Person owner = new Person();
        owner.setId(world.game.getIdAllocator().nextId());
        owner.setCurrentClubId(away.getId());
        world.game.setOwner(owner);

        assertTrue(morning().isEmpty(), "the secretary decides, not the rule");
        assertFalse(Boolean.TRUE.equals(tie.getIsPlayed()));
        assertEquals(1, letters.size());
        Message warning = letters.get(0);
        assertEquals(CupScratch.MSG_FARE_WARNING, warning.getMessageType());
        assertTrue(warning.getTitle().contains(home.getName()) && !warning.getPlainTextMessage().contains("{"),
                warning.getTitle() + " / " + warning.getPlainTextMessage());
    }
}
