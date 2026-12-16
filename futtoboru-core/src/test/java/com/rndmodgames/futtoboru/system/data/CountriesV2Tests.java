package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Country;

/** W65-01: countries v2 (dated states, names by date, successors, calendar), the same rules as validate.py. */
@Tag("slow") // D111: 2.9 s, over the 2 s of a per-merge test
class CountriesV2Tests {

    private static final List<CountryName> GERMANY = Arrays.asList(
            new CountryName("1949-05-23", "1990-10-02", "West Germany"), new CountryName("1990-10-03", null, "Germany"));

    @Test
    void nameByDatePicksTheNameInForce() {
        assertEquals("Germany", CountryName.nameOn(GERMANY, "1938-06-04", "Germany"));
        assertEquals("West Germany", CountryName.nameOn(GERMANY, "1949-05-23", "Germany"));
        assertEquals("West Germany", CountryName.nameOn(GERMANY, "1990-10-02", "Germany"));
        assertEquals("Germany", CountryName.nameOn(GERMANY, "1990-10-03", "x"));
        List<CountryName> old = Arrays.asList(new CountryName("1921", "1930", "Old"));
        assertEquals("Old", CountryName.nameOn(old, "1930-12-31", "Modern")); // a year `until` covers the year
        assertEquals("Modern", CountryName.nameOn(old, "1931", "Modern"));
        assertEquals("Modern", CountryName.nameOn(null, "1965", "Modern"));
    }

    @Test
    void countryShowsItsNameOnADay() {
        Country c = new Country();
        c.setCommonName("Germany");
        assertEquals("Germany", c.getNameOn(LocalDate.of(1966, 7, 30)));
        c.setNameHistory(GERMANY);
        assertEquals("West Germany", c.getNameOn(LocalDate.of(1966, 7, 30)));
        assertEquals("Germany", c.getNameOn(LocalDate.of(2000, 1, 1)));
    }

    /** Core with extra fields put on the `germany` record. */
    private static GameData loadWith(String fields) {
        GameData.Source base = SeasonPackFixture.coreOnly();
        return GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                String t = base.read(path);
                if (t != null && path.equals("core/countries.json")) {
                    t = t.replace("\"id\": \"germany\",", "\"id\": \"germany\", " + fields + ",");
                }
                return t;
            }

            @Override
            public List<String> listJson(String folder) {
                return base.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return base.listFolders();
            }
        });
    }

    private static String errors(String fields) {
        return String.join("\n", loadWith(fields).getReport().getErrors());
    }

    @Test
    void v2FieldsLoadCleanAndGiveTheNames() {
        GameData data = loadWith("\"from\": \"1871-01-18\", \"successors\": [\"austria\"], \"calendar\": \"AM\","
                + " \"nameHistory\": [{\"from\": \"1949-05-23\", \"until\": \"1990-10-02\", \"name\": \"West Germany\"}]");
        assertTrue(data.getReport().getErrors().isEmpty(), data.getReport().getErrors().toString());
        List<CountryName> names = data.countryNames(data.get(GameData.COUNTRY, "germany"));
        assertEquals("West Germany", CountryName.nameOn(names, "1965-08-21", "Germany"));
    }

    @Test
    void badDatesSuccessorsAndCalendarAreErrors() {
        assertTrue(errors("\"from\": \"1991\", \"until\": \"1922\"").contains("`from` 1991 is after `until` 1922"));
        assertTrue(errors("\"successors\": [\"atlantis\"]").contains("atlantis"));
        assertTrue(errors("\"successors\": [\"germany\"]").contains("can't succeed itself"));
        assertTrue(errors("\"calendar\": \"JJ\"").contains("calendar"));
        String e = errors("\"until\": \"1990\", \"nameHistory\": [{\"from\": \"1950\", \"name\": \"B\"},"
                + " {\"from\": \"1930\", \"name\": \"A\"}, {\"from\": \"1995\", \"name\": \"C\"}]");
        assertTrue(e.contains("names run oldest first"), e);
        assertTrue(e.contains("after the country's `until` 1990"), e);
    }
}
