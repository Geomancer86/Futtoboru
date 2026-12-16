package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
 * NAT-ARG67 (D88), FIX-NATARG-A: in a 1967 Argentina career the national side's pool is the men of the world's clubs; a
 * sourced capped row linked BY A PRINTED LINK to a club man is that club man (the selectors favour him), any other row
 * is history only and never a playable record (no name is matched); the AI selector (D31) and the player's pool draw on
 * the same men; the printed line-ups are history only.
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
    void theLinkedSourcedMenAreTheClubMenAndNoOtherRowIsPlayable() {
        NationalData nat = CallUps.national();
        List<NationalData.Capped> active = nat.cappedOn(ARG, DAY);
        assertTrue(active.size() >= 60, "sourced men capped around 1967: " + active.size());
        Set<String> pool = poolPersons(NationalPool.eligible(game, ARG, DAY));
        Set<String> clubMen = new HashSet<>();
        for (Club c : com.rndmodgames.futtoboru.engine.contracts.ContractManager.uniqueClubs(game)) {
            for (Player p : c.getPlayers()) {
                if (p.getPerson() != null && p.getPerson().getDataId() != null) {
                    clubMen.add(p.getPerson().getDataId());
                }
            }
        }
        int linked = 0;
        for (NationalData.Capped c : active) {
            assertTrue(!pool.contains(c.person()) || !c.person().startsWith("nat-"),
                    c.id() + ": a capped row's own record is history only");
            if (clubMen.contains(c.person()) || c.link() != null && clubMen.contains(c.link())) { // NATARG-10: D108
                linked++;
            }
        }
        assertTrue(linked >= 60, "the printed men are the club men of the world: " + linked + " of " + active.size());
        for (String id : pool) {
            assertTrue(clubMen.contains(id), id + " is a club man");
        }
    }

    @Test
    void noHoldingClubIsMade() {
        NationalPool.eligible(game, ARG, DAY);
        Club holder = game.getCappedHolder();
        assertTrue(holder == null || holder.getPlayers().isEmpty(), "no made-up men");
        for (Club c : NationalCapped.uniqueClubs(game, DAY)) {
            assertFalse(NationalCapped.isHolder(c));
        }
    }

    @Test
    void theAiSelectorFavoursTheLinkedClubMen() {
        CallUps.Fixture f = new CallUps.Fixture("nat-arg67-test", DAY.plusDays(10), ARG, "uruguay", "Estadio Monumental",
                "Friendly");
        List<Club> clubs = CallUps.withMen(game, NationalCapped.uniqueClubs(game, DAY));
        List<CallUps.Pick> picks = CallUps.choose(clubs, f, ARG);
        assertFalse(picks.isEmpty());
        Set<String> sourced = NationalCapped.pooled(ARG, f.date());
        int capped = 0;
        for (CallUps.Pick p : picks) {
            assertFalse(NationalCapped.isHolder(p.club()));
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
