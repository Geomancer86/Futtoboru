package com.rndmodgames.futtoboru.system.data;

import static com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys.Kind.CALENDAR;
import static com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys.Kind.SPLIT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.Test;

/** CONT-04 (CONTINENTAL_CUPS 3.2): one test per row of the season-key table, both directions, plus the data field. */
class ContinentalSeasonKeysTests {

    /** The shipped competition files, read for their seasonKey field. */
    private static ContinentalCompetitions shipped() {
        GameData.Source core = new GameData.ClasspathSource("gamedata");
        return ContinentalCompetitions.parse(List.of(core.read("core/continental/european-cup.json"),
                core.read("core/continental/copa-libertadores.json")));
    }

    @Test
    void row1SplitSeasonFeedsTheNextUefaEdition() {
        ContinentalCompetitions.Competition ec = shipped().get("european-cup");
        assertEquals("1965-66", ContinentalSeasonKeys.editionFed("1964-65", ec));
        assertEquals("1964-65", ContinentalSeasonKeys.feedingSeason("1965-66", SPLIT));
        assertEquals("1900-01", ContinentalSeasonKeys.editionFed("1899-1900", SPLIT)); // either end-year spelling
    }

    @Test
    void row2ArgentinaCalendarYearFeedsTheNextLibertadores() {
        ContinentalCompetitions.Competition lib = shipped().get("copa-libertadores");
        assertEquals("1966", ContinentalSeasonKeys.editionFed("1965", lib));
        assertEquals("1965", ContinentalSeasonKeys.feedingSeason("1966", CALENDAR));
    }

    @Test
    void row3NordicCalendarYearSkipsTheEditionAlreadyUnderway() {
        assertEquals("1965-66", ContinentalSeasonKeys.editionFed("1964", SPLIT));
        assertEquals("1966-67", ContinentalSeasonKeys.editionFed("1965", SPLIT));
        assertEquals("1964", ContinentalSeasonKeys.feedingSeason("1965-66", CALENDAR));
    }

    @Test
    void row4BothContinentalWinnersMeetInTheIntercontinentalOfTheSameYear() {
        assertEquals("1966", ContinentalSeasonKeys.editionAfter("1965-66", CALENDAR));
        assertEquals("1966", ContinentalSeasonKeys.editionAfter("1966", CALENDAR));
        assertEquals("1965-66", ContinentalSeasonKeys.feedingEdition("1966", SPLIT));
        assertEquals("1966", ContinentalSeasonKeys.feedingEdition("1966", CALENDAR));
    }

    @Test
    void seasonKeyKindIsReadFromTheCompetitionFile() {
        ContinentalCompetitions data = shipped();
        assertEquals(SPLIT, data.get("european-cup").seasonKey());
        assertEquals(CALENDAR, data.get("copa-libertadores").seasonKey());
        assertEquals(CALENDAR, ContinentalSeasonKeys.Kind.parse(null, "1960"));
        assertEquals(SPLIT, ContinentalSeasonKeys.Kind.parse("split", "1955-56"));
    }

    @Test
    void malformedKeysAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> ContinentalSeasonKeys.startYear("1964-66"));
        assertThrows(IllegalArgumentException.class, () -> ContinentalSeasonKeys.startYear("65-66"));
        assertThrows(IllegalArgumentException.class, () -> ContinentalSeasonKeys.startYear(null));
    }
}
