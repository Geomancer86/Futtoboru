package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.EraTestOverride;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-INSTANT-STOP (D79): the instant result may stop at 60 and 75 minutes for a tactical substitution, as the ECS
 * watch screen allows at any dead ball. The second half is then played in stages, so the score at a stop never
 * depends on the order given at it; the era gates the stops (injury-only eras keep none); an order replaces the
 * trainer's change still to come; the other side keeps its own plan.
 */
class StagedStopsTests {

    private static final LocalDateTime BEFORE_ANY = LocalDateTime.of(1966, 4, 30, 15, 0);
    private static final LocalDateTime FROM_ANY = LocalDateTime.of(1967, 9, 2, 15, 0);
    private static final String LEAGUE = "football-league";

    @AfterEach
    void restore() {
        EraTestOverride.clear();
        GameOptions.reset();
    }

    private static Club club(long id, long firstPerson) {
        return MatchEngineContractTests.club(id, firstPerson, 13);
    }

    private static TeamSheet sheet(Club club) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        List<Long> bench = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!s.isSelected(p.getId())) {
                bench.add(p.getId());
            }
        }
        s.setBench(bench);
        return s;
    }

    private static MatchFixture fixture(String key, Club home, Club away, LocalDateTime when, TeamSheet h,
            TeamSheet a) {
        return new MatchFixture(key, home, away, when, MatchWeather.DRY, false, h, a, List.of(), List.of(),
                InjuryRules.DEFAULTS, null, LEAGUE);
    }

    private static EraProfile shipped() throws IOException {
        return EraProfile.parse(read("gamedata/core/era/baseline.json"), List.of(read("gamedata/core/era/events.json")));
    }

    private static String read(String path) throws IOException {
        try (InputStream in = EraRules.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static List<Substitution> of(MatchOutcome o, Club club) {
        return o.substitutions().stream().filter(s -> s.getClubId().equals(club.getId())).toList();
    }

    private static MatchOutcome staged(MatchFixture f, int seed, Map<Integer, InstantSubstitutes.Order> orders) {
        return new InstantMatchEngine(IntervalWords.AI).withStops(true, orders).play(f,
                RandomSource.seeded(seed).fork("match:" + f.matchKey()));
    }

    @Test
    void anOrderAtAStopIsCarriedOutAtThatMinute() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(sheet.getPlayerId(4), sheet.getBench().get(0));
        for (int stop : InstantSubstitutes.STOPS) {
            MatchOutcome o = staged(fixture("a" + stop, home, away, FROM_ANY, sheet, awaySheet), 3,
                    Map.of(stop, order));
            List<Substitution> mine = of(o, home);
            assertEquals(1, mine.size(), "" + mine);
            assertEquals(stop, mine.get(0).getMinute());
            assertEquals(order.offId(), mine.get(0).getOffId());
            assertEquals(Substitution.Reason.TACTICAL, mine.get(0).getReason());
            assertNotNull(o.interval().cuts(), "played in stages");
        }
    }

    @Test
    void whatHappenedBeforeAStopNeverDependsOnTheOrderGivenAtIt() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(sheet.getPlayerId(4), sheet.getBench().get(0));
        for (int seed = 0; seed < 30; seed++) {
            MatchFixture f = fixture("p" + seed, home, away, FROM_ANY, sheet, awaySheet);
            MatchOutcome none = staged(f, seed, Map.of());
            MatchOutcome at60 = staged(f, seed, Map.of(60, order));
            MatchOutcome at75 = staged(f, seed, Map.of(75, InstantSubstitutes.Order.KEEP));
            MatchOutcome both = staged(f, seed, Map.of(60, InstantSubstitutes.Order.KEEP, 75, order));
            IntervalDecisions.Cuts c = none.interval().cuts();
            assertEquals(none.halfTime(), at60.halfTime(), "the first half stands, seed " + seed);
            assertEquals(c.home60(), at60.interval().cuts().home60(), "score at 60 stands, seed " + seed);
            assertEquals(c.away60(), at60.interval().cuts().away60());
            assertEquals(c.home75(), at75.interval().cuts().home75(), "score at 75 stands, seed " + seed);
            assertEquals(c.away75(), at75.interval().cuts().away75());
            assertEquals(c.home60(), both.interval().cuts().home60());
            assertEquals(c.home75() >= 0 ? at60.interval().cuts().home60() : 0, c.home60());
        }
    }

    @Test
    void anOrderReplacesTheTrainersChangeAndKeepCancelsIt() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        TeamSheets.squadById(home).get(sheet.getPlayerId(7)).setCondition(40.0); // a tired man: the trainer changes him
        MatchFixture f = fixture("t", home, away, FROM_ANY, sheet, awaySheet);
        MatchOutcome plan = staged(f, 5, Map.of());
        assertEquals(1, of(plan, home).size(), "the trainer's way: one change " + plan.substitutions());
        assertTrue(of(plan, home).get(0).getMinute() >= InstantSubstitutes.TACTICAL_FROM);
        MatchOutcome keep = staged(f, 5, Map.of(60, InstantSubstitutes.Order.KEEP));
        assertTrue(of(keep, home).isEmpty(), "keep the eleven: nothing from the stop on");
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(sheet.getPlayerId(3), sheet.getBench().get(0));
        MatchOutcome own = staged(f, 5, Map.of(60, order));
        assertEquals(1, of(own, home).size(), "one substitute allowed: his order, not the plan");
        assertEquals(order.offId(), of(own, home).get(0).getOffId());
    }

    @Test
    void theOtherSideKeepsItsOwnPlanAfterTheHour() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home);
        TeamSheet awaySheet = sheet(away);
        TeamSheets.squadById(away).get(awaySheet.getPlayerId(7)).setCondition(40.0);
        MatchFixture f = fixture("ai", home, away, FROM_ANY, sheet, awaySheet);
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(sheet.getPlayerId(4), sheet.getBench().get(0));
        MatchOutcome a = staged(f, 4, Map.of());
        MatchOutcome b = staged(f, 4, Map.of(60, order));
        assertEquals(of(a, away).toString(), of(b, away).toString(), "the AI change does not follow the secretary order");
        assertFalse(of(a, away).isEmpty(), "the AI uses its §6.4 plan");
        assertTrue(of(a, away).get(0).getMinute() >= InstantSubstitutes.STOPS[0],
                "its change falls at or after the first stop: " + of(a, away));
    }

    @Test
    void injuryOnlyErasKeepNoStopsAndTheOrderIsRefused() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home);
        TeamSheet awaySheet = MatchEngineContractTests.sheet(away);
        InstantSubstitutes.Order order = new InstantSubstitutes.Order(sheet.getPlayerId(4), sheet.getBench().get(0));
        MatchFixture f = fixture("e", home, away, BEFORE_ANY, sheet, awaySheet);
        assertSame(InstantSubstitutes.TacticalAt.NONE, InstantSubstitutes.tacticalAtStop(f, true, List.of(), 60));
        assertTrue(of(staged(f, 2, Map.of(60, order)), home).isEmpty(), "the referee refuses it");
        MatchFixture any = fixture("e2", home, away, FROM_ANY, sheet, awaySheet);
        assertTrue(InstantSubstitutes.tacticalAtStop(any, true, List.of(), 60).open());
    }

    @Test
    void theStopRowClosesOnceTheSubstituteIsUsed() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        TeamSheet sheet = sheet(home);
        MatchFixture f = fixture("u", home, away, FROM_ANY, sheet, MatchEngineContractTests.sheet(away));
        Substitution used = new Substitution(home.getId(), 45, sheet.getPlayerId(3), sheet.getBench().get(0),
                Substitution.Reason.TACTICAL);
        assertFalse(InstantSubstitutes.tacticalAtStop(f, true, List.of(used), 60).open(), "none left under one sub");
        InstantSubstitutes.TacticalAt at = InstantSubstitutes.tacticalAtStop(f, true, List.of(), 75);
        assertEquals(11, at.field().size());
        assertEquals(sheet.getBench(), at.bench());
    }

    @Test
    void thePlayedOutMatchIsTheUsualOneUntilStopsAreAsked() throws Exception {
        EraTestOverride.load(shipped());
        Club home = club(1, 100);
        Club away = club(2, 200);
        MatchFixture f = fixture("d", home, away, FROM_ANY, sheet(home), MatchEngineContractTests.sheet(away));
        MatchOutcome plain = new InstantMatchEngine(IntervalWords.AI).play(f, RandomSource.seeded(8).fork("match:d"));
        assertNull(plain.interval().cuts(), "one second half as ever");
        assertFalse(GameOptions.askAtStops(), "default off");
        // the staged half is its own draw: a different stream, never a silent change of the usual result
        MatchOutcome stagedPlay = staged(f, 8, Map.of());
        assertNotNull(stagedPlay.interval().cuts());
        assertEquals(plain.halfTime(), stagedPlay.halfTime(), "the first half is the same draw");
    }

    @Test
    void goalMinutesFallInsideTheirStage() {
        for (int seed = 0; seed < 50; seed++) {
            Match m = new Match();
            m.setHomeGoals(4);
            m.setAwayGoals(2);
            IntervalDecisions.Cuts cuts = new IntervalDecisions.Cuts(2, 1, 3, 1);
            GoalMinutes.assign(m, new MatchOutcome.HalfScore(1, 0), cuts, RandomSource.seeded(seed));
            List<Integer> h = m.getHomeGoalMinutes();
            List<Integer> a = m.getAwayGoalMinutes();
            assertEquals(4, h.size());
            assertEquals(2, a.size());
            assertEquals(1, h.stream().filter(x -> x <= 45).count());
            assertEquals(1, h.stream().filter(x -> x > 45 && x <= 60).count(), "" + h);
            assertEquals(1, h.stream().filter(x -> x > 60 && x <= 75).count(), "" + h);
            assertEquals(1, h.stream().filter(x -> x > 75).count(), "" + h);
            assertEquals(1, a.stream().filter(x -> x > 45 && x <= 60).count(), "" + a);
            assertEquals(1, a.stream().filter(x -> x > 75).count(), "" + a);
        }
        assertNotEquals(0, InstantSubstitutes.STOPS.length);
    }
}
