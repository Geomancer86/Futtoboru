package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.Families;

import com.badlogic.ashley.core.Entity;
import com.badlogic.ashley.utils.ImmutableArray;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainComponent;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhaseComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Lineup;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.laws.PlayStateComponent;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * Wires the player AI (E-15) into a world whose players, ball and officials are spawned and whose ball carries the
 * laws' {@link PlayStateComponent} (E-16): a {@link SpawnRole#TEAM} entity per side with its
 * {@link TeamTacticsComponent} and {@link TeamPhaseComponent}, a {@link PerceptionComponent} and a
 * {@link BrainComponent} per player, and the ball's {@link PossessionComponent}.
 * The laws run the clock, restarts and half-time; the AI reads them.
 */
public final class AiSetup {

    private AiSetup() {
    }

    /**
     * One side's choices before the match. {@code lineup}: ENG-NVN, a small side's places (null: the shape's eleven).
     */
    public record Side(Shape shape, TeamStyle style, int[] penaltyOrder, Lineup lineup,
            java.util.List<TacticKnobs> tactics, NamedTakers takers) {

        public Side {
            if (shape == null || style == null) {
                throw new IllegalArgumentException("shape and style are required");
            }
            penaltyOrder = penaltyOrder == null ? new int[0] : penaltyOrder.clone();
            tactics = tactics == null ? java.util.List.of() : java.util.List.copyOf(tactics);
            takers = takers == null ? NamedTakers.NONE : takers;
        }

        /** TAC-03: a side with its tactics, nobody named for the dead balls (TAC66-12). */
        public Side(Shape shape, TeamStyle style, int[] penaltyOrder, Lineup lineup,
                java.util.List<TacticKnobs> tactics) {
            this(shape, style, penaltyOrder, lineup, tactics, null);
        }

        /** The default tactic (TAC-03: every knob neutral). */
        public Side(Shape shape, TeamStyle style, int[] penaltyOrder, Lineup lineup) {
            this(shape, style, penaltyOrder, lineup, null);
        }

        /** Eleven in the shape's places. */
        public Side(Shape shape, TeamStyle style, int[] penaltyOrder) {
            this(shape, style, penaltyOrder, null);
        }

        /** ECS-PEN-TAKER: no penalty order (the nearest outfielder takes a penalty kick). */
        public Side(Shape shape, TeamStyle style) {
            this(shape, style, null);
        }
    }

    /** TAC-08: each side's understanding (null: neutral), after {@link #install}, before the first tick. */
    public static void understanding(MatchWorld world, TeamUnderstanding home, TeamUnderstanding away) {
        ImmutableArray<Entity> teams = world.engine().getEntitiesFor(Families.all(TeamTacticsComponent.class));
        for (int k = 0; k < teams.size(); k++) {
            TeamTacticsComponent tc = teams.get(k).getComponent(TeamTacticsComponent.class);
            tc.setUnderstanding(tc.team == Team.HOME ? home : away);
        }
    }

    /**
     * Call after the players (with bodies), the ball, the officials and {@link PlayStateComponent#attach}, before the
     * first tick.
     *
     * @param ends the ends of the first half
     */
    public static void install(MatchWorld world, Side home, Side away, MatchEnds ends) {
        ImmutableArray<Entity> balls = world.engine().getEntitiesFor(Families.all(BallComponent.class));
        if (balls.size() == 0 || balls.get(0).getComponent(PlayStateComponent.class) == null) {
            throw new IllegalStateException("spawn the ball and attach the laws (PlayStateComponent) first");
        }
        ImmutableArray<Entity> players = world.engine().getEntitiesFor(Families.all(BodyComponent.class));
        int n = players.size();
        for (int i = 0; i < n; i++) {
            players.get(i).add(new PerceptionComponent(n));
            players.get(i).add(new BrainComponent()); // B-06H: his role and its hold
        }
        TeamTacticsComponent h = new TeamTacticsComponent(Team.HOME, home.shape(), home.style(), ends, home.lineup());
        h.penaltyOrder = home.penaltyOrder();
        h.takers = home.takers(); // TAC66-12
        h.setTactics(home.tactics().toArray(new TacticKnobs[0])); // TAC-03
        world.spawn(SpawnRole.TEAM).add(h).add(new TeamPhaseComponent(Team.HOME.ordinal()));
        TeamTacticsComponent a = new TeamTacticsComponent(Team.AWAY, away.shape(), away.style(), ends, away.lineup());
        a.penaltyOrder = away.penaltyOrder();
        a.takers = away.takers(); // TAC66-12
        a.setTactics(away.tactics().toArray(new TacticKnobs[0])); // TAC-03
        world.spawn(SpawnRole.TEAM).add(a).add(new TeamPhaseComponent(Team.AWAY.ordinal()));
        Entity ball = balls.get(0);
        if (ball.getComponent(PossessionComponent.class) == null) {
            ball.add(new PossessionComponent());
        }
        com.rndmodgames.futtoboru.match.ecs.voice.VoiceParams vp = world.params().voice;
        if (vp.enabled && ball.getComponent(com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent.class) == null) {
            // B-19: the voices' state (beliefs from calls, the captain's relay, pending deliveries)
            ball.add(new com.rndmodgames.futtoboru.match.ecs.voice.VoiceComponent(n, vp.maxDeliveries));
        }
    }
}
