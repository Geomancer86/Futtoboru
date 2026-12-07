package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CONT-05 seeded test: the 1965-66 European Cup and Cup Winners' Cup entry lists built through the shipped qualification
 * records ({@code core/qualification.json}) from the staged 1964-65 outcomes: the First Division and Scottish Division
 * One final tables and the two cup finals (R-175/R-178, {@code docs/data/staging/era/events.json}), and the holders from
 * the pack's continental files. Then the one-UEFA-cup rule on a what-if double. CONT-06: the Fairs Cup's city
 * invitations from the same tables, after both other UEFA cups.
 */
class ContinentalEntry1965Tests {

    /** Club names as printed in the staged rows, to data ids (the rest are slugged; they never enter here). */
    private static final Map<String, String> IDS = Map.of("Manchester United", "newton-heath", "Leeds United",
            "leeds-united", "Kilmarnock", "kilmarnock", "Hearts", "heart-of-midlothian", "Liverpool", "liverpool",
            "Celtic", "celtic", "Dunfermline Athletic", "dunfermline-athletic", "West Ham United", "west-ham-united",
            "Internazionale", "internazionale-milano");

    private static final Pattern ROW = Pattern.compile("(\\d{1,2}) ([A-Z][A-Za-z.'& ]+?) \\d+-\\d+-\\d+ \\d+-\\d+ \\d+");
    private static final Pattern FINAL = Pattern.compile(": ([A-Z][A-Za-z ]+?) (\\d{1,2})-(\\d{1,2}) ([A-Z][A-Za-z ]+?)(?: after|,)");

    private static ContinentalCompetitions continental;
    private static String qualification;
    private static final ContinentalEntryTests.Fake HISTORY = new ContinentalEntryTests.Fake();

    @BeforeAll
    static void load() throws IOException {
        Path events = Path.of("..", "docs", "data", "staging", "era", "events.json");
        assumeTrue(Files.exists(events), "no staging tree");
        Map<String, String> notes = new HashMap<>();
        for (JsonValue e = new JsonReader().parse(Files.readString(events, StandardCharsets.UTF_8)).child; e != null;
                e = e.next) {
            notes.put(e.getString("id", ""), e.getString("notes", ""));
        }
        HISTORY.tables.put("football-league@1964-65",
                table(notes.get("press-1965-manchester-united-first-champions-1964-65")));
        HISTORY.tables.put("scottish-league@1964-65",
                table(notes.get("press-1965-kilmarnock-scottish-division-one-champions-1964-65")));
        HISTORY.finals.put("fa-cup@1964-65", fin(notes.get("fa-1965-cup-final-liverpool-leeds-united")));
        HISTORY.finals.put("scottish-cup@1964-65", fin(notes.get("press-1965-0424-scottish-cup-final-celtic-dunfermline")));

        GameData.Source core = new GameData.ClasspathSource("gamedata");
        continental = ContinentalCompetitions.parse(List.of(core.read("core/continental/european-cup.json"),
                core.read("core/continental/cup-winners-cup.json"), core.read("core/continental/fairs-cup.json")));
        for (String cup : List.of("european-cup", "cup-winners-cup")) {
            ContinentalCompetitions.Final f = continental.get(cup).edition("1964-65").fin();
            HISTORY.finals.put(cup + "@1964-65", List.of(id(f.winner()), id(f.runnerUp())));
        }
        qualification = core.read("core/qualification.json");
    }

    @AfterEach
    void clear() {
        Qualification.testRules(null);
    }

    private static String id(String name) {
        String known = IDS.get(name.trim());
        return known != null ? known : name.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
    }

    /** The "Full table" rows of a staged note, top first. */
    private static List<String> table(String note) {
        assertNotNull(note, "staged table row missing");
        List<String> out = new ArrayList<>();
        Matcher m = ROW.matcher(note.substring(note.indexOf("Full table")));
        while (m.find()) {
            assertEquals(out.size() + 1, Integer.parseInt(m.group(1)), "table rows in order");
            out.add(id(m.group(2)));
        }
        return out;
    }

    /** The finalists of a staged final note, winner first. */
    private static List<String> fin(String note) {
        assertNotNull(note, "staged final row missing");
        Matcher m = FINAL.matcher(note);
        assertTrue(m.find(), note);
        boolean first = Integer.parseInt(m.group(2)) > Integer.parseInt(m.group(3));
        return first ? List.of(id(m.group(1)), id(m.group(4))) : List.of(id(m.group(4)), id(m.group(1)));
    }

    private static void assertTrue(boolean ok, String message) {
        org.junit.jupiter.api.Assertions.assertTrue(ok, message);
    }

    private Map<String, List<ContinentalEntry.Entry>> resolve(ContinentalEntry.History history) {
        Qualification.testRules(qualification);
        List<Qualification.Rule> rules = ContinentalEntry.rules("1965-66", ContinentalEntry.UEFA);
        assertEquals(List.of("european-cup", "cup-winners-cup", "fairs-cup"),
                rules.stream().map(Qualification.Rule::to).toList(), "CONT-06: the Fairs Cup record");
        return ContinentalEntry.resolve(rules, "1965-66", continental, history, null);
    }

    @Test
    void theStagedTablesAndFinalsRead() {
        assertEquals(22, HISTORY.table("football-league", "1964-65").size());
        assertEquals(List.of("newton-heath", "leeds-united"), HISTORY.table("football-league", "1964-65").subList(0, 2));
        assertEquals(18, HISTORY.table("scottish-league", "1964-65").size());
        assertEquals(List.of("kilmarnock", "heart-of-midlothian"),
                HISTORY.table("scottish-league", "1964-65").subList(0, 2));
        assertEquals(List.of("liverpool", "leeds-united"), HISTORY.finalists("fa-cup", "1964-65"));
        assertEquals(List.of("celtic", "dunfermline-athletic"), HISTORY.finalists("scottish-cup", "1964-65"));
    }

    @Test
    void theEuropeanCup1965HoldsTheHoldersAndBothChampions() {
        Map<String, List<ContinentalEntry.Entry>> out = resolve(HISTORY);
        List<ContinentalEntry.Entry> ec = out.get("european-cup");
        assertEquals(List.of("internazionale-milano", "newton-heath", "kilmarnock"), ContinentalEntry.clubs(ec));
        assertEquals(List.of(Qualification.HOLDER, Qualification.CHAMPION, Qualification.CHAMPION),
                ec.stream().map(e -> e.edge().source()).toList());
        assertEquals(List.of("west-ham-united", "liverpool", "celtic"), ContinentalEntry.clubs(out.get("cup-winners-cup")));
    }

    @Test
    void theFairsCup1965InvitesOneClubPerCityAfterTheEuropeanCupAndCupWinnersCup() {
        Map<String, List<ContinentalEntry.Entry>> out = resolve(HISTORY);
        List<ContinentalEntry.Entry> fairs = out.get("fairs-cup");
        // England: Manchester United (EC) and Liverpool (CWC) are out; Leeds, London (Chelsea), Liverpool (Everton).
        // Scotland: Kilmarnock (EC) and Celtic (CWC) are out; Hearts, Dunfermline, then Hibernian is Edinburgh's
        // second club, so Glasgow's best (Rangers) takes the third place.
        assertEquals(List.of("leeds-united", "chelsea", "everton", "heart-of-midlothian", "dunfermline-athletic",
                "rangers"), ContinentalEntry.clubs(fairs));
        assertTrue(fairs.stream().allMatch(e -> Qualification.INVITATION.equals(e.edge().source())), "invitations");
        for (String c : ContinentalEntry.clubs(fairs)) {
            assertFalse(ContinentalEntry.clubs(out.get("european-cup")).contains(c), c + " is in the European Cup");
            assertFalse(ContinentalEntry.clubs(out.get("cup-winners-cup")).contains(c), c + " is in the CWC");
        }
    }

    @Test
    void oneUefaCupOnlyADoubleSendsTheBeatenFinalistToTheCupWinnersCup() {
        ContinentalEntryTests.Fake whatIf = new ContinentalEntryTests.Fake();
        whatIf.tables.putAll(HISTORY.tables);
        whatIf.finals.putAll(HISTORY.finals);
        whatIf.finals.put("fa-cup@1964-65", List.of("newton-heath", "leeds-united")); // Manchester United do the double
        Map<String, List<ContinentalEntry.Entry>> out = resolve(whatIf);
        List<String> ec = ContinentalEntry.clubs(out.get("european-cup"));
        List<String> cwc = ContinentalEntry.clubs(out.get("cup-winners-cup"));
        assertEquals(List.of("internazionale-milano", "newton-heath", "kilmarnock"), ec);
        assertEquals(List.of("west-ham-united", "leeds-united", "celtic"), cwc);
        for (String c : ec) {
            assertFalse(cwc.contains(c), c + " is in two UEFA cups");
        }
    }
}
