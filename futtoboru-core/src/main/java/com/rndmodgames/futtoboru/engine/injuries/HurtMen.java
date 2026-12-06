package com.rndmodgames.futtoboru.engine.injuries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.random.RandomSource;

/**
 * MATCH-03: the man hurt in the first half who can still stand, and what the interval does with him ({@link HurtCall}).
 * Pure; the only draws are the worsening ones, on a stream of their own taken after the first half (so the first half
 * never changes). All sizes are <b>placeholders</b> (D30) for the review list.
 */
public final class HurtMen {

    /** The change of ends. */
    public static final int HALF = MatchInjuries.MINUTES / 2;

    /** What a hurt man on the wing is worth next to a fit man (a passenger in his place: the injury rule's worth). */
    public static final double WING_WORTH = 0.6;
    /** The chance his injury gets worse in the second half, kept on in his place. */
    public static final double KEEP_RISK = 0.30;
    /** The same on the wing, where he is asked less. */
    public static final double WING_RISK = 0.12;
    /** The trainer's advice by the man's condition (0..100): at or above this, keep him on. */
    public static final double ADVICE_KEEP_FROM = 80;
    /** At or above this (and below {@link #ADVICE_KEEP_FROM}), the wing; below it, off. */
    public static final double ADVICE_WING_FROM = 65;

    private HurtMen() {
    }

    /**
     * The men hurt by the change of ends who are on the field and can stand: passengers hurt in the first half and
     * men carried off who came back on before it. Read from the kick-off record (the choice and worsening ignored).
     */
    public static List<MatchInjury> standingAtInterval(List<MatchInjury> injuries) {
        List<MatchInjury> out = new ArrayList<>();
        if (injuries == null) {
            return out;
        }
        for (MatchInjury i : injuries) {
            if (i == null || i.getMinute() == null || i.getPersonId() == null) {
                continue;
            }
            InjuryKind k = i.getKindEnum();
            if (k == InjuryKind.PASSENGER && i.getMinute() <= HALF) {
                out.add(i);
            } else if (k == InjuryKind.CARRIED_OFF && i.getReturnedMinute() != null && i.getReturnedMinute() <= HALF) {
                out.add(i);
            }
        }
        return out;
    }

    /** What he is worth in the second half next to a fit man, by the choice ({@code passenger}: the rule's worth). */
    public static double worth(HurtCall call, double passenger) {
        return switch (call) {
            case KEEP -> passenger;
            case WING -> WING_WORTH;
            case SHORT, SUBSTITUTE -> 0;
        };
    }

    /** The chance his injury gets worse in the second half, by the choice. */
    public static double risk(HurtCall call) {
        return switch (call) {
            case KEEP -> KEEP_RISK;
            case WING -> WING_RISK;
            case SHORT, SUBSTITUTE -> 0;
        };
    }

    /**
     * The trainer's advice from the man's condition (D31: the default for the secretary who does not choose and the
     * choice of every AI side): fresh enough, keep him on; middling, the wing; spent, off.
     */
    public static HurtCall advice(double condition) {
        if (condition >= ADVICE_KEEP_FROM) {
            return HurtCall.KEEP;
        }
        return condition >= ADVICE_WING_FROM ? HurtCall.WING : HurtCall.SHORT;
    }

    /**
     * SUB-04 (D73, ERA_RULES_1946_1966 6.3): the trainer's advice when the rules allow a substitute for the man
     * ({@code substitute}): he prefers it for any man hurt and standing (a passenger is worth less than a fit man);
     * else {@link #advice(double)}.
     */
    public static HurtCall advice(double condition, boolean substitute) {
        return substitute ? HurtCall.SUBSTITUTE : advice(condition);
    }

    /**
     * The side's injuries for the second half: copies of the records with the interval's choice written on each man
     * {@code calls} names, and for each risky choice one draw whether the injury gets worse; if it does, a second
     * draw for the minute he leaves (46-89) and a third for his days out by the carried-off rule (the longer of the
     * two counts). Men not named are the same records. With no calls the list is returned as it is.
     *
     * @param calls the choice per person id (men standing at the interval)
     * @param rng   the side's worsening stream
     */
    public static List<MatchInjury> secondHalf(List<MatchInjury> injuries, Map<Long, HurtCall> calls,
            InjuryRules rules, RandomSource rng) {
        if (injuries == null || calls == null || calls.isEmpty()) {
            return injuries;
        }
        List<MatchInjury> out = new ArrayList<>(injuries.size());
        for (MatchInjury i : injuries) {
            HurtCall call = i != null && i.getPersonId() != null ? calls.get(i.getPersonId()) : null;
            if (call == null) {
                out.add(i);
                continue;
            }
            MatchInjury c = i.copy();
            c.setCall(call.name());
            c.setWorsenedMinute(null);
            double risk = risk(call);
            if (risk > 0 && rng.nextDouble() < risk) {
                c.setWorsenedMinute(HALF + 1 + rng.nextInt(MatchInjuries.MINUTES - HALF - 1)); // 46-89
                InjuryRules.Rule off = rules.get(InjuryKind.CARRIED_OFF);
                int days = off.minDays + rng.nextInt(off.maxDays - off.minDays + 1);
                c.setDaysOut(Math.max(days, i.getDaysOut() != null ? i.getDaysOut() : 0));
            }
            out.add(c);
        }
        return out;
    }

    /** True when the man is off the field for the rest of the match by the end of the minute {@code minute}. */
    public static boolean offBy(MatchInjury i, int minute) {
        if (MatchInjuries.leftForGood(i) && i.getMinute() <= minute) {
            return true;
        }
        HurtCall call = i.getCallEnum();
        if ((call == HurtCall.SHORT || call == HurtCall.SUBSTITUTE) && minute > HALF) {
            return true;
        }
        return i.getWorsenedMinute() != null && i.getWorsenedMinute() <= minute;
    }
}
