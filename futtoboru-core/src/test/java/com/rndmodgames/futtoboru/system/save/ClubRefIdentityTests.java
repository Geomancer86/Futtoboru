package com.rndmodgames.futtoboru.system.save;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * FIX-CLUBREF (D31, after FIX-SOAK175): the database lookups the engine resolves clubs, people and competitions with
 * ({@code getClubById}, {@code getClubByDataId}, {@code getPersonByDataId}, {@code getCompetitionByDataId}, clubs by
 * country) hand out the running game's own objects: after a load, and for a live game that goes on after a decode
 * of its copy ({@link SaveCodec#rebind}). Foundings, signings, new-season entries and cup draws all resolve through
 * them, so one object per club is what keeps a loaded save playing as the game before saving.
 */
@Tag("slow")
class ClubRefIdentityTests extends BaseTest {

    private static final LocalDateTime SAVED_AT = LocalDateTime.of(1888, 9, 1, 0, 0);

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    @Test
    void aLoadedSaveGetsTheDatabaseLookupsAsItsOwnObjects() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        assertEquals(List.of(), strangers(game), "a new game is its database's objects");
        SaveGame loaded = SaveCodec.decode(SaveCodec.encode(game, "clubref", SAVED_AT)).getGame();
        assertNotNull(loaded);
        assertEquals(List.of(), strangers(loaded), "the loaded save is what the lookups hand out");
    }

    @Test
    void aLiveGameKeptAfterADecodeGetsItsLookupsBack() {
        application.setSeed(1888L);
        SaveGame live = NewGameFixture.newGame(application);
        SaveCodec.decode(SaveCodec.encode(live, "clubref", SAVED_AT));
        assertFalse(strangers(live).isEmpty(), "the root: a decode binds the lookups to the copy it read");
        SaveCodec.rebind(live);
        assertEquals(List.of(), strangers(live), "rebind gives the live game its own objects back");
    }

    @Test
    void aFoundingAfterLoadTakesTheSavesClubs() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        PlayerBot bot = PlayerBot.newGame(1888L, s);
        SaveGame g = SaveCodec.decode(SaveCodec.encode(bot.game(), "clubref", SAVED_AT)).getGame();
        DatabaseLoader db = DatabaseLoader.getInstance();
        Club linfield = db.getClubByDataId("linfield");
        assertNotNull(linfield);
        assertSame(g.getClubById(linfield.getId()), linfield, "Linfield, in the world from 1888, is the save's");

        g.setGameDate(LocalDateTime.of(1890, 3, 14, 0, 0));
        List<League> founded = LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, db, application.random(), null),
                g.getGameDate());
        assertEquals(1, founded.size(), "the Irish League is founded");
        for (Club c : founded.get(0).getLeagueClubs()) {
            assertSame(g.getClubById(c.getId()), c, c.getName() + " is the save's own club object");
            assertSame(db.getClubByDataId(c.getDataId()), c, c.getName() + " is what the database hands out");
        }
        assertTrue(founded.get(0).getLeagueClubs().contains(linfield));
    }

    /** @return each lookup that hands out an object other than the game's own for one of its clubs, men or cups */
    static List<String> strangers(SaveGame g) {
        DatabaseLoader db = DatabaseLoader.getInstance();
        List<String> out = new ArrayList<>();
        Map<Club, Boolean> own = new IdentityHashMap<>();
        for (Club c : g.getAllClubs()) {
            own.put(c, Boolean.TRUE);
            if (db.getClubById(c.getId()) != c) {
                out.add("getClubById " + c.getName());
            }
            if (c.getDataId() != null && db.getClubByDataId(c.getDataId()) != c) {
                out.add("getClubByDataId " + c.getDataId());
            }
            for (Player p : c.getPlayers() == null ? List.<Player>of() : c.getPlayers()) {
                Person man = p.getPerson();
                Person data = man == null || man.getDataId() == null ? null : db.getPersonByDataId(man.getDataId());
                // a man two squads list is a copy with its own id (by design); the canonical one must be the game's
                if (data != null && data.getId().equals(man.getId()) && data != man) {
                    out.add("getPersonByDataId " + man.getDataId());
                }
            }
        }
        for (Club c : db.getClubs()) {
            if (c != null && g.getClubById(c.getId()) != null && !own.containsKey(c)) {
                out.add("getClubs " + c.getName());
            }
        }
        for (List<Club> byCountry : db.getClubsByCountry().values()) {
            for (Club c : byCountry) {
                if (c != null && g.getClubById(c.getId()) != null && !own.containsKey(c)) {
                    out.add("getClubsByCountry " + c.getName());
                }
            }
        }
        for (League l : com.rndmodgames.futtoboru.engine.season.Leagues.all(g)) {
            for (Club c : l.getLeagueClubs()) {
                if (c != null && !own.containsKey(c)) {
                    out.add("league " + l.getName() + " lists a copy of " + c.getName());
                }
            }
        }
        for (Competition c : db.getCompetitions()) {
            if (c.getDataId() != null && db.getCompetitionByDataId(c.getDataId()) != c) {
                out.add("getCompetitionByDataId " + c.getDataId());
            }
        }
        return out;
    }
}
