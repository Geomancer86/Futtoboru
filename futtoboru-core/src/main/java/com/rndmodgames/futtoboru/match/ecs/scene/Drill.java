package com.rndmodgames.futtoboru.match.ecs.scene;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.ashley.core.Entity;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.Families;
import com.rndmodgames.futtoboru.match.ecs.IdentityComponent;
import com.rndmodgames.futtoboru.match.ecs.MatchSystems;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.SpawnRole;
import com.rndmodgames.futtoboru.match.ecs.action.ActionCommand;
import com.rndmodgames.futtoboru.match.ecs.action.ActionIntent;
import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.action.ActionSystem;
import com.rndmodgames.futtoboru.match.ecs.action.PossessionComponent;
import com.rndmodgames.futtoboru.match.ecs.action.SkillComponent;
import com.rndmodgames.futtoboru.match.ecs.ball.BallComponent;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyComponent;
import com.rndmodgames.futtoboru.match.ecs.body.BodyParams;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.KitComponent;
import com.rndmodgames.futtoboru.match.ecs.body.KitParams;
import com.rndmodgames.futtoboru.match.ecs.body.MoveCommand;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchGeometry;
import com.rndmodgames.futtoboru.match.ecs.pitch.PitchParams;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * R-06a: a scripted drill in a full match world (the scenario harness of {@code ActionDrillTest}, made a game feature).
 * The men are spawned with every simulation component; before each tick the script sets their move and action
 * commands (the scene's "scripted intents", RECRUITMENT_AND_TRIALS.md §5.5), and after it reads the action records.
 * The match AI and the Laws never act (no team entities, no play state), so nothing outside the script moves anyone.
 *
 * Who wears which kit: the men who defend the west goal (our keeper, our back) are the home side; the men who attack it
 * (trialists, servers) are the away side. A keeper trial puts the trialist keeper in the home goal.
 */
abstract class Drill {

    /** ticks an armed action waits for the ball */
    static final int ARM = 10;

    final SceneInput in;
    final MatchWorld world;
    final PitchGeometry pitch;
    final double hl;
    final double mouth;
    final double bar;
    final int hz;
    final List<SceneParticipant> men = new ArrayList<>();
    final Team[] team;
    final BodyComponent[] body;
    final MoveCommand[] move;
    final ActionCommand[] act;
    final InjuryComponent[] injury;
    /** each man's identity index (what the action records and possession name) */
    final int[] identity;
    final double[] spotX;
    final double[] spotY;
    final BallComponent ball;
    private final Entity ballEntity;
    final ActionSystem actions;
    PossessionComponent poss;
    final List<SceneMark> marks = new ArrayList<>();
    final List<DrillMeasure> measures = new ArrayList<>();
    private boolean ended;

    Drill(SceneInput in, RandomSource sceneRng, PhysicsParams params) {
        this.in = in;
        this.pitch = new PitchGeometry(PitchParams.defaults1888());
        this.hl = pitch.halfLength();
        this.mouth = pitch.goalMouthHalfWidth();
        this.bar = pitch.crossbarUndersideZ();
        this.world = new MatchWorld(params, in.pitch(), sceneRng);
        this.hz = params.tickHz;
        // the home side (defenders of the west goal) spawns first, then the away side: SpawnRole order
        List<SceneParticipant> home = new ArrayList<>();
        List<SceneParticipant> away = new ArrayList<>();
        for (SceneParticipant p : in.participants()) {
            (defends(p) ? home : away).add(p);
        }
        men.addAll(home);
        men.addAll(away);
        int n = men.size();
        team = new Team[n];
        body = new BodyComponent[n];
        move = new MoveCommand[n];
        act = new ActionCommand[n];
        injury = new InjuryComponent[n];
        identity = new int[n];
        spotX = new double[n];
        spotY = new double[n];
        synchronized (Families.lock()) {
            MatchSystems.installSimulation(world, pitch);
            BodyParams bp = world.params().body;
            int homeSlot = 0;
            int awaySlot = 0;
            for (int i = 0; i < n; i++) {
                SceneParticipant p = men.get(i);
                team[i] = i < home.size() ? Team.HOME : Team.AWAY;
                int slot = team[i] == Team.HOME ? homeSlot++ : awaySlot++;
                double[] at = startSpot(p, i, slot);
                spotX[i] = at[0];
                spotY[i] = at[1];
                int pos = p.athlete().position().ordinal();
                Entity e = world.spawn(team[i] == Team.HOME ? SpawnRole.HOME_PLAYER : SpawnRole.AWAY_PLAYER);
                BodyComponent b = new BodyComponent(team[i], slot, bp.radiusByPosition[pos], bp.massByPosition[pos],
                        at[0], at[1], team[i] == Team.HOME ? 0 : Math.PI);
                KitComponent kit = KitComponent.of(KitParams.season1888(), false);
                b.massKg = b.bodyMassKg + kit.carriedMassKg();
                e.add(b);
                e.add(AthleteComponent.from(p.athlete(), bp));
                e.add(kit);
                InjuryComponent inj = new InjuryComponent();
                e.add(inj);
                MoveCommand m = new MoveCommand();
                e.add(m);
                e.add(SkillComponent.from(p.athlete(), bp));
                ActionCommand a = new ActionCommand();
                e.add(a);
                body[i] = b;
                move[i] = m;
                act[i] = a;
                injury[i] = inj;
                identity[i] = e.getComponent(IdentityComponent.class).index;
            }
            double[] b0 = ballStart();
            ball = BallComponent.atRest(b0[0], b0[1], world.params().ballDryMassKg);
            ballEntity = world.spawn(SpawnRole.BALL);
            ballEntity.add(ball);
            actions = world.engine().getSystem(ActionSystem.class);
        }
    }

    /** True for the men spawned in the home kit: those who defend the west goal. */
    abstract boolean defends(SceneParticipant p);

    /** Where man {@code i} (his side's {@code slot}) stands at the start, metres. */
    abstract double[] startSpot(SceneParticipant p, int i, int slot);

    /** Where the ball rests at the start. */
    abstract double[] ballStart();

    /** Sets the commands for the next tick. */
    abstract void steer();

    /** Reads the tick just played (records, positions); calls {@link #end()} when the drill is over. */
    abstract void read();

    /** The x the scene's camera frames (view only). */
    abstract double focusX();

    final void tick() {
        if (ended) {
            throw new IllegalStateException("the drill is over");
        }
        if (world.tickCount() == 0) {
            marks.add(new SceneMark(0, SceneMark.Kind.DRILL_START, 0));
        }
        if (poss != null) {
            steer();
        }
        world.tick();
        if (poss == null) {
            poss = ballEntity.getComponent(PossessionComponent.class); // the action system adds it on its first tick
        }
        if (poss != null) {
            read();
        }
        if (!ended && world.tickCount() >= in.params().maxTicks()) {
            timeUp();
            end();
        }
    }

    /** The time ran out with the drill unfinished: the open rep or runs are scored as failed. */
    void timeUp() {
    }

    final void end() {
        if (!ended) {
            ended = true;
            marks.add(new SceneMark(world.tickCount(), SceneMark.Kind.DRILL_END, 0));
        }
    }

    final boolean ended() {
        return ended;
    }

    // ---- helpers for the scripts -------------------------------------------------------------------------------

    final long id(int i) {
        return men.get(i).participantId();
    }

    final int indexOf(SceneParticipant.Role role) {
        for (int i = 0; i < men.size(); i++) {
            if (men.get(i).role() == role) {
                return i;
            }
        }
        return -1;
    }

    final List<Integer> indicesOf(SceneParticipant.Role role) {
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i < men.size(); i++) {
            if (men.get(i).role() == role) {
                out.add(i);
            }
        }
        return out;
    }

    final int manOfIdentity(int index) {
        for (int i = 0; i < identity.length; i++) {
            if (identity[i] == index) {
                return i;
            }
        }
        return -1;
    }

    final double dist(int i) {
        return StrictMath.hypot(ball.x - body[i].x, ball.y - body[i].y);
    }

    final double seconds(long ticks) {
        return ticks / (double) hz;
    }

    final boolean off(int i) {
        return injury[i].isOff();
    }

    /** Puts the ball at rest at (x, y), out of any keeper's hands (the trainer rolls out a new ball). */
    final void placeBall(double x, double y) {
        if (poss != null && poss.held) {
            poss.release();
        }
        ball.x = x;
        ball.y = y;
        ball.z = 0;
        ball.vx = 0;
        ball.vy = 0;
        ball.vz = 0;
        ball.spin = 0;
        ball.state = BallComponent.REST;
    }

    /** The keeper at {@code k} guards the west goal: covers the ball's line and goes to catch a ball coming at him. */
    final void keeper(int k) {
        if (k < 0) {
            return;
        }
        if (poss.held && poss.holderIndex == identity[k]) {
            move[k].stop();
            return;
        }
        double gy = Math.max(-mouth + 0.8, Math.min(mouth - 0.8, ball.y));
        move[k].toward(body[k].x, body[k].y, -hl + 1.2, gy, 3);
        if (!act[k].armed() && ball.x < -hl + 14 && ball.vx < -4) {
            act[k].set(ActionIntent.KEEPER_CATCH, 0, 0, 0, 0, 3 * ARM);
        }
    }

    /** Walks man {@code i} back to his start spot; true when he is there. */
    final boolean walkBack(int i) {
        double d = StrictMath.hypot(spotX[i] - body[i].x, spotY[i] - body[i].y);
        if (d < 0.6) {
            move[i].stop();
            return true;
        }
        move[i].toward(body[i].x, body[i].y, spotX[i], spotY[i], 4);
        return false;
    }

    final void measure(int i, String kind, double value) {
        measures.add(new DrillMeasure(id(i), kind, value));
    }

    final void mark(SceneMark.Kind kind, int i) {
        marks.add(new SceneMark(world.tickCount(), kind, i < 0 ? 0 : id(i)));
    }

    /** The record of man {@code i}'s action with {@code intent} (any, when null) this tick, or null. */
    final ActionRecord record(int i, ActionIntent intent) {
        if (i < 0) {
            return null;
        }
        for (int r = 0; r < actions.recordCount(); r++) {
            ActionRecord rec = actions.record(r);
            if (rec.actor == identity[i] && (intent == null || rec.intent == intent)) {
                return rec;
            }
        }
        return null;
    }

    final SceneResult result() {
        return new SceneResult(in.type(), List.of(), marks, measures, world.tickCount(), world.stateHash(),
                com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine.ENGINE_VERSION);
    }
}
