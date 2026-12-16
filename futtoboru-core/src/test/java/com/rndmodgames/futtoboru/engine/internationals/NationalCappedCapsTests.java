package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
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
 * NAT-ARG67b (D88): a sourced international shows the caps the printed line-ups give him up to the game date (never a
 * later one): the count, the badge and the "capped N times by YEAR" clause of the selector's why line.
 */
@Tag("slow")
class NationalCappedCapsTests extends BaseTest {

    private static final String ARG = "argentina";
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

    /**
     * a capped record named in a printed line-up whose link is a club man of the 1967 world (FIX-NATARG-A: only those
     * are playable), and the line-up dates naming him
     */
    private static NationalData.Capped aCappedMan(List<LocalDate> datesOut) {
        NationalData nat = CallUps.national();
        Set<String> clubMen = new HashSet<>();
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (Player p : club.getPlayers()) {
                if (p.getPerson() != null && p.getPerson().getDataId() != null) {
                    clubMen.add(p.getPerson().getDataId());
                }
            }
        }
        for (NationalData.Lineup l : nat.lineupsUpTo(ARG, LocalDate.of(2100, 1, 1))) {
            for (String capId : l.xi()) {
                NationalData.Capped c = nat.capped(ARG).stream().filter(x -> x.id().equals(capId)).findFirst().orElse(null);
                if (c == null || c.link() == null || !clubMen.contains(c.link())) {
                    continue;
                }
                for (NationalData.Lineup m : nat.lineupsUpTo(ARG, LocalDate.of(2100, 1, 1))) {
                    // NATARG-10: every row of the man counts (one per research batch), a day once
                    boolean his = nat.capped(ARG).stream().anyMatch(x -> (c.link().equals(x.link())
                            || c.link().equals(x.person())) && (m.xi().contains(x.id()) || m.subs().contains(x.id())));
                    if (his && !datesOut.contains(m.date())) {
                        datesOut.add(m.date());
                    }
                }
                return c;
            }
        }
        throw new AssertionError("no linked capped man in a printed line-up");
    }

    private static Player find(NationalData.Capped c, LocalDate day) {
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (Player p : club.getPlayers()) {
                String id = p.getPerson() == null ? null : p.getPerson().getDataId();
                if (c.link().equals(id)) {
                    return p;
                }
            }
        }
        return null;
    }

    @Test
    void theCountIsTheLineupsUpToTheDayAndNeverALaterOne() {
        List<LocalDate> dates = new ArrayList<>();
        NationalData.Capped c = aCappedMan(dates);
        dates.sort(null);
        assertTrue(!dates.isEmpty());
        LocalDate first = dates.get(0);
        LocalDate day = first.plusDays(1);
        Player man = find(c, day);
        assertNotNull(man, "the man is in the pool a day after his first printed cap");
        assertEquals(0, NationalCapped.sourcedCaps(man, first.minusDays(1)), "no cap before the first printed line-up");
        for (LocalDate d : dates) {
            long expected = dates.stream().filter(x -> !x.isAfter(d)).count();
            assertEquals(expected, NationalCapped.sourcedCaps(man, d), "caps counted up to " + d);
        }
        assertEquals(dates.size(), NationalCapped.sourcedCaps(man, LocalDate.of(2100, 1, 1)));
    }

    @Test
    void theBadgeAndTheWhyClauseSayTheCapsAndAnUnnamedManShowsNone() {
        List<LocalDate> dates = new ArrayList<>();
        NationalData.Capped c = aCappedMan(dates);
        dates.sort(null);
        LocalDate day = dates.get(dates.size() - 1);
        Player man = find(c, day);
        assertNotNull(man);
        String badge = NationalCapped.badge(man, day);
        assertTrue(badge.contains(String.valueOf(dates.size())), badge);
        assertTrue(NationalCapped.capsLine(man, day).contains(String.valueOf(dates.size())));
        CallUps.Fixture f = new CallUps.Fixture(null, day, ARG, "other", null, "Friendly");
        String clause = CallUps.capsWhy(new CallUps.Pick(man, null, f, ARG));
        assertTrue(clause.startsWith(" "), clause);
        assertTrue(clause.contains(String.valueOf(dates.size())) && clause.contains(String.valueOf(day.getYear())), clause);
        Player nobody = new Player();
        assertEquals(0, NationalCapped.sourcedCaps(nobody, day));
        assertEquals("", NationalCapped.badge(nobody, day));
        assertEquals("", CallUps.capsWhy(new CallUps.Pick(nobody, null, f, ARG)));
    }
}
