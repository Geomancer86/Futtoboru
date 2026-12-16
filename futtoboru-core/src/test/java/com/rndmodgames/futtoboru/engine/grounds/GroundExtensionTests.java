package com.rndmodgames.futtoboru.engine.grounds;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** GP-09c: the chairman's yes starts works; capacity dips, then rises on the date; AI clubs near capacity build too. */
@Tag("slow") // D111: 15 s, over the 2 s of a per-merge test
class GroundExtensionTests extends BaseTest {

    private static final LocalDateTime NOW = LocalDateTime.of(1889, 1, 7, 12, 0); // a Monday, mid season
    private SaveGame game;
    private Club club;
    private GameData data;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        game.setGameDate(NOW);
        data = DatabaseLoader.getInstance().getGameData();
        club = game.getCurrentClub();
        CommitteeManager.ensure(game, club, application.random());
        club.getCommittee().getGroundWorks().clear();
        club.setClubBalance(new BigDecimal("5000"));
        club.getStadium().setCapacity(8000);
    }

    @Test
    void yesStartsWorksPaysAndRaisesTheCapacityOnTheDate() {
        BigDecimal before = club.getClubBalance();
        GroundWork w = GroundExtension.begin(club, data, NOW);
        assertNotNull(w);
        assertTrue(club.getClubBalance().compareTo(before) < 0, "money spent");
        assertTrue(club.getStadium().getCapacity() < 8000, "a little room lost while the works go on");
        assertEquals(1200, w.getPlaces());
        assertEquals(0, GroundWorks.daily(game, w.getReadyOn().minusDays(1), null));
        assertTrue(club.getStadium().getCapacity() < 8000, "unchanged until the date");
        assertTrue(GroundWorks.daily(game, w.getReadyOn(), null) >= 1);
        assertEquals(9200, club.getStadium().getCapacity().intValue(), "the dip given back and the places added");
        assertNull(GroundWorks.underWay(club));
    }

    @Test
    void noWorksWithoutMoneyOrWhileOneIsUnderWay() {
        club.setClubBalance(new BigDecimal("1"));
        assertNull(GroundExtension.begin(club, data, NOW));
        club.setClubBalance(new BigDecimal("5000"));
        assertNotNull(GroundExtension.begin(club, data, NOW));
        assertEquals("motion_ground_building", GroundExtension.whyNot(club, data, NOW));
    }

    @Test
    void anAiClubWithFullGatesAndMoneyStartsWorksOthersDoNot() {
        Club ai = null;
        for (Club c : ContractManager.uniqueClubs(game)) {
            if (c != club && c.getStadium() != null && c.getStadium().getCapacity() != null) {
                ai = c;
                break;
            }
        }
        assertNotNull(ai);
        CommitteeManager.ensure(game, ai, application.random());
        ai.getCommittee().getGroundWorks().clear();
        ai.getStadium().setCapacity(6000);
        ai.setClubBalance(new BigDecimal("5000"));
        GroundExtension.aiWeekly(game, data, NOW, null);
        assertNull(GroundWorks.underWay(ai), "no full gates, no works");
        for (int i = 0; i < 5; i++) {
            MatchIncome inc = new MatchIncome();
            inc.setAttendance(5800);
            inc.setMatchDate(NOW.minusWeeks(i + 1));
            ai.getMatchIncomes().add(inc);
        }
        GroundExtension.aiWeekly(game, data, NOW, null);
        assertNotNull(GroundWorks.underWay(ai), "full gates and money: works start");
        assertTrue(ai.getStadium().getCapacity() < 6000);
    }

    @Test
    void theWorkSurvivesASaveRoundTrip() {
        GroundWork w = GroundExtension.begin(club, data, NOW);
        int dipped = club.getStadium().getCapacity();
        LoadResult r = SaveCodec.decode(SaveCodec.encode(game, "GP-09c", NOW));
        assertTrue(r.isLoaded(), r.toString());
        Club loaded = r.getGame().getCurrentClub();
        GroundWork lw = GroundWorks.underWay(loaded);
        assertNotNull(lw);
        assertEquals(w.getPlaces(), lw.getPlaces());
        assertEquals(w.getDipped(), lw.getDipped());
        assertEquals(dipped, loaded.getStadium().getCapacity().intValue());
        GroundWorks.daily(r.getGame(), lw.getReadyOn(), null);
        assertEquals(9200, loaded.getStadium().getCapacity().intValue());
    }
}
