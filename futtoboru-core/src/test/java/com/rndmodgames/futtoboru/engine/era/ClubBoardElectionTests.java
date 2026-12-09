package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/** ASM-08: a campaign and the vote elect the player to the board, then the presidency; same seed same result; an AI club elects a slate. */
@Tag("slow")
class ClubBoardElectionTests extends BaseTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1893, 4, 20, 4, 0);

    private SaveGame game;
    private Club english;
    private Club lomas;
    private Club flores;

    @BeforeEach
    void world() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        english = game.getCurrentClub();
        game.setGameDate(DAY);
        lomas = members("Test Lomas");
        flores = members("Test Flores");
        List<Club> clubs = new ArrayList<>(game.getAllClubs());
        clubs.add(lomas);
        clubs.add(flores);
        game.setAllClubs(clubs);
        RandomSource root = RandomSource.seeded(5L);
        CommitteeManager.ensure(game, lomas, root);
        CommitteeManager.ensure(game, flores, root);
        game.getOwner().setCurrentClubId(lomas.getId());
    }

    private Club members(String name) {
        Country c = new Country();
        c.setDataId("argentina");
        Club club = new Club(name);
        club.setId(game.getIdAllocator().nextId());
        club.setDataId(name.toLowerCase().replace(' ', '-'));
        club.setCountry(c);
        club.setClubBalance(new BigDecimal(200));
        return club;
    }

    private void campaign() {
        for (String bloc : ClubBoardElection.BLOCS.keySet()) {
            BlocVote.setTrust(game, ClubBoardElection.bodyId(lomas), bloc, 1);
            BlocVote.setFavours(game, ClubBoardElection.bodyId(lomas), bloc, 1);
        }
    }

    private long letters() {
        return game.getAllMessages().stream().filter(m -> m != null && ClubBoardElection.MSG.equals(m.getMessageType()))
                .count();
    }

    @Test
    void aCampaignElectsThePlayerToTheBoardThenThePresidencyWithTheWhy() {
        assertTrue(ClubBoardElection.elects(game, lomas));
        assertFalse(ClubBoardElection.elects(game, english), "a company's directors are not elected here");
        assertEquals(ClubBoardElection.BOARD, ClubBoardElection.next(game, lomas));
        assertNull(ClubBoardElection.next(game, english));
        campaign();
        assertTrue(ClubBoardElection.stand(game, "prices"));
        ClubBoardElection.hold(game, lomas, DAY, RandomSource.seeded(7L));
        assertEquals(ClubBoardElection.BOARD, ClubBoardElection.held(game, lomas));
        assertEquals(ClubBoardElection.PRESIDENT, ClubBoardElection.next(game, lomas));
        Message m = game.getAllMessages().stream().filter(x -> ClubBoardElection.MSG.equals(x.getMessageType()))
                .findFirst().orElseThrow();
        assertTrue(m.getTitle().startsWith("Elected to the board of"), m.getTitle());
        assertTrue(m.getPlainTextMessage().contains("The families"), "the vote by bloc and why");

        assertTrue(ClubBoardElection.stand(game, "prices"));
        ClubBoardElection.hold(game, lomas, DAY.plusYears(1), RandomSource.seeded(8L));
        assertEquals(ClubBoardElection.PRESIDENT, ClubBoardElection.held(game, lomas));
        assertNull(ClubBoardElection.next(game, lomas));
        assertEquals(2, letters());
    }

    @Test
    void sameSeedSameResultAndAnAiClubElectsASlateWithNoLetter() {
        BlocVote.Result a = ClubBoardElection.hold(game, flores, DAY, RandomSource.seeded(3L));
        String slate = ClubBoardElection.slateOf(game, flores);
        assertNotNull(slate);
        game.getBlocs().clear();
        BlocVote.Result b = ClubBoardElection.hold(game, flores, DAY, RandomSource.seeded(3L));
        assertEquals(a.winner(), b.winner());
        assertEquals(slate, ClubBoardElection.slateOf(game, flores));
        assertEquals(ClubBoardElection.NONE, ClubBoardElection.held(game, flores));
        assertEquals(0, letters(), "the player stood nowhere");
    }
}
