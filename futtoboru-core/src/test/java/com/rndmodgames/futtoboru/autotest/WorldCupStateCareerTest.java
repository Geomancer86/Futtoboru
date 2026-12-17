package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter.OutputType;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.engine.internationals.Tournament;
import com.rndmodgames.futtoboru.engine.internationals.TournamentCallUps;
import com.rndmodgames.futtoboru.engine.internationals.TournamentPlay;
import com.rndmodgames.futtoboru.engine.internationals.TournamentState;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveCodec;

/**
 * NAT-08: a 1965-66 career plays the World Cup of the data from its real fixtures as a saved edition (groups, tables,
 * the knock-out bracket, a champion), the same outcome whether or not it is saved and loaded mid-tournament; a save
 * from before saved tournaments (v14) with the edition under way ends it on the seeded model.
 */
@Tag("slow")
class WorldCupStateCareerTest extends BaseTest {

    static Career1965 run;
    static String competition;
    static LocalDate opens;
    static LocalDate closes;
    static LocalDate middle;
    /** the save text on the middle day, before that day's step */
    static String mid;
    /** the edition played straight through */
    static List<String> straight;

    @BeforeAll
    static void start() {
        run = Career1965.start();
        GameData data = DatabaseLoader.getInstance().getGameData();
        competition = Tournament.competitions(data).stream().filter(id -> id.startsWith("world-cup")
                && !Tournament.fromState(data, id, null, 0L).roundRobin()) /* the finals, not a qualifying group */.findFirst().orElseThrow();
        Tournament.Result r = Tournament.fromState(data, competition, null, run.game.getSeed());
        opens = r.opens();
        closes = r.closes();
        middle = opens.plusDays(9); // the last group days
        // the host's first opponent has no clubs in an England and Scotland career: sixteen men of Scottish clubs are
        // made its countrymen, so that match is played by two squads of the game
        String opponent = r.schedule().get(0).away();
        com.rndmodgames.futtoboru.data.Country c = DatabaseLoader.getInstance().getCountryByDataId(opponent);
        assertNotNull(c, opponent);
        int moved = 0;
        for (com.rndmodgames.futtoboru.data.Club club : run.game.getAllClubs()) {
            for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
                if (moved < 16 && p.getPerson() != null && p.getPerson().getCountry() != null
                        && "scotland".equals(p.getPerson().getCountry().getDataId())) {
                    p.getPerson().setCountry(c);
                    moved++;
                }
            }
        }
        assertEquals(16, moved);
        playDays(run.game, opens.minusDays(r.rules().noticeDays() + 1), middle.minusDays(1));
        mid = SaveCodec.encode(run.game, "NAT-08", LocalDateTime.of(2026, 12, 9, 12, 0));
        playDays(run.game, middle, closes.plusDays(2));
        straight = lines(TournamentState.find(run.game, competition));
    }

    @AfterAll
    static void finish() {
        Career1965.finish();
    }

    /** The day steps of the tournament (call-ups, then the matches) from {@code from} to {@code to}, the game's day kept. */
    static void playDays(SaveGame game, LocalDate from, LocalDate to) {
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            LocalDateTime now = d.atStartOfDay();
            game.setGameDate(now);
            TournamentCallUps.daily(game, now, null);
            TournamentPlay.daily(game, now, RandomSource.seeded(game.getSeed()));
        }
    }

    static List<String> lines(TournamentState s) {
        List<String> out = new ArrayList<>();
        if (s != null) {
            s.getPlayed().forEach(m -> out.add(m.toString()));
        }
        return out;
    }

    @Test
    void theWorldCupIsPlayedFromItsRealFixtures() {
        GameData data = DatabaseLoader.getInstance().getGameData();
        TournamentState state = TournamentState.find(run.game, competition);
        assertNotNull(state, "the edition is saved");
        assertFalse(state.isSeededModel());
        Tournament.Result r = Tournament.fromState(data, competition, state, run.game.getSeed());
        assertTrue(r.complete(), "every fixture played: " + straight);
        assertEquals(r.schedule().size(), state.getPlayed().size(), "one match per fixture");
        for (Tournament.Fixture f : r.schedule()) {
            Tournament.Played p = r.played(f.id());
            if ("group".equals(f.stage())) {
                assertEquals(f.home(), p.home(), f.id());
                assertEquals(f.away(), p.away(), f.id());
            } else {
                assertEquals(r.resolve(f.homeSlot()), p.home(), f.id() + " home is its slot's side");
                assertEquals(r.resolve(f.awaySlot()), p.away(), f.id() + " away is its slot's side");
            }
            if (!"group".equals(f.stage())) {
                assertNotNull(p.winner(), f.id() + " a tie has a winner");
            }
            assertTrue(NationalRecord.has(run.game, f.id()), f.id() + " is in the national record");
        }
        assertEquals(4, r.stage("quarter-final").size());
        assertNotNull(r.winner(), "a champion");
        assertEquals(r.stage("final").get(0).winner(), r.winner());
        assertEquals(r.winner(), Tournament.all(run.game).stream().filter(x -> !x.roundRobin()).findFirst().orElseThrow().winner(), "the career's view reads the saved edition");
        assertTrue(state.getPlayed().stream().anyMatch(m -> "instant".equals(m.engine())),
                "a match of two squads in the game is played by the instant result: " + straight);
        for (String host : List.of(r.host())) {
            assertTrue(r.stage("group").stream().anyMatch(p -> host.equals(p.home())), "the host plays");
        }
    }

    @Test
    void savedAndLoadedMidTournamentTheOutcomeIsTheSame() {
        LoadResult loaded = SaveCodec.decode(mid);
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame again = loaded.getGame();
        TournamentState before = TournamentState.find(again, competition);
        assertNotNull(before, "the edition is in the save");
        assertTrue(before.getPlayed().size() > 0 && before.getPlayed().size() < straight.size(),
                "saved mid-tournament: " + before.getPlayed().size());
        playDays(again, middle, closes.plusDays(2));
        assertEquals(straight, lines(TournamentState.find(again, competition)));
    }

    @Test
    void anOlderSaveEndsTheEditionUnderWayOnTheSeededModel() {
        JsonValue root = new JsonReader().parse(mid);
        root.get("saveVersion").set(14, null);
        root.get("game").remove("tournaments");
        LoadResult loaded = SaveCodec.decode(root.toJson(OutputType.json));
        assertTrue(loaded.isLoaded(), loaded.toString());
        SaveGame old = loaded.getGame();
        TournamentState state = TournamentState.find(old, competition);
        assertNotNull(state, "the edition under way is marked");
        assertTrue(state.isSeededModel());
        playDays(old, middle, closes.plusDays(2));
        assertTrue(state.getPlayed().isEmpty(), "nothing is played on the new path");
        Tournament.Result seen = Tournament.all(old).stream().filter(x -> !x.roundRobin()).findFirst().orElseThrow();
        Tournament.Result seeded = Tournament.play(DatabaseLoader.getInstance().getGameData(), competition,
                old.getSeed());
        assertTrue(seen.complete());
        assertEquals(seeded.winner(), seen.winner(), "the seeded model's champion");
        assertEquals(seeded.matches().size(), seen.matches().size());
    }
}
