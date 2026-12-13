package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.Bench;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-01: the bench size follows {@code rules.substitutesNamed} of the match's era read, and the bench is frozen on
 * the match at kick-off with the eleven. With the shipped data every era names nobody, so the bench stays empty.
 */
class BenchEraTests {

    private static final LocalDateTime BEFORE = LocalDateTime.of(1965, 5, 1, 15, 0);
    private static final LocalDateTime AFTER = LocalDateTime.of(1965, 9, 4, 15, 0);

    @AfterEach
    void restore() {
        EraRules.testLoaded = null;
    }

    private static EraProfile withSubstitutes(int named) throws IOException {
        String base = read("gamedata/core/era/baseline.json");
        String events = read("gamedata/core/era/events.json");
        String extra = "[{\"id\":\"test-sub-01\",\"kind\":\"rule\",\"authority\":\"test\",\"announced\":\"1965-06-01\","
                + "\"effective\":\"1965-08-22\",\"effects\":[{\"param\":\"rules.substitutesNamed\",\"op\":\"set\","
                + "\"value\":" + named + "},{\"param\":\"rules.maxSubstitutes\",\"op\":\"set\",\"value\":" + named
                + "},{\"param\":\"rules.substituteReason\",\"op\":\"set\",\"value\":\"INJURY\"}],"
                + "\"message\":{\"key\":\"era.test-sub-01\"}}]";
        return EraProfile.parse(base, List.of(events, extra));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = BenchEraTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static Match match(long id, LocalDateTime when) {
        Match m = new Match();
        m.setId(id);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(when);
        return m;
    }

    /** Fourteen men: a keeper, ten outfield men, then a reserve keeper and two reserves. */
    private static Club squad() {
        Club club = new Club("Bench Test");
        club.setId(1L);
        Position[] positions = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.GOALKEEPER,
                Position.FULL_BACK, Position.CENTRE_FORWARD };
        for (int i = 0; i < positions.length; i++) {
            Person person = new Person();
            person.setId(100L + i);
            person.setName("P" + i);
            person.setLastname("Bench");
            Player p = new Player();
            p.setId(100L + i);
            p.setPerson(person);
            p.setPosition(positions[i]);
            Float r = i < 11 ? 12f : 9f;
            p.setShotStopping(r); p.setAreaControl(r); p.setHandToHand(r); p.setRushingOut(r); p.setPunching(r);
            p.setAreaPositioning(r); p.setTackling(r); p.setMarking(r); p.setHeading(r); p.setStrength(r);
            p.setPositioning(r); p.setKicking(r); p.setPassing(r); p.setTeamwork(r); p.setEndurance(r);
            p.setStamina(r); p.setDribbling(r); p.setSpeed(r); p.setAcceleration(r); p.setTrickShots(r);
            p.setOneTwos(r); p.setLongShots(r); p.setDexterity(r); p.setLeadership(r); p.setDetermination(r);
            club.getPlayers().add(p);
        }
        return club;
    }

    @Test
    void theShippedErasNameOneFrom1965() {
        // ER65-03: nobody before the Football League's 1965-66 substitute, one from it
        for (int year : new int[] { 1888, 1920, 1964 }) {
            assertEquals(0, Bench.size(match(1, LocalDateTime.of(year, 10, 1, 15, 0)), null), "" + year);
        }
        for (int year : new int[] { 1965, 1966 }) {
            // POL-01: the League's rule; a friendly (no competition, as match() builds) takes the era default of none
            assertEquals(1, com.rndmodgames.futtoboru.engine.era.PostwarRules.substitutesNamed(EraRules.at(
                    java.time.LocalDate.of(year, 10, 1), "football-league")), "" + year);
            assertEquals(0, Bench.size(match(1, LocalDateTime.of(year, 10, 1, 15, 0)), null), "friendly " + year);
        }
    }

    @Test
    void theBenchSizeFollowsTheEraParameter() throws IOException {
        EraRules.testLoaded = withSubstitutes(1);
        assertEquals(0, Bench.size(match(1, BEFORE), null), "not before the event");
        assertEquals(1, Bench.size(match(1, AFTER), null), "one named from its date");
        EraRules.testLoaded = withSubstitutes(2);
        assertEquals(2, Bench.size(match(1, AFTER), null));
    }

    @Test
    void theBenchIsFrozenAtKickOff() throws IOException {
        EraRules.testLoaded = withSubstitutes(1);
        Club club = squad();
        Match m = match(7, AFTER);
        TeamSheet frozen = TeamSheets.kickOff(m, club, true, null, null);
        assertSame(frozen, m.getHomeSheet());
        assertEquals(1, frozen.benchCount(), "one man named");
        Long sub = frozen.getBench().get(0);
        assertTrue(!frozen.isSelected(sub) && TeamSheets.isAvailable(TeamSheets.squadById(club).get(sub)),
                "a fit man outside the eleven");

        EraRules.testLoaded = withSubstitutes(2); // the rule changes after kick-off
        club.getTeamSheet().setBench(List.of());
        assertSame(frozen, TeamSheets.kickOff(m, club, true, null, null), "the frozen sheet is kept");
        assertEquals(List.of(sub), m.getHomeSheet().getBench(), "and its bench with it");

        // SUB-02: an AI club names its bench by the 6.4 rule at kick-off, not the stale bench of its last sheet
        Club ai = squad();
        TeamSheet standing = TeamSheets.standing(ai);
        standing.setBench(List.of(113L));
        TeamSheet aiFrozen = TeamSheets.kickOff(match(9, AFTER), ai, true, null, null);
        assertEquals(Bench.pick(aiFrozen, ai, 2, PostwarRules.SubstituteReason.INJURY), aiFrozen.getBench(),
                "the AI pick: utility men first, the reserve keeper last");
        // the 1965 AI shape is 4-2-4: the spare full-back (112) starts, the inside-left (109) is the utility reserve
        assertEquals(List.of(109L, 113L), aiFrozen.getBench());

        EraRules.testLoaded = null;
        Match old = match(8, BEFORE);
        assertTrue(TeamSheets.kickOff(old, club, true, null, null).getBench().isEmpty(), "no bench before 1965");
    }
}
