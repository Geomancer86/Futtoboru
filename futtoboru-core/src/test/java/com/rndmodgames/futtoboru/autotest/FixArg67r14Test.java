package com.rndmodgames.futtoboru.autotest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.finances.BookMoney;
import com.rndmodgames.futtoboru.engine.finances.WageBudget;

/** FIX-ARG67R-14: the pack's stated socios are the club's draw, so dues do not drift to the row's base. */
@Tag("slow")
class FixArg67r14Test {
    /** placeholder (D30): the share a budget may move with the season's own gates and socios */
    static final double BAND = 0.25;

    static void dump(Career1965 run, Club c) {
        LocalDate day = run.today();
        int s = WageBudget.budgetSeason(c, day);
        BigDecimal pounds = StartingTerms.meansOf(run.game, c, s);
        System.out.println("FIX14 " + day + " season " + s + " groundPounds " + pounds + " groundBooks "
                + BookMoney.toBooks(c, pounds) + " dues " + StartingTerms.duesMeans(run.game, c, day) + " socios "
                + (c.getMembership() != null ? c.getMembership().getSocios() : -1) + " engaging "
                + StartingTerms.engagingMeans(run.game, c, s, day) + " basis " + StartingTerms.meansBasis(run.game, c, s, day)
                + " stature " + com.rndmodgames.futtoboru.engine.club.ClubStature.points(c));
    }

    @Test
    void talleres() {
        Career1965 run = Career1965.start("1967", "argentina", "talleres-cordoba", List.of("argentina"), false);
        try {
            Club t = run.game.getCurrentClub();
            dump(run, t);
            WageBudget first = WageBudget.of(run.game, t);
            run.playTo(LocalDate.of(1967, 6, 15));
            dump(run, t);
            WageBudget june = WageBudget.of(run.game, t);
            double drift = Math.abs(june.budget().doubleValue() / first.budget().doubleValue() - 1);
            org.junit.jupiter.api.Assertions.assertTrue(drift <= BAND || june.basis() != first.basis(),
                    "Talleres' wage budget is steady day one to June: " + first.budget() + " -> " + june.budget());
        } finally {
            Career1965.finish();
        }
    }
}
