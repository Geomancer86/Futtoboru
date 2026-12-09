package com.rndmodgames.futtoboru.engine.foreign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.AiSquad;
import com.rndmodgames.futtoboru.data.AiSquadMan;
import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.Detail;

/** LD-10: a club promoted or relegated between levels of different detail changes with its new league at rollover. */
class DetailCrossingTests {

    private static final AiSquads.Names NAMES = new AiSquads.Names(List.of("Juan", "Pedro", "Luis", "Carlos"),
            List.of("Rocha", "Silva", "Cortes", "Lezcano"));
    private static final String B = "test-t2-primera-b";
    private static final String PRIMERA = "test-t1-primera";
    private static final Long PLAYER_CLUB = 900L;
    private static final Map<String, Profession> PROFESSIONS = new HashMap<>();

    static {
        long id = 1;
        for (String p : List.of(Profession.PLAYER, Profession.COACH, Profession.PHYSIO, Profession.CHIEF_SCOUT,
                Profession.ASSISTANT_MANAGER, Profession.YOUTH_COACH)) {
            Profession prof = new Profession();
            prof.setId(id++);
            prof.setDataId(p);
            PROFESSIONS.put(p, prof);
        }
    }

    private static DetailMaterialiser.FullWorld world(int year) {
        return new DetailMaterialiser.FullWorld(LocalDate.of(year, 7, 1), c -> NAMES, PROFESSIONS::get,
                (club, post) -> true);
    }

    private static Supplier<DetailCrossing.Env> env(SaveGame game, long seed, int year, AtomicInteger asked) {
        return () -> {
            asked.incrementAndGet();
            return new DetailCrossing.Env(RandomSource.seeded(seed), null, world(year),
                    DetailMaterialiser.keptBy(game, PLAYER_CLUB));
        };
    }

    private record World(SaveGame game, League b, League primera, Map<String, Club> clubs, Long sold, Long watched) {
    }

    private static long nextId = 500;

    private static Club club(SaveGame game, String dataId) {
        Club c = new Club();
        c.setId(nextId++);
        c.setDataId(dataId);
        c.setName(dataId);
        game.getAllClubs().add(c);
        return c;
    }

    private static League league(SaveGame game, String dataId, List<Club> clubs) {
        League l = new League();
        l.setId(nextId++);
        l.setName(dataId);
        l.setDataId(dataId);
        l.setLeagueClubs(new ArrayList<>(clubs));
        if (game.getMainAuthority() == null) {
            game.setMainAuthority(new Authority());
        }
        game.getMainAuthority().getLeagues().add(l);
        return l;
    }

    /** the league's edition of {@code year} with its clubs now */
    private static void edition(League l, int year) {
        CompetitionEdition e = new CompetitionEdition();
        e.setStartDate(LocalDateTime.of(year, 8, 15, 0, 0));
        List<Long> ids = new ArrayList<>();
        for (Club c : l.getLeagueClubs()) {
            ids.add(c.getId());
        }
        e.setParticipantClubsIds(ids);
        l.getEditions().add(e);
    }

    /** B at Full (its clubs raised), Primera at Squads; the player's club sold a man to alpha and watches another */
    private static World world1966(boolean fullB, Detail primeraDetail) {
        SaveGame game = new SaveGame();
        Map<String, Club> clubs = new HashMap<>();
        List<Club> bClubs = new ArrayList<>();
        for (String id : List.of("alpha", "beta", "gamma", "delta")) {
            Club c = club(game, id);
            clubs.put(id, c);
            bClubs.add(c);
        }
        List<Club> pClubs = new ArrayList<>();
        for (String id : List.of("eps", "zeta", "eta", "theta")) {
            Club c = club(game, id);
            clubs.put(id, c);
            pClubs.add(c);
        }
        League b = league(game, B, bClubs);
        League primera = league(game, PRIMERA, pClubs);
        edition(b, 1966);
        edition(primera, 1966);
        if (!fullB) {
            return new World(game, b, primera, clubs, null, null);
        }
        DetailMaterialiser.raiseToFull(game, RandomSource.seeded(1966), null, B, "1966", Detail.SCORES, Detail.FULL,
                bClubs, world(1966));
        if (DetailMaterialiser.hasSquads(primeraDetail)) {
            DetailMaterialiser.raiseLeague(game, RandomSource.seeded(1966), null, PRIMERA, "1966", Detail.SCORES,
                    primeraDetail, List.of("eps", "zeta", "eta", "theta"), c -> NAMES);
        }
        Club alpha = clubs.get("alpha");
        Person soldMan = new Person();
        soldMan.setName("Old");
        soldMan.setLastname("Boy");
        soldMan.setBirthDate(LocalDateTime.of(1940, 3, 3, 0, 0));
        game.assignId(soldMan);
        soldMan.setPreviousClubId(PLAYER_CLUB);
        soldMan.setCurrentClubId(alpha.getId());
        game.getAllPersons().add(soldMan);
        Player sold = new Player();
        sold.setId(soldMan.getId());
        sold.setPerson(soldMan);
        sold.setPosition(Position.CENTRE_FORWARD);
        alpha.getPlayers().add(sold);
        game.getAllPlayers().add(sold);
        Player watched = alpha.getPlayers().get(4);
        game.getShortlist().add(new ShortlistEntry(PLAYER_CLUB, watched.getId(), ShortlistEntry.OWN,
                ShortlistEntry.LISTED, LocalDateTime.of(1966, 9, 1, 0, 0)));
        return new World(game, b, primera, clubs, sold.getId(), watched.getId());
    }

    /** {@code up} leaves {@code lower} for {@code upper}, {@code down} the other way */
    private static void swap(League upper, League lower, Club up, Club down) {
        lower.getLeagueClubs().remove(up);
        upper.getLeagueClubs().add(up);
        upper.getLeagueClubs().remove(down);
        lower.getLeagueClubs().add(down);
    }

    private static Player player(Club c, Long id) {
        return c.getPlayers().stream().filter(p -> id.equals(p.getId())).findFirst().orElse(null);
    }

    @Test
    void fullBToSquadsPrimeraAndBackKeepsThePlayersExMen() {
        World w = world1966(true, Detail.SQUADS);
        SaveGame game = w.game();
        Function<League, Detail> detail = l -> l == w.b() ? Detail.FULL : Detail.SQUADS;
        Club alpha = w.clubs().get("alpha");
        Club theta = w.clubs().get("theta");
        int records = game.getAllPlayers().size();

        // 1967: alpha wins the B and goes up into the Squads Primera; theta goes down into the Full B
        swap(w.primera(), w.b(), alpha, theta);
        AtomicInteger asked = new AtomicInteger();
        List<Club> up = DetailCrossing.atRollover(game, w.primera(), 1967, detail, env(game, 7, 1967, asked));
        List<Club> down = DetailCrossing.atRollover(game, w.b(), 1967, detail, env(game, 7, 1967, asked));
        assertEquals(List.of(alpha), up);
        assertEquals(List.of(theta), down);

        // alpha compacted to Squads: only the player's sold and watched men stay records
        assertNull(DetailMaterialiser.upgradeOf(game, "alpha"), "alpha's Full row reversed");
        assertEquals(2, alpha.getPlayers().size());
        assertNotNull(player(alpha, w.sold()));
        assertNotNull(player(alpha, w.watched()));
        AiSquad alphaSquad = AiSquads.find(game, "alpha");
        assertEquals(AiSquads.SQUAD_SIZE + 1, alphaSquad.getMen().size(), "its squad and the sold man");
        List<String> alphaMen = new ArrayList<>();
        for (AiSquadMan m : alphaSquad.getMen()) {
            alphaMen.add(m.getFirstName() + " " + m.getLastName());
        }
        // theta raised to Full on the B's fork: records, books, a ground
        assertNotNull(DetailMaterialiser.upgradeOf(game, "theta"));
        assertEquals(B, DetailMaterialiser.upgradeOf(game, "theta").getLeague());
        assertEquals(AiSquads.SQUAD_SIZE, theta.getPlayers().size());
        assertNotNull(theta.getStadium());
        assertEquals(records - (AiSquads.SQUAD_SIZE - 1) + AiSquads.SQUAD_SIZE, game.getAllPlayers().size());

        // 1968: alpha straight back down into the B, theta back up
        edition(w.b(), 1967);
        edition(w.primera(), 1967);
        swap(w.primera(), w.b(), theta, alpha);
        DetailCrossing.atRollover(game, w.primera(), 1968, detail, env(game, 8, 1968, asked));
        DetailCrossing.atRollover(game, w.b(), 1968, detail, env(game, 8, 1968, asked));

        assertNotNull(DetailMaterialiser.upgradeOf(game, "alpha"), "alpha is Full again");
        assertNull(DetailMaterialiser.upgradeOf(game, "theta"), "theta is Squads again");
        assertTrue(theta.getPlayers().isEmpty());
        assertEquals(AiSquads.SQUAD_SIZE + 1, alpha.getPlayers().size());
        Player sold = player(alpha, w.sold());
        Player watched = player(alpha, w.watched());
        assertNotNull(sold, "the player's ex-man is the same record, not a new face");
        assertNotNull(watched);
        assertEquals(1, alpha.getPlayers().stream().filter(p -> w.watched().equals(p.getId())).count());
        assertEquals("Old", sold.getPerson().getName());
        for (Player p : alpha.getPlayers()) {
            String name = p.getPerson().getName() + " " + p.getPerson().getLastname();
            assertTrue(alphaMen.contains(name), "the same men come back: " + name);
        }
    }

    @Test
    void anEnglandOnlyRolloverIsUnchanged() {
        World w = world1966(false, Detail.FULL);
        SaveGame game = w.game();
        Function<League, Detail> allFull = l -> Detail.FULL;
        swap(w.primera(), w.b(), w.clubs().get("alpha"), w.clubs().get("theta"));
        AtomicInteger asked = new AtomicInteger();
        assertTrue(DetailCrossing.atRollover(game, w.primera(), 1967, allFull, env(game, 1888, 1967, asked)).isEmpty());
        assertTrue(DetailCrossing.atRollover(game, w.b(), 1967, allFull, env(game, 1888, 1967, asked)).isEmpty());
        assertEquals(0, asked.get(), "the world is never read when no club crosses");
        assertTrue(game.getAiSquads().isEmpty());
        assertTrue(game.getDetailUpgrades().isEmpty());
        assertTrue(game.getDormantMen().isEmpty());
        assertTrue(game.getAllPlayers().isEmpty());
    }

    @Test
    void aMoveWithinTheSameRecordsDoesNothing() {
        SaveGame game = new SaveGame();
        Club c = club(game, "solo");
        DetailCrossing.Env env = new DetailCrossing.Env(RandomSource.seeded(1), null, world(1967),
                DetailMaterialiser.NOBODY);
        assertEquals(DetailCrossing.Step.NONE,
                DetailCrossing.onMove(game, env, c, B, Detail.QUICK, PRIMERA, Detail.FULL, "1967"));
        assertEquals(DetailCrossing.Step.NONE,
                DetailCrossing.onMove(game, env, c, B, Detail.FULL, PRIMERA, Detail.QUICK, "1967"));
        assertEquals(DetailCrossing.Step.NONE,
                DetailCrossing.onMove(game, env, c, B, Detail.FULL, PRIMERA, Detail.FULL, "1967"));
        assertTrue(game.getDetailUpgrades().isEmpty());
        assertFalse(game.getAiSquads().iterator().hasNext());
    }

    @Test
    void aScoresClubPromotedIntoSquadsGetsTheSquadItsLeagueWouldMake() {
        SaveGame game = new SaveGame();
        Club c = club(game, "riser");
        DetailCrossing.Env env = new DetailCrossing.Env(RandomSource.seeded(3), null, world(1967),
                DetailMaterialiser.NOBODY);
        assertEquals(DetailCrossing.Step.SQUADS,
                DetailCrossing.onMove(game, env, c, B, Detail.SCORES, PRIMERA, Detail.SQUADS, "1967"));
        SaveGame other = new SaveGame();
        AiSquad expected = DetailMaterialiser.raiseLeague(other, RandomSource.seeded(3), null, PRIMERA, "1967",
                Detail.SCORES, Detail.SQUADS, List.of("riser"), x -> NAMES).get(0);
        AiSquad made = AiSquads.find(game, "riser");
        assertEquals(expected.getMen().size(), made.getMen().size());
        for (int i = 0; i < made.getMen().size(); i++) {
            assertEquals(expected.getMen().get(i).getLastName(), made.getMen().get(i).getLastName());
        }
    }
}
