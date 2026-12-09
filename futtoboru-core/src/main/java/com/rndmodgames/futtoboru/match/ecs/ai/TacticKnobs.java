package com.rndmodgames.futtoboru.match.ecs.ai;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase;

/**
 * TAC-03 (Tactics Core, ECS mapping): one side's tactic as the ECS engine plays it: the named knob deltas of the
 * catalogue's ECS blocks ({@code tactics/options.json}, compiled by {@code engine.tactics.TacticCompiler}), the place
 * notes per position, the passing game (the brain style key of {@code brains.json}) and the planned moves allowed.
 * {@code match.ecs} never reads game data: the adapter builds this from the compiled tactic. Immutable.
 *
 * <p><b>Neutral is exact.</b> Every delta is added (0 adds nothing) or used as {@code 1 + delta} on a product (times
 * 1.0 is exact), and the neutral tactic ({@link #NEUTRAL}) leaves every phase knob array as {@code brains.json} gives
 * it, so the default tactic plays bit for bit as before TAC-03 and hashes as before (nothing is mixed for it).
 *
 * <p><b>Where each knob goes</b> (placeholder numbers, D30):
 * <ul>
 *   <li>per phase ({@link #phaseDelta}): spreadAttack (attacking spread, build-up and final third), lateralPull
 *       (attacking ball pull), markWeight (defending phases), extraChasers (defending phases), lineBiasM (the line
 *       height, full when defending, half when attacking);</li>
 *   <li>utility multipliers ({@code 1 + delta}): passFactor (ground and through passes), dribbleFactor, loftUtility,
 *       clearUtility, crossEarly (cross weight and the depth crosses start from);</li>
 *   <li>per man (place notes add to the side's value for his position): every knob through {@link #of}.</li>
 * </ul>
 * The toss knobs (tossWindFirst, tossKickOff) are read by the game before kick-off, not here.
 */
public final class TacticKnobs {

    /** The knob names the engine maps (the catalogue's {@code knobs} list); unknown names are ignored. */
    public enum Knob {
        CENTRE_HALF_DEPTH_M("centreHalfDepthM"), CHARGE_KEEPER_RANGE("chargeKeeperRange"),
        CLEAR_UTILITY("clearUtility"), CORNER_TAKER_HALF_BACK("cornerTakerHalfBack"), CROSS_EARLY("crossEarly"),
        CROSS_FIELD_WEIGHT("crossFieldWeight"), DRIBBLE_FACTOR("dribbleFactor"), EXTRA_CHASERS("extraChasers"),
        FATIGUE_RATE("fatigueRate"), KEEPER_THROW_WEIGHT("keeperThrowWeight"), LATERAL_PULL("lateralPull"),
        LINE_BIAS_M("lineBiasM"), LOFT_UTILITY("loftUtility"), MARK_WEIGHT("markWeight"),
        OFFSIDE_LINE_NOISE("offsideLineNoise"), PASS_FACTOR("passFactor"), PUSH_ATTACK_M("pushAttackM"),
        RESERVE_SPEND("reserveSpend"), SCREEN_RUNS("screenRuns"), SHADOW_WEIGHT("shadowWeight"),
        SHORT_PASS_BIAS_M("shortPassBiasM"), SPREAD_ATTACK("spreadAttack"), TOSS_KICK_OFF("tossKickOff"),
        TOSS_WIND_FIRST("tossWindFirst"), WING_HALF_WIDTH("wingHalfWidth"),
        // ERA-25 (appended so the older knobs keep their hash numbers): the centre-half as a third back (0.5 or more:
        // he plays in the back line and takes the centre forward, the full backs go out to the wingers; OffBallRole,
        // UnitDefence), and the free-kick specialist (0.5 or more: the side's best free kicker takes every free kick
        // and shoots from further; SetPieceRole)
        THIRD_BACK("thirdBack"), FREE_KICK_SPECIALIST("freeKickSpecialist"),
        // ENG-SIGHT-c (appended likewise): the back line's place along the pitch, metres toward the goal attacked
        // (OffBallRole); the share (0..1) of his ground the keeper gives up, staying nearer his line (KeeperRole); the
        // wingers' width when attacking, a factor 1 + v (OffBallRole). Set by the sides' sight adaptation in fog and
        // dusk ({@link SightAdaptation}); no catalogue step uses them yet
        BACK_LINE_M("backLineM"), KEEPER_HOME("keeperHome"), WINGER_WIDTH("wingerWidth"),
        // TAC66-01 (appended likewise): the full backs' duty on an anchored shape, a code (0: the shape's own; 1 stay,
        // 2 push, 3 overlap; Shape.Duty#fullBack). Set by the catalogue's fullBacks steps (TeamTacticsComponent#anchors)
        FULL_BACK_DUTY("fullBackDuty"),
        // TAC66-04 (appended likewise): the modern settings' knobs, named by the catalogue's rows (needsEngine until
        // each ECS card TAC66-05..08 reads them): closing down starts past this depth (m), time on the ball before the
        // pass (-1 patient, 1 quick), the counter-attack window, keeping the ball when ahead, slower dead balls (s)
        PRESS_FROM_M("pressFromM"), TEMPO("tempo"), COUNTER_S("counterS"), KEEP_BALL("keepBall"),
        RESTART_DELAY_S("restartDelayS"),
        // TAC66-12 (appended likewise): the set-piece routines, codes picking the side's restart tree (0: the base
        // tree; BtLeaves#CORNER_ROUTINES etc. by index + 1): corners (near post, far post, short), free kicks near
        // goal (shoot, cross, work it), throw-ins (long throw)
        CORNER_ROUTINE("cornerRoutine"), FREE_KICK_ROUTINE("freeKickRoutine"), THROW_ROUTINE("throwRoutine");

        public final String id;

        Knob(String id) {
            this.id = id;
        }

        /** @return the knob named {@code id}, or null */
        public static Knob of(String id) {
            for (Knob k : values()) {
                if (k.id.equals(id)) {
                    return k;
                }
            }
            return null;
        }
    }

    private static final int KNOBS = Knob.values().length;
    private static final int POSITIONS = Position.values().length;
    private static final int PHASES = TeamPhase.values().length;
    private static final int BRAIN_KNOBS = BrainProfiles.KNOBS.size();

    /** placeholder (D30): share of the line height ordered that also holds while the side has the ball. */
    static final double LINE_ATTACK_SHARE = 0.5;

    /** The neutral tactic: every delta 0, the style's own brain profiles, every plan allowed. */
    public static final TacticKnobs NEUTRAL = new TacticKnobs(new double[KNOBS], null, null, null);

    private final double[] team;
    /** [position][knob]: the side's value plus that position's place note; null when there are no notes. */
    private final double[][] byPosition;
    private final String passing;
    private final List<String> plans;
    private final boolean neutral;
    /** [phase][brain knob] delta to {@code brains.json}'s phase knobs. */
    private final double[][] phase = new double[PHASES][BRAIN_KNOBS];
    private final double[] lineByPhase = new double[PHASES];
    private final int extraChasers;

    private TacticKnobs(double[] team, double[][] byPosition, String passing, List<String> plans) {
        this.team = team;
        this.byPosition = byPosition;
        this.passing = passing;
        this.plans = plans == null ? null : List.copyOf(plans);
        boolean zero = byPosition == null && passing == null && plans == null;
        for (double v : team) {
            zero &= v == 0;
        }
        this.neutral = zero;
        this.extraChasers = (int) Math.round(team[Knob.EXTRA_CHASERS.ordinal()]);
        for (TeamPhase ph : TeamPhase.values()) {
            int p = ph.ordinal();
            boolean attack = ph == TeamPhase.BUILD_UP || ph == TeamPhase.FINAL_THIRD;
            boolean defend = ph == TeamPhase.DEFEND_SHAPE || ph == TeamPhase.PRESS || ph == TeamPhase.LOST_BALL
                    || ph == TeamPhase.SET_PIECE_AGAINST;
            if (attack) {
                phase[p][BrainProfiles.K_SPREAD_COMBINATION] = value(Knob.SPREAD_ATTACK);
                phase[p][BrainProfiles.K_SPREAD_DRIBBLING] = value(Knob.SPREAD_ATTACK);
                phase[p][BrainProfiles.K_LATERAL] = value(Knob.LATERAL_PULL);
                lineByPhase[p] = LINE_ATTACK_SHARE * value(Knob.LINE_BIAS_M);
            }
            if (defend) {
                phase[p][BrainProfiles.K_MARK_WEIGHT] = value(Knob.MARK_WEIGHT);
                lineByPhase[p] = value(Knob.LINE_BIAS_M);
                if (ph != TeamPhase.SET_PIECE_AGAINST) {
                    phase[p][BrainProfiles.K_EXTRA_CHASERS] = extraChasers;
                }
            }
        }
    }

    /**
     * The side's tactic from named deltas.
     *
     * @param knobs    knob name -> delta for the whole side (the place notes not included)
     * @param notes    position -> (knob name -> delta) of its place note; null or empty: none
     * @param passing  the passing game's step id (a {@code brains.json} profile style when it has profiles of its
     *                 own); null: the style's own
     * @param plans    the planned moves allowed, or null for the profiles' own
     */
    public static TacticKnobs of(Map<String, Double> knobs, Map<Position, Map<String, Double>> notes, String passing,
            List<String> plans) {
        double[] team = new double[KNOBS];
        if (knobs != null) {
            for (Map.Entry<String, Double> e : knobs.entrySet()) {
                Knob k = Knob.of(e.getKey());
                if (k != null && e.getValue() != null) {
                    team[k.ordinal()] += e.getValue();
                }
            }
        }
        double[][] byPos = null;
        if (notes != null && !notes.isEmpty()) {
            byPos = new double[POSITIONS][];
            for (int p = 0; p < POSITIONS; p++) {
                byPos[p] = team.clone();
            }
            for (Map.Entry<Position, Map<String, Double>> n : notes.entrySet()) {
                if (n.getKey() == null || n.getValue() == null) {
                    continue;
                }
                for (Map.Entry<String, Double> e : n.getValue().entrySet()) {
                    Knob k = Knob.of(e.getKey());
                    if (k != null && e.getValue() != null) {
                        byPos[n.getKey().ordinal()][k.ordinal()] += e.getValue();
                    }
                }
            }
        }
        TacticKnobs t = new TacticKnobs(team, byPos, passing, plans);
        return t.neutral ? NEUTRAL : t;
    }

    /**
     * ENG-SIGHT-c: this tactic with deltas added: {@code side[k]} to the side's value of knob k (by ordinal), and
     * {@code byPosition[p][k]} to position p's (null: each position takes the side's delta). This tactic itself when
     * every delta is 0, so a side that does not adapt plays and hashes as before.
     */
    public TacticKnobs plus(double[] side, double[][] byPosition) {
        boolean zero = true;
        for (int k = 0; k < KNOBS; k++) {
            zero &= side[k] == 0;
        }
        if (byPosition != null) {
            for (int p = 0; p < POSITIONS; p++) {
                for (int k = 0; k < KNOBS; k++) {
                    zero &= byPosition[p][k] == 0;
                }
            }
        }
        if (zero) {
            return this;
        }
        double[] t = team.clone();
        for (int k = 0; k < KNOBS; k++) {
            t[k] += side[k];
        }
        double[][] byPos = null;
        if (this.byPosition != null || byPosition != null) {
            byPos = new double[POSITIONS][];
            for (int p = 0; p < POSITIONS; p++) {
                byPos[p] = this.byPosition != null ? this.byPosition[p].clone() : team.clone();
                for (int k = 0; k < KNOBS; k++) {
                    byPos[p][k] += byPosition != null ? byPosition[p][k] : side[k];
                }
            }
        }
        return new TacticKnobs(t, byPos, passing, plans);
    }

    /** True when nothing differs from the default tactic (every delta 0, no note, no style, no plan list). */
    public boolean neutral() {
        return neutral;
    }

    /** The side's delta of {@code k} (place notes not included). */
    public double value(Knob k) {
        return team[k.ordinal()];
    }

    /** The delta of {@code k} for a man playing at {@code at}: the side's plus his place's note. */
    public double of(Knob k, Position at) {
        return byPosition == null || at == null ? team[k.ordinal()] : byPosition[at.ordinal()][k.ordinal()];
    }

    /** ERA-25: the centre-half plays as a third back (the 1925 stopper; the W-M's centre-back). */
    public boolean thirdBack() {
        return !neutral && team[Knob.THIRD_BACK.ordinal()] >= 0.5;
    }

    /**
     * TAC66-01: the full backs' duty code ordered by the {@code fullBacks} setting: 0 the shape's own duty, else
     * {@code Shape.Duty.fullBack(code)} (1 stay, 2 push, 3 overlap).
     */
    public int fullBackDuty() {
        return neutral ? 0 : (int) Math.round(team[Knob.FULL_BACK_DUTY.ordinal()]);
    }

    /**
     * TAC66-12: the routine code for a restart's tree (0: the base tree): {@code restart} a {@code RestartType}
     * ordinal; corners, free kicks and throw-ins have routines, other restarts 0.
     */
    public int routine(int restart) {
        if (neutral) {
            return 0;
        }
        Knob k = restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.CORNER_KICK.ordinal()
                ? Knob.CORNER_ROUTINE
                : restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.FREE_KICK.ordinal()
                        ? Knob.FREE_KICK_ROUTINE
                        : restart == com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.THROW_IN.ordinal()
                                ? Knob.THROW_ROUTINE : null;
        return k == null ? 0 : (int) Math.round(team[k.ordinal()]);
    }

    /** ERA-25: the side's best free kicker takes every free kick it is given. */
    public boolean freeKickSpecialist() {
        return !neutral && team[Knob.FREE_KICK_SPECIALIST.ordinal()] >= 0.5;
    }

    /** The passing game's step id (a brain style key), or null for the style's own profiles. */
    public String passing() {
        return passing;
    }

    /** The planned moves allowed, or null when the profiles' own apply. */
    public List<String> plans() {
        return plans;
    }

    /** Delta of brain knob {@code k} ({@code BrainProfiles.K_*}) in phase {@code phase} (ordinal). */
    public double phaseDelta(int phase, int k) {
        return this.phase[phase][k];
    }

    /** The line height ordered in phase {@code phase} (ordinal), metres toward the goal attacked. */
    public double lineBias(int phase) {
        return lineByPhase[phase];
    }

    /** The extra chasers ordered (closing down), whole men. */
    public int extraChasers() {
        return extraChasers;
    }

    /** Mixes every value that can change play (call only for a tactic that is not {@link #neutral()}). */
    public void hashInto(StateHash h) {
        for (int k = 0; k < KNOBS; k++) {
            if (team[k] != 0) {
                h.mix("tac.knob", k);
                h.mix("tac.knobValue", team[k]);
            }
        }
        if (byPosition != null) {
            for (int p = 0; p < POSITIONS; p++) {
                for (int k = 0; k < KNOBS; k++) {
                    if (byPosition[p][k] != team[k]) {
                        h.mix("tac.note", p * KNOBS + k);
                        h.mix("tac.noteValue", byPosition[p][k]);
                    }
                }
            }
        }
        if (passing != null) {
            h.mix("tac.passing", passing.hashCode());
        }
        if (plans != null) {
            h.mix("tac.plans", plans.hashCode());
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TacticKnobs t)) {
            return false;
        }
        return Arrays.equals(team, t.team) && Arrays.deepEquals(byPosition, t.byPosition)
                && java.util.Objects.equals(passing, t.passing) && java.util.Objects.equals(plans, t.plans);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(team) * 31 + java.util.Objects.hashCode(passing);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("TacticKnobs");
        for (Knob k : Knob.values()) {
            if (team[k.ordinal()] != 0) {
                sb.append(' ').append(k.id).append('=').append(team[k.ordinal()]);
            }
        }
        if (passing != null) {
            sb.append(" passing=").append(passing);
        }
        return sb.toString();
    }
}
