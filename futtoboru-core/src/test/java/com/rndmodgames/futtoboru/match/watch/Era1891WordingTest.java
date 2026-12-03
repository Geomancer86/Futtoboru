package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.officials.OfficialsText;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * ERA-1891-VIEW: the words follow the officials of the season. Before 1891-92 the report, the feed, the ticker and
 * the labels keep the two club umpires and the referee off the pitch; from 1891-92 they name a referee on the field and
 * two linesmen, and the umpire's partiality is never told (linesmen did not decide).
 */
class Era1891WordingTest {

    private static final LocalDateTime UMPIRE_DAY = LocalDateTime.of(1890, 10, 4, 15, 30);
    private static final LocalDateTime LINESMEN_DAY = LocalDateTime.of(1891, 10, 3, 15, 30);
    private static final String[] SURNAMES = { "Ross", "Mills-Roberts", "Goodall", "Dewhurst" };
    private static final List<String> LANGS = List.of("en_uk", "en_us", "sp_sp", "sp_la");

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static MatchOfficials.Crew crew(LocalDateTime day) {
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(day);
        return MatchOfficials.of(m, club(1, "Preston North End"), club(2, "Aston Villa"));
    }

    private static Properties bundle(String lang) {
        Properties p = new Properties();
        try (InputStream in = Era1891WordingTest.class.getClassLoader()
                .getResourceAsStream("mods/language/BaseBundle_" + lang + ".properties")) {
            assertNotNull(in, lang);
            p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return p;
    }

    private static boolean umpire(String s) {
        String l = s.toLowerCase(Locale.ROOT);
        return l.contains("umpire");
    }

    @Test
    void theCrewKnowsItsEraAndARecordedMatchKeepsIt() {
        assertFalse(crew(UMPIRE_DAY).linesmen());
        assertTrue(crew(LINESMEN_DAY).linesmen());
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(LINESMEN_DAY);
        Club a = club(1, "Preston North End");
        Club b = club(2, "Aston Villa");
        m.setOfficials(MatchOfficials.encode(MatchOfficials.of(m, a, b)));
        assertTrue(MatchOfficials.of(m, a, b).linesmen(), "the recorded names keep the season's officials");
        assertEquals(crew(UMPIRE_DAY).referee(), crew(UMPIRE_DAY).referee(), "the same men every read");
    }

    @Test
    void theLabelsAndTheReportSentenceNameUmpiresBeforeAndLinesmenAfter() {
        Properties en = bundle("en_uk");
        MatchOfficials.Crew old = crew(UMPIRE_DAY);
        MatchOfficials.Crew young = crew(LINESMEN_DAY);
        assertEquals("Preston North End's umpire",
                OfficialLabels.role(old, 1, "Preston North End", "Aston Villa", en::getProperty));
        assertEquals("Aston Villa's linesman",
                OfficialLabels.role(young, 2, "Preston North End", "Aston Villa", en::getProperty));
        assertEquals("Referee", OfficialLabels.role(young, 0, "Preston North End", "Aston Villa", en::getProperty));

        String before = OfficialsText.reportSentence(old, "Preston North End", "Aston Villa", Boolean.TRUE,
                en::getProperty);
        assertTrue(before.contains("umpire"), before);
        for (String lang : LANGS) {
            Properties p = bundle(lang);
            String after = OfficialsText.reportSentence(young, "Preston North End", "Aston Villa", Boolean.FALSE,
                    p::getProperty);
            assertFalse(after.contains("{") || umpire(after), lang + ": " + after);
            assertTrue(after.contains(young.homeUmpire().surname()), lang + ": " + after);
        }
        assertTrue(OfficialsText.reportSentence(young, "Preston North End", "Aston Villa", null, en::getProperty)
                .contains("ran the line"));
    }

    private static MatchFacts facts(LocalDateTime day, MatchFacts.Play play) {
        List<MatchFacts.Goal> goals = List.of(new MatchFacts.Goal(12, true, "Goodall"),
                new MatchFacts.Goal(40, false, "Farmer"), new MatchFacts.Goal(67, true, "Ross"));
        return new MatchFacts("1-2@" + day.toLocalDate(), 1891L, "Preston North End", "Aston Villa", 2, 1, goals,
                true, 0, null, 0, 0, false, false, null, 0, day.toLocalDate(), play, null);
    }

    @Test
    void theRefereesKickOffLineFollowsTheEra() {
        for (String lang : LANGS) {
            Properties p = bundle(lang);
            List<MatchVoices.Line> after = OfficialsText.feed(crew(LINESMEN_DAY), facts(LINESMEN_DAY, null), false,
                    p::getProperty);
            String kickoff = after.get(0).text();
            assertFalse(kickoff.contains("{") || umpire(kickoff), lang + ": " + kickoff);
        }
        String before = OfficialsText.feed(crew(UMPIRE_DAY), facts(UMPIRE_DAY, null), false,
                bundle("en_uk")::getProperty).get(0).text();
        assertTrue(before.contains("umpire"), before);
    }

    @Test
    void theReportTellsTheUmpiresLeanOnlyInTheUmpireEra() {
        Properties en = bundle("en_uk");
        MatchFacts.Play play = new MatchFacts.Play(0, 0, 4, 3, 1, 1, null, null, 0, 0,
                List.of(new MatchFacts.Incident(MatchEventType.FOUL, 30, true, null, 1),
                        new MatchFacts.Incident(MatchEventType.DISPUTED_GOAL, 67, true, null, 1)));
        String before = MatchReport.write(facts(UMPIRE_DAY, play), null, List.of(), crew(UMPIRE_DAY), en::getProperty)
                .getParagraph();
        assertTrue(before.contains("home umpire"), before);
        for (String lang : LANGS) {
            Properties p = bundle(lang);
            String after = MatchReport.write(facts(LINESMEN_DAY, play), null, List.of(), crew(LINESMEN_DAY),
                    p::getProperty).getParagraph();
            assertFalse(after.contains("{") || umpire(after), lang + ": " + after);
            if (lang.startsWith("en")) {
                assertTrue(after.contains("referee"), after);
            }
            // no crew passed: the report reads the era from the match day
            String unnamed = MatchReport.write(facts(LINESMEN_DAY, play), null, List.of(), p::getProperty)
                    .getParagraph();
            assertFalse(umpire(unnamed), lang + ": " + unnamed);
        }
    }

    private static MatchEvent ev(int minute, MatchEventType type, Team side, int actor, int other, int data) {
        return new MatchEvent(minute * 30L, minute, type, side, actor, other, 0, 0, data);
    }

    private static Commentary commentary(MatchOfficials.Crew crew, boolean named) {
        Commentary c = new Commentary("Preston", "Aston Villa", ref -> SURNAMES[ref % SURNAMES.length]);
        if (named) {
            c.officials(crew.referee().surname(), crew.homeUmpire().surname(), crew.awayUmpire().surname());
        }
        c.linesmen(crew.linesmen());
        return c;
    }

    @Test
    void theTickerNamesTheRefereeOnTheFieldFrom1891() {
        MatchOfficials.Crew young = crew(LINESMEN_DAY);
        for (boolean named : new boolean[] { false, true }) {
            Commentary c = commentary(young, named);
            for (int kind = 1; kind <= 7; kind++) {
                for (int minute = 1; minute <= 6; minute++) {
                    String line = c.line(ev(minute + kind * 10, MatchEventType.FOUL, Team.HOME, 2, 3,
                            MatchEvent.appeal(1, 1, false, -1, true, kind)));
                    assertNotNull(line);
                    assertFalse(umpire(line) || line.contains("{"), "foul " + kind + ": " + line);
                }
            }
            for (int minute = 80; minute < 86; minute++) {
                String offside = c.line(ev(minute, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 1, -1,
                        MatchEvent.appeal(1, 1, false, -1, true, 0)));
                assertFalse(umpire(offside) || offside.contains("{"), offside);
                String disputed = c.line(ev(minute, MatchEventType.DISPUTED_GOAL, Team.AWAY, -1, -1,
                        MatchEvent.appeal(1, 1, false, -1, true, 0) | MatchEvent.GOAL_STOOD));
                assertFalse(umpire(disputed) || disputed.contains("{"), disputed);
                assertTrue(disputed.toLowerCase(Locale.ROOT).contains("referee")
                        || named && disputed.contains(young.referee().surname()), disputed);
            }
            // the home umpire's lean decided a free kick: never told in the linesmen era
            String lean = c.line(ev(88, MatchEventType.FOUL, Team.AWAY, 2, 3,
                    MatchEvent.appeal(1, 0, false, -1, true, 3) | MatchEvent.LEAN_DECIDED));
            assertFalse(umpire(lean) || lean.contains("partisan") || lean.contains("favour"), lean);
            assertEquals(null, c.line(ev(89, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 1, -1,
                    MatchEvent.appeal(1, 0, false, -1, false, 0) | MatchEvent.LEAN_DECIDED)),
                    "a refusal the umpire's lean decided is not told");
            String kickoff = c.line(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1));
            assertFalse(umpire(kickoff) || kickoff.contains("from the touchline"), kickoff);
            if (named) {
                assertTrue(kickoff.contains(young.referee().surname()), kickoff);
            }
        }
        // the umpire era keeps its words and the lean
        Commentary old = commentary(crew(UMPIRE_DAY), false);
        String lean = old.line(ev(88, MatchEventType.FOUL, Team.AWAY, 2, 3,
                MatchEvent.appeal(1, 0, false, -1, true, 3) | MatchEvent.LEAN_DECIDED));
        assertTrue(umpire(lean) || lean.contains("'s man"), lean);
    }

    @Test
    void aLinesmansFlagThatDecidedACallIsToldFrom1891() {
        // ENG-LINESMEN: the flag's lean (MatchEvent.FLAG_LEAN) is told in the ticker and the report, never as an umpire's
        int flag = MatchEvent.appeal(-1, 1, true, 0, false, 0) | MatchEvent.LEAN_DECIDED | MatchEvent.FLAG_LEAN;
        for (boolean named : new boolean[] { false, true }) {
            Commentary c = commentary(crew(LINESMEN_DAY), named);
            String refused = c.line(ev(70, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 1, -1, flag));
            assertNotNull(refused, "a refusal the flag decided is told");
            assertTrue(refused.contains("linesman") && !umpire(refused) && !refused.contains("{"), refused);
        }
        for (String lang : LANGS) {
            Properties p = bundle(lang);
            MatchFacts.Play play = new MatchFacts.Play(0, 0, 4, 3, 1, 1, null, null, 0, 0,
                    List.of(new MatchFacts.Incident(MatchEventType.OFFSIDE_APPEAL, 70, false, null, 3)));
            String after = MatchReport.write(facts(LINESMEN_DAY, play), null, List.of(), crew(LINESMEN_DAY),
                    p::getProperty).getParagraph();
            assertFalse(after.contains("{") || umpire(after), lang + ": " + after);
            if (lang.startsWith("en")) {
                assertTrue(after.contains("linesman") && after.contains("Aston Villa"), after);
            }
        }
    }

    @Test
    void theLinesmenEraBaseFallsBackToThePlainSet() {
        Commentary c = commentary(crew(LINESMEN_DAY), true);
        MatchEvent goal = ev(30, MatchEventType.GOAL, Team.HOME, 1, -1, 0);
        assertEquals("watch_cm_goal_", c.base("goal", goal), "no linesmen set: the plain lines");
        assertEquals("watch_cm_foul_3_lm_named_", c.base("foul_3", goal));
        assertEquals("watch_cm_foul_1_lm_", c.base("foul_1", goal));
        Commentary old = commentary(crew(UMPIRE_DAY), true);
        assertEquals("watch_cm_foul_3_named_", old.base("foul_3", goal));
        assertEquals("watch_cm_foul_1_", old.base("foul_1", goal));
    }

    @Test
    void everyNewKeyIsInAllFourBundles() {
        String[] keys = { "official_linesman_of", "report_officials_lm", "report_referee_stood_lm",
                "report_referee_denied_lm", "voices_referee_kickoff_lm_2", "voices_referee_appeal_stood_lm_2",
                "voices_referee_appeal_denied_lm_2", "report_disputed_lm_3", "report_disputed_denied_lm_2",
                "report_voice_crowd_lm_2", "paper_tp_disputed_stood_lm", "paper_tp_disputed_off_lm",
                "watch_cm_kickoff_lm_named_2", "watch_cm_offside_lm_3", "watch_cm_foul_7_lm_2",
                "watch_cm_disputed_ref_off_lm_named_2", "watch_cm_appeal_refused_lm_2", "watch_cm_voice_crowd_lm_2",
                "watch_cm_voice_flag_lm_2", "report_voice_flag_lm_2" };
        for (String lang : LANGS) {
            Properties p = bundle(lang);
            for (String k : keys) {
                String v = p.getProperty(k);
                assertNotNull(v, lang + " " + k);
                assertFalse(umpire(v), lang + " " + k + ": " + v);
            }
        }
    }
}
