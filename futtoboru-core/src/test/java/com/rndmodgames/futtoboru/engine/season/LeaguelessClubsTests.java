package com.rndmodgames.futtoboru.engine.season;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.cup.CharityCupData;
import com.rndmodgames.futtoboru.engine.cup.CupEntry;
import com.rndmodgames.futtoboru.engine.finances.ClubEconomies;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;

/**
 * PACK-89 (producer's pick): the staged Scottish clubs of 1890-91 that were not League founders (competitions.json
 * {@code leaguelessClubs}) wait in the database like the founders and enter the world on the founding day outside the
 * League: a ground, a squad, a committee, money, friendlies and the local charity cups, no table row (D31).
 */
class LeaguelessClubsTests extends BaseTest {

    static final LocalDateTime FOUNDED = LocalDateTime.of(1890, 4, 30, 0, 0);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static PlayerBot newGame() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        s.alsoCountries = List.of("scotland", "ireland"); // DC-03c: a league founds only in a ticked country
        return PlayerBot.newGame(1888L, s);
    }

    /** the Scottish clubs in the world */
    private static int scots(SaveGame g) {
        return (int) g.getAllClubs().stream().filter(c -> c.getCountry() != null
                && "scotland".equals(c.getCountry().getDataId())).map(Club::getId).distinct().count();
    }

    private static FoundedLeague scottish(DatabaseLoader db) {
        return db.getFoundedLeagues().stream().filter(f -> "scottish-league".equals(f.competitionDataId()))
                .findFirst().orElseThrow();
    }

    @Test
    void theClubsLoadInThePackAndWaitForTheFoundingDay() {
        SaveGame g = newGame().game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        FoundedLeague f = scottish(db);
        assertEquals(19, f.leagueless().size(), "the staged non-founders of 1890-91");
        assertTrue(f.leagueless().contains("queens-park"));
        assertTrue(f.leagueless().contains("hibernian"));
        assertEquals(30, f.entering().size());
        for (String id : f.leagueless()) {
            assertTrue(db.entersLater(id), id);
            Club club = db.getClubByDataId(id);
            assertNotNull(club, id + " has a squad");
            assertTrue(club.getPlayers().size() >= 11, id + ": " + club.getPlayers().size() + " men");
            assertNotNull(club.getStadium(), id + " has a ground");
            assertTrue(club.getStadium().getCapacity() > 0, id);
            assertEquals("scotland", club.getCountry().getDataId(), id);
            assertNull(g.getClubById(club.getId()), id + " is not in the 1888 world");
        }
    }

    @Test
    void onTheFoundingDayTheyEnterTheWorldOutsideTheLeagueWithMoneyAndFriendlies() {
        PlayerBot bot = newGame();
        SaveGame g = bot.game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        int before = scots(g);
        g.setGameDate(FOUNDED);
        League sl = LeagueFoundingDay.daily(ctx, g.getGameDate()).stream()
                .filter(l -> "scottish-league".equals(l.getDataId())).findFirst().orElseThrow();
        assertEquals(11, sl.getLeagueClubs().size(), "the League keeps its eleven founders");
        assertEquals(before + 11 + 19, scots(g), "founders and league-less clubs enter (PACK-90: the Irish League may found the same day)");
        assertTrue(Leagues.inTwoLeagues(g).isEmpty());
        LocalDate day = LocalDate.of(1890, 9, 6);
        for (String id : scottish(db).leagueless()) {
            Club club = db.getClubByDataId(id);
            assertNotNull(g.getClubById(club.getId()), id + " is in the world");
            assertNull(Leagues.of(g, club), id + " has no league (no table row)");
            assertFalse(sl.getLeagueClubs().contains(club), id);
            assertNotNull(club.getCommittee(), id + " has its committee");
            assertNotNull(club.getClubBalance(), id + " has its money");
            assertTrue(CupEntry.eligible(club), id + " can field a side at its ground");
            double chance = ClubEconomies.of(g, club, day).getFriendlyChance();
            assertTrue(chance > 0, id + " seeks friendlies: " + chance);
        }
        assertTrue(LeagueFoundingDay.daily(ctx, FOUNDED.plusDays(1)).isEmpty(), "entered once");
        assertEquals(before + 30, scots(g));
    }

    @Test
    void theScottishCharityCupsInviteThem() {
        newGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<CharityCupData.Def> defs = CharityCupData.defs(db.getGameData(), 1890);
        CharityCupData.Def glasgow = defs.stream().filter(d -> "glasgow-charity-cup".equals(d.id())).findFirst()
                .orElseThrow();
        assertTrue(glasgow.clubs().contains("queens-park"));
        assertEquals(5, glasgow.startMonth(), "after the Scottish season");
        assertTrue(defs.stream().anyMatch(d -> d.clubs().contains("hibernian")));
        assertTrue(CharityCupData.defs(db.getGameData(), 1889).stream()
                .noneMatch(d -> "glasgow-charity-cup".equals(d.id())), "not before the clubs are in the world");
    }

    /**
     * A founder already in the world (Linfield, an 1888-89 FA Cup entrant, founds the Irish League in 1890) joins as the
     * save's own Club, even when the save holds its own copy (a loaded save): no second Club with the same id in the
     * league (the SaveCodec "two Club objects share id" error of the 1888 bot run).
     */
    @Test
    void aFounderAlreadyInTheWorldJoinsAsTheSavesOwnClub() {
        SaveGame g = newGame().game();
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<Club> all = g.getAllClubs();
        int at = -1;
        for (int i = 0; i < all.size(); i++) {
            if ("linfield".equals(all.get(i).getDataId())) {
                at = i;
            }
        }
        assertTrue(at >= 0, "Linfield is in the 1888 world");
        Club loaded = all.get(at);
        Club copy = new Club(loaded.getName());
        copy.setId(loaded.getId());
        copy.setDataId(loaded.getDataId());
        copy.setCountry(loaded.getCountry());
        copy.setStadium(loaded.getStadium());
        copy.setPlayers(loaded.getPlayers());
        all.set(at, copy);
        LeagueFoundingDay.Context ctx = new LeagueFoundingDay.Context(g, db, application.random(), null);
        g.setGameDate(FOUNDED);
        for (League l : LeagueFoundingDay.daily(ctx, g.getGameDate())) {
            for (Club c : l.getLeagueClubs()) {
                assertSame(g.getClubById(c.getId()), c, l.getName() + ": " + c.getName());
            }
        }
    }
}
