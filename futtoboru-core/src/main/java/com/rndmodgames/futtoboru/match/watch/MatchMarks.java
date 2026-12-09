package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

/**
 * STAT-WIDGETS (D46): the paper's mark for each of a side's men so far, from the event log only (read-only: no new
 * simulation number). A mark is on the attribute scale (13 = a steady game) and is told as a word and stars the
 * way every judgement is ({@link PerceptionStars#onScale}: a mark everyone sees alike). Weights are placeholders (D30).
 */
public final class MatchMarks {

    /** a steady game, on the attribute scale (the middle of "useful") */
    static final double STEADY = 13.0;
    /** the four cuts between the five words, as the attribute bands */
    static final double[] CUTS = { 7, 11, 15, 19 };

    /** one man: his player ref, his mark, its word band (1..5) and its stars */
    public record Mark(int ref, double mark, int band, PerceptionStars.Rating stars) {
    }

    private MatchMarks() {
    }

    /** the men of {@code side} who have had a hand in play so far, by slot; empty before the first touch */
    public static List<Mark> of(MatchEventLog log, int side) {
        double[] mark = new double[16];
        boolean[] involved = new boolean[16];
        for (int i = 0; i < log.size(); i++) {
            MatchEvent e = log.get(i);
            if (e.type() == null) {
                continue;
            }
            boolean mine = MatchEvent.refTeam(e.actor()) != null && MatchEvent.refTeam(e.actor()).ordinal() == side;
            int slot = mine ? MatchEvent.refSlot(e.actor()) : -1;
            switch (e.type()) {
                case GOAL:
                    add(mark, involved, slot, e.ownGoal() ? -3.0 : 3.0);
                    break;
                case SHOT:
                    add(mark, involved, slot, 0.75);
                    break;
                case SAVE:
                    add(mark, involved, slot, 1.5);
                    break;
                case PASS:
                    add(mark, involved, slot, e.passFound() ? 0.2 : -0.4);
                    break;
                case CHARGE:
                    add(mark, involved, slot, e.chargeKind() == MatchEvent.BALL_WON ? 1.0
                            : e.chargeKind() == MatchEvent.CHARGE_FORBIDDEN ? -1.5 : 0.1);
                    break;
                case FOUL:
                    add(mark, involved, slot, -1.0);
                    break;
                case OFFSIDE_APPEAL:
                    add(mark, involved, slot, -0.3);
                    break;
                case SENDING_OFF:
                    add(mark, involved, slot, -6.0);
                    break;
                default:
                    break;
            }
        }
        List<Mark> out = new ArrayList<>();
        for (int slot = 0; slot < 16; slot++) {
            if (involved[slot]) {
                double value = Math.max(3.0, Math.min(23.0, STEADY + mark[slot]));
                out.add(new Mark(MatchEvent.ref(side, slot), value, PerceptionStars.band(value, CUTS),
                        PerceptionStars.onScale(value, CUTS)));
            }
        }
        return out;
    }

    private static void add(double[] mark, boolean[] involved, int slot, double by) {
        if (slot >= 0 && slot < 16) {
            mark[slot] += by;
            involved[slot] = true;
        }
    }
}
