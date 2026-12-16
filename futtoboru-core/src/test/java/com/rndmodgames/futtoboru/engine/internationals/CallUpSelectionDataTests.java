package com.rndmodgames.futtoboru.engine.internationals;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/** NAT-03: the call-up limits and the letter's wording come from the dated {@code national_selection} rows. */
@Tag("slow") // D111: 26 s, over the 2 s of a per-merge test
class CallUpSelectionDataTests extends BaseTest {

    private static final GameData.Source BASE = new GameData.ClasspathSource("gamedata");
    private static final LocalDate OVAL = LocalDate.of(1889, 4, 13);
    private static final CallUps.Fixture ENG_SCO = new CallUps.Fixture("a", OVAL, "england", "scotland", "Oval", "c");
    private static final CallUps.Fixture WORLD_CUP = new CallUps.Fixture("b", LocalDate.of(1966, 7, 30), "england",
            "west-germany", "Wembley", "World Cup");

    private static NationalData shipped() {
        return NationalData.of(GameData.loadDefault());
    }

    private static Player man(long id, String last, String country, float level) {
        Person person = new Person();
        person.setId(id);
        person.setName("P" + id);
        person.setLastname(last);
        Country c = new Country();
        c.setDataId(country);
        person.setCountry(c);
        Player p = new Player();
        p.setId(id);
        p.setPerson(person);
        p.setPosition(Position.HALF_BACK);
        Float r = level;
        p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
        p.setAreaPositioning(r); p.setConcentration(r); p.setCourage(r); p.setAcceleration(r); p.setSpeed(r);
        p.setStamina(r); p.setStrength(r); p.setPassing(r); p.setKicking(r); p.setDribbling(r); p.setTackling(r);
        p.setHeading(r); p.setPositioning(r); p.setTeamwork(r); p.setDetermination(r); p.setMarking(r);
        p.setEndurance(r);
        return p;
    }

    private static Club stars(int n) {
        Club club = new Club("Stars");
        club.setId(1L);
        for (int i = 0; i < n; i++) {
            club.getPlayers().add(man(100 + i, "Star" + i, "england", 15f + i * 0.1f));
        }
        return club;
    }

    /** The shipped data with england's selection.json replaced by one row. */
    private static NationalData withRow(String fields) {
        String row = "[{\"id\": \"s\", \"country\": \"england\", \"from\": \"1888-09-01\", \"mode\": \"committee\","
                + " \"clubMustRelease\": false, \"leagueStops\": false, \"picksAbroad\": true, " + fields
                + " \"confidence\": \"placeholder\", \"sources\": []}]";
        GameData data = GameData.load(new GameData.Source() {
            @Override
            public String read(String path) {
                return "core/internationals/selection.json".equals(path) ? row : BASE.read(path);
            }

            @Override
            public List<String> listJson(String folder) {
                return BASE.listJson(folder);
            }

            @Override
            public List<String> listFolders() {
                return BASE.listFolders();
            }
        });
        assertEquals("", data.getReport().errorsText());
        return NationalData.of(data);
    }

    @Test
    void theShippedRowsCarryTheOldJavaValues() {
        NationalData n = shipped();
        NationalData.SelectionRules eng = n.selection("england", OVAL).rules();
        assertEquals(3, eng.perClub());
        assertEquals(11, eng.squad("home-championship", 0));
        assertEquals(0.05, eng.amateurBonus(), 1e-9);
        assertFalse(eng.sfaBan());
        assertTrue(n.selection("scotland", OVAL).rules().sfaBan());
        assertEquals(0, n.selection("scotland", OVAL).rules().amateurBonus(), 1e-9);
    }

    @Test
    void theRowDrivesTheLimits() {
        Club club = stars(14);
        List<Club> clubs = List.of(club);
        assertEquals(3, CallUps.choose(clubs, ENG_SCO, "england", shipped()).size());
        NationalData tight = withRow("\"perClub\": 2, \"squads\": [{\"kind\": \"home-championship\", \"size\": 11}],");
        assertEquals(2, CallUps.choose(clubs, ENG_SCO, "england", tight).size(), "the per-club cap is the row's");
        NationalData wide = withRow("\"perClub\": 12, \"squads\": [{\"kind\": \"home-championship\", \"size\": 12}],");
        assertEquals(12, CallUps.choose(clubs, ENG_SCO, "england", wide).size(), "the side size is the row's");
    }

    @Test
    void theAmateurFavourIsTheRowsNotEnglands() {
        Player gent = man(7, "Walters", "england", 13.4f);
        gent.setGentlemanAmateur(true);
        NationalData none = withRow("\"perClub\": 3,");
        NationalData some = withRow("\"perClub\": 3, \"amateurBonus\": 0.2,");
        assertEquals(0.2, CallUps.score(gent, "england", some.selection("england", OVAL).rules())
                - CallUps.score(gent, "england", none.selection("england", OVAL).rules()), 1e-9);
    }

    /** NAT-D-DATA (D88): the sourced 1946-1972 rows: who picked, by date. */
    @Test
    void theSourcedRowsNameWhoPicked() {
        NationalData n = shipped();
        Player p = man(9, "Moore", "england", 15f);
        CallUps.Fixture f50 = new CallUps.Fixture("c", LocalDate.of(1950, 6, 25), "england", "chile", "Rio", "World Cup");
        String e50 = CallUps.body(new CallUps.Pick(p, stars(1), f50, "england"), "England", "25 Jun 1950",
                n.selection("england", f50.date()));
        assertTrue(e50.contains("committee"), e50);
        assertTrue(e50.contains("has chosen"), e50);
        assertFalse(e50.contains("Ramsey"), e50);
        assertEquals("manager", n.selection("england", LocalDate.of(1963, 5, 1)).mode());
        assertEquals("committee-manager", n.selection("england", LocalDate.of(1963, 4, 30)).mode());

        assertEquals("committee", n.selection("scotland", LocalDate.of(1964, 5, 1)).mode());
        assertNull(n.selection("scotland", LocalDate.of(1964, 5, 1)).person());
        assertEquals("Jock Stein", n.selection("scotland", LocalDate.of(1965, 11, 9)).person());
        assertEquals("Malky MacDonald", n.selection("scotland", LocalDate.of(1966, 11, 1)).person());
        NationalData.Selection brown = n.selection("scotland", LocalDate.of(1968, 4, 6));
        assertEquals("manager", brown.mode());
        CallUps.Fixture f68 = new CallUps.Fixture("d", LocalDate.of(1968, 4, 6), "scotland", "england", "Hampden", "c");
        String s68 = CallUps.body(new CallUps.Pick(p, stars(1), f68, "scotland"), "Scotland", "6 Apr 1968", brown);
        assertTrue(s68.contains("Mr Brown"), s68);
        assertEquals("Tommy Docherty", n.selection("scotland", LocalDate.of(1971, 9, 12)).person());
        assertEquals("Tommy Docherty", n.selection("scotland", LocalDate.of(1972, 6, 1)).person());

        assertEquals("Juan Carlos Lorenzo", n.selection("argentina", LocalDate.of(1966, 7, 17)).person());
        assertFalse(n.selection("argentina", LocalDate.of(1966, 7, 17)).leagueStops(), "AFA Cronicas 1966 pp.30-31");
        assertFalse(n.selection("argentina", LocalDate.of(1969, 8, 1)).leagueStops());
        assertEquals("Juan Jose Pizzuti", n.selection("argentina", LocalDate.of(1971, 3, 1)).person());
        assertEquals("Omar Sivori", n.selection("argentina", LocalDate.of(1973, 3, 1)).person());
    }

    @Test
    void an1889LetterReadsCommitteeAnd1966EnglandReadsTheManagersName() {
        NationalData n = shipped();
        Player p = man(9, "Moore", "england", 15f);
        CallUps.Pick old = new CallUps.Pick(p, stars(1), ENG_SCO, "england");
        String committee = CallUps.body(old, "England", "13 Apr 1889", n.selection("england", OVAL));
        assertTrue(committee.contains("selection committee"), committee);
        assertTrue(committee.contains("has chosen"), committee);
        assertFalse(committee.contains("Ramsey"), committee);

        NationalData.Selection row66 = n.selection("england", WORLD_CUP.date());
        assertNotNull(row66);
        CallUps.Pick modern = new CallUps.Pick(p, stars(1), WORLD_CUP, "england");
        String manager = CallUps.body(modern, "England", "30 Jul 1966", row66);
        assertTrue(manager.contains("Mr Ramsey"), manager);
        assertTrue(manager.contains("has named"), manager);
        assertFalse(manager.contains("selection committee"), manager);
    }
}
