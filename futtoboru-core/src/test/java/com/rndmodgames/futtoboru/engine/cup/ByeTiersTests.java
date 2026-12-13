package com.rndmodgames.futtoboru.engine.cup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.IdAllocator;

/**
 * FIX-L4-CUPS (L4-02): the 1965-66 League Cup's data entry (83 clubs, 45 byes) gives its byes to the First and Second
 * Division clubs first (35), then to Third Division clubs (10 of 24); the Fourth Division (24) all play round 1, as
 * sourced. The byes were drawn among all 83 clubs.
 */
class ByeTiersTests extends BaseTest {

    @Test
    void theFourthDivisionPlaysRoundOne() {
        List<Long> all = new ArrayList<>();
        List<Long> first = new ArrayList<>();
        List<Long> third = new ArrayList<>();
        List<Long> fourth = new ArrayList<>();
        for (long i = 0; i < 83; i++) {
            long id = 1000 + i;
            all.add(id);
            (i < 35 ? first : i < 59 ? third : fourth).add(id);
        }
        List<Match> bracket = new CupBracketGenerator(new IdAllocator(IdAllocator.GAME_START), RandomSource.seeded(1965))
                .generateCompleteBracket(all, 1L, 2L, rounds -> {
                    List<LocalDateTime> dates = new ArrayList<>();
                    for (int r = 0; r < rounds; r++) {
                        dates.add(LocalDateTime.of(1965, 9, 1, 15, 0).plusWeeks(3L * r));
                    }
                    return dates;
                }, first, third);
        Set<Long> roundOne = new HashSet<>();
        for (Match m : bracket) {
            if (m.getRound() == 1) {
                roundOne.add(m.getHomeClubId());
                roundOne.add(m.getAwayClubId());
            }
        }
        assertEquals(38, roundOne.size(), "19 ties in round 1");
        assertTrue(roundOne.containsAll(fourth), "every Fourth Division club plays round 1");
        for (Long id : first) {
            assertTrue(!roundOne.contains(id), "a First or Second Division club has a bye");
        }
        roundOne.removeAll(fourth);
        assertEquals(14, roundOne.size(), "14 Third Division clubs in round 1, 10 with byes");
    }
}
