package com.rndmodgames.futtoboru.match.ecs.scene;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchEngine;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchResult;
import com.rndmodgames.futtoboru.match.ecs.MatchWorld;
import com.rndmodgames.futtoboru.match.ecs.PhysicsParams;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.Lineup;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;

/**
 * R-06a, the scene entry point (RECRUITMENT_AND_TRIALS.md §5.5): a {@link SceneInput} becomes a {@link SceneResult},
 * headless and seeded like {@link EcsMatchEngine}. {@link #start} readies the scene to be watched tick by tick (the
 * viewer steps {@link Live#tick()}); played to its end it gives exactly the result of {@link #play}.
 *
 * The scene's stream is {@code root.fork(input.forkName())}. Drills are scripted ({@link Drills}); a trial match is
 * the ECS match itself (11 v 11, the 1888 Laws, short halves) between side A (home) and side B (away), each side's
 * men in their sheet's slot order and stand-ins in the slots left empty. {@link SceneType#PRACTICE_GAME} (ENG-NVN) is
 * the same match with small sides: each side is exactly its participants (1 to 11, uneven allowed) in
 * {@link Lineup#small} places, with a keeper in slot 0 when one of its men has {@link SceneParticipant.Role#KEEPER},
 * else none.
 */
public final class TrialScenes {

    private TrialScenes() {
    }

    /** One scene in progress: {@link #tick()} until {@link #finished()}, then {@link #result()}. */
    public interface Live {
        SceneInput input();

        /** The scene's world (the viewer draws it). */
        MatchWorld world();

        void tick();

        boolean finished();

        long ticksDone();

        /** The most ticks the scene can last (a drill usually ends sooner). */
        long maxTicks();

        SceneResult result();

        /** The x the camera should frame now (view only). */
        double focusX();

        /** The scene's participant for a drawn man (team ordinal 0 home / 1 away, his slot), or null. */
        SceneParticipant participant(int team, int slot);
    }

    /** Plays the whole scene headless. */
    public static SceneResult play(SceneInput input, RandomSource root) {
        Live live = start(input, root);
        while (!live.finished()) {
            live.tick();
        }
        return live.result();
    }

    /** Readies the scene to be played tick by tick. */
    public static Live start(SceneInput input, RandomSource root) {
        if (input == null || root == null) {
            throw new IllegalArgumentException("input and root are required");
        }
        RandomSource rng = root.fork(input.forkName());
        if (input.type() == SceneType.TRIAL_MATCH || input.type() == SceneType.PRACTICE_GAME) {
            return new MatchLive(input, rng);
        }
        return new DrillLive(Drills.of(input, rng, new PhysicsParams()));
    }

    // ---- drills ---------------------------------------------------------------------------------------------------

    private static final class DrillLive implements Live {
        private final Drill drill;

        DrillLive(Drill drill) {
            this.drill = drill;
        }

        @Override
        public SceneInput input() {
            return drill.in;
        }

        @Override
        public MatchWorld world() {
            return drill.world;
        }

        @Override
        public void tick() {
            drill.tick();
        }

        @Override
        public boolean finished() {
            return drill.ended();
        }

        @Override
        public long ticksDone() {
            return drill.world.tickCount();
        }

        @Override
        public long maxTicks() {
            return drill.in.params().maxTicks();
        }

        @Override
        public SceneResult result() {
            if (!finished()) {
                throw new IllegalStateException("the scene is not over");
            }
            return drill.result();
        }

        @Override
        public double focusX() {
            return drill.focusX();
        }

        @Override
        public SceneParticipant participant(int team, int slot) {
            int seen = 0;
            for (int i = 0; i < drill.men.size(); i++) {
                if (drill.team[i].ordinal() == team && seen++ == slot) {
                    return drill.men.get(i);
                }
            }
            return null;
        }
    }

    // ---- the trial match ------------------------------------------------------------------------------------------

    private static final class MatchLive implements Live {
        private final SceneInput input;
        private final EcsMatchEngine.Live live;
        private final SceneParticipant[][] slots = new SceneParticipant[2][];

        MatchLive(SceneInput input, RandomSource rng) {
            this.input = input;
            Shape shape = Shape.TWO_THREE_FIVE;
            TeamSheet a;
            TeamSheet b;
            String key;
            if (input.type() == SceneType.PRACTICE_GAME) {
                a = small(SceneParticipant.Side.A, 0);
                b = small(SceneParticipant.Side.B, 1);
                key = "practice:";
            } else {
                List<AthleteInputs> la = new ArrayList<>();
                List<AthleteInputs> lb = new ArrayList<>();
                slots[0] = new SceneParticipant[11];
                slots[1] = new SceneParticipant[11];
                fill(shape, SceneParticipant.Side.A, la, slots[0]);
                fill(shape, SceneParticipant.Side.B, lb, slots[1]);
                a = new TeamSheet(shape, la);
                b = new TeamSheet(shape, lb);
                key = "trial:";
            }
            int half = input.params().halfMinutes() > 0 ? input.params().halfMinutes()
                    : SceneParams.DEFAULT_HALF_MINUTES;
            EcsMatchInput match = new EcsMatchInput(key + input.forkName(), input.pitch(), 0.0, half,
                    new EcsMatchInput.Side(a, TeamStyle.DRIBBLING), new EcsMatchInput.Side(b, TeamStyle.DRIBBLING),
                    false, Math.max(1, input.spectators()));
            this.live = new EcsMatchEngine().start(match, rng);
        }

        /**
         * ENG-NVN: a practice side, exactly its participants: the first {@link SceneParticipant.Role#KEEPER} keeps goal
         * (slot 0), the rest in their order take the other places; no keeper among them: an all-outfield side.
         */
        private TeamSheet small(SceneParticipant.Side side, int t) {
            List<SceneParticipant> mine = new ArrayList<>();
            SceneParticipant keeper = null;
            for (SceneParticipant p : input.participants()) {
                if (p.side() != side) {
                    continue;
                }
                if (keeper == null && p.role() == SceneParticipant.Role.KEEPER) {
                    keeper = p;
                } else {
                    mine.add(p);
                }
            }
            if (keeper != null) {
                mine.add(0, keeper);
            }
            if (mine.size() < Lineup.MIN_SIZE || mine.size() > Lineup.MAX_SIZE) {
                throw new IllegalArgumentException("a practice side has 1 to 11 men, side " + side + " has "
                        + mine.size());
            }
            Lineup places = Lineup.small(mine.size(), keeper != null);
            slots[t] = mine.toArray(new SceneParticipant[0]);
            List<AthleteInputs> out = new ArrayList<>(mine.size());
            for (int s = 0; s < mine.size(); s++) {
                AthleteInputs in = mine.get(s).athlete();
                com.rndmodgames.futtoboru.data.Position pos = places.slot(s).position();
                out.add(in.position() == pos ? in : repositioned(in, pos));
            }
            return TeamSheet.smallSided(out, keeper != null);
        }

        private void fill(Shape shape, SceneParticipant.Side side, List<AthleteInputs> out, SceneParticipant[] who) {
            List<SceneParticipant> mine = new ArrayList<>();
            for (SceneParticipant p : input.participants()) {
                if (p.side() == side) {
                    mine.add(p);
                }
            }
            for (int s = 0; s < 11; s++) {
                if (s < mine.size()) {
                    SceneParticipant p = mine.get(s);
                    who[s] = p;
                    AthleteInputs in = p.athlete();
                    out.add(in.position() == shape.slot(s).position() ? in : repositioned(in, shape.slot(s).position()));
                } else {
                    out.add(AthleteInputs.stub(shape.slot(s).position()));
                }
            }
        }

        private static AthleteInputs repositioned(AthleteInputs a, com.rndmodgames.futtoboru.data.Position pos) {
            return new AthleteInputs(pos, a.speed(), a.acceleration(), a.dexterity(), a.stamina(), a.endurance(),
                    a.strength(), a.age(), a.condition(), a.shinPads(), a.kicking(), a.technique(), a.heading(),
                    a.handling(), a.dribbling(), a.tackling(), a.concentration(), a.traits());
        }

        @Override
        public SceneInput input() {
            return input;
        }

        @Override
        public MatchWorld world() {
            return live.world();
        }

        @Override
        public void tick() {
            live.tick();
        }

        /** The match's own per-tick step: what the viewer must run so the watched match is the recorded one. */
        EcsMatchEngine.Live match() {
            return live;
        }

        @Override
        public boolean finished() {
            return live.finished();
        }

        @Override
        public long ticksDone() {
            return live.ticksDone();
        }

        @Override
        public long maxTicks() {
            return live.totalTicks();
        }

        @Override
        public SceneResult result() {
            EcsMatchResult r = live.result();
            MatchEventLog log = live.events();
            List<MatchEvent> events = new ArrayList<>(log.size());
            for (int i = 0; i < log.size(); i++) {
                events.add(log.get(i));
            }
            List<DrillMeasure> measures = new ArrayList<>();
            for (int t = 0; t < 2; t++) {
                for (int s = 0; s < slots[t].length; s++) {
                    SceneParticipant p = slots[t][s];
                    if (p == null || p.role() != SceneParticipant.Role.TRIALIST) {
                        continue;
                    }
                    int ref = MatchEvent.ref(t, s);
                    int touches = 0;
                    for (MatchEvent e : events) {
                        touches += e.actor() == ref ? 1 : 0;
                    }
                    measures.add(new DrillMeasure(p.participantId(), DrillMeasure.TOUCHES, touches));
                }
            }
            List<SceneMark> marks = List.of(new SceneMark(0, SceneMark.Kind.DRILL_START, 0),
                    new SceneMark(r.ticks(), SceneMark.Kind.DRILL_END, 0));
            return new SceneResult(input.type(), events, marks, measures, r.ticks(), r.finalStateHash(),
                    r.engineVersion());
        }

        @Override
        public double focusX() {
            return Double.NaN; // the match camera follows the ball
        }

        @Override
        public SceneParticipant participant(int team, int slot) {
            return team >= 0 && team < 2 && slot >= 0 && slot < slots[team].length ? slots[team][slot] : null;
        }
    }
}
