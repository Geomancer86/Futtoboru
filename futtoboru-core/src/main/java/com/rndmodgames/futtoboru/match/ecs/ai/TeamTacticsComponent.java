package com.rndmodgames.futtoboru.match.ecs.ai;

import com.badlogic.ashley.core.Component;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.HashedComponent;
import com.rndmodgames.futtoboru.match.ecs.StateHash;
import com.rndmodgames.futtoboru.match.ecs.body.Lineup;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.MatchEnds;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * One side's tactics (E-15), on that side's {@code SpawnRole.TEAM} entity: the shape and style picked before the match
 * (no tactics changes yet), the direction it attacks this half, and who plays in which slot now. A player is
 * identified by his original slot ({@code BodyComponent.slot}, the team-sheet order).
 *
 * <p>Playing short (V2 §2.7, no substitutes in 1888-89): when a player goes off, the hole is filled from the front,
 * keeper first, then backs, then halves (a forward drops back); the forward line plays with one man fewer. A passenger
 * swaps to a wing (period reports put the hurt man out on the wing).
 */
public final class TeamTacticsComponent implements Component, HashedComponent {

    public static final int NO_SLOT = -1;

    public final Team team;
    /** Shape and style change only through {@link #applyPending()} (F-01), at a dead ball. */
    public Shape shape;
    public TeamStyle style;
    /** The side's half-time instruction. */
    public TeamInstruction instruction = TeamInstruction.NONE;
    /** F-16: the talk in force (second half) and what it does at the score it was taken at. */
    public TeamTalk talk = TeamTalk.NONE;
    public TeamTalk.Effect talkEffect = TeamTalk.Effect.NONE;
    private TeamTalk pendingTalk;
    private Shape pendingShape;
    private TeamStyle pendingStyle;
    private TeamInstruction pendingInstruction;
    /** +1 when attacking the EAST goal (+x), -1 when attacking WEST. Follows the laws' ends (half-time). */
    public int attackSign;
    /** ENG-NVN: men on the side's sheet (11 at eleven a side). */
    public final int size;
    /** ENG-NVN: a small side's own places (fixed: no shape change); null at eleven a side (the shape's). */
    private final Lineup small;
    /** The places played now: the shape's, or {@link #small}'s. */
    private Lineup lineup;
    /** Shape slot played now by the player of original slot k, or {@link #NO_SLOT} when he is off. */
    public final int[] slotOf;
    /** Players of this side already handled as off / moved as passengers (bit per original slot). */
    public int offMask, passengerMask;
    /**
     * SUB-05c (D73, ERA_RULES_1946_1966.md 6.4): original slot of the outfield man who took the gloves when the keeper
     * was replaced by an outfield substitute (he keeps goal, the substitute plays his place), -1 none. Kept through
     * every later relayout (a substitution, a change of shape).
     */
    public int gloves = -1;
    /** Original slot of the player who takes the current restart, -1 none. */
    public int restartTaker = -1;
    /** Ready tick of the restart {@link #restartTaker} was picked for (identifies the dead ball). */
    public long takerForRestart = Long.MIN_VALUE;
    /**
     * ECS-PEN-TAKER: original slots in the order they take a penalty kick (the sheet's penalty man first); the first
     * still on the field takes it. Empty: the nearest outfielder. Fixed before kick-off (an input, not hashed).
     */
    public int[] penaltyOrder = new int[0];
    /**
     * TAC66-12: the corner, free-kick and long-throw men and the named man-marker the sheet names (original slots);
     * {@link NamedTakers#NONE}: the best by attribute, as before. Fixed before kick-off; hashed only when set.
     */
    public NamedTakers takers = NamedTakers.NONE;
    /** TAC66-12: original slots a substitute has taken over (bit per slot): the man named there has gone. */
    public int replacedMask;
    /**
     * TAC-03: the side's tactic as the engine plays it, by {@link TeamInstruction} ordinal: entry 0 is the tactic
     * picked before the match; entry k the same tactic with order k's setting handed to the order (the order sets
     * that setting's step and plays it through its own B-17 numbers), so an order changes the active step. Fixed
     * before kick-off (an input); the one in force is hashed through {@link #knobs()} when not neutral.
     */
    private TacticKnobs[] tacticByOrder = NEUTRAL_ORDERS;
    /** TAC66-14: the steps the side may be ordered in play, fixed before kick-off (an input, not hashed). */
    private StepOrders stepOrders = StepOrders.NONE;
    /** TAC66-14: the step code ordered per setting id, in id order; their summed deltas (null: none ordered). */
    private final java.util.TreeMap<String, Integer> stepsInForce = new java.util.TreeMap<>();
    private double[] stepSum;
    private int stepVersion;
    /** TAC66-14: the tactic in force with the steps added, built once per base and change (never hashed itself). */
    private TacticKnobs stepBase, stepBuilt;
    private int stepBuiltVersion = -1;
    /**
     * TAC-05: the captain's book plans by order, by book slot ({@link CaptainBook#PLAN} = {@link #tacticByOrder});
     * null entries: no such plan (a switch to it keeps the tactic). Fixed before kick-off.
     */
    private final TacticKnobs[][] bookTactics = new TacticKnobs[CaptainBook.SLOTS][];
    /** TAC-05: the book slot in force (the plan until the captain switches), and one held for the era's moment. */
    private int bookSlot = CaptainBook.PLAN;
    private int pendingBookSlot = -1;
    /** TAC-03: a style order was put in force: the brain profiles follow the ordered style, not the passing game. */
    public boolean styleOrdered;
    /** TAC-08: how well the side knows its tactics and its men each other (an input, fixed before kick-off). */
    private TeamUnderstanding understanding = TeamUnderstanding.NEUTRAL;
    /** TAC-08: the shape and style at kick-off (a change plays the ordered tactic's own familiarity, C8). */
    private final Shape kickOffShape;
    private final TeamStyle kickOffStyle;
    /** TAC-08: the tick a confusion spell ends ("the men lost their places for a spell"); hashed when not neutral. */
    public long confusedUntil = Long.MIN_VALUE;
    /** TAC-08: the tick the current spell began (its drift pattern). */
    public long confusedFrom = Long.MIN_VALUE;
    /** TAC-08: the confusion spells so far. */
    public int spells;
    /** TAC66-07: the tick the back four's current step-up (offside trap) was called; hashed once one was called. */
    public long trapFrom = Long.MIN_VALUE;
    /** TAC66-07: the back four holds the stepped-up line until this tick. */
    public long trapUntil = Long.MIN_VALUE;

    /** ENG-SIGHT-c: how the side adapts to the day's murk (null: a clear day, it never does). Fixed before kick-off. */
    private SightAdaptation sight;
    /** ENG-SIGHT-c: the murk level now (0 .. steps) and the match minute it was read at. */
    private int sightLevel;
    private double sightMinute;
    /** ENG-SIGHT-c: the last adapted tactic and what it was built from (rebuilt only when one of them changes). */
    private TacticKnobs sightBase;
    private TacticKnobs sightBuilt;
    private TeamInstruction sightOrder;
    private TeamStyle sightStyle;
    private int sightBuiltLevel = -1;
    /** ENG-SIGHT-c (read only, the report): the largest shift the side made, its cause, and whether an order held it. */
    private double sightPeak;
    private SightAdaptation.Cause sightPeakCause;
    private boolean sightPeakHeld;
    /** ORD-FOG: the secretary's order for a murky day (fixed before kick-off), and the one in force at the peak. */
    private com.rndmodgames.futtoboru.data.MurkOrder murkOrder = com.rndmodgames.futtoboru.data.MurkOrder.CAPTAIN;
    private com.rndmodgames.futtoboru.data.MurkOrder sightPeakOrder;

    private static final TacticKnobs[] NEUTRAL_ORDERS = neutralOrders();

    private static TacticKnobs[] neutralOrders() {
        TacticKnobs[] n = new TacticKnobs[TeamInstruction.values().length];
        java.util.Arrays.fill(n, TacticKnobs.NEUTRAL);
        return n;
    }

    public TeamTacticsComponent(Team team, Shape shape, TeamStyle style, MatchEnds ends) {
        this(team, shape, style, ends, null);
    }

    /**
     * ENG-NVN: a side playing {@code places}; null or eleven in {@code shape}'s own places: the shape's (orders may
     * change it). Any other lineup is a small side's, kept all match.
     */
    public TeamTacticsComponent(Team team, Shape shape, TeamStyle style, MatchEnds ends, Lineup places) {
        if (team == null || shape == null || style == null || ends == null) {
            throw new IllegalArgumentException("team, shape, style and ends are required");
        }
        this.team = team;
        this.shape = shape;
        this.style = style;
        this.small = places == null || places.equals(Lineup.of(shape)) ? null : places;
        this.lineup = small != null ? small : Lineup.of(shape);
        this.size = lineup.size();
        this.slotOf = new int[size];
        this.kickOffShape = shape;
        this.kickOffStyle = style;
        setEnds(ends);
        for (int k = 0; k < size; k++) {
            slotOf[k] = k;
        }
    }

    /** ENG-NVN: the place of shape slot {@code s} now (position, kick-off spot). */
    public Shape.Slot slot(int s) {
        return lineup.slot(s);
    }

    /**
     * TAC65-05: the spots per phase and duties of the shape played now; null for a small side (its own places) and for
     * the shapes without anchors. TAC66-01: the full backs play the duty the tactic in force orders
     * ({@code fullBacks} stay / push / overlap); its neutral {@code asShape} step keeps the shape's own.
     */
    public Shape.Anchors anchors() {
        if (small != null) {
            return null;
        }
        TacticKnobs ordered = orderedKnobs();
        Shape.Anchors base = shape.anchors(Shape.Duty.fullBack(ordered.fullBackDuty()));
        if (base == null || !ordered.hasSlotRoles() || ordered.rolesShape() != shape) {
            return base;
        }
        // TAC66-10: the roles of the tactic's slots (a duty and a width each), on top of the full backs' setting
        if (rolesFor != ordered || rolesBase != base) {
            Shape.Duty[] duties = new Shape.Duty[TacticKnobs.SLOTS];
            double[] widths = new double[TacticKnobs.SLOTS];
            for (int s = 0; s < TacticKnobs.SLOTS; s++) {
                duties[s] = Shape.Duty.ofCode(ordered.slotDuty(s));
                widths[s] = ordered.slotWidth(s);
            }
            rolesFor = ordered;
            rolesBase = base;
            rolesBuilt = base.withRoles(duties, widths);
        }
        return rolesBuilt;
    }

    /**
     * TAC66-11: the value a role of the tactic in force sets for knob {@code k} on shape slot {@code slot} (0: none).
     * 0 for a small side, for a tactic without roles and when another shape than the roles' is played, so every
     * reader is exact for a sheet without roles.
     */
    public double slotRole(TacticKnobs.Knob k, int slot) {
        if (small != null) {
            return 0;
        }
        TacticKnobs t = knobs();
        return t.hasSlotRoles() && t.rolesShape() == shape ? t.ofSlot(k, slot) : 0;
    }

    /** TAC66-11: true when the tactic in force gives some slot of the shape played a role. */
    public boolean hasSlotRoles() {
        if (small != null) {
            return false;
        }
        TacticKnobs t = knobs();
        return t.hasSlotRoles() && t.rolesShape() == shape;
    }

    /** TAC66-10: the anchors last built with the slot roles, and what from (derived, not hashed). */
    private TacticKnobs rolesFor;
    private Shape.Anchors rolesBase;
    private Shape.Anchors rolesBuilt;

    /**
     * TAC66-01: the tactic in force before the murk adaptation (which never touches the full backs' duty). TAC66-14:
     * with the steps ordered in play added ({@link #stepsInForce}); the same object while nothing changes.
     */
    private TacticKnobs orderedKnobs() {
        TacticKnobs[] plan = bookSlot == CaptainBook.PLAN ? null : bookTactics[bookSlot];
        TacticKnobs base = (plan != null ? plan : tacticByOrder)[instruction.ordinal()];
        if (stepSum == null) {
            return base;
        }
        if (base != stepBase || stepBuiltVersion != stepVersion) {
            stepBase = base;
            stepBuilt = base.plus(stepSum, null);
            stepBuiltVersion = stepVersion;
        }
        return stepBuilt;
    }

    /** TAC66-14: the steps this side may be ordered in play (by code). Before kick-off only. */
    public void setStepOrders(StepOrders orders) {
        stepOrders = orders != null ? orders : StepOrders.NONE;
    }

    /** TAC66-14: the steps this side may be ordered in play ({@link StepOrders#NONE} when none). */
    public StepOrders stepOrders() {
        return stepOrders;
    }

    /** TAC66-14, read only: the step code ordered in play per setting id (empty: none ordered). */
    public java.util.Map<String, Integer> stepsInForce() {
        return java.util.Collections.unmodifiableMap(stepsInForce);
    }

    /**
     * TAC66-14: puts step {@code code} in force now (the tick the order is given at): it replaces any step ordered
     * before in the same setting. A code the side was not offered changes nothing.
     */
    private void applyStep(int code) {
        StepOrders.Entry e = stepOrders.get(code);
        if (e == null) {
            return;
        }
        stepsInForce.put(e.setting(), code);
        double[] sum = new double[TacticKnobs.Knob.values().length];
        for (Integer c : stepsInForce.values()) {
            StepOrders.Entry in = stepOrders.get(c);
            for (int k = 0; k < sum.length; k++) {
                sum[k] += in.delta(k);
            }
        }
        stepSum = sum;
        stepVersion++;
    }

    /** ENG-NVN: the slot of the man who kicks off. */
    public int kickerSlot() {
        return lineup.kickerSlot();
    }

    /** ENG-NVN: true for a side with a goalkeeper's slot (slot 0); a small side may play without. */
    public boolean hasKeeper() {
        return lineup.keeper();
    }

    /** ENG-NVN: true when {@code s} is the keeper's slot (slot 0 of a side that has one). */
    public boolean keeperSlot(int s) {
        return s == 0 && lineup.keeper();
    }

    /** ENG-NVN: original slot of the man keeping goal now, -1 when nobody does. */
    public int keeperPlayer() {
        return lineup.keeper() ? playerIn(0) : -1;
    }

    /**
     * TAC-03: sets the side's tactic by order ({@link TeamInstruction} ordinal; null or short: the missing entries
     * play the first one, or neutral). Before kick-off only.
     */
    public void setTactics(TacticKnobs[] byOrder) {
        if (byOrder == null || byOrder.length == 0) {
            tacticByOrder = NEUTRAL_ORDERS;
            return;
        }
        TacticKnobs[] t = new TacticKnobs[TeamInstruction.values().length];
        for (int k = 0; k < t.length; k++) {
            TacticKnobs v = k < byOrder.length ? byOrder[k] : null;
            t[k] = v != null ? v : byOrder[0] != null ? byOrder[0] : TacticKnobs.NEUTRAL;
        }
        tacticByOrder = t;
    }

    /** TAC-08: sets the side's understanding (null: neutral). Before kick-off only. */
    public void setUnderstanding(TeamUnderstanding u) {
        understanding = u != null ? u : TeamUnderstanding.NEUTRAL;
    }

    /** TAC-08: the side's understanding ({@link TeamUnderstanding#NEUTRAL} when none was given). */
    public TeamUnderstanding understanding() {
        return understanding;
    }

    /** TAC-08: familiarity with the tactic in force now (an ordered tactic plays at its own, C8). */
    public double familiarityNow() {
        // TAC-05: a book plan in force is a change too (it plays at its shape and style's own familiarity)
        boolean changed = shape != kickOffShape || style != kickOffStyle || instruction != TeamInstruction.NONE
                || bookSlot != CaptainBook.PLAN;
        return understanding.familiarity(shape, style, instruction, changed);
    }

    /** TAC-08: true while a confusion spell holds at {@code tick}. */
    public boolean confused(long tick) {
        return tick < confusedUntil;
    }


    /**
     * TAC-05: sets a plan of the captain's book ({@link CaptainBook#CHASING} / {@link CaptainBook#HOLDING}) by order,
     * as {@link #setTactics}; null: no such plan. Before kick-off only.
     */
    public void setBookTactics(int slot, TacticKnobs[] byOrder) {
        if (slot <= CaptainBook.PLAN || slot >= CaptainBook.SLOTS) {
            return;
        }
        if (byOrder == null || byOrder.length == 0) {
            bookTactics[slot] = null;
            return;
        }
        TacticKnobs[] t = new TacticKnobs[TeamInstruction.values().length];
        for (int k = 0; k < t.length; k++) {
            TacticKnobs v = k < byOrder.length ? byOrder[k] : null;
            t[k] = v != null ? v : byOrder[0] != null ? byOrder[0] : TacticKnobs.NEUTRAL;
        }
        bookTactics[slot] = t;
    }

    /** TAC-05: the book slot in force ({@link CaptainBook#PLAN} until the captain switches). */
    public int bookSlot() {
        return bookSlot;
    }

    /** Read only (view): the book slot held for the era's moment, -1 none. */
    public int pendingBookSlot() {
        return pendingBookSlot;
    }

    /**
     * TAC-03: the tactic in force now (the picked one with the order in force; TAC-05: the book plan in force).
     * ENG-SIGHT-c: as the side adapts it to the day's murk ({@link SightAdaptation}); the tactic itself on a clear day.
     */
    public TacticKnobs knobs() {
        TacticKnobs base = orderedKnobs();
        if (sight == null || sightLevel == 0) {
            return base;
        }
        if (base != sightBase || instruction != sightOrder || style != sightStyle || sightLevel != sightBuiltLevel) {
            sightBase = base;
            sightOrder = instruction;
            sightStyle = style;
            sightBuiltLevel = sightLevel;
            sightBuilt = sight.adapt(base, style, instruction, murkOrder, sightLevel);
            double size = sight.size((double) sightLevel / sight.steps(), sight.longGame(base, style));
            if (size > sightPeak) {
                sightPeak = size;
                sightPeakCause = sight.cause(sightMinute);
                sightPeakHeld = SightAdaptation.holdsLoft(instruction, murkOrder);
                sightPeakOrder = murkOrder;
            }
        }
        return sightBuilt;
    }

    /** ENG-SIGHT-c: sets how the side adapts to the day's murk (null: never). Before kick-off only. */
    public void setSight(SightAdaptation s) {
        sight = s;
        sightLevel = 0;
    }

    /** ORD-FOG: sets the secretary's order for a murky day (null: left to the captain). Before kick-off only. */
    public void setMurkOrder(com.rndmodgames.futtoboru.data.MurkOrder order) {
        murkOrder = com.rndmodgames.futtoboru.data.MurkOrder.orCaptain(order);
        sightBuiltLevel = -1;
    }

    /** ORD-FOG: the secretary's order for a murky day ({@code CAPTAIN}: left to the captain). */
    public com.rndmodgames.futtoboru.data.MurkOrder murkOrder() {
        return murkOrder;
    }

    /** ORD-FOG: the murk order in force when the shift was largest, null when it never shifted. */
    public com.rndmodgames.futtoboru.data.MurkOrder sightPeakOrder() {
        return sightPeakOrder;
    }

    /** ENG-SIGHT-c: reads the murk at match minute {@code minute} (the decision tick, before the men think). */
    public void sightAt(double minute) {
        if (sight != null) {
            sightMinute = minute;
            sightLevel = sight.level(minute);
        }
    }

    /** ENG-SIGHT-c: the largest shift the side made for the murk (0: none; up to 1 + the long-game gain). */
    public double sightPeak() {
        return sightPeak;
    }

    /** ENG-SIGHT-c: what made the murk when the shift was largest, null when it never shifted. */
    public SightAdaptation.Cause sightPeakCause() {
        return sightPeakCause;
    }

    /** ENG-SIGHT-c: true when "long kicks to the forwards" held the lower game back when the shift was largest. */
    public boolean sightPeakHeld() {
        return sightPeakHeld;
    }

    /** TAC-03: the tactic picked before the match (no order). */
    public TacticKnobs pickedTactic() {
        return tacticByOrder[0];
    }

    /**
     * TAC-03: the brain style key the side's men play by: the passing game's when it has profiles of its own and no
     * style order was put in force; null: the style's own.
     */
    public String brainStyle() {
        return styleOrdered ? null : knobs().passing();
    }

    /** Read only (view): the shape held for the next dead ball, null when none. */
    public Shape pendingShape() {
        return pendingShape;
    }

    /** Read only (view): the style held for the next dead ball, null when none. */
    public TeamStyle pendingStyle() {
        return pendingStyle;
    }

    /** Read only (view): the instruction held for the next dead ball, null when none. */
    public TeamInstruction pendingInstruction() {
        return pendingInstruction;
    }

    /** A manager's order (F-01), held until the next dead ball. */
    public void order(MatchCommand c) {
        switch (c.kind()) {
            case SHAPE -> pendingShape = Shape.values()[c.arg()];
            case STYLE -> pendingStyle = TeamStyle.values()[c.arg()];
            case INSTRUCTION -> pendingInstruction = TeamInstruction.values()[c.arg()];
            case TALK -> pendingTalk = TeamTalk.values()[c.arg()];
            case TACTIC -> pendingBookSlot = c.arg();
            case SUBSTITUTE -> { } // TAC65-08: the SubstitutionSystem's, not the tactics'
            case STEP -> applyStep(c.arg()); // TAC66-14: from the next tick, no dead ball needed
        }
    }

    /**
     * F-16: puts a held team talk in force; the second half's dead ball calls it. Returns the new effect, or null when
     * no talk was waiting.
     */
    public TeamTalk.Effect applyTalk(int goalDiff) {
        if (pendingTalk == null) {
            return null;
        }
        talk = pendingTalk;
        pendingTalk = null;
        talkEffect = talk.effect(goalDiff);
        return talkEffect;
    }

    /** Puts the held orders in force (called at a dead ball). A new shape keeps who is off and who is a passenger. */
    public void applyPending() {
        applyPending(true);
    }

    /**
     * B-19 V9: puts the held instruction in force, and the held style and shape only when {@code shapeAndStyle} (the
     * 1888 bench changes those only at the interval).
     */
    public void applyPending(boolean shapeAndStyle) {
        if (!shapeAndStyle) {
            if (pendingInstruction != null) {
                instruction = pendingInstruction;
                pendingInstruction = null;
            }
            return;
        }
        if (pendingStyle != null) {
            style = pendingStyle;
            pendingStyle = null;
            styleOrdered = true;
        }
        if (pendingBookSlot >= 0) { // TAC-05: a plan of the book is a new shape and passing game: the era's moment
            bookSlot = pendingBookSlot;
            pendingBookSlot = -1;
            if (bookSlot != CaptainBook.PLAN && bookTactics[bookSlot] != null) {
                styleOrdered = false; // the plan's own passing game drives the brains
            }
        }
        if (pendingInstruction != null) {
            instruction = pendingInstruction;
            pendingInstruction = null;
        }
        if (pendingShape == null) {
            return;
        }
        Shape next = pendingShape;
        pendingShape = null;
        if (next == shape || small != null) {
            return; // ENG-NVN: a small side keeps its places
        }
        int off = offMask;
        int passengers = passengerMask;
        shape = next;
        lineup = Lineup.of(next);
        offMask = 0;
        passengerMask = 0;
        for (int k = 0; k < size; k++) {
            slotOf[k] = k;
        }
        for (int k = 0; k < size; k++) {
            if ((off & (1 << k)) != 0) {
                goneOff(k, -1);
            }
        }
        for (int k = 0; k < size; k++) {
            if ((passengers & (1 << k)) != 0 && (off & (1 << k)) == 0) {
                passenger(k);
            }
        }
        offMask = off;
        passengerMask = passengers;
        keepGloves();
    }

    public void setEnds(MatchEnds ends) {
        attackSign = -ends.endDefendedBy(team).sign();
    }

    /** Original slot of the player in shape slot {@code s} now, or -1 when nobody plays there. */
    public int playerIn(int s) {
        for (int k = 0; k < size; k++) {
            if (slotOf[k] == s) {
                return k;
            }
        }
        return -1;
    }

    /**
     * SUB-05b (D73): a substitute has taken over original slot {@code k}: the man is fit and on the field, so the side
     * lays out its places again from the shape (as after a change of shape), the men still off or passengers moved as
     * before; whoever keeps goal for an injured keeper still off keeps it. A fit man replaced (ANY) changes nothing.
     */
    public void substituted(int k) {
        substituted(k, -1);
    }

    /**
     * SUB-05c (D73, 6.4): as {@link #substituted(int)}; with {@code keeperPick} (an original slot, -1 none) the keeper of
     * original slot {@code k} was replaced by an outfield substitute: the man of {@code keeperPick} takes the gloves
     * ({@link #gloves}) and the substitute plays his place.
     */
    public void substituted(int k, int keeperPick) {
        int bit = 1 << k;
        replacedMask |= bit; // TAC66-12: a named taker of this slot has left the field
        if (keeperPick >= 0 && keeperPick != k && keeperPick < size && (offMask & (1 << keeperPick)) == 0
                && keeperSlot(k)) {
            gloves = keeperPick;
        }
        if (((offMask | passengerMask) & bit) == 0) {
            keepGloves();
            return;
        }
        int holder = -1;
        for (int j = 0; j < size; j++) {
            if (slotOf[j] >= 0 && keeperSlot(slotOf[j])) {
                holder = j;
            }
        }
        int off = offMask & ~bit;
        int passengers = passengerMask & ~bit;
        offMask = 0;
        passengerMask = 0;
        for (int j = 0; j < size; j++) {
            slotOf[j] = j;
        }
        for (int j = 0; j < size; j++) {
            if ((off & (1 << j)) != 0) {
                goneOff(j, keeperSlot(j) && holder != j && holder >= 0 && (off & (1 << holder)) == 0 ? holder : -1);
            }
        }
        for (int j = 0; j < size; j++) {
            if ((passengers & (1 << j)) != 0 && (off & (1 << j)) == 0) {
                passenger(j);
            }
        }
        offMask = off;
        passengerMask = passengers;
        keepGloves();
    }

    /**
     * SUB-05c: the man of {@link #gloves} keeps goal after a relayout: he swaps places with whoever holds the keeper's
     * place now (the substitute who came on for the keeper). Nothing without {@link #gloves}, or once he is off.
     */
    private void keepGloves() {
        if (gloves < 0 || gloves >= size || slotOf[gloves] == NO_SLOT || !lineup.keeper()) {
            return;
        }
        int holder = playerIn(0);
        if (holder == gloves) {
            return;
        }
        int place = slotOf[gloves];
        slotOf[gloves] = 0;
        if (holder >= 0) {
            slotOf[holder] = place;
        }
    }

    /** Players still on the field. */
    public int onField() {
        return size - Integer.bitCount(offMask);
    }

    /**
     * Player {@code k} has left the field: his slot is filled from the front. Keeper slot: the outfielder of the
     * highest-handling original slot passed in {@code keeperPick} (-1: none), else a back's or half's slot: the forward
     * nearest across the pitch drops back.
     */
    public void goneOff(int k, int keeperPick) {
        if ((offMask & (1 << k)) != 0) {
            return;
        }
        offMask |= 1 << k;
        int hole = slotOf[k];
        slotOf[k] = NO_SLOT;
        if (hole == NO_SLOT) {
            return;
        }
        if (keeperSlot(hole)) {
            if (keeperPick >= 0 && slotOf[keeperPick] != NO_SLOT) {
                int vacated = slotOf[keeperPick];
                slotOf[keeperPick] = 0;
                fillFromFront(vacated);
            }
            return;
        }
        fillFromFront(hole);
    }

    /** Fills a back or half-back slot with the forward nearest across; a forward's hole stays open. */
    private void fillFromFront(int hole) {
        if (isForward(slot(hole).position())) {
            return;
        }
        double lateral = slot(hole).lateral();
        int best = -1;
        double bestGap = Double.MAX_VALUE;
        for (int k = 0; k < size; k++) {
            int s = slotOf[k];
            if (s == NO_SLOT || !isForward(slot(s).position())) {
                continue;
            }
            double gap = Math.abs(slot(s).lateral() - lateral);
            if (gap < bestGap) {
                bestGap = gap;
                best = k;
            }
        }
        if (best >= 0) {
            slotOf[best] = hole;
        }
    }

    /** A passenger goes out to the wing: he swaps slots with the outside forward on his side (not the keeper). */
    public void passenger(int k) {
        if ((passengerMask & (1 << k)) != 0) {
            return;
        }
        passengerMask |= 1 << k;
        int s = slotOf[k];
        if (s < 0 || keeperSlot(s) || isWing(slot(s).position())) {
            return;
        }
        Position wing = slot(s).lateral() >= 0 ? Position.LEFT_WING : Position.RIGHT_WING;
        for (int j = 0; j < size; j++) {
            int o = slotOf[j];
            if (o >= 0 && !keeperSlot(o) && slot(o).position() == wing && (passengerMask & (1 << j)) == 0) {
                slotOf[j] = s;
                slotOf[k] = o;
                return;
            }
        }
    }

    static boolean isForward(Position p) {
        return p == Position.RIGHT_WING || p == Position.INSIDE_RIGHT || p == Position.CENTRE_FORWARD
                || p == Position.INSIDE_LEFT || p == Position.LEFT_WING || p == Position.STRIKER; // TAC65-05
    }

    static boolean isWing(Position p) {
        return p == Position.RIGHT_WING || p == Position.LEFT_WING;
    }

    @Override
    public void hashInto(StateHash h) {
        h.mix("tac.team", team.ordinal());
        h.mix("tac.shape", shape.ordinal());
        h.mix("tac.style", style.ordinal());
        h.mix("tac.attack", attackSign);
        for (int k = 0; k < size; k++) {
            h.mix("tac.slot", slotOf[k]);
        }
        h.mix("tac.off", offMask);
        h.mix("tac.passenger", passengerMask);
        if (gloves >= 0) { // SUB-05c: a match with no keeper swap hashes as before
            h.mix("tac.gloves", gloves);
        }
        h.mix("tac.taker", restartTaker);
        h.mix("tac.takerTick", takerForRestart);
        if (talk != TeamTalk.NONE) { // likewise for a match with no talk
            h.mix("tac.talk", talk.ordinal());
        }
        if (instruction != TeamInstruction.NONE) { // a match with no orders hashes as before
            h.mix("tac.instruction", instruction.ordinal());
        }
        if (bookSlot != CaptainBook.PLAN) { // TAC-05: a match whose book never switched hashes as before
            h.mix("tac.book", bookSlot);
        }
        if (!understanding.neutral()) { // TAC-08: a side without readings hashes as before
            understanding.hashInto(h);
            h.mix("und.confusedUntil", confusedUntil);
            h.mix("und.confusedFrom", confusedFrom);
        }
        if (!takers.none()) { // TAC66-12: a side naming nobody hashes as before
            takers.hashInto(h);
            h.mix("take.replaced", replacedMask);
        }
        TacticKnobs tk = knobs();
        if (!tk.neutral()) { // TAC-03: the default tactic hashes as before
            tk.hashInto(h);
            if (styleOrdered) {
                h.mix("tac.styleOrdered", 1);
            }
        }
        if (trapFrom != Long.MIN_VALUE) { // TAC66-07: a side that never sprang the trap hashes as before
            h.mix("tac.trapFrom", trapFrom);
            h.mix("tac.trapUntil", trapUntil);
        }
    }
}
