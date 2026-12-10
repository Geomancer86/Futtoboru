package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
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
import com.rndmodgames.futtoboru.data.Profession;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.newgame.NewCareerChoices;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;

/**
 * NAT-ARG67 (D88): in a 1967 Argentina career the national side's pool is built from the sourced men capped in the
 * period: a man linked BY A PRINTED LINK to a club man of the world is that club man, any other is his own record in the
 * holding club (no name is matched); the AI selector (D31) and the player's pool draw on the same men; the printed
 * line-ups are history only.
 */
@Tag("slow")
class NationalCappedTests extends BaseTest {

    private static final String ARG = "argentina";
    private static final LocalDate DAY = LocalDate.of(1967, 6, 1);
    private static SaveGame game;

    @BeforeAll
    static void start() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
        Futtoboru app = new Futtoboru(1967L);
        app.prepareNewGame(1967L, "1967");
        DatabaseLoader db = DatabaseLoader.getInstance();
        Country argentina = db.getCountryByDataId(ARG);
        Person owner = new Person();
        owner.setName("Test");
        owner.setLastname("Secretario");
        owner.setBirthDate(LocalDateTime.of(1925, 7, 14, 0, 0));
        owner.setCountry(argentina);
        game = new NewCareerBuilder(app).start(new NewCareerChoices().season(db.getSeasonByDataId("1967")).manager(owner)
                .countries(new ArrayList<>(List.of(argentina))).startingCountry(argentina)
                .profession(db.getProfessionByDataId(Profession.MANAGER)).club(db.getClubByDataId("boca-juniors"))
                .worldMode(WorldMode.HISTORICAL).seed(1967L));
    }

    @AfterAll
    static void finish() {
        DatabaseLoader.chooseStartSeason(null);
        DatabaseLoader.resetDatabaseLoaderInstance();
    }

    private static Set<String> poolPersons(List<NationalSelection.Chosen> eligible) {
        Set<String> out = new HashSet<>();
        for (NationalSelection.Chosen c : eligible) {
            if (c.player().getPerson() != null && c.player().getPerson().getDataId() != null) {
                out.add(c.player().getPerson().getDataId());
            }
        }
        return out;
    }

    @Test
    void thePoolHoldsEverySourcedManCappedAroundTheDay() {
        NationalData nat = CallUps.national();
        List<NationalData.Capped> active = nat.cappedOn(ARG, DAY);
        assertTrue(active.size() >= 60, "sourced men capped around 1967: " + active.size());
        Set<String> pool = poolPersons(NationalPool.eligible(game, ARG, DAY));
        int linkedToClub = 0;
        int own = 0;
        for (NationalData.Capped c : active) {
            boolean clubMan = c.link() != null && pool.contains(c.link());
            boolean ownRecord = pool.contains(c.person());
            assertTrue(clubMan || ownRecord, c.id() + " is in the 1967 Argentina pool");
            assertFalse(clubMan && ownRecord, c.id() + " is one man, not two: the printed link makes him the club man");
            if (clubMan) {
                linkedToClub++;
            } else {
                own++;
            }
        }
        assertTrue(linkedToClub > 0, "men linked by a printed link are the club men of the world");
        assertTrue(own > 0, "capped men with no club record of the world are their own records");
        assertEquals(own, game.getCappedHolder().getPlayers().size(), "the holding club holds exactly the own records");
    }

    @Test
    void theHoldingClubIsNotInTheClubListAndTheMenAreMadeOnce() {
        Club holder = game.getCappedHolder();
        assertNotNull(holder);
        assertTrue(NationalCapped.isHolder(holder));
        int size = holder.getPlayers().size();
        NationalPool.eligible(game, ARG, DAY);
        NationalPool.eligible(game, ARG, DAY);
        assertEquals(size, holder.getPlayers().size(), "asking again makes no second record");
        assertFalse(com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game).contains(holder));
        assertTrue(NationalCapped.uniqueClubs(game, DAY).contains(holder));
        Set<Long> ids = new HashSet<>();
        for (Player p : holder.getPlayers()) {
            assertTrue(ids.add(p.getId()), "ids are distinct");
            assertEquals(ARG, NationalSelection.nationality(p));
        }
    }

    @Test
    void theAiSelectorDrawsItsSquadFromThePool() {
        CallUps.Fixture f = new CallUps.Fixture("nat-arg67-test", DAY.plusDays(10), ARG, "uruguay", "Estadio Monumental",
                "Friendly");
        List<Club> clubs = CallUps.withMen(game, NationalCapped.uniqueClubs(game, DAY));
        List<CallUps.Pick> picks = CallUps.choose(clubs, f, ARG);
        assertFalse(picks.isEmpty());
        Set<String> sourced = new HashSet<>();
        for (NationalData.Capped c : CallUps.national().cappedOn(ARG, f.date())) {
            sourced.add(c.person());
            if (c.link() != null) {
                sourced.add(c.link());
            }
        }
        int capped = 0;
        for (CallUps.Pick p : picks) {
            if (sourced.contains(p.player().getPerson().getDataId())) {
                capped++;
            }
        }
        assertTrue(capped * 2 > picks.size(), "most of the AI side are the sourced capped men: " + capped + " of " + picks.size());
    }

    @Test
    void thePrintedLineupsAreReadOnlyHistoryWithNoScore() {
        List<NationalHistory.Printed> printed = NationalHistory.printed(ARG, DAY);
        assertEquals(NationalHistory.PRINTED_SHOWN, printed.size());
        for (NationalHistory.Printed p : printed) {
            assertFalse(p.date().isAfter(DAY), "only line-ups already printed by the game's day");
            assertEquals(11, p.xi().size());
            assertFalse(p.xi().get(0).isBlank());
        }
        assertTrue(printed.get(0).date().isAfter(printed.get(1).date()) || printed.get(0).date().equals(printed.get(1).date()),
                "newest first");
    }
}
