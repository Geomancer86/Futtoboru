package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * PROMO-91: the AI-only Scottish and Irish Leagues take their 1891-92 members from the season-1891-92 pack's editions
 * at their rollover (Scotland 12: Clyde and Leith Athletic in, Cowlairs out; Ireland 10), a league the player's club
 * plays in is left to the game's own rules, and a league with no edition for the season keeps its clubs.
 */
@Tag("slow") // a New Game world, ~5 s
class LeagueRollCallTests extends BaseTest {

    private static final LocalDateTime JUNE_1891 = LocalDateTime.of(1891, 6, 1, 0, 0);

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static SaveGame world() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "stoke";
        return PlayerBot.newGame(1888L, s).game();
    }

    /** a league of the game as its founding made it: the founders listed */
    private static League league(SaveGame save, DatabaseLoader db, String dataId, String country, String... founders) {
        League league = new League();
        league.setId(save.getIdAllocator().nextId());
        league.setName(dataId);
        league.setDataId(dataId);
        league.setCountryDataId(country);
        league.setLeagueClubs(new ArrayList<>());
        for (String id : founders) {
            Club club = db.getClubByDataId(id);
            Club inGame = club != null ? save.getClubById(club.getId()) : null;
            club = inGame != null ? inGame : db.foundingClubFromRecord(id, 1890, save.getIdAllocator());
            save.addClub(club);
            Leagues.join(save, league, club);
        }
        return league;
    }

    private static List<String> ids(League league) {
        List<String> out = new ArrayList<>();
        for (Club c : league.getLeagueClubs()) {
            out.add(c.getDataId());
        }
        return out;
    }

    @Test
    void theScottishAndIrishLeaguesTakeTheirSourcedMembers() {
        SaveGame save = world();
        DatabaseLoader db = DatabaseLoader.getInstance();
        League scotland = league(save, db, "scottish-league", "scotland", "abercorn", "cambuslang", "celtic",
                "cowlairs", "dumbarton", "heart-of-midlothian", "rangers", "renton", "st-mirren", "third-lanark",
                "vale-of-leven");
        assertEquals(12, LeagueRollCall.members(db, scotland, 1891).size(), "the 1891-92 edition lists 12");
        List<Club> joined = LeagueRollCall.apply(save, db, scotland, 1891, JUNE_1891, DatabaseLoader.getRandom());
        List<String> now = ids(scotland);
        assertEquals(12, now.size(), "a Scottish League of 12 in 1891-92: " + now);
        assertTrue(now.contains("clyde") && now.contains("leith-athletic"), "Clyde and Leith Athletic elected");
        assertFalse(now.contains("cowlairs"), "Cowlairs out");
        assertEquals(2, joined.size(), "two joined");
        for (Club c : joined) {
            assertTrue(c.getPlayers().size() >= 11, c.getName() + " can field a side");
            assertTrue(save.getClubById(c.getId()) != null, c.getName() + " is in the world");
        }
        Club cowlairs = save.getClubById(db.getClubByDataId("cowlairs").getId());
        assertTrue(cowlairs != null && cowlairs.getCurrentLeague() == null, "Cowlairs stays in the world, in no league");

        League ireland = league(save, db, "irish-league", "ireland", "clarence", "cliftonville", "distillery",
                "glentoran", "linfield", "milford", "oldpark", "ulster");
        LeagueRollCall.apply(save, db, ireland, 1891, JUNE_1891, DatabaseLoader.getRandom());
        List<String> irish = ids(ireland);
        assertEquals(10, irish.size(), "an Irish League of 10 in 1891-92: " + irish);
        assertTrue(irish.contains("lancashire-fusiliers") && irish.contains("belfast-ymca"), "the newcomers");
        assertFalse(irish.contains("clarence") || irish.contains("milford"), "Clarence and Milford gone");
    }

    /** FIX-LEAGUE-ENTRY: the Southern League (England's calendar) takes its 1895-96 edition: 10 + 9, New Brompton up */
    @Test
    void theSouthernLeagueTakesItsSourcedEditionAtTheRollover() {
        SaveGame save = world();
        DatabaseLoader db = DatabaseLoader.getInstance();
        League one = league(save, db, "southern-league", "england", "chatham-town", "clapton", "ilford", "luton-town",
                "millwall-athletic", "reading", "royal-ordnance-factories", "southampton", "swindon-town");
        League two = league(save, db, "southern-league-second", "england", "bromley", "chesham-town", "maidenhead",
                "new-brompton", "old-st-stephens", "sheppey-united", "uxbridge");
        LocalDateTime june = LocalDateTime.of(1895, 6, 1, 0, 0);
        assertEquals(10, LeagueRollCall.members(db, one, 1895).size());
        assertEquals(9, LeagueRollCall.members(db, two, 1895).size());
        LeagueRollCall.apply(save, db, one, 1895, june, DatabaseLoader.getRandom());
        LeagueRollCall.apply(save, db, two, 1895, june, DatabaseLoader.getRandom());
        assertEquals(10, one.getLeagueClubs().size(), "Division One: " + ids(one));
        assertEquals(9, two.getLeagueClubs().size(), "Division Two: " + ids(two));
        assertTrue(ids(one).contains("new-brompton") && !ids(two).contains("new-brompton"), "New Brompton moves up");
        assertTrue(ids(two).contains("wolverton-lnwr") && ids(two).contains("guildford"), "newcomers in Division Two");
        assertEquals(0, Leagues.inTwoLeagues(save).size(), "the one-league rule holds");
    }

    @Test
    void thePlayersLeagueAndASeasonWithoutAnEditionAreLeftAlone() {
        SaveGame save = world();
        DatabaseLoader db = DatabaseLoader.getInstance();
        League ireland = league(save, db, "irish-league", "ireland", "clarence", "cliftonville", "distillery",
                "glentoran", "linfield", "milford", "oldpark", "ulster");
        League own = league(save, db, "irish-league", "ireland", "clarence", "cliftonville");
        own.getLeagueClubs().add(save.getCurrentClub()); // listed only: the player's club is in it
        assertTrue(LeagueRollCall.apply(save, db, own, 1891, JUNE_1891, DatabaseLoader.getRandom()).isEmpty(),
                "the player's league follows the game's own votes");
        assertEquals(3, own.getLeagueClubs().size(), "unchanged");
        assertTrue(LeagueRollCall.members(db, ireland, 1889).isEmpty(), "no 1889-90 Irish edition");
        League england = league(save, db, "football-league", "england", "stoke");
        assertTrue(LeagueRollCall.members(db, england, 1891).isEmpty(), "a league the data did not found: no roll call");
    }
    /** FIX-LINDEBT: apply and the game invariants share one rule for when the roll call leaves a league alone */
    @Test
    void theRollCallRuleIsSharedByTheApplierAndTheInvariant() {
        SaveGame save = world();
        DatabaseLoader db = DatabaseLoader.getInstance();
        League ireland = league(save, db, "irish-league", "ireland", "clarence", "cliftonville", "distillery",
                "glentoran", "linfield", "milford", "oldpark", "ulster");
        List<String> members = LeagueRollCall.members(db, ireland, 1891);
        assertFalse(members.isEmpty(), "the 1891-92 Irish edition exists");
        assertFalse(LeagueRollCall.playersLeague(save, ireland, members), "an AI-only league: the roll call is enforced");
        League own = league(save, db, "irish-league", "ireland", "clarence", "cliftonville");
        own.getLeagueClubs().add(save.getCurrentClub());
        assertTrue(LeagueRollCall.playersLeague(save, own, members), "the player's club plays in it: skipped");
        List<String> withPlayer = new ArrayList<>(members);
        withPlayer.add(save.getCurrentClub().getDataId());
        assertTrue(LeagueRollCall.playersLeague(save, ireland, withPlayer), "the player's club is a member: skipped");
        List<String> kept = new ArrayList<>(members);
        kept.add(save.getCurrentClub().getDataId());
        assertFalse(LeagueRollCall.playersLeague(save, own, kept), "the player's club is listed and kept: the roll call runs");
    }
}
