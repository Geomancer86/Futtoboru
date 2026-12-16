package com.rndmodgames.futtoboru.system;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.components.DateOfBirthSelectBox;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.jobs.SuccessionOffer;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * FIX-OWNER-AGE: every start card's birth-year box (range ends and default) gives a man of 20-60 on the start day;
 * a profile from an earlier era is fitted at the start; a loaded save with an impossible owner age is repaired.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class OwnerAgeTests {

    @Test
    void everyStartCardOffersBirthYearsOfTwentyToSixty() {
        GameData data = GameData.loadDefault();
        List<String> starts = data.startableSeasons();
        assertTrue(starts.contains("1965"), "Argentina 1965 is a start card");
        assertTrue(starts.contains("1965-66"), "England 1965-66 is a start card");
        for (String id : starts) {
            DataRecord season = data.get(GameData.SEASON, id);
            LocalDateTime start = LocalDateTime.parse(season.str("start"));
            int[] range = DateOfBirthSelectBox.yearRange(start.getYear());
            int def = start.getYear() - DateOfBirthSelectBox.DEFAULT_AGE;
            assertAge(LocalDateTime.of(range[0], 1, 1, 0, 0), start, id + " oldest");
            assertAge(LocalDateTime.of(range[1], 12, 31, 0, 0), start, id + " youngest");
            assertAge(LocalDateTime.of(def, 1, 1, 0, 0), start, id + " default, January");
            assertAge(LocalDateTime.of(def, 12, 31, 0, 0), start, id + " default, December");
        }
    }

    private static void assertAge(LocalDateTime birth, LocalDateTime start, String what) {
        int age = OwnerAge.ageAt(birth, start);
        assertTrue(age >= 20 && age <= 60, what + ": born " + birth.toLocalDate() + " is " + age + " on " + start);
    }

    @Test
    void anEarlierEraProfileIsFittedAtTheStart() {
        Person owner = man(LocalDateTime.of(1858, 6, 15, 0, 0));
        LocalDateTime start = LocalDateTime.of(1965, 3, 1, 0, 0);
        assertTrue(OwnerAge.fitForStart(owner, start));
        assertEquals(LocalDateTime.of(1930, 6, 15, 0, 0), owner.getBirthDate(), "35 at the start, day kept");
        assertFalse(OwnerAge.fitForStart(owner, start), "a fitting age stays");
    }

    @Test
    void aSaveWithAnImpossibleOwnerAgeIsRepairedOnLoad() {
        SaveGame game = new SaveGame();
        game.setGameDate(LocalDateTime.of(1965, 3, 16, 0, 0));
        Person owner = man(LocalDateTime.of(1858, 1, 1, 0, 0));
        owner.setRetirementLetter(2);
        game.setOwner(owner);
        SuccessionOffer forced = new SuccessionOffer();
        forced.setReason(SuccessionOffer.RETIRED);
        game.setSuccession(forced);

        assertTrue(OwnerAge.repairOnLoad(game));
        assertEquals(35, OwnerAge.ageAt(owner.getBirthDate(), game.getGameDate()));
        assertEquals(0, owner.getRetirementLetter());
        assertNull(game.getSuccession(), "the forced retirement his false age caused is withdrawn");

        owner.setBirthDate(LocalDateTime.of(1955, 1, 1, 0, 0)); // 10: too young as well
        assertTrue(OwnerAge.repairOnLoad(game));
        owner.setBirthDate(LocalDateTime.of(1900, 1, 1, 0, 0)); // 65: old but possible, kept
        assertFalse(OwnerAge.repairOnLoad(game));
    }

    private static Person man(LocalDateTime born) {
        Person p = new Person();
        p.setName("Test");
        p.setLastname("Owner");
        p.setBirthDate(born);
        return p;
    }
}
