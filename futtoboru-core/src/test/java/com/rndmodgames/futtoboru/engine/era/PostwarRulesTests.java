package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.rndmodgames.futtoboru.data.CompetitionRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.Relegation;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.TieBreak;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.TitleTie;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER65-02 (D73, ERA_RULES_1946_1966 2.1): the 1946-66 era parameters. Identity: with them in the baseline every era
 * read from 1888 to 1939 (every scope, every event day) is the read without them, and they hold their 1888 value;
 * typed reads default when a pack lacks them; a word outside its list is refused at load.
 */
class PostwarRulesTests {

    /** The new parameters and their 1888 values (the baseline must hold exactly these). */
    private static final Map<String, Object> NEW = new LinkedHashMap<>();
    static {
        NEW.put("rules.substitutesNamed", 0.0);
        NEW.put("rules.substituteReason", "NONE");
        NEW.put("ball.white", false);
        NEW.put("kit.substituteNumber", 0.0);
        NEW.put("league.floodlitMatches", false);
        NEW.put("league.transferDeadline", "");
        NEW.put("league.loansPerSeason", 0.0);
        NEW.put("league.titleTie", "TIEBREAK");
        NEW.put("league.relegation", "PLACES");
        NEW.put("league.averageSeasons", 0.0);
        NEW.put("league.foreignOnField", 0.0);
    }

    /** Scopes a match or competition read uses: {country, competition, family}. */
    private static final String[][] SCOPES = { { "england", "football-league", null },
            { "england", "football-league-third", "football-league" }, { "england", "fa-cup", null },
            { "scotland", "scottish-league", null }, { null, null, null } };

    private static String read(String path) throws IOException {
        try (InputStream in = PostwarRulesTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String baselineWithout(String text) {
        JsonValue root = new JsonReader().parse(text);
        JsonValue params = root.get("parameters");
        for (String p : NEW.keySet()) {
            String[] gp = p.split("\\.");
            params.get(gp[0]).remove(gp[1]);
        }
        return root.toJson(JsonWriter.OutputType.json);
    }

    private static String eventsUpTo1939(String text) {
        JsonValue root = new JsonReader().parse(text);
        for (int i = root.size - 1; i >= 0; i--) {
            if (root.get(i).getString("effective").compareTo("1940") >= 0) {
                root.remove(i);
            }
        }
        return root.toJson(JsonWriter.OutputType.json);
    }

    /**
     * ER65-04: the events that set a new parameter (all after 1939: Argentina's from 1946, England's 1946-66) cannot
     * load against a baseline without it; dropping them from the "before" profile changes no 1888-1939 read.
     */
    private static String eventsWithout(String text) {
        JsonValue root = new JsonReader().parse(text);
        JsonValue kept = new JsonValue(JsonValue.ValueType.array);
        for (JsonValue e = root.child; e != null;) {
            JsonValue next = e.next;
            boolean touches = false;
            for (JsonValue f = e.get("effects").child; f != null; f = f.next) {
                touches |= NEW.containsKey(f.getString("param"));
            }
            if (!touches) {
                e.parent = null;
                e.prev = null;
                e.next = null;
                kept.addChild(e);
            } else {
                assertTrue(LocalDate.parse(e.getString("effective")).getYear() > 1939, e.getString("id"));
            }
            e = next;
        }
        return kept.toJson(JsonWriter.OutputType.json);
    }

    @Test
    void everyEraReadFrom1888To1939IsUnchanged() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        // ER65-03: events after 1939 set the new parameters (unknown to the old baseline) and touch no 1888-1939 read
        String events = eventsUpTo1939(read("gamedata/core/era/events.json"));
        EraProfile now = EraProfile.parse(base, List.of(events));
        EraProfile before = EraProfile.parse(baselineWithout(base), List.of(eventsWithout(events)));
        TreeSet<LocalDate> days = new TreeSet<>();
        for (int y = 1888; y <= 1939; y++) {
            days.add(LocalDate.of(y, 9, 1));
            days.add(LocalDate.of(y, 12, 26));
        }
        for (EraProfile.Event e : now.events()) {
            if (e.effective().getYear() <= 1939) {
                days.add(e.effective());
                days.add(e.effective().minusDays(1));
            }
        }
        days.add(LocalDate.of(1939, 12, 31));
        int reads = 0;
        for (LocalDate day : days) {
            if (day.isBefore(now.baselineDate())) {
                continue;
            }
            List<EraProfile.Resolved[]> pairs = new ArrayList<>();
            pairs.add(new EraProfile.Resolved[] { now.at(day), before.at(day) });
            for (String[] s : SCOPES) {
                pairs.add(new EraProfile.Resolved[] { now.scoped(day, s[0], s[1], s[2]),
                        before.scoped(day, s[0], s[1], s[2]) });
            }
            for (EraProfile.Resolved[] p : pairs) {
                Map<String, Object> got = new LinkedHashMap<>(p[0].asMap());
                for (Map.Entry<String, Object> n : NEW.entrySet()) {
                    assertEquals(n.getValue(), got.remove(n.getKey()), n.getKey() + " on " + day);
                }
                assertEquals(p[1].asMap(), got, "era read on " + day);
                assertEquals(p[1].appliedEvents(), p[0].appliedEvents(), "events on " + day);
                assertEquals(CompetitionRules.fromEra(p[1]).getPointsForWin(),
                        CompetitionRules.fromEra(p[0]).getPointsForWin());
                assertEquals(CompetitionRules.fromEra(p[1]).getTieBreakingOrder(),
                        CompetitionRules.fromEra(p[0]).getTieBreakingOrder());
                assertFalse(PostwarRules.substitutesAllowed(p[0]), "no substitutes on " + day);
                reads++;
            }
        }
        assertTrue(reads > 600, "reads: " + reads);
    }

    @Test
    void theShippedBaselineReadsTheEighteenEightyEightRules() {
        EraProfile.Resolved r = EraProfile.loadDefault().baseline();
        assertEquals(0, PostwarRules.maxSubstitutes(r));
        assertEquals(0, PostwarRules.substitutesNamed(r));
        assertEquals(SubstituteReason.NONE, PostwarRules.substituteReason(r));
        assertEquals(0, PostwarRules.substituteNumber(r));
        assertFalse(PostwarRules.whiteBall(r));
        assertFalse(PostwarRules.floodlitMatches(r));
        assertNull(PostwarRules.transferDeadline(r));
        assertEquals(0, PostwarRules.loansPerSeason(r));
        assertEquals(TitleTie.TIEBREAK, PostwarRules.titleTie(r));
        assertEquals(Relegation.PLACES, PostwarRules.relegation(r));
        assertEquals(0, PostwarRules.averageSeasons(r));
        assertEquals(0, PostwarRules.foreignOnField(r));
        assertEquals(2, PostwarRules.pointsWin(r));
        assertEquals(TieBreak.GOAL_AVERAGE, PostwarRules.tieBreak(r));
    }

    @Test
    void aPackWithoutTheParametersReadsTheDefaults() throws IOException {
        EraProfile old = EraProfile.parse(baselineWithout(read("gamedata/core/era/baseline.json")), List.of("[]"));
        EraProfile.Resolved r = old.baseline();
        assertFalse(r.has("rules.substituteReason"));
        assertEquals(SubstituteReason.NONE, PostwarRules.substituteReason(r));
        assertEquals(Relegation.PLACES, PostwarRules.relegation(r));
        assertEquals(TitleTie.TIEBREAK, PostwarRules.titleTie(r));
        assertNull(PostwarRules.transferDeadline(r));
        assertEquals(SubstituteReason.NONE, PostwarRules.substituteReason(null));
    }

    private static String event(String id, String date, String scope, String effects) {
        return "{\"id\":\"" + id + "\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\"" + date
                + "\",\"effective\":\"" + date + "\",\"scope\":" + scope + ",\"effects\":[" + effects
                + "],\"message\":{\"key\":\"era." + id + "\"}}";
    }

    private static String set(String param, String value) {
        return "{\"param\":\"" + param + "\",\"op\":\"set\",\"value\":" + value + "}";
    }

    @Test
    void scopedEventsTypeTheNewRules() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String extra = "[" + event("t-1965-sub", "1965-08-21", "{\"competitions\":[\"football-league\"]}",
                set("rules.maxSubstitutes", "1") + "," + set("rules.substitutesNamed", "1") + ","
                        + set("rules.substituteReason", "\"INJURY\"") + "," + set("kit.substituteNumber", "12") + ","
                        + set("league.transferDeadline", "\"03-17\"") + "," + set("league.floodlitMatches", "true"))
                + "," + event("t-1957-avg", "1957-04-01", "{\"countries\":[\"argentina\"]}",
                        set("league.relegation", "\"AVERAGES\"") + "," + set("league.averageSeasons", "3") + ","
                                + set("league.titleTie", "\"PLAYOFF\""))
                + "]";
        EraProfile p = EraProfile.parse(base, List.of(extra));
        LocalDate day = LocalDate.of(1965, 10, 2);
        EraProfile.Resolved third = p.scoped(day, "england", "football-league-third", "football-league");
        assertEquals(1, PostwarRules.maxSubstitutes(third));
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(third));
        assertEquals(12, PostwarRules.substituteNumber(third));
        assertEquals(MonthDay.of(3, 17), PostwarRules.transferDeadline(third));
        assertTrue(PostwarRules.floodlitMatches(third));
        assertEquals(Relegation.PLACES, PostwarRules.relegation(third), "Argentina's rule stays in Argentina");
        EraProfile.Resolved cup = p.scoped(day, "england", "european-cup", null);
        assertFalse(PostwarRules.substitutesAllowed(cup), "no substitutes in a cup the event does not name");
        EraProfile.Resolved arg = p.scoped(day, "argentina", "argentina-primera", null);
        assertEquals(Relegation.AVERAGES, PostwarRules.relegation(arg));
        assertEquals(3, PostwarRules.averageSeasons(arg));
        assertEquals(TitleTie.PLAYOFF, PostwarRules.titleTie(arg));
        assertFalse(PostwarRules.substitutesAllowed(arg));
    }

    @Test
    void aWordOutsideItsListIsRefusedAtLoad() throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> EraProfile.parse(base,
                List.of("[" + event("t-bad", "1966-08-20", "{}", set("rules.substituteReason", "\"TACTICAL\"")) + "]")));
        assertTrue(e.getMessage().contains("is not one of"), e.getMessage());
        String badBase = base.replace("\"relegation\": \"PLACES\"", "\"relegation\": \"PROMEDIOS\"");
        assertThrows(IllegalArgumentException.class, () -> EraProfile.parse(badBase, List.of("[]")));
    }
}
