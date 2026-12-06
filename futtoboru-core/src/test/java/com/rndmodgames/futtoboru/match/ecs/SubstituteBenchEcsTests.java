package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.BenchComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.laws.RulesProfile;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * SUB-05a (D73, ERA_RULES_1946_1966.md 6.3): the era's substitutes reach the ECS rules profile, the named men sit on
 * the bench as inactive entities that feed the state hash, and a match without a bench plays exactly as before.
 */
class SubstituteBenchEcsTests {

    private static final EraProfile ERA = EraProfile.loadDefault();
    /** A 2+2 minute stub match on the develop code before SUB-05a: the hash a bench-less match must keep. */
    private static final long GOLDEN_NO_BENCH = 0x4d7e1ac63e0c4449L;

    private static RulesProfile league(LocalDate day) {
        int season = day.getMonthValue() >= 7 ? day.getYear() : day.getYear() - 1;
        return RulesProfile.fromEra(ERA.scoped(day, "england", "football-league", null), season);
    }

    private static EcsMatchInput input(EcsMatchInput.Side home, EcsMatchInput.Side away) {
        return new EcsMatchInput("sub05a", new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 2, home, away);
    }

    private static RandomSource rng() {
        return RandomSource.seeded(1965L).fork("match:sub05a");
    }

    private static EcsMatchInput.Side side(List<AthleteInputs> bench) {
        return new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE).withBench(bench), TeamStyle.DRIBBLING);
    }

    private static List<AthleteInputs> oneUtilityMan() {
        return List.of(AthleteInputs.stub(Position.HALF_BACK));
    }

    @Test
    void fromEraMapsTheLeaguesSubstitutesByDate() {
        RulesProfile y1964 = league(LocalDate.of(1964, 12, 26));
        assertEquals(0, y1964.maxSubstitutes());
        assertEquals(0, y1964.substitutesNamed());
        assertEquals(SubstituteReason.NONE, y1964.substituteReason());
        assertFalse(y1964.substitutesAllowed());

        RulesProfile y1965 = league(LocalDate.of(1965, 9, 4));
        assertEquals(1, y1965.maxSubstitutes());
        assertEquals(1, y1965.substitutesNamed());
        assertEquals(SubstituteReason.INJURY, y1965.substituteReason());
        assertTrue(y1965.substitutesAllowed());

        RulesProfile y1967 = league(LocalDate.of(1967, 9, 2));
        assertEquals(1, y1967.maxSubstitutes());
        assertEquals(1, y1967.substitutesNamed());
        assertEquals(SubstituteReason.ANY, y1967.substituteReason());

        RulesProfile season = RulesProfile.forSeason(1965);
        assertEquals(0, season.maxSubstitutes());
        assertEquals(SubstituteReason.NONE, season.substituteReason());
    }

    @Test
    void benchMenAreInactiveEntitiesOffTheField() {
        EcsMatchEngine.Live live = new EcsMatchEngine().start(input(side(oneUtilityMan()), side(oneUtilityMan())),
                rng());
        for (int i = 0; i < 30; i++) {
            live.tick();
        }
        MatchWorld world = live.world();
        int bodies = 0;
        int bench = 0;
        int lastIndex = -1;
        for (Entity e : world.engine().getEntities()) {
            IdentityComponent id = e.getComponent(IdentityComponent.class);
            assertTrue(id.index > lastIndex);
            lastIndex = id.index;
            if (e.getComponent(BodyComponent.class) != null) {
                bodies++;
            }
            BenchComponent b = e.getComponent(BenchComponent.class);
            if (b != null) {
                assertEquals(SpawnRole.BENCH, id.role);
                assertNull(e.getComponent(BodyComponent.class), "a bench man has no body on the field");
                assertEquals(2, e.getComponents().size(), "identity and bench only");
                assertFalse(b.active);
                assertEquals(bench == 0 ? Team.HOME : Team.AWAY, b.team);
                assertEquals(0, b.benchIndex);
                bench++;
            }
        }
        assertEquals(22, bodies);
        assertEquals(2, bench);
        // the bench entities come last: every other entity keeps the index it had without a bench
        assertEquals(world.engine().getEntities().size() - 1, lastIndex);
    }

    @Test
    void aMatchWithoutABenchIsUnchanged() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchResult plain = engine.play(new EcsMatchInput("sub05a",
                new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, 2), rng());
        assertEquals(GOLDEN_NO_BENCH, plain.finalStateHash(), () -> Long.toHexString(plain.finalStateHash()));
        EcsMatchResult empty = engine.play(input(side(List.of()), side(null)), rng());
        assertEquals(plain, empty);
        TeamSheet sheet = TeamSheet.stub(Shape.TWO_THREE_FIVE);
        assertSame(sheet, sheet.withBench(List.of()));
    }

    @Test
    void sameSeedSameHashWithABench() {
        EcsMatchEngine engine = new EcsMatchEngine();
        EcsMatchResult a = engine.play(input(side(oneUtilityMan()), side(List.of())), rng());
        EcsMatchResult b = engine.play(input(side(oneUtilityMan()), side(List.of())), rng());
        assertEquals(a, b);
        assertEquals(a.finalStateHash(), b.finalStateHash());
        // the bench is in the hash, but nothing on the field moved: same score and ticks as without it
        EcsMatchResult none = engine.play(input(side(List.of()), side(List.of())), rng());
        assertNotEquals(none.finalStateHash(), a.finalStateHash());
        assertEquals(none.ticks(), a.ticks());
        assertEquals(none.homeGoals(), a.homeGoals());
        assertEquals(none.awayGoals(), a.awayGoals());
        EcsMatchResult other = engine.play(
                input(side(List.of(AthleteInputs.stub(Position.GOALKEEPER))), side(List.of())), rng());
        assertNotEquals(a.finalStateHash(), other.finalStateHash());
    }
}
