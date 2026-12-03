package com.rndmodgames.futtoboru.match.ecs;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;

/**
 * FUT-03 B-18: ten seeded micro-drills. Each is a one-minute-a-half seeded match (a few seconds of play) set up so one
 * action dominates (a style, a ground or the weather); the drill asserts only that it completes and logs outcomes
 * (printed). Not a calibration: no band is asserted.
 */
class EcsMicroDrillsTest {

    private record Drill(String name, TeamStyle home, TeamStyle away, Surface surface, double wet,
            MatchEventType watched) {
    }

    private static final TeamStyle D = TeamStyle.DRIBBLING;
    private static final TeamStyle C = TeamStyle.COMBINATION;

    private static final Drill[] DRILLS = {
            new Drill("keeper-1v1-shots", D, D, Surface.DRY, PitchConditions.DRY, MatchEventType.SHOT),
            new Drill("pass-under-pressure", C, D, Surface.DRY, PitchConditions.DRY, MatchEventType.PASS),
            new Drill("cross-into-box", C, C, Surface.DRY, PitchConditions.DRY, MatchEventType.SHOT),
            new Drill("charge-on-carrier", D, D, Surface.DRY, PitchConditions.DRY, MatchEventType.CHARGE),
            new Drill("wet-leather-passing", C, C, Surface.WET, PitchConditions.RAIN, MatchEventType.PASS),
            new Drill("muddy-dribble", D, D, Surface.MUDDY, 0.8, MatchEventType.CHARGE),
            new Drill("corner-routine", C, D, Surface.DRY, PitchConditions.DRY, MatchEventType.CORNER),
            new Drill("foul-appeal", D, C, Surface.WET, PitchConditions.RAIN, MatchEventType.FOUL),
            new Drill("kick-off-restart", D, C, Surface.DRY, PitchConditions.DRY, MatchEventType.KICK_OFF),
            new Drill("long-ball-keeper-save", D, C, Surface.DRY, PitchConditions.DRY, MatchEventType.SAVE) };

    @Test
    void everyDrillCompletesAndLogsItsOutcomes() {
        EcsMatchEngine engine = new EcsMatchEngine();
        for (int i = 0; i < DRILLS.length; i++) {
            Drill d = DRILLS[i];
            EcsMatchInput in = new EcsMatchInput("drill" + i, new UniformPitch(d.surface(), d.wet()), 0, 1,
                    new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), d.home()),
                    new EcsMatchInput.Side(TeamSheet.stub(Shape.TWO_THREE_FIVE), d.away()));
            EcsMatchEngine.Live live = engine.start(in, RandomSource.seeded(1888L + i).fork("match:drill" + i));
            while (!live.finished()) {
                live.tick();
            }
            EcsMatchResult r = live.result();
            System.out.println("B-18 drill " + d.name() + ": " + r.ticks() + " ticks, " + d.watched() + "="
                    + live.events().count(d.watched()) + ", events " + live.events().size() + ", score "
                    + r.homeGoals() + "-" + r.awayGoals() + ", " + live.tickStats());
            assertTrue(r.ticks() > 0, d.name());
            assertTrue(live.events().size() > 0, d.name());
        }
    }
}
