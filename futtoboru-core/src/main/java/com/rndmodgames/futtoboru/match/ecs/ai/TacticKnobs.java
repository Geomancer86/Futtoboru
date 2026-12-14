package com.rndmodgames.futtoboru.match.ecs.ai;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.BrainProfiles;
import com.rndmodgames.futtoboru.match.ecs.ai.brain.TeamPhase;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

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
 *   <li>per man (place notes add to the side's value for his position): every knob through {@link #of};</li>
 *   <li>per slot (TAC66-10, the roles of the tactic's slots, {@link #withSlots}): roleDuty and roleWidth, read by
 *       {@code TeamTacticsComponent#anchors} as the slot's duty and width; two full backs may differ. TAC66-11, through
 *       {@code TeamTacticsComponent#slotRole}: chaser (DecisionSystem), outletWeight and targetWeight (OnBallRole's
 *       pass choice; UnitDefence leaves the playmaker free), freedom (OffBallRole#anchor), wShot, cutInside and the
 *       slot's crossEarly (OnBallRole).</li>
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
        // TAC66-10 (appended likewise): per slot only (a role of the tactic, TacticKnobs#withSlots): the slot's duty on an
        // anchored shape, a code (0: the shape's own; else Shape.Duty#ofCode), and its width in attack, a factor 1 + v
        ROLE_DUTY("roleDuty"), ROLE_WIDTH("roleWidth"),
        // TAC66-12 (appended likewise): the set-piece routines, codes picking the side's restart tree (0: the base
        // tree; BtLeaves#CORNER_ROUTINES etc. by index + 1): corners (near post, far post, short), free kicks near
        // goal (shoot, cross, work it), throw-ins (long throw)
        CORNER_ROUTINE("cornerRoutine"), FREE_KICK_ROUTINE("freeKickRoutine"), THROW_ROUTINE("throwRoutine"),
        // TAC66-07 (appended likewise): the back four's coordinated step-up for offside (D84 Q-4), a share of
        // AiParams#trapStepM; set by the offsideTrap step's backFour form (a back-four shape under the two-opponent law)
        TRAP_STEP("trapStep"),
        // TAC66-11 (appended likewise): per slot only, the new roles' knobs (each 0 = none): the ball-winner closes
        // down the man on the ball in his zone (chaser), team-mates look for the playmaker (outletWeight) and he takes
        // no man, long balls and crosses go to the target man who holds it up (targetWeight), the free role leaves his
        // spot for the ball side and space (freedom), the wide man who cuts inside shoots more (wShot) and carries the
        // ball in toward goal (cutInside)
        CHASER("chaser"), OUTLET_WEIGHT("outletWeight"), TARGET_WEIGHT("targetWeight"), FREEDOM("freedom"),
        W_SHOT("wShot"), CUT_INSIDE("cutInside"),
        // REV65-11 (appended likewise): per slot only, the disc moved off its spot on the tactics board: the offset of
        // the slot's anchor toward the goal attacked (a share of half the length) and to the left attacking (a share of
        // half the width), read by OffBallRole#anchor on every shape
        SLOT_DEPTH("slotDepth"), SLOT_LATERAL("slotLateral"),
        // TAC66-26 (appended likewise): fluid interchange (0.5 or more: the men swap places inside a zone when one
        // leaves his; AiContext#interchangeSlot, brains.json interchange)
        INTERCHANGE("interchange"),
        // TAC66-27 (appended likewise): the side's set-up defending a corner, a code picking its corner_against tree
        // (0: the base tree; BtLeaves#CORNER_DEFENCES by index + 1: zonal, man for man)
        CORNER_DEFENCE("cornerDefence"),
        // TAC-NE (appended likewise): mixed marking (per unit: a back holds the line and steps across to the man who
        // comes into his zone, goal-side of him when he is behind the line; OffBallRole#defend)
        ZONE_PICK_UP("zonePickUp");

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
    /** TAC66-10: the slots of a shape (keeper first). */
    public static final int SLOTS = 11;
    private static final int PHASES = TeamPhase.values().length;
    private static final int BRAIN_KNOBS = BrainProfiles.KNOBS.size();

    /** placeholder (D30): share of the line height ordered that also holds while the side has the ball. */
    static final double LINE_ATTACK_SHARE = 0.5;

    /** The neutral tactic: every delta 0, the style's own brain profiles, every plan allowed. */
    public static final TacticKnobs NEUTRAL = new TacticKnobs(new double[KNOBS], null, null, null, null, null);

    private final double[] team;
    /** [position][knob]: the side's value plus that position's place note; null when there are no notes. */
    private final double[][] byPosition;
    /**
     * TAC66-10: [slot][knob] the roles' per-slot deltas (on top of the side's and the place note's values); null when
     * no slot has a role, so a tactic without roles plays and hashes as before.
     */
    private final double[][] bySlot;
    /** TAC66-10: the shape whose slots {@link #bySlot} is for (another shape played: no role holds); null with it. */
    private final Shape rolesShape;
    private final String passing;
    private final List<String> plans;
    private final boolean neutral;
    /** [phase][brain knob] delta to {@code brains.json}'s phase knobs. */
    private final double[][] phase = new double[PHASES][BRAIN_KNOBS];
    private final double[] lineByPhase = new double[PHASES];
    private final int extraChasers;

    private TacticKnobs(double[] team, double[][] byPosition, double[][] bySlot, Shape rolesShape, String passing,
            List<String> plans) {
        this.team = team;
        this.byPosition = byPosition;
        this.bySlot = bySlot;
        this.rolesShape = bySlot == null ? null : rolesShape;
        this.passing = passing;
        this.plans = plans == null ? null : List.copyOf(plans);
        boolean zero = byPosition == null && bySlot == null && passing == null && plans == null;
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
        TacticKnobs t = new TacticKnobs(team, byPos, null, null, passing, plans);
        return t.neutral ? NEUTRAL : t;
    }

    /**
     * TAC66-10: this tactic with the roles of the slots of {@code shape} (the tactic's own): slot -> (knob name ->
     * delta), e.g. {@code roleDuty} (a {@code Shape.Duty} code) or {@code roleWidth}. Unknown names, slots out of range
     * and 0 deltas add nothing; this tactic itself when nothing is left, so a tactic without roles plays and hashes as
     * before. The roles hold only while that shape is played.
     */
    public TacticKnobs withSlots(Shape shape, Map<Integer, Map<String, Double>> slots) {
        if (shape == null || (bySlot != null && shape != rolesShape)) {
            return this;
        }
        double[][] s = null;
        if (slots != null) {
            for (Map.Entry<Integer, Map<String, Double>> e : slots.entrySet()) {
                Integer slot = e.getKey();
                if (slot == null || slot < 0 || slot >= SLOTS || e.getValue() == null) {
                    continue;
                }
                for (Map.Entry<String, Double> k : e.getValue().entrySet()) {
                    Knob knob = Knob.of(k.getKey());
                    if (knob == null || k.getValue() == null || k.getValue() == 0) {
                        continue;
                    }
                    if (s == null) {
                        s = bySlot != null ? deepClone(bySlot) : new double[SLOTS][KNOBS];
                    }
                    s[slot][knob.ordinal()] += k.getValue();
                }
            }
        }
        return s == null ? this : new TacticKnobs(team, byPosition, s, shape, passing, plans);
    }

    private static double[][] deepClone(double[][] a) {
        double[][] c = new double[a.length][];
        for (int i = 0; i < a.length; i++) {
            c[i] = a[i].clone();
        }
        return c;
    }

    /**
     * TAC66-14: named knob deltas as an array by {@link Knob} ordinal (unknown names ignored), the form
     * {@link #plus} and {@link StepOrders} take.
     */
    public static double[] deltas(Map<String, Double> knobs) {
        double[] out = new double[KNOBS];
        if (knobs != null) {
            for (Map.Entry<String, Double> e : knobs.entrySet()) {
                Knob k = Knob.of(e.getKey());
                if (k != null && e.getValue() != null) {
                    out[k.ordinal()] += e.getValue();
                }
            }
        }
        return out;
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
        return new TacticKnobs(t, byPos, bySlot, rolesShape, passing, plans);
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

    /** TAC66-10: true when a role sets a value on some slot ({@link #ofSlot}). */
    public boolean hasSlotRoles() {
        return bySlot != null;
    }

    /** TAC66-10: the shape the slot roles are for, or null when there are none. */
    public Shape rolesShape() {
        return rolesShape;
    }

    /** TAC66-10: the role's delta of {@code k} on slot {@code slot} of the shape (0: none). */
    public double ofSlot(Knob k, int slot) {
        return bySlot == null || slot < 0 || slot >= SLOTS ? 0 : bySlot[slot][k.ordinal()];
    }

    /** TAC66-10: the duty code a role gives slot {@code slot} (0: the shape's own; {@code Shape.Duty.ofCode}). */
    public int slotDuty(int slot) {
        return (int) Math.round(ofSlot(Knob.ROLE_DUTY, slot));
    }

    /** TAC66-10: the attack width factor a role gives slot {@code slot} (1: none). */
    public double slotWidth(int slot) {
        return 1 + ofSlot(Knob.ROLE_WIDTH, slot);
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

    /**
     * TAC66-27: the routine code of the tree a side plays when the other side has restart {@code restart} (a
     * {@code RestartType} ordinal): its corner set-up (zonal, man for man), 0 elsewhere or by default.
     */
    public int defenceRoutine(int restart) {
        if (neutral || restart != com.rndmodgames.futtoboru.match.ecs.pitch.RestartType.CORNER_KICK.ordinal()) {
            return 0;
        }
        return (int) Math.round(team[Knob.CORNER_DEFENCE.ordinal()]);
    }

    /**
     * TAC66-07: the back four's step-up ordered (a share of {@code AiParams#trapStepM}), 0 when none: the static line
     * and its jitter play as before.
     */
    public double trapStep() {
        return neutral ? 0 : team[Knob.TRAP_STEP.ordinal()];
    }

    /** TAC66-26: the side plays fluid interchange (the men swap places when one leaves his). */
    public boolean interchange() {
        return !neutral && team[Knob.INTERCHANGE.ordinal()] >= 0.5;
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

    /**
     * placeholder (D30), TAC66-06: the further chasers a side with a press zone sends while the ball is in the zone,
     * on top of its phase's chasers. CAL-PRESS-B: 1 -> 0: the step's own extra chaser (extraChasers 1) now presses
     * only in the zone, so pressHigh sends one more man there, not two (two won ~11 more balls a match in their third).
     */
    public static final int PRESS_ZONE_CHASERS = 0;

    /**
     * TAC66-06: the press zone's depth, metres out from the goal the side attacks: closing down starts once the ball
     * is this near their goal line ({@code attackSign * ballX >= halfLength - pressFromM}). 0 (every tactic without a
     * press step): no zone, the chasers close down anywhere, as before.
     */
    public double pressFromM() {
        return neutral ? 0 : Math.max(0, team[Knob.PRESS_FROM_M.ordinal()]);
    }

    /**
     * TAC66-06: whether the ball at {@code fwd} metres toward the goal attacked (from halfway) is in the press zone of
     * a pitch {@code halfLength} long each way. False without a zone.
     */
    public boolean inPressZone(double fwd, double halfLength) {
        double from = pressFromM();
        return from > 0 && fwd >= halfLength - from;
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
        if (bySlot != null) { // TAC66-10: under a key of its own, only for a tactic with roles
            h.mix("tac.roleShape", rolesShape == null ? -1 : rolesShape.ordinal());
            for (int s = 0; s < SLOTS; s++) {
                for (int k = 0; k < KNOBS; k++) {
                    if (bySlot[s][k] != 0) {
                        h.mix("tac.role", s * KNOBS + k);
                        h.mix("tac.roleValue", bySlot[s][k]);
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
                && Arrays.deepEquals(bySlot, t.bySlot) && rolesShape == t.rolesShape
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
