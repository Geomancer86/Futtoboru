package com.rndmodgames.futtoboru.engine.officials;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchVoices;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * REF-01: the officials of a fixture are a pure function of it (the same men every read, AI fixtures alike); a club's
 * umpire is a committee man when it has one, else from the pool; the secretary's view of a man's eye narrows with
 * each match he stood at; the texts name them and read in every language.
 */
class MatchOfficialsTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 6, 15, 30);

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static Match match(Club home, Club away, LocalDateTime when) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(when);
        return m;
    }

    private static CommitteeMember man(String first, String last, String role) {
        CommitteeMember m = new CommitteeMember();
        m.setName(first);
        m.setLastname(last);
        m.setRole(role);
        return m;
    }

    @Test
    void theGamesPoolLoadsFromTheClasspath() {
        OfficialsPool pool = OfficialsPool.standard();
        assertTrue(pool.referees().size() >= 20, "referees: " + pool.referees().size());
        assertTrue(pool.umpires().size() >= 10, "umpires: " + pool.umpires().size());
        Set<String> ids = new HashSet<>();
        for (Official o : pool.referees()) {
            assertNotNull(o.town(), o.id() + " has a town");
            assertTrue(ids.add(o.id()), "unique id " + o.id());
        }
        for (Official o : pool.umpires()) {
            assertTrue(ids.add(o.id()), "unique id " + o.id());
        }
    }

    @Test
    void theSameFixtureAlwaysHasTheSameMenAndTheRefereesVary() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        MatchOfficials.Crew first = MatchOfficials.of(match(a, b, DAY), a, b);
        MatchOfficials.Crew again = MatchOfficials.of(match(a, b, DAY), a, b);
        assertEquals(first, again, "a pure function of the fixture");
        Match withId = match(a, b, DAY);
        withId.setId(99L);
        assertEquals(first, MatchOfficials.of(withId, a, b), "the match id does not change the men");
        assertNotEquals(first.homeUmpire().id(), first.awayUmpire().id(), "two different umpires");
        assertEquals(1L, first.homeUmpire().clubId());
        assertEquals(2L, first.awayUmpire().clubId());
        assertNull(first.referee().clubId(), "the referee stands for no club");

        Set<String> referees = new HashSet<>();
        for (int week = 0; week < 20; week++) {
            referees.add(MatchOfficials.of(match(a, b, DAY.plusWeeks(week)), a, b).referee().id());
        }
        assertTrue(referees.size() >= 5, "a season sees many referees: " + referees);
        // a club keeps its umpire for the season
        assertEquals(first.homeUmpire(), MatchOfficials.of(match(a, b, DAY.plusWeeks(5)), a, b).homeUmpire());
    }

    @Test
    void aClubNamesACommitteeManElseOneFromThePool() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        ClubCommittee committee = new ClubCommittee();
        committee.getMembers().add(man("William", "Sudell", CommitteeMember.PRESIDENT));
        committee.getMembers().add(man("Thomas", "Charnley", CommitteeMember.TREASURER));
        committee.getMembers().add(man("Robert", "Holmes", CommitteeMember.MEMBER));
        a.setCommittee(committee);
        MatchOfficials.Crew crew = MatchOfficials.of(match(a, b, DAY), a, b);
        Official own = crew.homeUmpire();
        assertTrue(own.fromClub(), "a committee man stands for his club");
        assertEquals("R. Holmes", own.name(), "never the president or the treasurer");
        assertTrue(own.strictness() >= 25 && own.strictness() <= 85, "placeholder trait " + own.strictness());
        assertFalse(crew.awayUmpire().fromClub(), "no committee: one from the pool");
        assertTrue(OfficialsPool.standard().umpires().stream().anyMatch(o -> o.id().equals(crew.awayUmpire().id())));
        // AI fixtures use the same function: the same club's umpire at another ground
        Club c = club(3, "Accrington");
        assertEquals(own.id(), MatchOfficials.of(match(c, a, DAY.plusWeeks(1)), c, a).awayUmpire().id());
    }

    /** REV65-06: 1888 keeps the club's committee man tagged; 1965 the linesmen are neutral pool men, no tag. */
    @Test
    void linesmenAreNeutralAfterTheDatedSwitch() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        ClubCommittee committee = new ClubCommittee();
        committee.getMembers().add(man("Robert", "Holmes", CommitteeMember.MEMBER));
        a.setCommittee(committee);
        assertTrue(MatchOfficials.of(match(a, b, DAY), a, b).homeUmpire().fromClub(), "1888: a committee man");
        LocalDateTime saturday1965 = LocalDateTime.of(1965, 8, 28, 15, 0);
        MatchOfficials.Crew crew = MatchOfficials.of(match(a, b, saturday1965), a, b);
        assertFalse(crew.homeUmpire().fromClub(), "1965: no club tag");
        assertFalse(crew.awayUmpire().fromClub(), "1965: no club tag");
        assertNotEquals(crew.homeUmpire().id(), crew.awayUmpire().id());
        assertTrue(OfficialsPool.standard().umpires().stream().anyMatch(o -> o.id().equals(crew.homeUmpire().id())));
        assertEquals(crew.homeUmpire().id(), MatchOfficials.of(match(a, b, saturday1965), a, b).homeUmpire().id());
    }

    @Test
    void theEyeNarrowsWithEachMatchHeStoodAtAndHisOwnUmpireIsExact() {
        Official o = new Official("ref-x", "J. Test", "Bolton", 70, 70, null, false);
        double last = Double.MAX_VALUE;
        for (int seen = 0; seen <= 4; seen++) {
            Perception.Range r = MatchOfficials.eyeView(o, seen, false);
            double width = r.hi() - r.lo();
            assertTrue(width < last, seen + " matches: " + width + " after " + last);
            last = width;
        }
        PerceptionStars.Rating unseen = MatchOfficials.stars(MatchOfficials.eyeView(o, 0, false));
        PerceptionStars.Rating known = MatchOfficials.stars(MatchOfficials.eyeView(o, 10, false));
        assertFalse(unseen.exact(), "by hearsay the stars are in doubt");
        assertTrue(known.exact(), "after ten matches he is known");
        assertTrue(unseen.hi() - unseen.lo() > known.hi() - known.lo());
        assertTrue(MatchOfficials.stars(MatchOfficials.eyeView(o, 0, true)).exact(), "his own man: exact");
        assertEquals("official_manner_4", MatchOfficials.mannerKey(o));
        assertEquals("official_eye_4", MatchOfficials.eyeKey(MatchOfficials.eyeView(o, 0, false)));
    }

    @Test
    void exposureCountsThePlayedMatchesEachManStoodAt() {
        SaveGame game = new SaveGame();
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        game.getAllClubs().add(a);
        game.getAllClubs().add(b);
        Match m1 = match(a, b, DAY);
        Match m2 = match(b, a, DAY.plusWeeks(3));
        a.getPlayedMatches().add(m1);
        a.getPlayedMatches().add(m2);
        Map<String, Integer> seen = MatchOfficials.exposure(game, a);
        MatchOfficials.Crew c1 = MatchOfficials.of(game, m1);
        assertEquals(2, seen.get(c1.homeUmpire().id()), "our umpire stood at both");
        int refs = seen.get(c1.referee().id());
        assertTrue(refs >= 1, "the first referee counted");
        Perception.Range viewed = MatchOfficials.eyeView(c1.referee(), a, seen);
        Perception.Range fresh = MatchOfficials.eyeView(c1.referee(), a, Map.of());
        assertTrue(viewed.hi() - viewed.lo() < fresh.hi() - fresh.lo(), "a man seen is known better");
        assertTrue(MatchOfficials.stars(MatchOfficials.eyeView(c1.homeUmpire(), a, Map.of())).exact(),
                "our own umpire is known exactly");
    }

    @Test
    void theFeedNamesTheRefereeAtKickOffAndAtTheAppeal() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        MatchOfficials.Crew crew = MatchOfficials.of(match(a, b, DAY), a, b);
        MatchFacts instant = facts(null);
        List<MatchVoices.Line> lines = OfficialsText.feed(crew, instant, true, key -> key + ":{0}:{1}:{2}:{3}");
        assertEquals(2, lines.size());
        assertEquals(0, lines.get(0).minute());
        assertEquals(MatchVoices.Voice.REFEREE, lines.get(0).voice());
        assertTrue(lines.get(0).text().contains(crew.referee().surname()));
        MatchVoices.Line appeal = lines.get(1);
        assertEquals(12, appeal.minute(), "the winners' first goal is the one appealed");
        assertEquals(MatchVoices.Side.HOME, appeal.side());
        assertTrue(appeal.text().startsWith("voices_referee_appeal_stood_"), appeal.text());
        assertTrue(appeal.text().contains(crew.awayUmpire().surname()), "the losers' umpire appeals");
        assertEquals(1, OfficialsText.feed(crew, instant, false, key -> key).size(), "no appeal told: none");

        MatchFacts.Play play = new MatchFacts.Play(0, 0, 1, 1, 0, 0, null, null, 0, 0,
                List.of(new MatchFacts.Incident(MatchEventType.DISPUTED_GOAL, 33, false, null, 0)));
        List<MatchVoices.Line> ecs = OfficialsText.feed(crew, facts(play), false, key -> key);
        assertEquals(33, ecs.get(1).minute());
        assertTrue(ecs.get(1).text().startsWith("voices_referee_appeal_denied_"));
        assertEquals(Boolean.FALSE, OfficialsText.ruling(facts(play), true));
        assertEquals(Boolean.TRUE, OfficialsText.ruling(instant, true));
        assertNull(OfficialsText.ruling(instant, false));

        List<MatchVoices.Line> voices = List.of(
                new MatchVoices.Line(0, MatchVoices.Voice.REPORTER, MatchVoices.Side.NONE, "weather"),
                new MatchVoices.Line(12, MatchVoices.Voice.REPORTER, MatchVoices.Side.HOME, "goal"),
                new MatchVoices.Line(45, MatchVoices.Voice.REPORTER, MatchVoices.Side.NONE, "half"));
        List<MatchVoices.Line> merged = OfficialsText.merge(voices, lines);
        assertEquals(List.of("weather", lines.get(0).text(), "goal", appeal.text(), "half"),
                merged.stream().map(MatchVoices.Line::text).toList(), "after the lines of its minute");
    }

    @Test
    void theReportSentenceNamesTheOfficialsAndTheRuling() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        MatchOfficials.Crew crew = MatchOfficials.of(match(a, b, DAY), a, b);
        Properties en = bundle("en_uk");
        String s = OfficialsText.reportSentence(crew, a.getName(), b.getName(), Boolean.TRUE, en::getProperty);
        assertTrue(s.contains("Mr " + crew.referee().name()), s);
        assertTrue(s.contains(crew.referee().town()), s);
        assertTrue(s.contains(crew.homeUmpire().name()) && s.contains(crew.awayUmpire().name()), s);
        assertTrue(s.contains("let the goal stand"), s);
        assertFalse(OfficialsText.reportSentence(crew, "A", "B", null, en::getProperty).contains("appeal"));
        Official firm = new Official("ref-x", "J. Test", "Bolton", 70, 70, null, false);
        assertEquals("Firm, misses little",
                OfficialsText.verdict(firm, MatchOfficials.eyeView(firm, 5, false), en::getProperty));
    }

    @Test
    void everyKeyIsInAllFourBundles() {
        for (String lang : List.of("en_uk", "en_us", "sp_sp", "sp_la")) {
            Properties p = bundle(lang);
            for (String key : OfficialsText.keys()) {
                assertNotNull(p.getProperty(key), lang + " lacks " + key);
            }
            for (String key : MatchVoices.keys()) {
                if (key.contains("referee")) {
                    assertNotNull(p.getProperty(key), lang + " lacks " + key);
                }
            }
        }
    }

    private static MatchFacts facts(MatchFacts.Play play) {
        List<MatchFacts.Goal> goals = List.of(new MatchFacts.Goal(12, true, "Goodall"),
                new MatchFacts.Goal(40, false, "Farmer"), new MatchFacts.Goal(67, true, "Ross"));
        return new MatchFacts("1-2@1888-10-06", 1888L, "Preston North End", "Everton", 2, 1, goals, true, 0, null, 0,
                0, false, false, null, 0, DAY.toLocalDate(), play, null);
    }

    private static Properties bundle(String lang) {
        Properties p = new Properties();
        try (InputStream in = MatchOfficialsTest.class.getClassLoader()
                .getResourceAsStream("mods/language/BaseBundle_" + lang + ".properties")) {
            assertNotNull(in, lang);
            p.load(in);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return p;
    }
}
