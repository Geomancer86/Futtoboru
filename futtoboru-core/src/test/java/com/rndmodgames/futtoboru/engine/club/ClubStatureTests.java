package com.rndmodgames.futtoboru.engine.club;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** D60 P6: club stature: the first value, the bounded mover, the dated ceilings, the saved field, every club alike. */
@Tag("slow") // D111: 40 s, over the 2 s of a per-merge test
class ClubStatureTests extends BaseTest {

    private SaveGame game;
    private Club club;
    private GameData data;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        club = game.getCurrentClub();
        data = DatabaseLoader.getInstance().getGameData();
    }

    @Test
    void everyClubStartsWithAStatureUnderTheEraCeiling() {
        double ceiling = ClubStature.ceiling(data, 1888);
        assertEquals(75, ceiling, 0.0001, "the 1888 ceiling comes from club/stature.json");
        for (Club c : game.getAllClubs()) {
            assertNotNull(c.getStature(), c.getName());
            assertTrue(c.getStature() >= ClubStature.FLOOR && c.getStature() <= ceiling, c.getName() + " " + c.getStature());
        }
    }

    @Test
    void theCeilingsAreDatedAndRise() {
        assertEquals(75, ClubStature.ceiling(data, 1919), 0.0001);
        assertEquals(88, ClubStature.ceiling(data, 1920), 0.0001);
        assertEquals(94, ClubStature.ceiling(data, 1975), 0.0001);
        assertEquals(100, ClubStature.ceiling(data, 2025), 0.0001);
        assertEquals(75, ClubStature.ceiling(null, 2025), 0.0001, "no data: the code default");
    }

    @Test
    void aClubWithNoStatureIsDerivedOnceAndKeptAfter() {
        club.setStature(null);
        ClubStature.ensureAll(game, data);
        Double first = club.getStature();
        assertNotNull(first);
        club.getStadium().setCapacity(1);
        ClubStature.ensureAll(game, data);
        assertEquals(first, club.getStature(), "a club that has one is left alone");
    }

    @Test
    void aBiggerGroundAndAGoodStandingStartHigher() {
        club.getStadium().setCapacity(2000);
        double small = ClubStature.initial(game, club, 100);
        club.getStadium().setCapacity(20000);
        double big = ClubStature.initial(game, club, 100);
        assertTrue(big > small, big + " > " + small);
        assertEquals(small + ClubStature.GROUND_POINTS, big, 0.11);
    }

    @Test
    void theMoverNeverMovesMoreThanTheStepAndNeverPastTheCeiling() {
        for (Club c : game.getAllClubs()) {
            c.setStature(50.0);
        }
        club.setStature(74.5);
        club.setClubBalance(new BigDecimal("1000000"));
        List<ClubStature.Change> changes = ClubStature.rollover(game, data, 1888);
        assertTrue(changes.size() > 1);
        double step = ClubStature.maxStep(data, 1888);
        assertEquals(3, step, 0.0001);
        for (ClubStature.Change c : changes) {
            assertTrue(Math.abs(c.after() - c.before()) <= step + 1e-9, c.club().getName());
            assertTrue(c.after() <= 75 + 1e-9 && c.after() >= ClubStature.FLOOR, c.club().getName());
        }
        assertTrue(club.getStature() <= 75, "74.5 climbs at most to the ceiling: " + club.getStature());
    }

    @Test
    void aDebtAndAnEmptyGroundPullDownAndNeverBelowTheFloor() {
        club.setStature(ClubStature.FLOOR);
        club.setClubBalance(new BigDecimal("-500"));
        ClubStature.rollover(game, data, 1888);
        assertEquals(ClubStature.FLOOR, club.getStature(), 0.0001);
        club.setStature(30.0);
        ClubStature.rollover(game, data, 1888);
        assertTrue(club.getStature() < 30.0 && club.getStature() >= 27.0, "a debt costs a little: " + club.getStature());
    }

    @Test
    void theWordAndStarsFollowTheCuts() {
        assertEquals(1, ClubStature.band(19.9));
        assertEquals(2, ClubStature.band(20));
        assertEquals(3, ClubStature.band(40));
        assertEquals(4, ClubStature.band(60));
        assertEquals(5, ClubStature.band(80));
        club.setStature(61.0);
        assertEquals(4, ClubStature.of(club));
        assertEquals("club_stature_4", ClubStature.wordKey(ClubStature.of(club)));
        assertEquals(7, ClubStature.stars(club).lo(), "61 is the low edge of the fourth word: three and a half stars");
        assertTrue(ClubStature.stars(club).exact());
    }

    @Test
    void theEffectsAreSmallAndIdenticalForEveryClub() {
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && !c.getId().equals(club.getId())) {
                other = c;
                break;
            }
        }
        assertNotNull(other);
        club.setStature(70.0);
        other.setStature(70.0);
        assertEquals(ClubStature.gateFactor(club), ClubStature.gateFactor(other), 0.0, "AI parity: same function");
        assertEquals(ClubStature.capacityFactor(club), ClubStature.capacityFactor(other), 0.0);
        club.setStature(5.0);
        assertEquals(0.9, ClubStature.gateFactor(club), 1e-9);
        assertEquals(24000, GroundWorks.capacityCap(club));
        club.setStature(95.0);
        assertEquals(1.1, ClubStature.gateFactor(club), 1e-9);
        assertEquals(GroundWorks.MAX_CAPACITY, GroundWorks.capacityCap(club));
        club.setStature(null);
        assertEquals(1.0, ClubStature.gateFactor(club), 0.0, "none set: no effect");
        assertEquals(GroundWorks.MAX_CAPACITY, GroundWorks.capacityCap(club));
    }

    @Test
    void theStatureSurvivesASave() {
        club.setStature(61.5);
        Club other = null;
        for (Club c : game.getAllClubs()) {
            if (c != null && !c.getId().equals(club.getId())) {
                other = c;
            }
        }
        other.setStature(33.3);
        String text = SaveCodec.encode(game, "stature", java.time.LocalDateTime.of(1888, 9, 1, 0, 0));
        LoadResult result = SaveCodec.decode(text);
        assertTrue(result.isLoaded(), result.toString());
        SaveGame loaded = result.getGame();
        assertEquals(61.5, loaded.getCurrentClub().getStature(), 0.0);
        assertEquals(33.3, loaded.getClubById(other.getId()).getStature(), 0.0);
    }

    @Test
    void aSaveWithoutAStatureLoadsAndIsDerived() {
        club.setStature(null);
        String text = SaveCodec.encode(game, "old", java.time.LocalDateTime.of(1888, 9, 1, 0, 0));
        SaveGame loaded = SaveCodec.decode(text).getGame();
        assertNull(loaded.getCurrentClub().getStature(), "older saves carry none");
        ClubStature.ensureAll(loaded, data);
        assertNotNull(loaded.getCurrentClub().getStature());
    }

    /** C2-05b (D31): a Second Division with no stored level reads level 2 from its pyramid, never the old default 1. */
    @Test
    void aSecondDivisionClubIsRatedAtLevelTwo() {
        League sd = new League();
        sd.setId(990001L);
        sd.setName("Second Division");
        sd.setDataId("football-league-second");
        Club top = new Club("Second Top");
        top.setId(990002L);
        Club last = new Club("Second Last");
        last.setId(990003L);
        game.getAllClubs().add(top);
        game.getAllClubs().add(last);
        sd.setLeagueClubs(new ArrayList<>(List.of(top, last)));
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(LocalDateTime.of(1892, 9, 3, 15, 0));
        e.setFinalStandings(new ArrayList<>(List.of(LeagueStandingRow.of(1, top), LeagueStandingRow.of(2, last))));
        sd.setEditions(new ArrayList<>(List.of(e)));
        game.getMainAuthority().getLeagues().add(sd);

        assertNull(sd.getLevel(), "no stored level");
        assertEquals(2, Leagues.levelOf(game, sd));
        assertEquals(ClubStature.PLACE_PULL * (60 - 50), ClubStature.desire(game, top, 1892, 50), 1e-9,
                "a Second Division top place pulls to 60 (level 2), not the First Division's 100");
    }
}
