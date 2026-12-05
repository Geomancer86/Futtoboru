package com.rndmodgames.futtoboru.engine.report;

import com.rndmodgames.futtoboru.match.ecs.action.ActionRecord;
import com.rndmodgames.futtoboru.match.ecs.laws.LawRecord;

/** Test access to a hand-fed {@link MatchStats.Tally} from other packages (PASS-WHY). */
public final class TallyAccess {

    private TallyAccess() {
    }

    public static MatchStats.Tally tally(int[] teamOf) {
        return new MatchStats.Tally(teamOf);
    }

    public static void action(MatchStats.Tally t, ActionRecord r) {
        t.action(r);
    }

    public static void law(MatchStats.Tally t, LawRecord r) {
        t.law(r);
    }
}
