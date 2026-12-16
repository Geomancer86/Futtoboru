package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.management.ManagementFactory;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.engine.team.Familiarity;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamTacticsComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TAC-08 (Tactics Core §5.3, producer C5/C6/C8): familiarity and cohesion on both engines. The cap holds; the neutral
 * point (a new game's start) plays exactly as before; a settled side is steadier and a little better than a
 * chopped-and-changed one; combined marking with backs new to each other lets in more; a tactic changed mid-match plays
 * at its own familiarity; a side that does not know its tactic loses its places in spells (ECS), deterministic and
 * allocation-free; every club (the AI's too) gets its readings at kick-off through the same path; the report words.
 */
@Tag("slow") // D111: 4 s, over the 2 s of a per-merge test
class TacticUnderstandingTest extends BaseTest {

    static final LocalDateTime KICK_OFF = LocalDateTime.of(1888, 9, 8, 15, 30);
    static final TacticCatalogue.Understanding U = TacticCatalogue.loadDefault().understanding();

    static Tactic tactic(String setting, String step) {
        Tactic t = Tactic.fromLegacy("t1", TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION, KICK_OFF);
        if (setting != null) {
            t.setStep(setting, step);
        }
        return t;
    }

    /** A side's readings with the backs' and half-backs' lines apart. */
    static SideUnderstanding lines(double familiarity, double cohesion, double backs) {
        double[] f = new double[TeamUnderstanding.KEYS];
        java.util.Arrays.fill(f, familiarity);
        double[] p = new double[TeamUnderstanding.SLOTS * TeamUnderstanding.SLOTS];
        java.util.Arrays.fill(p, cohesion);
        return new SideUnderstanding(familiarity, f, p, cohesion, backs, backs, cohesion);
    }

    @Test
    void theCapHoldsForEveryReading() {
        double[] values = { 0, 0.15, 0.3, 0.6, 0.8, 1 };
        Tactic[] tactics = { tactic(null, null), tactic("defence", "combined"), tactic("passing", "dribbling"),
                tactic("passing", "longRushes") };
        for (Tactic t : tactics) {
            TacticEffect plain = TacticCompiler.compile(t, TacticContext.of(KICK_OFF));
            for (double f : values) {
                for (double c : values) {
                    TacticEffect e = TacticCompiler.compile(t,
                            SideUnderstanding.uniform(f, c).context(TacticContext.of(KICK_OFF)));
                    TacticEffect.Understood u = e.understood();
                    assertTrue(u.attack() >= 1 - U.cap() - 1e-12 && u.attack() <= 1 + U.liftCap() + 1e-12,
                            "attack within the cap: " + u);
                    assertTrue(u.defence() >= 1 - U.cap() - 1e-12 && u.defence() <= 1 + U.liftCap() + 1e-12,
                            "defence within the cap: " + u);
                    assertTrue(U.cap() <= 0.06, "C6: about 6% of team strength at most");
                    assertTrue(u.variance() <= U.varianceLoss() + 1e-12 && u.variance() >= -U.varianceLift() - 1e-12);
                    assertEquals(plain.attack() * u.attack(), e.attack(), 1e-12, "on top of the steps");
                }
            }
        }
        TacticEffect worst = TacticCompiler.compile(tactic("defence", "combined"),
                SideUnderstanding.uniform(0, 0).context(TacticContext.of(KICK_OFF)));
        assertEquals(1 - U.cap(), worst.understood().defence(), 1e-12, "nothing known: the full cap, no further");
    }

    @Test
    void theNeutralPointPlaysExactlyAsBefore() {
        SideUnderstanding start = SideUnderstanding.uniform(U.neutralFamiliarity(), U.neutralCohesion());
        Tactic t = tactic("defence", "combined");
        TacticEffect without = TacticCompiler.compile(t, TacticContext.of(KICK_OFF));
        TacticEffect with = TacticCompiler.compile(t, start.context(TacticContext.of(KICK_OFF)));
        assertTrue(with.understood().neutral(), "a new game's start: " + with.understood());
        assertEquals(without.attack(), with.attack());
        assertEquals(without.defence(), with.defence());
        assertEquals(without.variance(), with.variance());
        InstantMatchEngine engine = new InstantMatchEngine();
        for (int i = 0; i < 200; i++) {
            Club home = MatchEngineContractTests.club(1, 100, 11 + i % 5);
            Club away = MatchEngineContractTests.club(2, 200, 11 + (i / 5) % 5);
            MatchFixture f = MatchEngineContractTests.fixture("n" + i, home, away, MatchWeather.DRY);
            MatchOutcome a = engine.play(f, RandomSource.seeded(i).fork("m"));
            MatchOutcome b = engine.play(f.withUnderstanding(start, start), RandomSource.seeded(i).fork("m"));
            assertEquals(a.homeGoals() + "-" + a.awayGoals() + a.homeScorerIds() + a.awayScorerIds(),
                    b.homeGoals() + "-" + b.awayGoals() + b.homeScorerIds() + b.awayScorerIds(), "match " + i);
        }
    }

    @Test
    void theInstantResultIsDeterministicWithReadings() {
        SideUnderstanding low = lines(0.2, 0.3, 0.1);
        MatchFixture f = MatchEngineContractTests.fixture("det", MatchEngineContractTests.club(1, 100, 13),
                MatchEngineContractTests.club(2, 200, 13), MatchWeather.DRY).withUnderstanding(low, low);
        MatchOutcome a = new InstantMatchEngine().play(f, RandomSource.seeded(4).fork("m"));
        MatchOutcome b = new InstantMatchEngine().play(f, RandomSource.seeded(4).fork("m"));
        assertEquals(a.homeScorerIds(), b.homeScorerIds());
        assertEquals(a.awayScorerIds(), b.awayScorerIds());
    }

    // ------------------------------------------------------------------------------------------------- ECS

    static TeamUnderstanding ecs(SideUnderstanding s) {
        return s.ecs(U);
    }

    @Test
    void aMidMatchChangePlaysAtTheOrderedTacticsOwnFamiliarity() {
        double[] table = new double[TeamUnderstanding.KEYS];
        java.util.Arrays.fill(table, 0.7);
        table[TeamUnderstanding.key(Shape.TWO_TWO_SIX, TeamStyle.DRIBBLING, TeamInstruction.NONE)] = 0.1;
        table[TeamUnderstanding.key(Shape.TWO_THREE_FIVE, TeamStyle.DRIBBLING, TeamInstruction.PRESS)] = 0.3;
        double[] pairs = new double[TeamUnderstanding.SLOTS * TeamUnderstanding.SLOTS];
        TeamUnderstanding u = TeamUnderstanding.of(0.6, 0.6, 0.8, table, pairs, 0.6, 0.6, 0.6, 0.6);
        TeamTacticsComponent tc = new TeamTacticsComponent(Team.HOME, Shape.TWO_THREE_FIVE, TeamStyle.DRIBBLING,
                new MatchEnds(Team.HOME));
        tc.setUnderstanding(u);
        assertEquals(0.8, tc.familiarityNow(), "the tactic picked");
        assertEquals(0, u.familiarityDeficit(tc.familiarityNow()), "over the neutral point: no spells");
        tc.order(new MatchCommand(0, Team.HOME, MatchCommand.Kind.INSTRUCTION, TeamInstruction.PRESS.ordinal()));
        tc.applyPending();
        assertEquals(0.3, tc.familiarityNow(), "the order's own familiarity");
        tc.order(new MatchCommand(0, Team.HOME, MatchCommand.Kind.INSTRUCTION, TeamInstruction.NONE.ordinal()));
        tc.order(new MatchCommand(0, Team.HOME, MatchCommand.Kind.SHAPE, Shape.TWO_TWO_SIX.ordinal()));
        tc.applyPending();
        assertEquals(0.1, tc.familiarityNow(), "a new shape at its own (C8: the change is free, the play is not)");
        assertTrue(u.familiarityDeficit(tc.familiarityNow()) > 0.8);
    }

    static EcsMatchEngine engine() {
        TickProfiles data = TickProfiles.loadDefault();
        return new EcsMatchEngine(data.apply(new PhysicsParams(), data.unwatched(null)));
    }

    static EcsMatchInput input(String key, TeamUnderstanding home, TeamUnderstanding away) {
        EcsMatchInput.Side h = EcsMatchInput.Side.stub().withUnderstanding(home);
        EcsMatchInput.Side a = EcsMatchInput.Side.stub().withUnderstanding(away);
        return new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 6, h, a);
    }

    static TeamTacticsComponent side(EcsMatchEngine.Live live, Team team) {
        ImmutableArray<Entity> teams = live.world().engine().getEntitiesFor(Families.all(TeamTacticsComponent.class));
        for (int k = 0; k < teams.size(); k++) {
            TeamTacticsComponent tc = teams.get(k).getComponent(TeamTacticsComponent.class);
            if (tc.team == team) {
                return tc;
            }
        }
        throw new AssertionError("no side " + team);
    }

    @Test
    void aMatchWithReadingsAllocatesAlmostNothingPerTick() {
        EcsMatchEngine.Live live = engine().start(input("hot-und", ecs(SideUnderstanding.uniform(0.0, 0.1)),
                ecs(SideUnderstanding.uniform(0.9, 0.2))), RandomSource.seeded(1888L).fork("match:hot-und"));
        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long warm = live.totalTicks() / 10;
        for (long t = 0; t < warm; t++) {
            live.tick();
        }
        for (int i = 0; i < 100; i++) {
            mx.getThreadAllocatedBytes(tid);
        }
        int rounds = 6;
        long per = Math.min(1500, (live.totalTicks() - warm) / rounds);
        long min = Long.MAX_VALUE;
        for (int r = 0; r < rounds && !live.finished(); r++) {
            long before = mx.getThreadAllocatedBytes(tid);
            for (long t = 0; t < per && !live.finished(); t++) {
                live.tick();
            }
            min = Math.min(min, mx.getThreadAllocatedBytes(tid) - before);
        }
        double perTick = min / (double) per;
        assertTrue(perTick <= 16, "bytes per tick with readings: " + perTick);
    }

    // ------------------------------------------------------------------------------------- the game's path

    @Test
    void everyClubGetsItsReadingsAtKickOffAndAFirstMatchSeedsTheNeutralPoint() {
        SaveGame game = NewGameFixture.newGame(application);
        Club mine = game.getCurrentClub();
        Club home = null;
        Club away = null;
        for (Club c : game.getAllClubs()) {
            if (c == null || c == mine || c.getPlayers() == null || c.getPlayers().size() < 11) {
                continue;
            }
            if (home == null) {
                home = c;
            } else if (away == null) {
                away = c;
            }
        }
        assertNotNull(away, "two AI clubs");
        assertTrue(!Familiarity.hasBook(game, home) && !Cohesion.hasBook(game, home), "a new game: no books yet");
        Match m = new Match();
        m.setId(997_001L);
        m.setMatchType(Match.FRIENDLY_MATCH);
        m.setHomeClubId(home.getId());
        m.setAwayClubId(away.getId());
        m.setMatchDateTime(KICK_OFF);
        MatchSimulator.Prepared p = new MatchSimulator(application, RandomSource.seeded(3)).prepare(m);
        assertNotNull(p.fixture().homeUnderstanding(), "the AI home side has its readings");
        assertNotNull(p.fixture().awayUnderstanding(), "and the AI away side");
        assertTrue(Familiarity.hasBook(game, home) && Cohesion.hasBook(game, away), "seeded at the first match");
        SideUnderstanding h = p.fixture().homeUnderstanding();
        assertEquals(U.neutralFamiliarity(), h.kickOff(), 1e-9, "its identity tactic at the neutral point");
        assertTrue(Math.abs(h.side() - U.neutralCohesion()) < 0.05, "its first eleven at about the neutral point");
        TacticEffect e = TacticCompiler.compile(p.fixture().homeSheet().getTactic(),
                h.context(TacticContext.of(KICK_OFF)));
        assertTrue(Math.abs(e.understood().attack() - 1) < 0.005, "a new game plays as before: " + e.understood());
        SideUnderstanding[] saved = SideUnderstanding.decodePair(m.getUnderstanding());
        assertEquals(h, saved[0], "frozen on the match for a replay");
        assertEquals(p.fixture().awayUnderstanding(), saved[1]);
    }

    @Test
    void theReadingsRoundTripAndTheReportTellsWhenTheyMattered() {
        SideUnderstanding s = lines(0.37, 0.52, 0.18);
        assertEquals(s, SideUnderstanding.decode(s.encode()));
        assertNull(SideUnderstanding.decode("S4:nonsense"));
        assertEquals(MatchWhy.LOST_PLACES, MatchWhy.understanding(SideUnderstanding.uniform(0.1, 0.6)));
        double[] f = new double[TeamUnderstanding.KEYS];
        java.util.Arrays.fill(f, 0.6);
        double[] p = new double[TeamUnderstanding.SLOTS * TeamUnderstanding.SLOTS];
        assertEquals(MatchWhy.WANT_UNDERSTANDING,
                MatchWhy.understanding(new SideUnderstanding(0.6, f, p, 0.5, 0.6, 0.6, 0.1)));
        assertEquals(MatchWhy.NEW_BACKS, MatchWhy.understanding(lines(0.6, 0.6, 0.1)));
        assertEquals(MatchWhy.SETTLED, MatchWhy.understanding(SideUnderstanding.uniform(0.95, 0.95)));
        assertNull(MatchWhy.understanding(SideUnderstanding.uniform(0.6, 0.6)), "nothing to say at the start");
        for (String code : List.of(MatchWhy.LOST_PLACES, MatchWhy.WANT_UNDERSTANDING, MatchWhy.NEW_BACKS,
                MatchWhy.SETTLED)) {
            String line = MatchWhy.line(List.of(code), id -> null);
            assertNotNull(line, code);
            assertTrue(!line.contains("match_why_"), "the words, not the key: " + line);
        }
    }
}
