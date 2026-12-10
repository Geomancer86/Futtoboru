package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.ai.brain.MarkingDuties;
import com.rndmodgames.futtoboru.match.ecs.body.InjuryComponent;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/**
 * B-08 "defending as a unit" (FUT-03 "team and era", producer option A, the full version): the team-level part.
 *
 * <p><b>Marking duties.</b> Each side's markers get the opposing man they take when the other side has the ball, from
 * the {@link MarkingDuties} table of {@code brains.json} ({@link #duties}): positions in the table's order, slots of a
 * position in slot order, each taking the first opposing position of its list that plays on his own side of the field
 * (kick-off spots, the opponent's mirrored) and is still free. Men off the field, passengers and keepers are never
 * assigned. The table only changes with the shapes and who is on the field, so it is rebuilt when that key changes,
 * not every tick. A man without a duty marks the nearest man as before.
 *
 * <p>The first defender's jockey or commit and the cover man's ball-goal line are per man ({@link OnBallRole}); the
 * duty mark is {@link OffBallRole#defend}. No draws; fixed orders; no allocation after the first build.
 */
final class UnitDefence {

    private final AiContext c;
    private final MarkingDuties table;
    /** ERA-25: the duties of a side playing a third back (brains.json {@code markingThirdBack}). */
    private final MarkingDuties thirdBackTable;
    /** TAC65-05: the duties of a side playing a 1958-70 shape with anchors (brains.json {@code markingModern}). */
    private final MarkingDuties modernTable;
    /** TAC65-06: the duties of a side with a libero (brains.json {@code markingSweeper}); the libero takes no man. */
    private final MarkingDuties sweeperTable;
    private long key = Long.MIN_VALUE;
    private boolean[] taken = new boolean[0];

    UnitDefence(AiContext c) {
        this.c = c;
        this.table = c.p.brains.marking();
        this.thirdBackTable = c.p.brains.markingThirdBack();
        this.modernTable = c.p.brains.markingModern();
        this.sweeperTable = c.p.brains.markingSweeper();
    }

    /** Once a tick: rebuilds {@link AiContext#duty} when a shape, a slot or a man's state changed. */
    void duties() {
        if (c.duty.length != c.cached) {
            c.duty = new int[c.cached];
            key = Long.MIN_VALUE;
        }
        long k = key();
        if (k == key) {
            return;
        }
        key = k;
        java.util.Arrays.fill(c.duty, -1);
        if (!c.p.unitDefending || table.size() == 0) {
            return;
        }
        if (taken.length < c.cached) {
            taken = new boolean[c.cached];
        }
        for (int t = 0; t < 2; t++) {
            assign(t);
        }
    }

    private void assign(int t) {
        TeamTacticsComponent mine = c.tactics[t];
        TeamTacticsComponent theirs = c.tactics[1 - t];
        java.util.Arrays.fill(taken, false);
        // ERA-25: a side with a third back: he takes their centre forward, then its own table (backs on the wingers)
        boolean thirdBack = mine.knobs().thirdBack() && thirdBackTable.size() > 0;
        MarkingDuties table = thirdBack ? thirdBackTable : this.table;
        if (!thirdBack && mine.anchors() != null && modernTable.size() > 0) {
            table = modernTable; // TAC65-05: centre halves on the strikers, full backs on the wingers
            if (mine.anchors().hasSweeper() && sweeperTable.size() > 0) {
                table = sweeperTable; // TAC65-06: the stoppers on the strikers, the libero free
            }
        }
        namedMark(t, mine, theirs); // TAC66-12: the sheet's man-marker first (none named: nothing changes)
        if (thirdBack) {
            stopperDuty(t, mine, theirs);
        }
        double share = table.lateralShare;
        for (int e = 0; e < table.size(); e++) {
            int pos = table.position(e);
            for (int slot = mine.hasKeeper() ? 1 : 0; slot < mine.size; slot++) {
                Shape.Slot ms = mine.slot(slot);
                if (ms.position().ordinal() != pos) {
                    continue;
                }
                Shape.Anchors an = mine.anchors();
                if (an != null && an.duty(slot) != null && an.duty(slot).sweeps()) {
                    continue; // TAC66-10: a centre half given the libero's role takes no man (one marker fewer)
                }
                if (mine.slotRole(TacticKnobs.Knob.OUTLET_WEIGHT, slot) > 0) {
                    continue; // TAC66-11: the playmaker takes no man (his man is free going the other way)
                }
                int i = man(t, mine, slot);
                if (i < 0) {
                    continue;
                }
                for (int q = 0; q < table.prefs(e) && c.duty[i] < 0; q++) {
                    int want = table.takes(e, q);
                    int best = -1;
                    double bestGap = share;
                    for (int os = theirs.hasKeeper() ? 1 : 0; os < theirs.size; os++) {
                        Shape.Slot ts = theirs.slot(os);
                        if (ts.position().ordinal() != want) {
                            continue;
                        }
                        int j = man(1 - t, theirs, os);
                        if (j < 0 || taken[j]) {
                            continue;
                        }
                        double lateral = thirdBack && ms.position() == com.rndmodgames.futtoboru.data.Position.FULL_BACK
                                ? ms.lateral() * (1 + OffBallRole.THIRD_BACK_WIDEN) : ms.lateral(); // ERA-25: wider
                        double gap = Math.abs(lateral + ts.lateral()); // his spot mirrored: -lateral
                        if (gap <= bestGap) {
                            bestGap = gap;
                            best = j;
                        }
                    }
                    if (best >= 0) {
                        c.duty[i] = best;
                        taken[best] = true;
                    }
                }
            }
        }
        if (mine.anchors() != null && c.markStrength() > 0) {
            freeMarkers(t, mine, theirs); // TAC66-24: every man-marker has a man
        }
    }

    /**
     * TAC66-24: a MARK slot (stopper, the bolt's and the libero line's markers) the table left without a man takes the
     * nearest free attacker by role: their forwards first, then their halves, the one whose kick-off spot (mirrored) is
     * nearest his own across the field; slots in order, ties to the lower slot. Picked with the table (at kick-off,
     * again at a substitution or a change of shape).
     */
    private void freeMarkers(int t, TeamTacticsComponent mine, TeamTacticsComponent theirs) {
        Shape.Anchors an = mine.anchors();
        for (int slot = mine.hasKeeper() ? 1 : 0; slot < mine.size; slot++) {
            Shape.Duty d = an.duty(slot);
            if (d == null || !d.marksTight()) {
                continue;
            }
            int i = man(t, mine, slot);
            if (i < 0 || c.duty[i] >= 0) {
                continue;
            }
            double lateral = mine.slot(slot).lateral();
            for (com.rndmodgames.futtoboru.data.Position.Line want : FREE_MARK_LINES) {
                int best = -1;
                double bestGap = Double.POSITIVE_INFINITY;
                for (int os = theirs.hasKeeper() ? 1 : 0; os < theirs.size; os++) {
                    Shape.Slot ts = theirs.slot(os);
                    if (ts.position().getLine() != want) {
                        continue;
                    }
                    int j = man(1 - t, theirs, os);
                    if (j < 0 || taken[j]) {
                        continue;
                    }
                    double gap = Math.abs(lateral + ts.lateral()); // his spot mirrored: -lateral
                    if (gap < bestGap) {
                        bestGap = gap;
                        best = j;
                    }
                }
                if (best >= 0) {
                    c.duty[i] = best;
                    taken[best] = true;
                    break;
                }
            }
        }
    }

    /** TAC66-24: the lines a man-marker without a man looks to, in order. */
    private static final com.rndmodgames.futtoboru.data.Position.Line[] FREE_MARK_LINES = {
        com.rndmodgames.futtoboru.data.Position.Line.FORWARD, com.rndmodgames.futtoboru.data.Position.Line.HALF};

    /**
     * TAC66-12: the man the sheet names to mark takes their named man before any table, while both are on the field
     * (neither off, a passenger, nor replaced by a substitute) and neither keeps goal.
     */
    private void namedMark(int t, TeamTacticsComponent mine, TeamTacticsComponent theirs) {
        NamedTakers nt = mine.takers;
        if (!nt.marks()) {
            return;
        }
        int i = named(t, mine, nt.marker());
        int j = named(1 - t, theirs, nt.markTarget());
        if (i >= 0 && j >= 0) {
            c.duty[i] = j;
            taken[j] = true;
        }
    }

    /** TAC66-12: the AI player order of the man of original slot {@code k} if he plays outfield now, else -1. */
    private int named(int t, TeamTacticsComponent tc, int k) {
        if (k < 0 || k >= tc.size || (tc.replacedMask & (1 << k)) != 0) {
            return -1;
        }
        int slot = tc.slotOf[k];
        if (slot == TeamTacticsComponent.NO_SLOT || tc.keeperSlot(slot)) {
            return -1;
        }
        return man(t, tc, slot);
    }

    /** ERA-25: the third back (the centre-half slot) takes the opposing centre forward nearest the middle. */
    private void stopperDuty(int t, TeamTacticsComponent mine, TeamTacticsComponent theirs) {
        for (int slot = mine.hasKeeper() ? 1 : 0; slot < mine.size; slot++) {
            Shape.Slot ms = mine.slot(slot);
            if (ms.position() != com.rndmodgames.futtoboru.data.Position.HALF_BACK
                    || Math.abs(ms.lateral()) >= OffBallRole.CENTRE_LATERAL) {
                continue;
            }
            int i = man(t, mine, slot);
            if (i < 0 || c.duty[i] >= 0) {
                continue;
            }
            int best = -1;
            double bestGap = Double.POSITIVE_INFINITY;
            for (int os = theirs.hasKeeper() ? 1 : 0; os < theirs.size; os++) {
                Shape.Slot ts = theirs.slot(os);
                if (ts.position() != com.rndmodgames.futtoboru.data.Position.CENTRE_FORWARD) {
                    continue;
                }
                int j = man(1 - t, theirs, os);
                if (j < 0 || taken[j]) {
                    continue;
                }
                double gap = Math.abs(ms.lateral() + ts.lateral());
                if (gap < bestGap) {
                    bestGap = gap;
                    best = j;
                }
            }
            if (best >= 0) {
                c.duty[i] = best;
                taken[best] = true;
            }
        }
    }

    /** The AI player order of the man playing shape slot {@code slot} of side {@code t}, -1 when none can mark. */
    private int man(int t, TeamTacticsComponent tc, int slot) {
        int k = tc.playerIn(c.interchangeOwnOf(t, slot)); // TAC66-26: the man who plays the place now
        if (k < 0) {
            return -1;
        }
        int i = c.member[t][k];
        if (i < 0 || !c.onField(i) || c.injury[i] != null && c.injury[i].state == InjuryComponent.PASSENGER) {
            return -1;
        }
        return i;
    }

    /** What the duties depend on: both shapes, who plays which slot, who is off or a passenger. */
    private long key() {
        long k = 17;
        for (int t = 0; t < 2; t++) {
            TeamTacticsComponent tc = c.tactics[t];
            k = k * 31 + tc.shape.ordinal();
            k = k * 31 + (tc.knobs().thirdBack() ? 1 : 0); // ERA-25: the third back's duties
            Shape.Anchors an = tc.anchors();
            if (an != null) { // TAC66-10/24: a role's duty (libero, stopper) changes who takes a man
                for (int s = 0; s < tc.size; s++) {
                    Shape.Duty d = an.duty(s);
                    k = k * 31 + (d == null ? 0 : d.code());
                }
            }
            if (tc.hasSlotRoles()) { // TAC66-11: the playmaker's slot takes no man
                for (int s = 0; s < TacticKnobs.SLOTS; s++) {
                    k = k * 31 + (tc.slotRole(TacticKnobs.Knob.OUTLET_WEIGHT, s) > 0 ? s + 1 : 0);
                }
            }
            k = k * 31 + tc.offMask;
            k = k * 31 + tc.passengerMask;
            k = k * 31 + tc.replacedMask; // TAC66-12: a named marker or his man replaced
            k = k * 31 + c.interchangeKey(t); // TAC66-26: places swapped for good (0 without the interchange)
            for (int s = 0; s < tc.size; s++) {
                k = k * 31 + tc.slotOf[s];
            }
        }
        return k;
    }
}
