package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.report.MatchWhy;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.PitchConditions;
import com.rndmodgames.futtoboru.match.ecs.Surface;
import com.rndmodgames.futtoboru.match.ecs.UniformPitch;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.system.data.EraProfile;

/**
 * TAC66-28: spoiling and time-wasting "when ahead" are dated settings. The step is open from its dated season and not
 * before; a side ahead that spoils stalls more than one that wastes time and draws more of the referee's cautions
 * where the era takes names (1965), none in 1888; the report says the referee answered.
 */
@Tag("slow")
class SpoilingEcsEffectTest {

    private static final int SEEDS = 4;
    private static final int HALF = 15;
    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();

    private record Played(long stalled, long cautions, MatchEventLog log) {
    }

    private static EcsMatchEngine engine(LocalDate day, int season) {
        TickProfiles data = TickProfiles.loadDefault();
        PhysicsParams era = new PhysicsParams().withEra(EraProfile.loadDefault().at(day), season);
        return new EcsMatchEngine(data.apply(era, data.unwatched(null)));
    }

    private static List<TacticKnobs> step1965(String leadPlay) {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        t.setStep("leadPlay", leadPlay);
        return EcsMatchEngineAdapter.tacticsOf(t, TacticCompiler.compile(t, TacticContext.neutral(1965), CAT), CAT);
    }

    /** Home leads all match; sums the ticks it wasted and its cautions; keeps the last match's log. */
    private static Played play(LocalDate day, int season, Shape shape, List<TacticKnobs> home) {
        long stalled = 0;
        long cautions = 0;
        MatchEventLog last = null;
        for (int s = 0; s < SEEDS; s++) {
            String key = "tac66-28-" + s;
            EcsMatchInput.Side h = new EcsMatchInput.Side(TeamSheet.stub(shape),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION), List.of(), home);
            EcsMatchInput.Side a = new EcsMatchInput.Side(TeamSheet.stub(shape),
                    EcsMatchEngineAdapter.styleOf(ClubStyle.COMBINATION));
            EcsMatchInput in = new EcsMatchInput(key, new UniformPitch(Surface.DRY, PitchConditions.DRY), 0.0, HALF, h,
                    a);
            EcsMatchEngine.Live live = engine(day, season).start(in, RandomSource.seeded(1967L + s).fork("match:" + key));
            Entity ballE = live.world().engine().getEntitiesFor(Families.all(BallComponent.class)).get(0);
            PlayStateComponent play = ballE.getComponent(PlayStateComponent.class);
            play.homeGoals = 9;
            while (!live.finished()) {
                live.tick();
            }
            stalled += play.wastedTicks[Team.HOME.ordinal()];
            cautions += play.wasteCautions[Team.HOME.ordinal()];
            last = live.events();
        }
        return new Played(stalled, cautions, last);
    }

    @Test
    void spoilingIsDatedAndStallsMoreThanWastingTime() {
        TacticCatalogue.Step spoil = CAT.setting("leadPlay").step("spoil");
        assertNotNull(spoil, "the spoil step is in the catalogue");
        assertFalse(spoil.allowedIn(1888), "1888 has no spoiling setting");
        assertTrue(spoil.allowedIn(1965), "1965 has it");

        LocalDate day = LocalDate.of(1965, 10, 2);
        Played waste = play(day, 1965, Shape.FOUR_TWO_FOUR, step1965("wasteTime"));
        Played spoiled = play(day, 1965, Shape.FOUR_TWO_FOUR, step1965("spoil"));
        System.out.println(String.format(Locale.ROOT, "TAC66-28 stalled ticks: waste %d, spoil %d; cautions %d / %d",
                waste.stalled, spoiled.stalled, waste.cautions, spoiled.cautions));
        assertTrue(spoiled.stalled > waste.stalled, "spoiling stalls longer than wasting time");
        assertTrue(spoiled.cautions > 0, "1965: the referee takes the spoiler's name");

        // the report: the side that stalled is told the referee answered; the other side is not
        Match m = new Match();
        List<String> home = MatchWhy.played(m, spoiled.log, null, true);
        List<String> away = MatchWhy.played(m, spoiled.log, null, false);
        assertTrue(home.stream().anyMatch(c -> c.startsWith(MatchWhy.WASTED + ":")), "home: " + home);
        assertTrue(away.stream().noneMatch(c -> c.startsWith(MatchWhy.WASTED + ":")), "away: " + away);
        assertNotNull(MatchWhy.line(home, id -> "x"));
    }

    @Test
    void in1888NoOneIsCautionedAndNothingIsSaid() {
        Played old = play(LocalDate.of(1888, 10, 6), 1888, Shape.TWO_THREE_FIVE,
                List.of(TacticKnobs.of(java.util.Map.of("keepBall", 1.0, "restartDelayS", 12.0), null, null, null)));
        assertEquals(0, old.cautions, "1888: the era takes no names for time-wasting");
        assertTrue(MatchWhy.played(new Match(), old.log, null, true).stream()
                .noneMatch(c -> c.startsWith(MatchWhy.WASTED + ":") && !c.equals(MatchWhy.WASTED + ":0")),
                "no caution is told");
    }
}
