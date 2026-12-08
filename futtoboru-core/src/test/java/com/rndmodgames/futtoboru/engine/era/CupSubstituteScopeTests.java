package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/** RUL-01 (Council FUT-05): the substitute rule reaches the League Cup and the Scottish Second Division and League Cup. */
class CupSubstituteScopeTests {

    private static String read(String path) throws IOException {
        try (InputStream in = CupSubstituteScopeTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static EraProfile shipped() throws IOException {
        return EraProfile.parse(read("gamedata/core/era/baseline.json"),
                List.of(read("gamedata/core/era/events.json")));
    }

    private static void edge(String country, String competition, LocalDate before, LocalDate on) throws IOException {
        EraProfile p = shipped();
        EraProfile.Resolved b = p.scoped(before, country, competition, null);
        assertFalse(PostwarRules.substitutesAllowed(b), competition + " before");
        assertEquals(0, PostwarRules.substitutesNamed(b), competition + " before");
        EraProfile.Resolved a = p.scoped(on, country, competition, null);
        assertTrue(PostwarRules.substitutesAllowed(a), competition + " on");
        assertEquals(1, PostwarRules.substitutesNamed(a), competition + " on");
        assertEquals(12, PostwarRules.substituteNumber(a), competition + " number");
    }

    @Test
    void footballLeagueCupFrom1965() throws IOException {
        edge("england", "football-league-cup", LocalDate.of(1965, 8, 20), LocalDate.of(1965, 8, 21));
        EraProfile p = shipped();
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(
                p.scoped(LocalDate.of(1967, 8, 18), "england", "football-league-cup", null)));
        assertEquals(SubstituteReason.ANY, PostwarRules.substituteReason(
                p.scoped(LocalDate.of(1967, 8, 19), "england", "football-league-cup", null)));
    }

    @Test
    void scottishLeagueCupFrom1966() throws IOException {
        edge("scotland", "scottish-league-cup", LocalDate.of(1966, 8, 12), LocalDate.of(1966, 8, 13));
    }

    @Test
    void scottishSecondDivisionFrom1966() throws IOException {
        edge("scotland", "scottish-league-second", LocalDate.of(1966, 8, 12), LocalDate.of(1966, 8, 13));
    }
}
