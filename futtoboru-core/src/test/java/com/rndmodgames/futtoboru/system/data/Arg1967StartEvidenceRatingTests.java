package com.rndmodgames.futtoboru.system.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * RAT67-EVID (placeholder D30): a 1967 man printed with more starts for his club rates higher than a clubmate with fewer,
 * and both sit inside the club's band (the +-0.10 window of the generated men, so the whole club spread is at most 0.20).
 */
class Arg1967StartEvidenceRatingTests {

    private static final Pattern STARTS = Pattern.compile("; (\\d+) start");

    @Test
    void aRegularStarterOutratesAReserveOfTheSameClubInsideTheBand() {
        GameData.ClasspathSource src = new GameData.ClasspathSource("gamedata");
        Map<String, Integer> starts = new HashMap<>();
        for (JsonValue p = new JsonReader().parse(src.read("season-1967/people.json")).child; p != null; p = p.next) {
            String notes = p.getString("notes", "");
            if (notes.startsWith("RB3-ARG67SQR:")) {
                Matcher m = STARTS.matcher(notes);
                starts.put(p.getString("id"), m.find() ? Integer.parseInt(m.group(1)) : 0);
            }
        }
        JsonValue squads = new JsonReader().parse(src.read("season-1967/seasons/1967/squads.json"));
        JsonValue racing = null;
        for (JsonValue s = squads.child; s != null; s = s.next) {
            if ("racing-club-avellaneda".equals(s.getString("club"))) {
                racing = s;
            }
        }
        String regular = null, reserve = null;
        double lo = 1, hi = 0;
        for (JsonValue r = racing.get("ratings").child; r != null; r = r.next) {
            Integer n = starts.get(r.name);
            if (n == null || !r.getString("source").contains("RAT67-EVID")) {
                continue;
            }
            lo = Math.min(lo, r.getDouble("R"));
            hi = Math.max(hi, r.getDouble("R"));
            if (regular == null || n > starts.get(regular)) {
                regular = r.name;
            }
            if (reserve == null || n < starts.get(reserve)) {
                reserve = r.name;
            }
        }
        assertTrue(starts.get(regular) > starts.get(reserve), "Racing has a regular and a reserve");
        double rr = racing.get("ratings").get(regular).getDouble("R");
        double rs = racing.get("ratings").get(reserve).getDouble("R");
        assertTrue(rr > rs, "the regular (" + starts.get(regular) + " starts) outrates the reserve (" + starts.get(reserve) + ")");
        assertTrue(hi - lo <= 0.2 + 1e-9, "both inside the club's band: spread " + (hi - lo));
        assertEquals(hi, rr, 1e-9, "the most-used man tops his club's printed men");
    }
}
