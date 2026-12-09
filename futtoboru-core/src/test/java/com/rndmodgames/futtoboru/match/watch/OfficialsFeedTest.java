package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.officials.MatchOfficials;
import com.rndmodgames.futtoboru.engine.report.MatchVoices.Voice;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECS-REF-NAMES: the watched match's feed and labels name the fixture's officials (REF-01): the reporter at the
 * kick-off that opens a half, at an offside, a disputed goal, a foul and a sending off; the referee's voice once at the
 * kick-off; the labels over the men. The same fixture always gives the same names; without officials the lines stay
 * as they were.
 */
class OfficialsFeedTest {

    private static final String[] SURNAMES = { "Ross", "Mills-Roberts", "Goodall", "Dewhurst" };

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static MatchOfficials.Crew crew() {
        Club home = club(1, "Preston North End");
        Club away = club(2, "Aston Villa");
        Match m = new Match();
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(LocalDateTime.of(1888, 10, 6, 15, 30));
        return MatchOfficials.of(m, home, away);
    }

    private static Commentary commentary(MatchOfficials.Crew crew) {
        Commentary c = new Commentary("Preston", "Aston Villa", ref -> SURNAMES[ref % SURNAMES.length]);
        if (crew != null) {
            c.officials(crew.referee().surname(), crew.homeUmpire().surname(), crew.awayUmpire().surname());
        }
        return c;
    }

    private static String label(String surname) {
        return LanguageModLoader.getValue("watch_official_label").replace("{0}", surname);
    }

    private static MatchEvent ev(int minute, MatchEventType type, Team side, int actor, int other, int data) {
        return new MatchEvent(minute * 30L, minute, type, side, actor, other, 0, 0, data);
    }

    @Test
    void theReporterNamesTheRefereeAtTheKickOffAndInTheLawLines() {
        MatchOfficials.Crew crew = crew();
        String ref = crew.referee().surname();
        String home = crew.homeUmpire().surname();
        String away = crew.awayUmpire().surname();
        Commentary c = commentary(crew);
        String kickoff = c.line(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1));
        assertTrue(kickoff.contains(ref) && kickoff.contains("Preston"), kickoff);
        String second = c.line(ev(46, MatchEventType.KICK_OFF, Team.AWAY, -1, -1, 1));
        assertTrue(second.contains(ref), second);
        String restart = c.line(ev(20, MatchEventType.KICK_OFF, Team.AWAY, -1, -1, 0));
        assertFalse(restart.contains(ref), "a restart after a goal opens no half: " + restart);

        // offside: Preston appealed, so Preston's umpire raised the flag
        String offside = c.line(ev(30, MatchEventType.OFFSIDE_APPEAL, Team.HOME, 1, -1,
                MatchEvent.appeal(1, 1, false, -1, true, 0)));
        assertTrue(offside.contains(home) && offside.contains("Mills-Roberts"), offside);
        // the referee settles a disputed goal: both umpires and the referee named
        String disputed = c.line(ev(31, MatchEventType.DISPUTED_GOAL, Team.AWAY, -1, -1,
                MatchEvent.appeal(1, 0, true, 0, false, 0)));
        assertTrue(disputed.contains(ref), disputed);
        String agreed = c.line(ev(32, MatchEventType.DISPUTED_GOAL, Team.AWAY, -1, -1,
                MatchEvent.appeal(1, 1, false, -1, true, 0) | MatchEvent.GOAL_STOOD));
        assertTrue(agreed.contains(home) && agreed.contains(away), agreed);
        // a hand ball by a Preston man: Villa's umpire appeals
        String hands = c.line(ev(33, MatchEventType.FOUL, Team.HOME, 0, 1, MatchEvent.appeal(1, 1, false, -1, true, 4)));
        assertTrue(hands.contains(away) && hands.contains("Ross"), hands);
        String off = c.line(ev(70, MatchEventType.SENDING_OFF, Team.HOME, 0, -1, 0));
        assertTrue(off.contains(ref) && off.contains("Ross"), off);
        for (String line : List.of(kickoff, second, offside, disputed, agreed, hands, off)) {
            assertFalse(line.contains("{"), "every placeholder filled: " + line);
        }
    }

    /** REF-01: when the home umpire's lean decided an appeal, the feed names him instead of "the home umpire" */
    @Test
    void theLeanNamesTheHomeUmpire() {
        MatchOfficials.Crew crew = crew();
        String home = crew.homeUmpire().surname();
        for (int minute = 30; minute < 36; minute++) { // every variant: each names him
            MatchEvent lean = ev(minute, MatchEventType.OFFSIDE_APPEAL, Team.AWAY, 1, -1,
                    MatchEvent.appeal(0, 1, false, -1, false, 0) | MatchEvent.LEAN_DECIDED);
            String line = commentary(crew).line(lean);
            assertTrue(line.contains("Mr " + home), line);
            assertFalse(line.contains("{"), line);
            String plain = commentary(null).line(lean);
            assertFalse(plain.contains(home), plain);
        }
    }

    @Test
    void theSameFixtureReadsTheSameAndNoOfficialsKeepsTheOldLines() {
        MatchOfficials.Crew a = crew();
        MatchOfficials.Crew b = crew();
        assertEquals(a, b, "the same fixture has the same men");
        MatchEvent kickoff = ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1);
        assertEquals(commentary(a).line(kickoff), commentary(b).line(kickoff));
        String plain = commentary(null).line(kickoff);
        assertFalse(plain.contains(a.referee().surname()), plain);
        assertFalse(plain.contains("{"), plain);
    }

    @Test
    void theRefereesVoiceIntroducesTheCrewOnceAtTheKickOff() {
        MatchOfficials.Crew crew = crew();
        MatchEventLog log = new MatchEventLog(30, 45, 0, 0);
        LiveVoices voices = new LiveVoices("match:ref", Team.HOME, null, "Preston North End",
                ref -> SURNAMES[ref % SURNAMES.length], log::minuteOf, LanguageModLoader::getValue);
        voices.officials(crew, "Aston Villa");
        List<LiveVoices.Line> said = voices.event(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1));
        LiveVoices.Line line = said.stream().filter(l -> l.voice() == Voice.REFEREE).findFirst().orElse(null);
        assertNotNull(line, "the referee speaks at the kick-off: " + said);
        assertTrue(line.text().contains(crew.referee().surname()), line.text());
        assertTrue(line.text().contains(crew.homeUmpire().surname()) && line.text().contains("Aston Villa"),
                line.text());
        assertFalse(line.text().contains("{"), line.text());
        assertTrue(voices.event(ev(46, MatchEventType.KICK_OFF, Team.AWAY, -1, -1, 1)).stream()
                .noneMatch(l -> l.voice() == Voice.REFEREE), "once a match");
        LiveVoices silent = new LiveVoices("match:ref", Team.HOME, null, "Preston North End",
                ref -> SURNAMES[ref % SURNAMES.length], log::minuteOf, LanguageModLoader::getValue);
        assertTrue(silent.event(ev(1, MatchEventType.KICK_OFF, Team.HOME, -1, -1, 1)).stream()
                .noneMatch(l -> l.voice() == Voice.REFEREE), "no officials, no referee's line");
    }

    @Test
    void theLabelsNameTheCrewInTheViewersOrder() {
        MatchOfficials.Crew crew = crew();
        assertEquals(label(crew.referee().surname()), OfficialLabels.name(crew, 0, LanguageModLoader::getValue));
        assertEquals(label(crew.homeUmpire().surname()), OfficialLabels.name(crew, 1, LanguageModLoader::getValue));
        assertEquals(label(crew.awayUmpire().surname()), OfficialLabels.name(crew, 2, LanguageModLoader::getValue));
        assertEquals(LanguageModLoader.getValue("official_referee"),
                OfficialLabels.role(crew, 0, "Preston", "Aston Villa", LanguageModLoader::getValue));
        assertTrue(OfficialLabels.role(crew, 2, "Preston", "Aston Villa", LanguageModLoader::getValue)
                .contains("Aston Villa"));
        assertEquals(null, OfficialLabels.name(null, 0, LanguageModLoader::getValue));
        assertEquals(OfficialLabels.name(crew(), 1, LanguageModLoader::getValue),
                OfficialLabels.name(crew(), 1, LanguageModLoader::getValue), "same fixture, same names");
    }
}
