package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Continent;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.history.HistoryEntry;
import com.rndmodgames.futtoboru.history.ReferenceResults;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionListing;
import com.rndmodgames.futtoboru.tables.competitions.EuropeHistoryCard;
import com.rndmodgames.futtoboru.tables.history.HistoryScreenTable;

/** FIX-REV3-ARG: REV3-04 dated body name, -05 history default and club names, -06 empty competitions, -12 year dates. */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class FixRev3ArgTests {

    @Test
    void theAuthorityNameIsTheNameOfTheDay() {
        Authority a = new Authority();
        a.setDataId("argentine-association-football-league");
        a.setName("Argentine Association Football League");
        assertEquals("Argentine Association Football League", AuthorityNames.on(a, LocalDate.of(1893, 6, 1)));
        assertTrue(AuthorityNames.on(a, LocalDate.of(1965, 3, 1)).startsWith("Asociaci"));
        assertEquals("Argentine Association Football League", AuthorityNames.on(a, null));
    }

    @Test
    void historyNeverOpensOnAnotherCountrysTableAndClubsBearTheirNameOfTheSeason() {
        List<HistoryEntry.TableRow> table = List.of(new HistoryEntry.TableRow(1, "X", 1, 1, 0, 0, 1, 0, 2));
        HistoryEntry eng = new HistoryEntry("1925-26", 1925, "League", false, HistoryEntry.Source.REFERENCE, "X", "Y",
                table, List.of(), "england", "England", 1);
        assertNull(HistoryScreenTable.defaultSelection(List.of(eng), "argentina", 1965));
        assertSame(eng, HistoryScreenTable.defaultSelection(List.of(eng), "england", 1965));
        GameData data = GameData.loadDefault();
        assertEquals("Arsenal", ReferenceResults.clubName(data, "royal-arsenal", 1925));
        assertEquals("Royal Arsenal", ReferenceResults.clubName(data, "royal-arsenal", 1890));
        assertEquals("Manchester United", ReferenceResults.clubName(data, "newton-heath", 1925));
    }

    @Test
    void competitionsWithoutEntrantsAreNotListedAndEuropeIsForEuropeans() {
        assertTrue(CompetitionListing.hasNoEntrants(0));
        assertFalse(CompetitionListing.hasNoEntrants(16));
        assertTrue(EuropeHistoryCard.offeredTo(clubIn("europe")));
        assertFalse(EuropeHistoryCard.offeredTo(clubIn("south-america")));
    }

    @Test
    void yearOnlyFoundingDatesPrintAsTheYear() {
        Authority a = new Authority();
        a.setFoundingDate(java.time.LocalDateTime.of(1889, 1, 1, 0, 0));
        assertEquals("1889", AuthoritiesScreenTable.founded(a));
    }

    private static Club clubIn(String continent) {
        Continent c = new Continent();
        c.setDataId(continent);
        Country country = new Country();
        country.setContinent(c);
        Club club = new Club();
        club.setCountry(country);
        return club;
    }
}
