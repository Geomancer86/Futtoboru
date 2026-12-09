package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.match.ecs.body.AthleteInputs;
import com.rndmodgames.futtoboru.match.ecs.body.TeamSheet;

/**
 * The manager's half-time team talk (F-16): one small, documented change to the side's second half, ordered through
 * {@link MatchCommand.Kind#TALK} so it is saved in {@code Match.orders} and replays identically (F-07). It takes hold
 * at the first dead ball of the second half (the half-time break itself); a talk ordered earlier waits for it.
 *
 * <p>The modifiers are the {@link Effect} below, scaled by the score at the break ({@link #effect(int)}):
 * <ul>
 * <li>{@code reserveDelta}: effort. Added to every player's match reserve (0..1) once: praise lifts it, demanding more
 * spends it (they run harder from the restart but tire sooner).</li>
 * <li>{@code extraChasers}: effort when the other side has the ball (as the PRESS instruction).</li>
 * <li>{@code chargeRange}: aggression, multiplier on the distance a chaser shoulder-charges from.</li>
 * <li>{@code shotRangeM}: risk, metres added to the range the AI shoots from.</li>
 * <li>{@code shortPassM}: calm, metres added to the distance a pass counts as short.</li>
 * </ul>
 * Score dependence (goal difference of the talked side): PRAISE while two or more down backfires (no lift, a hasty
 * 1 m of shot range lost to doubt); DEMAND_MORE while two or more up, and ROUSE while ahead, have half effect. The
 * instant engine ignores talks (it has no second half); AI clubs pick by {@link #aiChoice}.
 */
public enum TeamTalk {
    /** "Say nothing": no change. */
    NONE(0, 0, 1.0, 0, 0),
    /** "Praise the lads": confidence and a breather. */
    PRAISE(0.10, 0, 1.0, 1, 0),
    /** "Demand more dash": harder running, a tired second half. */
    DEMAND_MORE(-0.05, 1, 1.0, 1, 0),
    /**
     * "Calm heads, keep the ball on the ground": short passing, gentler tackling. It keeps the shot range (CAL-01):
     * the AI calms the weaker side when level and the side one up, and a 2 m shorter range took a goal a game away.
     */
    CALM(0.05, 0, 0.8, 0, 5),
    /** "Rouse them for a rough second half": raises aggression and risk. */
    ROUSE(-0.08, 1, 1.5, 2, 0);

    /** What a talk does to one side's second half. */
    public record Effect(double reserveDelta, int extraChasers, double chargeRange, double shotRangeM,
            double shortPassM) {
        public static final Effect NONE = new Effect(0, 0, 1.0, 0, 0);
    }

    private final Effect base;

    TeamTalk(double reserveDelta, int extraChasers, double chargeRange, double shotRangeM, double shortPassM) {
        this.base = new Effect(reserveDelta, extraChasers, chargeRange, shotRangeM, shortPassM);
    }

    /** The talk's effect for a side whose goal difference at the break is {@code goalDiff} (own minus other). */
    public Effect effect(int goalDiff) {
        if (this == PRAISE && goalDiff <= -2) {
            return new Effect(0, 0, 1.0, -1, 0);
        }
        if ((this == DEMAND_MORE && goalDiff >= 2) || (this == ROUSE && goalDiff >= 1)) {
            return new Effect(base.reserveDelta() / 2, base.extraChasers() / 2, 1 + (base.chargeRange() - 1) / 2,
                    base.shotRangeM() / 2, base.shortPassM());
        }
        return base;
    }

    /**
     * The talk an AI club gives (D31): behind by two, rouse them; behind by one, demand more; level, demand more from
     * the stronger side and calm the weaker; ahead by one, calm; ahead by two or more, say nothing.
     *
     * @param strengthEdge own strength minus the other's ({@link #strength})
     */
    public static TeamTalk aiChoice(int goalDiff, double strengthEdge) {
        if (goalDiff <= -2) {
            return ROUSE;
        }
        if (goalDiff == -1) {
            return DEMAND_MORE;
        }
        if (goalDiff == 0) {
            return strengthEdge >= 0 ? DEMAND_MORE : CALM;
        }
        return goalDiff == 1 ? CALM : NONE;
    }

    /** Mean of the eleven's body and ball ratings, for the AI's rule. */
    public static double strength(TeamSheet sheet) {
        double sum = 0;
        for (AthleteInputs a : sheet.players()) {
            sum += a.speed() + a.stamina() + a.endurance() + a.strength() + a.kicking() + a.technique()
                    + a.dribbling();
        }
        return sum / (7.0 * Math.max(1, sheet.players().size()));
    }
}
