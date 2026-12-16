package com.rndmodgames.futtoboru.engine.career;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.history.SeasonHonours;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.generators.NameGenerator;

/** FIX-REV3-CAREER: REV3-10 tenure from the first season served, REV3-11 sourced honours, REV3-13 distinct names. */
@Tag("slow") // D111: 7 s, over the 2 s of a per-merge test
class FixRev3CareerTests extends BaseTest {

    @Test
    void aCloseSeasonHireCountsFromTheSeasonHeActuallyServes() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1892, 7, 10, 4, 0));
        Club club = game.getCurrentClub();
        Person man = new Person();
        man.setId(9_100_001L);
        man.setName("Harry");
        man.setLastname("Hired");
        man.setCurrentClubId(club.getId());
        Spells.observe(club, man, LocalDate.of(1892, 7, 10)); // August turn: the spell says 1891
        game.getAllPersons().add(man);
        club.getCommittee().setSecretaryId(man.getId());
        club.getCommittee().setSecretarySince(LocalDateTime.of(1892, 7, 10, 0, 0));
        assertEquals(1, Honours.tenures(game, man).get(0).seasons(), "hired in the close season: his first season");
        assertEquals(1892, Honours.tenures(game, man).get(0).from());
    }

    @Test
    void sourcedHonoursBeforeTheStartAreHistoryAndChampionsAreKnown() {
        GameData data = GameData.loadDefault();
        List<SeasonHonours.Honour> all = SeasonHonours.all(data);
        assertTrue(SeasonHonours.champion(data, "liverpool", "england", 1963), "Liverpool, First Division 1963-64");
        assertFalse(SeasonHonours.champion(data, "liverpool", "england", 1964));
        assertTrue(all.stream().anyMatch(h -> h.cup() && h.clubId().equals("liverpool") && h.startYear() == 1964));
        List<HistoryEntry> hist = HistoryProvider.build(data, LocalDateTime.of(1965, 7, 1, 0, 0), null, null, id -> null);
        HistoryEntry lastLiverpool = hist.stream().filter(e -> "Liverpool".equals(e.winner)).findFirst().orElseThrow();
        assertEquals(1964, lastLiverpool.startYear, "the 1964-65 FA Cup, not the 1922-23 title");
    }

    @Test
    void generatedNamesNeverRepeatInOneBody() {
        com.rndmodgames.futtoboru.data.Country england =
                com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId("england");
        List<String[]> taken = new ArrayList<>();
        com.rndmodgames.futtoboru.engine.random.RandomSource rng = com.rndmodgames.futtoboru.engine.random.RandomSource.seeded(77L);
        for (int i = 0; i < 6; i++) {
            String[] n = NameGenerator.generateDistinct(england, 1900, rng, taken);
            assertFalse(n[0].equalsIgnoreCase(n[1]), "no first name equal to the surname");
            for (String[] t : taken) {
                assertFalse(t[0].equalsIgnoreCase(n[0]) || t[1].equalsIgnoreCase(n[1]), "no shared name in a body");
            }
            taken.add(n);
        }
    }
}
