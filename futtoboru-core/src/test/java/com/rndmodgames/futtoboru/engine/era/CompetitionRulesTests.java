package com.rndmodgames.futtoboru.engine.era;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionKind;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes;
import com.rndmodgames.futtoboru.engine.team.Bench;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * CONT-12 (D76 Q5): match rules read from the competition. A 1965-66 European Cup or Cup Winners' Cup tie allows no
 * substitute (the continental file's `rules` block), in the instant result's rule, the ECS laws and the AI's bench,
 * and says why; a domestic League match of the same season keeps its injury substitute.
 */
class CompetitionRulesTests {

    private static final LocalDate TIE_DAY = LocalDate.of(1965, 10, 20);
    private static final long EC = 50L;
    private static final long CWC = 51L;
    private static final long LEAGUE = 52L;

    @AfterEach
    void restore() {
        EraRules.testLoaded = null;
    }

    @Test
    void aUefaTieIn1965AllowsNoSubstituteAndTheLeagueKeepsItsInjurySubstitute() {
        for (String cup : new String[] { "european-cup", "cup-winners-cup" }) {
            EraProfile.Resolved r = EraRules.at(TIE_DAY, null, cup);
            assertFalse(PostwarRules.substitutesAllowed(r), cup);
            assertEquals(0, PostwarRules.substitutesNamed(r), cup);
            assertTrue(r.appliedEvents().stream().anyMatch(id -> id.startsWith("competition:" + cup)),
                    cup + ": the competition's block is applied " + r.appliedEvents());
            // the club's country passed in does not bring its league's rule into the tie
            assertFalse(PostwarRules.substitutesAllowed(EraRules.at(TIE_DAY, "england", cup)), cup + " england");
            assertEquals(InstantSubstitutes.Rule.NONE, InstantSubstitutes.rule(TIE_DAY, cup), cup + ": instant");
            assertFalse(RulesProfile.fromEra(r, 1965).substitutesAllowed(), cup + ": ECS laws");
        }
        EraProfile.Resolved league = EraRules.at(TIE_DAY, null, "football-league");
        assertEquals(SubstituteReason.INJURY, PostwarRules.substituteReason(league));
        assertEquals(1, PostwarRules.maxSubstitutes(league));
        assertTrue(InstantSubstitutes.rule(TIE_DAY, "football-league").allows(), "instant: the League's injury sub");
        assertTrue(RulesProfile.fromEra(league, 1965).substitutesAllowed(), "ECS: the League's injury sub");
        assertTrue(league.appliedEvents().stream().noneMatch(id -> id.startsWith("competition:")),
                "a domestic read is untouched");
    }

    @Test
    void theCompetitionsBlockHoldsOverAGlobalEvent() throws IOException {
        // a made-up unscoped law allowing any substitute from September 1965 reaches the League, not the UEFA cups
        EraRules.testLoaded = EraProfile.parse(read("gamedata/core/era/baseline.json"),
                List.of(read("gamedata/core/era/events.json"), "[{\"id\":\"test-cont12\",\"kind\":\"rule\","
                        + "\"authority\":\"test\",\"announced\":\"1965-09-01\",\"effective\":\"1965-09-01\","
                        + "\"effects\":[{\"param\":\"rules.maxSubstitutes\",\"op\":\"set\",\"value\":2},"
                        + "{\"param\":\"rules.substitutesNamed\",\"op\":\"set\",\"value\":2},"
                        + "{\"param\":\"rules.substituteReason\",\"op\":\"set\",\"value\":\"ANY\"}],"
                        + "\"message\":{\"key\":\"era.test-cont12\"}}]"));
        assertEquals(SubstituteReason.ANY,
                PostwarRules.substituteReason(EraRules.at(TIE_DAY, null, "football-league")));
        assertEquals(SubstituteReason.NONE, PostwarRules.substituteReason(EraRules.at(TIE_DAY, null, "european-cup")));
    }

    @Test
    void theBlockInForceFollowsTheCompetitionsSeason() {
        assertNotNull(CompetitionRules.block("european-cup", TIE_DAY));
        assertNotNull(CompetitionRules.block("european-cup", LocalDate.of(1966, 5, 11)), "the 1966 final");
        assertNull(CompetitionRules.block("european-cup", LocalDate.of(1955, 6, 1)), "before its first season");
        assertNull(CompetitionRules.block("football-league", TIE_DAY), "a domestic competition has none");
        assertNull(CompetitionRules.block(null, TIE_DAY));
        assertNull(CompetitionRules.substituteWhy("football-league", TIE_DAY));
        String why = CompetitionRules.substituteWhy("european-cup", TIE_DAY);
        assertNotNull(why);
        assertTrue(why.contains("European Champion Clubs' Cup"), why);
        assertFalse(why.contains("cont12_"), "the key is in the bundle: " + why);
    }

    @Test
    void theBenchTheWhyAndTheAiFollowTheTiesCompetition() {
        SaveGame game = new SaveGame();
        game.getAllCups().add(competition(EC, "european-cup", true));
        game.getAllCups().add(competition(CWC, "cup-winners-cup", true));
        game.getAllLeagues().add(competition(LEAGUE, "football-league", false));

        Match tie = match(1L, EC);
        assertEquals(0, Bench.size(tie, game), "no bench named in a European tie");
        assertEquals(SubstituteReason.NONE, Bench.reason(tie, game));
        String why = Bench.competitionWhy(tie, game);
        assertNotNull(why, "the team sheet and the watch screen say why");
        assertTrue(Bench.competitionWhy(match(2L, CWC), game).contains("Cup Winners' Cup"));

        Match league = match(3L, LEAGUE);
        assertEquals(1, Bench.size(league, game), "the League names its injury substitute");
        assertEquals(SubstituteReason.INJURY, Bench.reason(league, game));
        assertNull(Bench.competitionWhy(league, game), "no competition why at home");

        // the AI names no bench for the tie and its one man for the League match (D31)
        Club ai = squad(1L);
        TeamSheet aiTie = TeamSheets.kickOff(tie, ai, true, game, null);
        assertTrue(aiTie.getBench().isEmpty(), "the AI respects the competition's rule");
        Club ai2 = squad(1L);
        TeamSheet aiLeague = TeamSheets.kickOff(league, ai2, true, game, null);
        assertEquals(1, aiLeague.benchCount(), "the AI names its League substitute");
    }

    private static Competition competition(long id, String dataId, boolean continental) {
        Competition c = new Competition();
        c.setId(id);
        c.setDataId(dataId);
        c.setName(dataId);
        c.setCompetitionType(continental ? Competition.COMPETITION_CUP : Competition.COMPETITION_LEAGUE);
        c.setKind(continental ? CompetitionKind.CONTINENTAL : CompetitionKind.DOMESTIC);
        return c;
    }

    private static Match match(long id, long competition) {
        Match m = new Match();
        m.setId(id);
        m.setCompetitionId(competition);
        m.setHomeClubId(1L);
        m.setAwayClubId(2L);
        m.setMatchDateTime(LocalDateTime.of(TIE_DAY, java.time.LocalTime.of(19, 30)));
        return m;
    }

    /** Fourteen fit men: an eleven, a reserve keeper and two reserves. */
    private static Club squad(long id) {
        Club club = new Club("Cont Test");
        club.setId(id);
        Position[] positions = { Position.GOALKEEPER, Position.FULL_BACK, Position.FULL_BACK, Position.HALF_BACK,
                Position.HALF_BACK, Position.HALF_BACK, Position.RIGHT_WING, Position.INSIDE_RIGHT,
                Position.CENTRE_FORWARD, Position.INSIDE_LEFT, Position.LEFT_WING, Position.GOALKEEPER,
                Position.FULL_BACK, Position.CENTRE_FORWARD };
        for (int i = 0; i < positions.length; i++) {
            Person person = new Person();
            person.setId(200L + i);
            person.setName("P" + i);
            person.setLastname("Cont");
            Player p = new Player();
            p.setId(200L + i);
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

    private static String read(String path) throws IOException {
        try (InputStream in = CompetitionRulesTests.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
