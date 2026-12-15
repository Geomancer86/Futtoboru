package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.localization.BundleFragments;

/** FIX-LEFTOVERS-1213: the flag-lean voice lines say "club" only for club linesmen; the marriage letter is personal. */
class FixLeftoversTests {

    private static MatchOfficials.Crew crew(LocalDateTime day) {
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(day);
        Club a = new Club("Preston North End");
        a.setId(1L);
        Club b = new Club("Aston Villa");
        b.setId(2L);
        return MatchOfficials.of(m, a, b);
    }

    @Test
    void neutralCrewsGetNeutralFlagWordsAndClubCrewsKeepTheClubWords() {
        LocalDateTime y1965 = LocalDateTime.of(1965, 8, 28, 15, 0);
        LocalDateTime y1891 = LocalDateTime.of(1891, 10, 3, 15, 30);
        MatchOfficials.Crew neutral = crew(y1965);
        assertTrue(neutral.neutral());
        Properties en = BundleFragments.builtIn("en_uk");
        MatchFacts.Play play = new MatchFacts.Play(0, 0, 4, 3, 1, 1, null, null, 0, 0,
                List.of(new MatchFacts.Incident(MatchEventType.OFFSIDE_APPEAL, 70, false, null, 3)));
        for (LocalDateTime day : List.of(y1965, y1891)) {
            MatchFacts facts = new MatchFacts("1-2@" + day.toLocalDate(), 1891L, "Preston North End", "Aston Villa", 2,
                    1, List.of(), true, 0, null, 0, 0, false, false, null, 0, day.toLocalDate(), play, null);
            String after = MatchReport.write(facts, null, List.of(), crew(day), en::getProperty).getParagraph();
            assertFalse(after.contains("{") || after.contains("report_voice"), after);
            boolean clubWords = after.contains("their own linesman") || after.contains("Aston Villa linesman");
            assertTrue(day == y1965 ? !clubWords : clubWords, day + ": " + after);
        }
        Commentary c = new Commentary("Preston", "Aston Villa", ref -> "Ross");
        c.linesmen(true);
        c.neutral(true);
        int flag = MatchEvent.appeal(-1, 1, true, 0, false, 0) | MatchEvent.LEAN_DECIDED | MatchEvent.FLAG_LEAN;
        String line = c.line(new MatchEvent(70 * 30L, 70, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 1, -1, 0, 0, flag));
        assertNotNull(line);
        assertFalse(line.contains("club linesman") || line.contains("for his own club"), line);
    }
}
