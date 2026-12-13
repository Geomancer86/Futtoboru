package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Match;

/**
 * FIX-ARG67R-D (ARG67R-01): an interior club (Talleres, Liga Cordobesa, 1967) fills its empty weeks with friendlies
 * (visits, tours, gate and guarantee), never on a league day.
 */
@Tag("long")
class FixArg67rDTests {

    /** placeholder band (D30): friendlies played by 31 May */
    static final int MIN_FRIENDLIES = 8;

    @Test
    void talleresPlaysFriendliesInItsEmptyWeeksNotOnLeagueDays() {
        Career1965 run = Career1965.start("1967", "argentina", "talleres-cordoba", List.of("argentina"), false);
        try {
            run.playTo(LocalDate.of(1967, 5, 31));
            List<LocalDate> leagueDays = new ArrayList<>();
            List<Match> friendlies = new ArrayList<>();
            for (Match m : run.game.getCurrentClub().getPlayedMatches()) {
                if (m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH) {
                    friendlies.add(m);
                } else {
                    leagueDays.add(m.getMatchDateTime().toLocalDate());
                }
            }
            java.math.BigDecimal income = java.math.BigDecimal.ZERO;
            for (Match f : friendlies) {
                if (f.getMatchRevenue() != null) {
                    income = income.add(f.getMatchRevenue());
                }
            }
            System.out.println("FIXARG67RD talleres friendlies " + friendlies.size() + ", other matches "
                    + leagueDays.size() + ", friendly income " + income);
            assertTrue(income.signum() > 0, "the friendlies bring gate money: " + income);
            assertTrue(friendlies.size() >= MIN_FRIENDLIES, "friendlies: " + friendlies.size());
            for (Match f : friendlies) {
                assertTrue(!leagueDays.contains(f.getMatchDateTime().toLocalDate()), "clash " + f.getMatchDateTime());
            }
        } finally {
            Career1965.finish();
        }
    }
}
