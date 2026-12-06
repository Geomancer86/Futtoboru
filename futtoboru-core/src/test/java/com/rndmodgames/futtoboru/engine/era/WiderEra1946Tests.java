package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.TitleTie;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER65-05 (D73, ERA_RULES_1946_1966 4): Scotland, Italy, the UEFA cups and the 1966 World Cup. The European Cup and
 * the World Cup resolve no substitute on dates when the Football League has one; Scotland has none in 1965-66 and one
 * from 1966-67; Italy's injured-keeper rule stays in Italy; and no English read moves.
 */
class WiderEra1946Tests {

    private static final Set<String> NEW = Set.of("sfl-1946-league-resumes", "figc-1946-title-playoff",
            "figc-1965-injured-keeper", "sfl-1966-one-substitute");

    private static String read(String path) throws IOException {
        try (InputStream in = WiderEra1946Tests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static EraProfile shipped() throws IOException {
        return EraProfile.parse(read("gamedata/core/era/baseline.json"),
                List.of(read("gamedata/core/era/events.json")));
    }

    private static EraProfile withoutNew() throws IOException {
        JsonValue root = new JsonReader().parse(read("gamedata/core/era/events.json"));
        int found = 0;
        for (int i = root.size - 1; i >= 0; i--) {
            if (NEW.contains(root.get(i).getString("id"))) {
                root.remove(i);
                found++;
            }
        }
        assertEquals(NEW.size(), found, "every ER65-05 event is shipped");
        return EraProfile.parse(read("gamedata/core/era/baseline.json"),
                List.of(root.toJson(JsonWriter.OutputType.json)));
    }

    @Test
    void theEuropeanCupAndThe1966WorldCupHaveNoSubstituteOnEnglishDates() throws IOException {
        EraProfile p = shipped();
        LocalDate leagueSub = LocalDate.of(1965, 11, 17);
        assertEquals(1, PostwarRules.substitutesNamed(p.scoped(leagueSub, "england", "football-league", null)),
                "the League has its substitute that day");
        for (LocalDate day : List.of(leagueSub, LocalDate.of(1966, 3, 9), LocalDate.of(1966, 11, 30))) {
            for (String country : new String[] { null, "england" }) {
                for (String cup : new String[] { "european-cup", "cup-winners-cup", "fairs-cup" }) {
                    EraProfile.Resolved r = p.scoped(day, country, cup, null);
                    assertEquals(0, PostwarRules.substitutesNamed(r), cup + " " + country + " " + day);
                    assertEquals(0, PostwarRules.maxSubstitutes(r), cup + " " + country + " " + day);
                }
            }
        }
        for (LocalDate day : List.of(LocalDate.of(1966, 7, 11), LocalDate.of(1966, 7, 30))) {
            for (String country : new String[] { null, "england" }) {
                EraProfile.Resolved r = p.scoped(day, country, "world-cup", null);
                assertEquals(0, PostwarRules.substitutesNamed(r), "world cup " + country + " " + day);
                assertEquals(0, PostwarRules.maxSubstitutes(r), "world cup " + country + " " + day);
                assertEquals(SubstituteReason.NONE, PostwarRules.substituteReason(r));
            }
        }
    }

    @Test
    void scotlandHasNoneIn1965AndOneFrom1966() throws IOException {
        EraProfile p = shipped();
        for (String comp : new String[] { "scottish-league", "scottish-cup" }) {
            EraProfile.Resolved y1965 = p.scoped(LocalDate.of(1966, 2, 5), "scotland", comp, null);
            assertEquals(0, PostwarRules.substitutesNamed(y1965), comp);
            assertEquals(0, PostwarRules.maxSubstitutes(y1965), comp);
            assertEquals(0, PostwarRules.substitutesNamed(p.scoped(LocalDate.of(1966, 8, 12), "scotland", comp,
                    null)), comp + " the day before");

            EraProfile.Resolved y1966 = p.scoped(LocalDate.of(1966, 8, 13), "scotland", comp, null);
            assertEquals(1, PostwarRules.substitutesNamed(y1966), comp);
            assertEquals(1, PostwarRules.maxSubstitutes(y1966), comp);
            assertEquals(SubstituteReason.ANY, PostwarRules.substituteReason(y1966), comp);
            assertEquals(12, PostwarRules.substituteNumber(y1966), comp);
        }
    }

    @Test
    void italysKeeperRuleStaysInItaly() throws IOException {
        EraProfile p = shipped();
        // serie-a: the id COMPETITIONS_V2 names (not in data yet; the Italian events are scoped by country)
        assertEquals(0, PostwarRules.substitutesNamed(p.scoped(LocalDate.of(1965, 9, 4), "italy", "serie-a",
                null)));
        EraProfile.Resolved italy = p.scoped(LocalDate.of(1965, 9, 5), "italy", "serie-a", null);
        assertEquals(1, PostwarRules.substitutesNamed(italy));
        assertEquals(SubstituteReason.GOALKEEPER_INJURY, PostwarRules.substituteReason(italy));
        assertEquals(TitleTie.PLAYOFF, PostwarRules.titleTie(italy));

        LocalDate day = LocalDate.of(1966, 3, 2);
        assertEquals(0, PostwarRules.substitutesNamed(p.scoped(day, null, "european-cup", null)), "no country");
        assertEquals(0, PostwarRules.substitutesNamed(p.scoped(day, "scotland", "scottish-league", null)));
        assertEquals(TitleTie.TIEBREAK, PostwarRules.titleTie(p.scoped(day, "england", "football-league", null)));
    }

    @Test
    void everyEnglishReadIsUnchanged() throws IOException {
        EraProfile now = shipped();
        EraProfile before = withoutNew();
        String[][] scopes = { { "england", "football-league", null },
                { "england", "football-league-third", "football-league" },
                { "england", "football-league-second", "football-league" }, { "england", "fa-cup", null },
                { "england", null, null } };
        int reads = 0;
        for (int y = 1888; y <= 1970; y++) {
            for (LocalDate day : List.of(LocalDate.of(y, 9, 1), LocalDate.of(y, 12, 26), LocalDate.of(y, 4, 20),
                    LocalDate.of(y, 8, 15))) {
                if (day.isBefore(now.baselineDate())) {
                    continue;
                }
                for (String[] s : scopes) {
                    EraProfile.Resolved a = now.scoped(day, s[0], s[1], s[2]);
                    EraProfile.Resolved b = before.scoped(day, s[0], s[1], s[2]);
                    assertEquals(b.asMap(), a.asMap(), s[1] + " on " + day);
                    reads++;
                }
            }
        }
        assertTrue(reads > 1000, "reads: " + reads);
    }
}
