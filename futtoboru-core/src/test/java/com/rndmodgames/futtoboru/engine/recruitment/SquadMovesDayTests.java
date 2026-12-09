package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ROLL-TESTS (GD-PACK2): a man with a dated {@code moves} entry in the start season's squads is on the {@code from}
 * club's books before the date and the {@code to} club's from it, when days are played through
 * ({@link Registrations#daily}, which runs {@link SquadMoves#daily}); for an AI club's man and for the player's club's
 * man alike, never on both books, and the club he leaves keeps its XI.
 */
@Tag("slow")
class SquadMovesDayTests extends BaseTest {

    private static final String AI_FROM = "aston-villa";
    private static final String AI_TO = "wolverhampton-wanderers";
    private static final String OWN_FROM = "preston-north-end"; // the player's club
    private static final String OWN_TO = "everton";
    private static final LocalDate AI_DATE = LocalDate.of(1888, 10, 15);
    private static final LocalDate OWN_DATE = LocalDate.of(1888, 12, 10);

    static SaveGame game;
    static String aiMan;
    static String ownMan;

    @BeforeAll
    static void world() {
        String squads = new GameData.ClasspathSource("gamedata").read("core/seasons/1888-89/squads.json");
        JsonValue root = new JsonReader().parse(squads);
        aiMan = addMove(root, AI_FROM, AI_TO, AI_DATE);
        ownMan = addMove(root, OWN_FROM, OWN_TO, OWN_DATE);
        String edited = root.toJson(OutputType.json);
        GameData.Source base = new GameData.ClasspathSource("gamedata");
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return path.equals("core/seasons/1888-89/squads.json") ? edited : base.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
        assertTrue(data.getReport().getErrors().isEmpty(), String.valueOf(data.getReport().getErrors()));
        DatabaseLoader.resetDatabaseLoaderInstance();
        DatabaseLoader.load(data, RandomSource.seeded(1888));
        application.setSeed(1888L);
        game = NewGameFixture.newGameInSession(application);
    }

    @AfterAll
    static void restore() {
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    /** gives the squad of {@code from} a dated move of its last listed man to {@code to}; returns the man's id */
    private static String addMove(JsonValue squads, String from, String to, LocalDate date) {
        for (JsonValue sq = squads.child; sq != null; sq = sq.next) {
            if (from.equals(sq.getString("club"))) {
                JsonValue players = sq.get("players");
                String man = players.get(players.size - 1).asString();
                JsonValue move = new JsonValue(JsonValue.ValueType.object);
                move.addChild("person", new JsonValue(man));
                move.addChild("from", new JsonValue(from));
                move.addChild("to", new JsonValue(to));
                move.addChild("date", new JsonValue(date.toString()));
                move.addChild("source", new JsonValue("fixture (invented for the ROLL-TESTS)"));
                JsonValue moves = new JsonValue(JsonValue.ValueType.array);
                moves.addChild(move);
                sq.addChild("moves", moves);
                return man;
            }
        }
        throw new IllegalStateException("no squad for " + from);
    }

    private static Club club(String dataId) {
        for (Club c : game.getAllClubs()) {
            if (dataId.equals(c.getDataId())) {
                return c;
            }
        }
        throw new IllegalStateException(dataId);
    }

    private static Player man(Club c, String person) {
        for (Player p : c.getPlayers()) {
            if (p.getPerson() != null && person.equals(p.getPerson().getDataId())) {
                return p;
            }
        }
        return null;
    }

    /** how many clubs of the game carry this man on their books */
    private static int books(String person) {
        int n = 0;
        for (Club c : new java.util.LinkedHashSet<>(game.getAllClubs())) {
            if (man(c, person) != null) {
                n++;
            }
        }
        return n;
    }

    private static void playDays(LocalDate from, LocalDate to) {
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            LocalDateTime now = d.atTime(4, 0);
            game.setGameDate(now);
            Registrations.daily(game, now, application.random());
        }
    }

    @Test
    void theMenAreOnTheirFromClubsBooksUntilTheirDatesThenOnTheToClubs() {
        List<String> trace = new ArrayList<>();
        int aiFromBefore = club(AI_FROM).getPlayers().size();
        int ownFromBefore = club(OWN_FROM).getPlayers().size();
        int aiToBefore = club(AI_TO).getPlayers().size();
        int ownToBefore = club(OWN_TO).getPlayers().size();
        assertNotNull(man(club(AI_FROM), aiMan), "at the start the AI man is the from club's");
        assertNotNull(man(club(OWN_FROM), ownMan), "at the start the player's club's man is his own");
        assertNull(man(club(AI_TO), aiMan));
        assertNull(man(club(OWN_TO), ownMan));

        playDays(LocalDate.of(1888, 9, 1), AI_DATE.minusDays(1));
        assertNotNull(man(club(AI_FROM), aiMan), "the day before: still the from club's");
        assertNull(man(club(AI_TO), aiMan));
        assertEquals(1, books(aiMan));

        playDays(AI_DATE, AI_DATE);
        assertNull(man(club(AI_FROM), aiMan), "on the date: off the old club's books");
        assertNotNull(man(club(AI_TO), aiMan), "on the date: on the new club's books");
        assertEquals(1, books(aiMan), "never on two books");
        assertNotNull(man(club(OWN_FROM), ownMan), "the player's club's man waits for his own date");

        playDays(AI_DATE.plusDays(1), OWN_DATE.minusDays(1));
        assertNotNull(man(club(OWN_FROM), ownMan));
        playDays(OWN_DATE, OWN_DATE.plusDays(30));
        assertNull(man(club(OWN_FROM), ownMan));
        assertNotNull(man(club(OWN_TO), ownMan));
        assertEquals(1, books(ownMan));
        assertEquals(1, books(aiMan), "and still only one");

        // no second registration for the same move, however many days pass
        long aiRegs = game.getRegistrations().stream()
                .filter(r -> r.getClub() == club(AI_TO).getId() && r.getFromClub() != null
                        && r.getFromClub() == club(AI_FROM).getId()).count();
        assertEquals(1, aiRegs, "one registration for the move");

        // the squads' floor: every club keeps an XI (or the lack is reported here)
        for (Club c : List.of(club(AI_FROM), club(OWN_FROM))) {
            assertTrue(c.getPlayers().size() >= 11, c.getDataId() + " has " + c.getPlayers().size() + " men left");
        }
        assertEquals(aiFromBefore - 1, club(AI_FROM).getPlayers().size());
        assertEquals(ownFromBefore - 1, club(OWN_FROM).getPlayers().size());
        assertEquals(aiToBefore + 1, club(AI_TO).getPlayers().size());
        assertEquals(ownToBefore + 1, club(OWN_TO).getPlayers().size());
        trace.add("ok");
    }
}
