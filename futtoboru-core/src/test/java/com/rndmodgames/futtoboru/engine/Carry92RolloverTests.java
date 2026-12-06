package com.rndmodgames.futtoboru.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.recruitment.TransferFees;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.season.ReElectionManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.CupFormat;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * CARRY-92 + CARRY-93 (one career 1888-89 to 1893-94): at the 1 May 1892 and 1 May 1893 rollovers a running career,
 * started in 1888-89 or 1889-90, reads the season-1892-93 and season-1893-94 packs for rules only, although both are
 * start seasons: their calendars (League from 3 September 1892 and 2 September 1893), wage bands, economy and FA Cup
 * formats; the era's two divisions with test matches (First 16, Second 12 in 1892-93; Second 15 in 1893-94) and retain
 * and transfer from 1 September 1893. Their start state (Season, League lists, squads, the clubs only they list, such as
 * Liverpool) never enters the running career; a career saved in April 1892 loads on its own 1888-89 database with its
 * club, men, money and contracts as it saved them.
 */
@Tag("slow") // 7-10 s (a new 1888 career and a save round trip), over the 2 s rule
class Carry92RolloverTests extends BaseTest {

    @AfterEach
    void forgetGame() {
        EraRules.useGame(null);
    }

    @AfterAll
    static void restore() {
        EraRules.useGame(null);
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static DatabaseLoader built(String startSeason) {
        DatabaseLoader.chooseStartSeason(startSeason);
        DatabaseLoader.resetDatabaseLoaderInstance();
        return DatabaseLoader.getInstance();
    }

    @Test
    void anEighteenEightyEightCareerTurnsToThe1892And1893Packs() {
        DatabaseLoader db = built(null);
        rulesTurnAtTheRollovers(db, "1888-89");
    }

    @Test
    void aCareerCarriedFromEighteenEightyNineTurnsToThe1892And1893Packs() {
        DatabaseLoader db = built("1889-90");
        rulesTurnAtTheRollovers(db, "1889-90");
    }

    private static void rulesTurnAtTheRollovers(DatabaseLoader db, String start) {
        assertEquals(start, db.getStartSeason(), "the database's start season");
        GameData data = db.getGameData();
        for (String pack : new String[] { "1892-93", "1893-94" }) {
            assertNotNull(data.get(GameData.SEASON, pack), start + ": " + pack + " is loaded");
            assertTrue(data.isStartSeason(pack), pack + " is a New Game start season too");
            // ...but a running career reads its rules only: none of its start state is built
            assertNull(db.getSeasonByDataId(pack), start + ": no Season object of " + pack);
        }
        int startYear = Integer.parseInt(start.substring(0, 4));
        assertEquals(db.getSeasonLeagueClubs(startYear), db.getSeasonLeagueClubs(1892),
                start + ": the 1892-93 real League list is never read, only the start season's");
        assertEquals(db.getSeasonLeagueClubs(startYear), db.getSeasonLeagueClubs(1893),
                start + ": nor the 1893-94 list");
        assertNull(db.getClubByDataId("liverpool"), start + ": a club only the 1892-93 squads list is not built");

        // the calendars: 1 May turns the season; the packs' openings
        assertEquals(1891, ContractCalendar.seasonOf(LocalDate.of(1892, 4, 30)));
        assertEquals(1892, ContractCalendar.seasonOf(LocalDate.of(1892, 5, 1)));
        assertEquals(1893, ContractCalendar.seasonOf(LocalDate.of(1893, 5, 1)));
        LocalDate o91 = SeasonCalendar.forSeason(1891).leagueOpening();
        LocalDate o92 = SeasonCalendar.forSeason(1892).leagueOpening();
        LocalDate o93 = SeasonCalendar.forSeason(1893).leagueOpening();
        assertEquals(LocalDate.of(1892, 9, 3), o92, start + ": 1892-93 opens on 3 September 1892");
        assertEquals(LocalDate.of(1893, 9, 2), o93, start + ": 1893-94 opens on 2 September 1893");

        // the era: one division of 14 in 1891-92; two with test matches from 1892-93, First 16, Second 12 then 15
        EraProfile.Resolved e91 = EraRules.at(o91, Leagues.FOOTBALL_LEAGUE);
        EraProfile.Resolved e92 = EraRules.at(o92, Leagues.FOOTBALL_LEAGUE);
        EraProfile.Resolved e93 = EraRules.at(o93, Leagues.FOOTBALL_LEAGUE);
        assertEquals(1, EraRules.divisions(e91), start + ": one division in 1891-92");
        assertEquals(14, e91.getInt(ReElectionManager.TOP_DIVISION_CLUBS));
        assertEquals(2, EraRules.divisions(e92), start + ": the Second Division from 1892-93");
        assertEquals(EraRules.Promotion.TEST_MATCHES, EraRules.promotion(e92), start + ": by test matches");
        assertEquals(16, e92.getInt(ReElectionManager.TOP_DIVISION_CLUBS), start + ": a First Division of 16");
        assertEquals(12, ReElectionManager.secondDivisionSize(e92), start + ": a Second Division of 12");
        assertEquals(16, e93.getInt(ReElectionManager.TOP_DIVISION_CLUBS), start + ": 16 again in 1893-94");
        assertEquals(15, ReElectionManager.secondDivisionSize(e93), start + ": the Second grows to 15 in 1893-94");

        // retain and transfer from 1 September 1893: the May 1893 rollover is still free, the May 1894 one is not
        assertFalse(TransferFees.retainAndTransfer(LocalDate.of(1893, 8, 31)), start + ": free until 31 August 1893");
        assertTrue(TransferFees.retainAndTransfer(LocalDate.of(1893, 9, 1)), start + ": held from 1 September 1893");
        assertFalse(TransferFees.holdsAtRollover(1892), start + ": 1 May 1893 frees the men not re-engaged");
        assertTrue(TransferFees.holdsAtRollover(1893), start + ": 1 May 1894 holds the retained");

        // wages, money and the Cup of each pack
        for (int season : new int[] { 1892, 1893 }) {
            assertEquals(100, ContractBand.shillings(leagueBand(db, season).getSeasonWageMax()),
                    start + ": the League top wage of " + season + ", shillings");
            assertEquals(6, ClubEconomy.forStanding(db.getEconomies(season), "league").getLeagueAdmissionPence(),
                    start + ": the League admission of " + season);
        }
        CupFormat c92 = data.cupFormat("fa-cup", "1892-93");
        CupFormat c93 = data.cupFormat("fa-cup", "1893-94");
        assertNotNull(c92, start + ": the 1892-93 FA Cup format");
        assertNotNull(c93, start + ": the 1893-94 FA Cup format");
        assertEquals(32, c92.properClubs());
        assertEquals(22, c92.exemptCount());
        assertEquals(32, c93.properClubs());
        assertEquals(22, c93.exemptCount());
    }

    private static ContractBand leagueBand(DatabaseLoader db, int season) {
        return db.getContractBands(season).stream().filter(b -> ContractBand.LEAGUE.equals(b.getStanding()))
                .findFirst().orElseThrow();
    }

    /**
     * A running 1888 career saved on 30 April 1892, the last day of 1891-92: it loads on its own 1888-89 database (not
     * the 1892-93 start pack's, although the date is past that pack's start), with its club, men, money and
     * engagements as saved, and the 1892-93 rules in force for its next season.
     */
    @Test
    void aCareerSavedInApril1892LoadsOnItsOwnWorld() {
        built(null);
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "preston-north-end";
        SaveGame g = PlayerBot.newGame(1888L, s).game();
        g.setGameDate(LocalDate.of(1892, 4, 30).atTime(6, 0));
        Club mine = g.getCurrentClub();
        String clubData = mine.getDataId();
        BigDecimal balance = mine.getClubBalance();
        int contracts = mine.getPlayerContracts().size();
        Map<String, Long> men = new HashMap<>();
        for (Player p : mine.getPlayers()) {
            men.put(p.getPerson().getDataId() != null ? p.getPerson().getDataId() : "#" + p.getPerson().getId(),
                    p.getPerson().getId());
        }
        int clubs = g.getAllClubs().size();

        String text = SaveCodec.encode(g, "CARRY-92 April 1892", g.getGameDate());
        LoadResult r = SaveCodec.decode(text);
        assertTrue(r.isLoaded(), r.toString());
        SaveGame back = r.getGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        assertEquals("1888-89", db.getStartSeason(), "built for the season the career started in");
        assertNull(db.getSeasonByDataId("1892-93"), "the 1892-93 start state is not built");
        assertNull(db.getClubByDataId("liverpool"), "nor its clubs");
        // CLUB-ARRIVALS re-pin: the save jumped to April 1892 without its days, so at load it takes in the clubs formed
        // since (Liverpool on 15 March 1892 among them) as non-league clubs of its own; none comes as start state
        Club liverpool = com.rndmodgames.futtoboru.engine.season.ClubArrivals.inGame(back, "liverpool");
        assertNotNull(liverpool, "Liverpool arrived (15 March 1892) as the save's own club");
        assertNull(com.rndmodgames.futtoboru.engine.season.Leagues.of(back, liverpool), "outside the League");
        int arrived = (int) back.getAllClubs().stream().filter(c -> g.getAllClubs().stream()
                .noneMatch(o -> o.getId().equals(c.getId()))).count();
        assertTrue(arrived > 0, "the clubs formed since 1888");
        assertEquals(clubs + arrived, back.getAllClubs().size(), "the save's own world plus its arrivals");

        Club loaded = back.getCurrentClub();
        assertEquals(clubData, loaded.getDataId(), "the club after load");
        assertEquals(0, balance.compareTo(loaded.getClubBalance()), "the balance after load");
        assertEquals(contracts, loaded.getPlayerContracts().size(), "the engagements after load");
        assertEquals(men.size(), loaded.getPlayers().size(), "the squad after load");
        for (Player p : loaded.getPlayers()) {
            String key = p.getPerson().getDataId() != null ? p.getPerson().getDataId() : "#" + p.getPerson().getId();
            assertEquals(men.get(key), p.getPerson().getId(), key + " is the same man");
            assertEquals(loaded.getId(), p.getPerson().getCurrentClubId(),
                    key + " stays where the save has him, whatever the 1892-93 squads say");
        }
        assertNotNull(back.getMainAuthority(), "the career's own authority");
        assertEquals(LocalDate.of(1892, 9, 3), SeasonCalendar.forSeason(1892).leagueOpening(),
                "the 1892-93 calendar for its next season");
    }
}
