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
import java.util.List;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.report.MatchFacts;
import com.rndmodgames.futtoboru.engine.report.MatchReport;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * REF-01: a played match records its officials' names, so a later committee change never renames the men who stood;
 * a match without the record (an older save) works them out from the fixture; the report's line on the home umpire's
 * lean names him.
 */
class OfficialsRecordedTest {

    private static final LocalDateTime DAY = LocalDateTime.of(1888, 10, 6, 15, 30);

    private static Club club(long id, String name) {
        Club c = new Club(name);
        c.setId(id);
        return c;
    }

    private static Match match(Club home, Club away) {
        Match m = new Match();
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(DAY);
        return m;
    }

    private static void committee(Club c, String first, String last) {
        CommitteeMember m = new CommitteeMember();
        m.setName(first);
        m.setLastname(last);
        m.setRole(CommitteeMember.MEMBER);
        ClubCommittee committee = new ClubCommittee();
        committee.getMembers().add(m);
        c.setCommittee(committee);
    }

    @Test
    void theNamesRoundTripAndTheSameFixtureEncodesTheSame() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        committee(a, "Robert", "Holmes");
        MatchOfficials.Crew crew = MatchOfficials.of(match(a, b), a, b);
        String recorded = MatchOfficials.encode(crew);
        assertEquals(recorded, MatchOfficials.encode(MatchOfficials.of(match(a, b), a, b)), "deterministic per match");
        String[] names = MatchOfficials.decode(recorded);
        assertNotNull(names);
        assertEquals(crew.referee().name(), names[0]);
        assertEquals(crew.referee().town(), names[1]);
        assertEquals("R. Holmes", names[2]);
        assertEquals(crew.awayUmpire().name(), names[3]);
        assertNull(MatchOfficials.decode(null));
        assertNull(MatchOfficials.decode("garbage"));
        assertNull(MatchOfficials.decode("O1|only|three"));
    }

    @Test
    void aRecordedMatchKeepsItsMenAfterTheCommitteeChanges() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        committee(a, "Robert", "Holmes");
        Match m = match(a, b);
        MatchOfficials.Crew atTheWhistle = MatchOfficials.of(m, a, b);
        m.setOfficials(MatchOfficials.encode(atTheWhistle));
        assertEquals(atTheWhistle, MatchOfficials.of(m, a, b), "the record matches: the same men, ids and traits");

        committee(a, "John", "Smithson"); // Holmes leaves the committee
        Match unrecorded = match(a, b);
        assertEquals("J. Smithson", MatchOfficials.of(unrecorded, a, b).homeUmpire().name(),
                "an older save works the umpire out from today's committee");
        MatchOfficials.Crew later = MatchOfficials.of(m, a, b);
        assertEquals("R. Holmes", later.homeUmpire().name(), "the recorded match keeps the man who stood");
        assertEquals(1L, later.homeUmpire().clubId());
        assertNotEquals(MatchOfficials.of(unrecorded, a, b).homeUmpire().id(), later.homeUmpire().id());
        assertEquals(atTheWhistle.referee(), later.referee());
    }

    @Test
    void aCorruptRecordFallsBackToTheFixture() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        Match m = match(a, b);
        MatchOfficials.Crew derived = MatchOfficials.of(m, a, b);
        m.setOfficials("O9|nonsense");
        assertEquals(derived, MatchOfficials.of(m, a, b));
    }

    @Test
    void theReportsLeanLineNamesTheHomeUmpire() {
        Club a = club(1, "Preston North End");
        Club b = club(2, "Everton");
        committee(a, "Robert", "Holmes");
        MatchOfficials.Crew crew = MatchOfficials.of(match(a, b), a, b);
        Properties en = bundle("en_uk");
        MatchFacts.Play play = new MatchFacts.Play(0, 0, 4, 3, 1, 1, null, null, 0, 0,
                List.of(new MatchFacts.Incident(MatchEventType.FOUL, 30, true, null, 1)));
        MatchFacts facts = facts(play);
        String named = MatchReport.write(facts, null, List.of(), crew, en::getProperty).getParagraph();
        assertTrue(named.contains("Mr Holmes, the home umpire"), named);
        assertFalse(named.contains("{"), named);
        String unnamed = MatchReport.write(facts, null, List.of(), en::getProperty).getParagraph();
        assertTrue(unnamed.contains("home umpire") && !unnamed.contains("Holmes"), unnamed);
        assertEquals(named.replace("Mr Holmes, the home umpire, was thought", "The home umpire was thought")
                .replace("held Mr Holmes, the home umpire, to blame", "held the home umpire to blame"), unnamed,
                "only the umpire's name changes: the rest of the report reads as before");
        for (String lang : List.of("en_us", "sp_sp", "sp_la")) {
            String r = MatchReport.write(facts, null, List.of(), crew, bundle(lang)::getProperty).getParagraph();
            assertTrue(r.contains("Holmes") && !r.contains("{"), lang + ": " + r);
        }
    }

    @Test
    void everyNewKeyIsInAllFourBundles() {
        for (String lang : List.of("en_uk", "en_us", "sp_sp", "sp_la")) {
            Properties p = bundle(lang);
            for (int i = 1; i <= 2; i++) {
                assertNotNull(p.getProperty("report_voice_lean_named_" + i), lang);
            }
            for (int i = 1; i <= 3; i++) {
                assertNotNull(p.getProperty("watch_cm_voice_lean_named_" + i), lang);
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
        try (InputStream in = OfficialsRecordedTest.class.getClassLoader()
                .getResourceAsStream("mods/language/BaseBundle_" + lang + ".properties")) {
            assertNotNull(in, lang);
            p.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return p;
    }
}
