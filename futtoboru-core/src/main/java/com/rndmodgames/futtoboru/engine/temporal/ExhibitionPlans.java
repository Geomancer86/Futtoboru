package com.rndmodgames.futtoboru.engine.temporal;

import com.rndmodgames.futtoboru.data.ExhibitionPlan;
import com.rndmodgames.futtoboru.data.ExhibitionPlan.Failure;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Kind;
import com.rndmodgames.futtoboru.engine.temporal.ExhibitionKinds.Rules;

/**
 * E-05 (MATCH_ERA_ATMOSPHERE.md 3.6): builds the {@link ExhibitionPlan} of an accepted exhibition and draws its lamp
 * failure once, from {@code fork("exhibition-fail:<match id>")}, so no other random stream moves and the same seed gives
 * the same night (a replay always shows the same failure).
 */
public final class ExhibitionPlans {

    private ExhibitionPlans() {
    }

    /** The stream name of the failure draw of one match. */
    public static String streamName(Long matchId) {
        return "exhibition-fail:" + matchId;
    }

    /** The plan for {@code kind} at {@code match}, failure drawn from a fork of {@code root}. */
    public static ExhibitionPlan draw(RandomSource root, Match match, Kind kind, Rules rules) {
        ExhibitionPlan plan = new ExhibitionPlan(kind.id(), kind.lampCount(), kind.hireShillings());
        RandomSource r = root.fork(streamName(match.getId()));
        if (r.nextDouble() >= kind.failChance()) {
            return plan;
        }
        double pick = r.nextDouble();
        Failure f = pick < rules.flickerShare() ? Failure.FLICKER
                : pick < rules.flickerShare() + rules.partialShare() ? Failure.PARTIAL : Failure.TOTAL;
        int minute = r.nextInt(rules.failureMinuteMin(), rules.failureMinuteMax() + 1);
        int mask = 0;
        if (f == Failure.PARTIAL) {
            int lamps = Math.min(kind.lampCount(), 31);
            int count = 1 + r.nextInt(Math.max(1, lamps / 4));
            while (Integer.bitCount(mask) < count) {
                mask |= 1 << r.nextInt(lamps);
            }
        }
        plan.setFailure(f, minute, mask);
        return plan;
    }
}
