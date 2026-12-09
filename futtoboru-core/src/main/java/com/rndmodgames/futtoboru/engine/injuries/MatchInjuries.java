package com.rndmodgames.futtoboru.engine.injuries;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * G-02 (D19-3) on the instant result: who is hurt in a match, how, when and for how long, and what it costs the side.
 * Drawn on its own stream ({@code fork("injuries:<match>")}, one fork per side), so the rest of the result draws the
 * same numbers whether or not anyone is hurt.
 */
public final class MatchInjuries {

    public static final int MINUTES = 90;
    /** A carried-off man who comes back is off this many minutes at least (and at most this + {@link #RETURN_SPAN}). */
    static final int RETURN_AFTER = 10;
    static final int RETURN_SPAN = 20;

    /**
     * RULE-EFF1, placeholder (D30): from IFAB 1892 ({@code rules.dangerousPlay}) play likely to cause injury is a foul,
     * so a man is knocked a little less often in the instant result (the ECS engine punishes the dangerous charge
     * itself and does not roll these).
     */
    public static final double DANGEROUS_PLAY_KNOCK_FACTOR = 0.9;

    private MatchInjuries() {
    }

    /**
     * RULE-EFF1: the knock factor of the laws on {@code date}: {@link #DANGEROUS_PLAY_KNOCK_FACTOR} once dangerous play
     * is a foul (1892), else 1 (null date: 1888-89).
     */
    public static double lawKnockFactor(java.time.LocalDate date) {
        return lawKnockFactor(date, null);
    }

    /**
     * ER65-01: {@link #lawKnockFactor(java.time.LocalDate)} read for the match's competition data id (its country's
     * rules only; null: a friendly, no country-scoped rule).
     */
    public static double lawKnockFactor(java.time.LocalDate date, String competition) {
        return lawKnockFactor(date, competition, null);
    }

    /** POL-01: as {@link #lawKnockFactor(java.time.LocalDate, String)}; a friendly takes the home country's default. */
    public static double lawKnockFactor(java.time.LocalDate date, String competition, String homeCountry) {
        if (date == null) {
            return 1.0;
        }
        return lawKnockFactor(com.rndmodgames.futtoboru.engine.era.EraRules.matchAt(date, competition, homeCountry));
    }

    /** As {@link #lawKnockFactor(java.time.LocalDate)} for one resolved day of the era data. */
    public static double lawKnockFactor(com.rndmodgames.futtoboru.system.data.EraProfile.Resolved r) {
        return r.has("rules.dangerousPlay") && r.getBoolean("rules.dangerousPlay") ? DANGEROUS_PLAY_KNOCK_FACTOR : 1.0;
    }

    /**
     * One draw per man in side order: carried off, passenger, knock or nothing by the kinds' chances; then the minute,
     * a carried-off man's return, and the days out from the kind's range.
     */
    public static List<MatchInjury> roll(List<Player> side, InjuryRules rules, RandomSource rng) {
        return roll(side, rules, rng, 1.0);
    }

    /**
     * WEATHER-01: the same draws with each man's knock chance times {@code knockFactor} (a frozen or sodden ground the
     * secretary chose to play on); 1 is the plain roll.
     */
    public static List<MatchInjury> roll(List<Player> side, InjuryRules rules, RandomSource rng, double knockFactor) {
        List<MatchInjury> out = new ArrayList<>();
        InjuryKind[] order = { InjuryKind.CARRIED_OFF, InjuryKind.PASSENGER, InjuryKind.KNOCK };
        for (Player p : side) {
            double u = rng.nextDouble();
            double cum = 0;
            InjuryKind hit = null;
            for (InjuryKind k : order) {
                // TR-3a: a tired man is knocked a little more often (no extra draw)
                cum += rules.get(k).chancePerMatch * (k == InjuryKind.KNOCK ? com.rndmodgames.futtoboru.engine.training.Fatigue.knockFactor(p) * Constitution.knockFactor(p) * knockFactor : 1.0); // VH-3a, WEATHER-01
                if (u < cum) {
                    hit = k;
                    break;
                }
            }
            if (hit == null) {
                continue;
            }
            InjuryRules.Rule rule = rules.get(hit);
            int minute = 1 + rng.nextInt(MINUTES);
            Integer back = null;
            if (hit == InjuryKind.CARRIED_OFF && rng.nextDouble() < rule.returnChance) {
                int b = minute + RETURN_AFTER + rng.nextInt(RETURN_SPAN + 1);
                back = b < MINUTES ? b : null; // too late to come back on
            }
            int days = rule.minDays + rng.nextInt(rule.maxDays - rule.minDays + 1);
            Long personId = p != null && p.getPerson() != null ? p.getPerson().getId() : null;
            out.add(new MatchInjury(personId, hit, minute, back, days));
        }
        return out;
    }

    /**
     * Men the side is worth over the match: those who took the field less what the hurt ones lost (a passenger counts
     * {@code strengthWhileHurt} from his minute on; a carried-off man nothing while off, then as a passenger).
     */
    public static double effectiveMen(int menOnField, List<MatchInjury> injuries, InjuryRules rules) {
        return effectiveMen(menOnField, injuries, rules, 0, MINUTES);
    }

    /**
     * MATCH-01: men the side is worth on average over the minutes {@code (from, to]} (a half: 0-45 or 45-90), by the
     * same rule as over the match: the loss of each hurt man counts only for the part of his spell inside the window.
     */
    public static double effectiveMen(int menOnField, List<MatchInjury> injuries, InjuryRules rules, int from,
            int to) {
        double men = menOnField;
        double span = to - from;
        for (MatchInjury i : injuries) {
            InjuryKind k = i.getKindEnum();
            if (k == null || k == InjuryKind.KNOCK) {
                continue;
            }
            double s = rules.get(k).strengthWhileHurt;
            int hurt = i.getMinute();
            // MATCH-03: the passenger spell (from his minute, or his return) and what the interval made of it
            int spell = k == InjuryKind.PASSENGER ? hurt
                    : i.getReturnedMinute() != null ? i.getReturnedMinute() : MINUTES;
            if (k != InjuryKind.PASSENGER) {
                men -= overlap(hurt, spell, from, to) / span;
            }
            HurtCall call = i.getCallEnum();
            if (call == null) {
                men -= (1 - s) * overlap(spell, MINUTES, from, to) / span;
            } else {
                int half = HurtMen.HALF;
                int end = i.getWorsenedMinute() != null ? i.getWorsenedMinute() : MINUTES;
                men -= (1 - s) * overlap(spell, half, from, to) / span;
                men -= (1 - HurtMen.worth(call, s)) * overlap(Math.max(spell, half), end, from, to) / span;
                men -= overlap(Math.max(end, half), MINUTES, from, to) / span;
            }
        }
        return Math.max(0, men);
    }

    /** Minutes of {@code (a, b]} inside {@code (from, to]}. */
    private static double overlap(int a, int b, int from, int to) {
        return Math.max(0, Math.min(b, to) - Math.max(a, from));
    }

    /** True when the man was carried off and did not come back (he cannot score after it: kept simple, not at all). */
    public static boolean leftForGood(MatchInjury i) {
        return i.getKindEnum() == InjuryKind.CARRIED_OFF && i.getReturnedMinute() == null;
    }
}
