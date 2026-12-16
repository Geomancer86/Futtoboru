package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;

/**
 * FIX-NATARG-A (D88 "call-ups from all clubs", D31): in a 1965 Argentina career the 1966 call-up holds only men of the
 * game's clubs, from many clubs; a sourced capped row that resolves to no club man by the pack's id data never becomes a
 * playable duplicate (the old pool was thousands of "Sourced caps" stubs: an Artime aged 21 at right back, a Roma up
 * front); the real men keep their real age and line; the desk shows the provisional squad before the letters go.
 */
@Tag("slow")
class NatArgClubCallUpsTest extends BaseTest {

    private static final String ARG = "argentina";
    private static final LocalDate DAY = LocalDate.of(1966, 7, 13);
    private static final CallUps.Fixture FIXTURE = new CallUps.Fixture("natarg-a-test", DAY, ARG, "spain",
            "Villa Park, Birmingham", "Friendly");
    private static SaveGame game;

    @BeforeAll
    static void start() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1965L);
        app.prepareNewGame(1965L, "1965");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId(ARG);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretario");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1965")).manager(owner)
                .countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .seed(1965L));
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Set<Club> worldClubs() {
        Set<Club> out = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        out.addAll(ContractManager.uniqueClubs(game));
        return out;
    }

    @Test
    void the1966CallUpHoldsOnlyClubMenFromManyClubs() {
        List<Club> pool = CallUps.withMen(game, NationalCapped.uniqueClubs(game, DAY));
        List<CallUps.Pick> picks = NationalPool.picks(game, pool, FIXTURE, ARG, CallUps.national(), null);
        assertTrue(picks.size() >= 11, "a full side: " + picks.size());
        Set<Club> world = worldClubs();
        Set<Club> from = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Person> men = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (CallUps.Pick p : picks) {
            assertFalse(NationalCapped.isHolder(p.club()), "no sourced stub is called up");
            assertTrue(world.contains(p.club()), p.club().getName() + " is a club of the world");
            assertEquals(ARG, NationalSelection.nationality(p.player()));
            assertTrue(men.add(p.player().getPerson()), "one man once");
            from.add(p.club());
        }
        assertTrue(from.size() >= 4, "drawn from many clubs: " + from.size());
        assertTrue(game.getCappedHolder() == null || game.getCappedHolder().getPlayers().isEmpty(),
                "no holding club of made-up men");
    }

    @Test
    void theWholePoolIsClubMenWithNoDuplicateOfARealMan() {
        Set<Club> world = worldClubs();
        Set<Person> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        Set<String> ids = new HashSet<>();
        List<NationalSelection.Chosen> all = NationalPool.eligible(game, ARG, DAY);
        assertTrue(all.size() > 100, "the men of Argentina's clubs: " + all.size());
        for (NationalSelection.Chosen c : all) {
            assertTrue(world.contains(c.club()), "every man of the pool plays for a club of the world");
            assertTrue(seen.add(c.player().getPerson()));
            String id = c.player().getPerson().getDataId();
            assertTrue(id == null || ids.add(id), "one record per man: " + id);
            assertFalse(id != null && id.startsWith("nat-"), "a capped row's own record is history only: " + id);
        }
        assertEquals(1, new HashSet<>(List.of(NationalPool.pool(game, ARG, DAY, NationalPool.Filter.NONE).size(),
                all.size())).size(), "the pool screen lists the same men");
    }

    @Test
    void theRealMenKeepTheirRealAgeAndLine() {
        // the 1965 pack's own records (sourced births): the 1966 World Cup forward and keeper of the printed squads
        Player artime = man("luis-artime-1938");
        assertEquals(27, NationalPool.age(artime, DAY));
        assertEquals(Position.Line.FORWARD, artime.getPosition().getLine());
        Player roma = man("antonio-roma-1932");
        assertEquals(Position.Line.GOAL, roma.getPosition().getLine());
        assertTrue(NationalPool.age(roma, DAY) >= 33);
        int records = 0;
        for (NationalSelection.Chosen c : NationalPool.eligible(game, ARG, DAY)) {
            String last = c.player().getPerson().getLastname();
            if (c.player() == artime || "Artime".equals(last) && c.player().getPerson().getName() != null
                    && c.player().getPerson().getName().equals(artime.getPerson().getName())) {
                records++;
            }
        }
        assertEquals(1, records, "one Luis Artime in the pool, the club man");
    }

    /** NATARG-10 (D108): the printed internationals are the club men, so the selectors know them and their caps show. */
    @Test
    void thePrintedInternationalsOf1966AreTheClubMenAndGoFirst() {
        Set<String> printed = NationalCapped.pooled(ARG, DAY);
        Set<String> called = new HashSet<>();
        for (CallUps.Pick p : NationalPool.picks(game, CallUps.withMen(game, NationalCapped.uniqueClubs(game, DAY)),
                FIXTURE, ARG, CallUps.national(), null)) {
            called.add(p.player().getPerson().getDataId());
        }
        List<String> stars = List.of("antonio-roma-1932", "silvio-marzolini-1940", "antonio-rattin-1937",
                "roberto-perfumo-1942", "ermindo-onega-1940", "luis-artime-1938");
        int went = 0;
        for (String id : stars) {
            assertTrue(printed.contains(id), id + " is a printed international of the period");
            assertTrue(NationalCapped.sourcedCaps(man(id), DAY) > 0, id + " has his caps");
            went += called.contains(id) ? 1 : 0;
        }
        long known = called.stream().filter(printed::contains).count();
        System.out.println("NATARG-10 called " + called.size() + ", printed " + known + ", of the six stars " + went);
        assertTrue(went >= 4, "the stars of 1966 are called up: " + called);
        assertTrue(known >= 11, "a side of printed internationals: " + known);
    }

    @Test
    void theDeskShowsTheProvisionalSquadBeforeTheLetters() {
        game.setNationalPost(new NationalPost(ARG, DAY.minusDays(60)));
        try {
            NationalDesk desk = NationalDesk.of(game, DAY.minusDays(30), List.of(FIXTURE));
            assertNotNull(desk);
            assertTrue(desk.provisional(), "a month out, nobody is called up yet: the desk shows the selectors' men");
            assertTrue(desk.squad().size() >= 11, "provisional squad: " + desk.squad().size());
            for (NationalDesk.Man m : desk.squad()) {
                assertFalse(NationalCapped.isHolder(m.club()));
                assertTrue(m.player().getCallUpMatch() == null, "provisional: no letter has gone");
            }
        } finally {
            game.setNationalPost(null);
        }
    }

    private static Player man(String dataId) {
        for (Club c : ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                if (p.getPerson() != null && dataId.equals(p.getPerson().getDataId())) {
                    return p;
                }
            }
        }
        throw new AssertionError(dataId + " is a club man of the 1965 world");
    }
}
