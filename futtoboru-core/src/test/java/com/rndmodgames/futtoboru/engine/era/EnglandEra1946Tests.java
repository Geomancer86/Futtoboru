package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * ER65-03 (D73, ERA_RULES_1946_1966 3): the England 1946-66 era events. A 1965-66 Football League match names one
 * substitute for an injured man (any reason from 1966-67), a 1964 one none; the FA Cup has none in 1965-66; and every
 * 1888-1939 read is the read without the new events.
 */
class EnglandEra1946Tests {

    private static final Set<String> NEW = Set.of("league-1950-ninety-two-clubs", "fa-1951-white-ball",
            "press-1955-valve-ball", "fa-1955-floodlit-cup-ties", "league-1956-floodlit-matches",
            "ifab-1958-substitutes-permitted", "league-1958-fourth-division", "league-1965-transfer-deadline",
            "league-1965-one-substitute-injury", "league-1966-substitute-any-reason", "fa-1966-cup-substitute", "fa-1967-cup-substitute-any-reason",
            "league-1966-loans");

    private static String read(String path) throws IOException {
        try (InputStream in = EnglandEra1946Tests.class.getClassLoader().getResourceAsStream(path)) {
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
        assertEquals(NEW.size(), found, "every ER65-03 event is shipped");
        return EraProfile.parse(read("gamedata/core/era/baseline.json"),
                List.of(root.toJson(JsonWriter.OutputType.json)));
    }

    private static EraProfile.Resolved league(EraProfile p, LocalDate day) {
        return p.scoped(day, "england", "football-league", null);
    }

    @Test
    void a1965LeagueMatchNamesOneSubstituteForInjuryAnd1964None() throws IOException {
        EraProfile p = shipped();
        EraProfile.Resolved y1964 = league(p, LocalDate.of(1964, 12, 26));
        assertEquals(0, PostwarRules.substitutesNamed(y1964));
        assertEquals(0, PostwarRules.maxSubstitutes(y1964));
        assertFalse(PostwarRules.substitutesAllowed(y1964));
        assertEquals(0, PostwarRules.substitutesNamed(league(p, LocalDate.of(1965, 8, 20))), "the day before");

        EraProfile.Resolved y1965 = league(p, LocalDate.of(1965, 12, 27));
        assertEquals(1, PostwarRules.substitutesNamed(y1965));
        assertEquals(1, PostwarRules.maxSubstitutes(y1965));
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(y1965));
        assertEquals(12, PostwarRules.substituteNumber(y1965));
        assertTrue(PostwarRules.substitutesAllowed(y1965));

        // the family: the Third Divisions take the League's rule
        EraProfile.Resolved third = p.scoped(LocalDate.of(1965, 12, 27), "england", "football-league-third-north",
                "football-league");
        assertEquals(1, PostwarRules.substitutesNamed(third));

        // RP-18: 1966-67 kept the injury rule; any reason from 1967-68
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(league(p, LocalDate.of(1966, 9, 3))));
        assertEquals(SubstituteReason.ANY, PostwarRules.substituteReason(league(p, LocalDate.of(1967, 9, 2))));
    }

    @Test
    void theCupAndScotlandKeepNoSubstituteIn1965() throws IOException {
        EraProfile p = shipped();
        LocalDate day = LocalDate.of(1966, 1, 22);
        assertEquals(0, PostwarRules.substitutesNamed(p.scoped(day, "england", "fa-cup", null)));
        assertEquals(0, PostwarRules.substitutesNamed(p.scoped(day, "scotland", "scottish-league", null)));
        assertEquals(1, PostwarRules.substitutesNamed(p.scoped(LocalDate.of(1967, 1, 28), "england", "fa-cup",
                null)));
        // ER66-01: the Cup steps with the League: injury only in 1966-67, any reason from 1967-68
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(
                p.scoped(LocalDate.of(1967, 1, 28), "england", "fa-cup", null)));
        assertEquals(SubstituteReason.ANY, PostwarRules.substituteReason(
                p.scoped(LocalDate.of(1968, 1, 27), "england", "fa-cup", null)));
    }

    @Test
    void theOtherEnglandRowsResolve() throws IOException {
        EraProfile p = shipped();
        assertFalse(PostwarRules.floodlitMatches(league(p, LocalDate.of(1956, 2, 21))));
        assertTrue(PostwarRules.floodlitMatches(league(p, LocalDate.of(1956, 2, 22))));
        EraProfile.Resolved y1965 = league(p, LocalDate.of(1965, 9, 1));
        assertTrue(PostwarRules.whiteBall(y1965));
        assertEquals(4, EraRules.divisions(y1965));
        assertEquals(java.time.MonthDay.of(3, 17), PostwarRules.transferDeadline(y1965));
        assertEquals(0, PostwarRules.loansPerSeason(y1965));
        assertEquals(2, PostwarRules.loansPerSeason(league(p, LocalDate.of(1966, 9, 1))));
        assertEquals(0, y1965.getInt("league.maxWagePerWeek"), "TRF-01's abolition still holds");
    }

    @Test
    void every1888To1939ReadIsUnchanged() throws IOException {
        EraProfile now = shipped();
        EraProfile before = withoutNew();
        TreeSet<LocalDate> days = new TreeSet<>();
        for (int y = 1888; y <= 1939; y++) {
            days.add(LocalDate.of(y, 9, 1));
            days.add(LocalDate.of(y, 12, 26));
        }
        String[][] scopes = { { "england", "football-league", null },
                { "england", "football-league-third", "football-league" }, { "england", "fa-cup", null },
                { "scotland", "scottish-league", null }, { null, null, null } };
        int reads = 0;
        for (LocalDate day : days) {
            if (day.isBefore(now.baselineDate())) {
                continue;
            }
            assertEquals(before.at(day).asMap(), now.at(day).asMap(), "unscoped on " + day);
            for (String[] s : scopes) {
                EraProfile.Resolved a = now.scoped(day, s[0], s[1], s[2]);
                EraProfile.Resolved b = before.scoped(day, s[0], s[1], s[2]);
                assertEquals(b.asMap(), a.asMap(), s[1] + " on " + day);
                assertEquals(b.appliedEvents(), a.appliedEvents(), s[1] + " events on " + day);
                reads++;
            }
        }
        assertTrue(reads > 400, "reads: " + reads);
    }
}
