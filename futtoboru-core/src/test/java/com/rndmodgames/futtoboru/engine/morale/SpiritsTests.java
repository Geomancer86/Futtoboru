package com.rndmodgames.futtoboru.engine.morale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerInjury;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/** MOR-01a: spirits move with picks, results, a long injury and a fine; same seed same values; old saves read level. */
@Tag("slow") // D111: 32 s, over the 2 s of a per-merge test
class SpiritsTests extends BaseTest {

    private static final LocalDateTime MONDAY = LocalDateTime.of(1888, 10, 1, 4, 0);
    private SaveGame game;
    private Club preston;
    private List<Player> eleven;
    private Player benched;

    @BeforeEach
    void newGame() {
        application.setSeed(1888L);
        game = NewGameFixture.newGame(application);
        preston = game.getCurrentClub();
        eleven = new ArrayList<>(preston.getPlayers().subList(0, 11));
        benched = preston.getPlayers().get(11);
        for (Player p : preston.getPlayers()) {
            p.setSpirits(null);
            p.setTemperament(50.0); // VH-3a: the pins are for a man of ordinary temper
            p.setInjury(null);
        }
    }

    private Match played(LocalDateTime day, int mine, int theirs) {
        Match m = new Match();
        m.setHomeClubId(preston.getId());
        m.setAwayClubId(-1L);
        m.setMatchDateTime(day);
        m.setIsPlayed(true);
        m.setHomeGoals(mine);
        m.setAwayGoals(theirs);
        TeamSheet sheet = new TeamSheet();
        for (int i = 0; i < eleven.size(); i++) {
            sheet.setPlayerId(i, eleven.get(i).getId());
        }
        m.setHomeSheet(sheet);
        preston.getPlayedMatches().add(m);
        return m;
    }

    @Test
    void leftOutFourWeeksItFalls() {
        double start = Spirits.of(benched);
        LocalDateTime monday = MONDAY;
        double last = start;
        for (int w = 0; w < 4; w++) {
            played(monday.minusDays(2), 1, 1);
            Spirits.weekly(game, monday);
            double now = Spirits.of(benched);
            assertTrue(now < last, "week " + w + ": " + now + " < " + last);
            last = now;
            monday = monday.plusDays(7);
        }
        assertTrue(last < start - 5, "four weeks out: " + last);
    }

    @Test
    void aManHurtOnMatchDayAndFitByMondayIsNotSlighted() {
        // MOR-01a fix: the Monday reading of availability must be the match day's, not today's
        Match m = played(MONDAY.minusDays(2), 1, 1);
        m.setHomeOutIds(new ArrayList<>(List.of(benched.getId()))); // he could not play on Saturday; fit again now
        Spirits.weekly(game, MONDAY);
        double hurt = Spirits.of(benched);
        benched.setSpirits(null);
        m.setHomeOutIds(new ArrayList<>()); // fit on the day and left out: slighted
        Spirits.weekly(game, MONDAY);
        assertEquals(hurt - 3.0 * 0.9, Spirits.of(benched), 0.0001, "slighted by left-out only when fit on the day");
    }

    @Test
    void kickOffRecordsWhoCouldNotPlay() {
        PlayerInjury inj = new PlayerInjury();
        inj.setDaysOut(5);
        inj.setUntil(MONDAY.minusDays(1));
        benched.setInjury(inj);
        Match m = new Match();
        m.setHomeClubId(preston.getId());
        m.setAwayClubId(game.getAllClubs().stream().filter(c -> !c.getId().equals(preston.getId())).findFirst().get().getId());
        m.setMatchDateTime(MONDAY.minusDays(2));
        com.rndmodgames.futtoboru.engine.team.TeamSheets.kickOff(m, preston, true, game, application.random());
        assertTrue(m.getHomeOutIds().contains(benched.getId()));
        preston.getPlayedMatches().add(m);
        benched.setInjury(null); // fit by Monday
        Spirits.weekly(game, MONDAY);
        double hurt = Spirits.of(benched);
        m.setHomeOutIds(new ArrayList<>()); // the control: had he been fit on the day he would be slighted
        benched.setSpirits(null);
        Spirits.weekly(game, MONDAY);
        assertEquals(hurt - 3.0 * 0.9, Spirits.of(benched), 0.0001);
    }

    @Test
    void aWinLiftsTheEleven() {
        // the start's wage cut (FIX-REV88-09c) leaves wages short of the ask, which is its own mover: isolate the win
        preston.getPlayerContracts().forEach(c -> c.setIsActive(false));
        played(MONDAY.minusDays(2), 3, 0);
        Spirits.weekly(game, MONDAY);
        Player p = eleven.get(0);
        assertTrue(Spirits.of(p) > Spirits.defaults().get(Spirits.LEVEL), "" + Spirits.of(p));
    }

    @Test
    void aLossLowersTheElevenBelowAWin() {
        played(MONDAY.minusDays(2), 0, 3);
        Spirits.weekly(game, MONDAY);
        double lost = Spirits.of(eleven.get(0));
        eleven.get(0).setSpirits(null);
        preston.getPlayedMatches().clear();
        played(MONDAY.minusDays(2), 3, 0);
        Spirits.weekly(game, MONDAY);
        assertTrue(lost < Spirits.of(eleven.get(0)));
    }

    @Test
    void onlyMondaysAndOnlyTheWeekGoneCount() {
        played(MONDAY.minusDays(20), 3, 0);
        Spirits.weekly(game, MONDAY);
        assertEquals(50.0, Spirits.of(benched), 6.0, "an old match is not counted");
        benched.setSpirits(null);
        played(MONDAY.minusDays(2), 3, 0);
        Spirits.weekly(game, MONDAY.plusDays(1));
        assertNull(benched.getSpirits(), "Tuesday does nothing");
    }

    @Test
    void aLongInjuryAndAFineLowerSpirits() {
        Player p = preston.getPlayers().get(1);
        Spirits.weekly(game, MONDAY);
        double plain = Spirits.of(p);
        p.setSpirits(null);
        PlayerInjury inj = new PlayerInjury();
        inj.setDaysOut(40);
        p.setInjury(inj);
        Spirits.weekly(game, MONDAY);
        assertTrue(Spirits.of(p) < plain, Spirits.of(p) + " < " + plain);
        p.setSpirits(null);
        Spirits.fine(p);
        assertEquals(42.0, Spirits.of(p), 0.0001);
    }

    @Test
    void sameStateSameValues() {
        played(MONDAY.minusDays(2), 2, 1);
        Spirits.weekly(game, MONDAY);
        List<Double> first = new ArrayList<>();
        for (Player p : preston.getPlayers()) {
            first.add(Spirits.of(p));
            p.setSpirits(null);
        }
        Spirits.weekly(game, MONDAY);
        for (int i = 0; i < first.size(); i++) {
            assertEquals(first.get(i), Spirits.of(preston.getPlayers().get(i)), 0.0);
        }
    }

    @Test
    void aSaveWithoutTheFieldReadsLevelAndTheFieldRoundTrips() {
        Player a = preston.getPlayers().get(0);
        Player b = preston.getPlayers().get(1);
        a.setSpirits(null);
        b.setSpirits(37.5);
        assertEquals(50.0, Spirits.of(a), 0.0);
        String text = SaveCodec.encode(game, "MOR-01a", LocalDateTime.of(2000, 1, 1, 0, 0));
        LoadResult loaded = SaveCodec.decode(text);
        assertTrue(loaded.isLoaded(), loaded.toString());
        Club club = loaded.getGame().getCurrentClub();
        assertNull(club.getPlayers().get(0).getSpirits());
        assertEquals(50.0, Spirits.of(club.getPlayers().get(0)), 0.0);
        assertEquals(37.5, club.getPlayers().get(1).getSpirits(), 0.0);
        NewGameFixture.bind(application, game);
    }
}
