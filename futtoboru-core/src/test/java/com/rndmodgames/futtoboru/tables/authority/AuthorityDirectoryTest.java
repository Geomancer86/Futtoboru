package com.rndmodgames.futtoboru.tables.authority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Authority;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.season.LeagueLetters;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionListing;
import com.rndmodgames.localization.LanguageModLoader;

/** MC-05 (D58 rail 5): the authority tree, the competition grouping and the formal league name, from data alone. */
class AuthorityDirectoryTest {

    private static Country country(String id, String name) {
        Country c = new Country();
        c.setDataId(id);
        c.setCommonName(name);
        return c;
    }

    private static Authority authority(long id, String name, Country country, int level, Authority parent) {
        Authority a = new Authority();
        a.setId(id);
        a.setName(name);
        a.setCountry(country);
        a.setLevel(level);
        a.setParent(parent);
        return a;
    }

    private static Competition competition(long id, String name, Authority authority, int level) {
        Competition c = new Competition();
        c.setId(id);
        c.setName(name);
        c.setLevel(level);
        c.setAuthorityId(authority.getId());
        return c;
    }

    @Test
    void theTreeHasParentsFirstAndAnyNumberOfCountries() {
        Country eng = country("england", "England");
        Country sco = country("scotland", "Scotland");
        Country wal = country("wales", "Wales");
        Authority ifab = authority(1, "IFAB", eng, 1, null);
        Authority fa = authority(2, "FA", eng, 2, ifab);
        Authority sfa = authority(3, "SFA", sco, 2, ifab);
        Authority faw = authority(4, "FAW", wal, 2, ifab);
        Authority fl = authority(5, "League", eng, 3, fa);
        Authority sl = authority(6, "Scottish League", sco, 3, sfa);
        Competition cup = competition(10, "FA Cup", fa, 1);
        Competition div1 = competition(11, "First", fl, 1);
        Competition scoDiv = competition(12, "Scottish First", sl, 1);

        // the list order does not matter
        List<AuthorityDirectory.Entry> tree = AuthorityDirectory.hierarchy(List.of(sl, faw, fl, sfa, fa, ifab),
                List.of(scoDiv, div1, cup));

        List<String> names = new ArrayList<>();
        List<Integer> depths = new ArrayList<>();
        for (AuthorityDirectory.Entry e : tree) {
            names.add(e.authority().getName());
            depths.add(e.depth());
        }
        // siblings by country name: England, Scotland, Wales
        assertEquals(List.of("IFAB", "FA", "League", "SFA", "Scottish League", "FAW"), names);
        assertEquals(List.of(0, 1, 2, 1, 2, 1), depths);
        assertEquals(List.of(cup), tree.get(1).competitions());
        assertEquals(List.of(scoDiv), tree.get(4).competitions());
        assertTrue(tree.get(5).competitions().isEmpty());
    }

    @Test
    void aCycleOrAMissingParentStillShowsEveryBodyOnce() {
        Authority a = authority(1, "A", null, 1, null);
        Authority b = authority(2, "B", null, 2, a);
        a.setParent(b);
        Authority orphan = authority(3, "Orphan", null, 2, authority(99, "Gone", null, 1, null));
        List<AuthorityDirectory.Entry> tree = AuthorityDirectory.hierarchy(List.of(a, b, orphan), List.of());
        assertEquals(3, tree.size());
    }

    @Test
    void competitionsGroupByCountryThenBodyAndFilterByCountry() {
        Country eng = country("england", "England");
        Country sco = country("scotland", "Scotland");
        Authority fa = authority(2, "FA", eng, 2, null);
        Authority sfa = authority(3, "SFA", sco, 2, null);
        Runnable none = () -> {
        };
        List<CompetitionListing.Row> rows = List.of(
                new CompetitionListing.Row("Scottish Cup", 8, sco, sfa, none),
                new CompetitionListing.Row("FA Cup", 32, eng, fa, none),
                new CompetitionListing.Row("Nowhere Cup", 4, null, null, none));
        assertEquals(List.of("England", "Scotland"),
                CompetitionListing.countries(rows).stream().map(Country::getCommonName).toList());
        assertEquals(List.of("Nowhere Cup", "FA Cup", "Scottish Cup"),
                CompetitionListing.grouped(rows).stream().map(CompetitionListing.Row::name).toList());
        // a second object of the same country is the same country
        assertEquals(List.of("FA Cup"), CompetitionListing.filter(rows, country("england", "England")).stream()
                .map(CompetitionListing.Row::name).toList());
        assertEquals(3, CompetitionListing.filter(rows, null).size());
    }

    @Test
    void aLetterNamesItsLeagueByTheBundleOrByItsOwnName() {
        League english = new League();
        english.setDataId("football-league");
        english.setName("Football League");
        assertEquals("English Football League", LeagueLetters.formalName(null, english));
        League other = new League();
        other.setDataId("somewhere-league");
        other.setName("Somewhere League");
        assertEquals("Somewhere League", LeagueLetters.formalName(null, other));
        // England's letter reads exactly as before
        assertEquals("English Football League Created",
                LanguageModLoader.format("msg_league_created_title", LeagueLetters.formalName(null, english)));
        assertEquals("The English Football League has been formed with 12 founding clubs:",
                LanguageModLoader.format("msg_league_created_text", LeagueLetters.formalName(null, english), 12));
    }
}
