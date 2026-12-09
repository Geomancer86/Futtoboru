package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteWindow;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * ERA-SUBWIN: {@code rules.substituteBefore}. INTERVAL lets a change come on in the first half and at the interval and
 * refuses it after; ANY (the default) is what it always was; an Argentine match of 1968 resolves INTERVAL, 1970 ANY.
 */
class SubstituteWindowTests {

    private static final InstantSubstitutes.Rule ANY = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1);
    private static final InstantSubstitutes.Rule INTERVAL =
            new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1, SubstituteWindow.INTERVAL);

    private static TeamSheet sheet(Club club) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        List<Long> reserves = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!s.isSelected(p.getId())) {
                reserves.add(p.getId());
            }
        }
        s.setBench(reserves);
        return s;
    }

    private static List<Substitution> decide(InstantSubstitutes.Rule rule, int minute) {
        Club club = MatchEngineContractTests.club(1, 100, 13);
        TeamSheet sheet = sheet(club);
        Long back = TeamSheets.squadById(club).get(sheet.getPlayerId(3)).getPerson().getId();
        List<MatchInjury> hurt = List.of(new MatchInjury(back, InjuryKind.CARRIED_OFF, minute, null, 9));
        return InstantSubstitutes.decide(rule, sheet, club, hurt, () -> RandomSource.seeded(7));
    }

    @Test
    void underIntervalAFirstHalfInjuryIsReplacedNoLaterThanTheInterval() {
        List<Substitution> early = decide(INTERVAL, 20);
        assertEquals(1, early.size());
        assertTrue(early.get(0).getMinute() <= 45);
        List<Substitution> late = decide(INTERVAL, 45);
        assertEquals(1, late.size(), "hurt at the whistle: he is changed at the interval");
        assertEquals(45, late.get(0).getMinute());
    }

    @Test
    void underIntervalASecondHalfInjuryIsNotReplaced() {
        assertTrue(decide(INTERVAL, 60).isEmpty());
        assertFalse(decide(ANY, 60).isEmpty(), "ANY: as always");
        assertFalse(decide(ANY, 30).isEmpty());
    }

    @Test
    void theWindowOpensAtTheIntervalAndShutsAfter() {
        assertTrue(INTERVAL.openAt(1) && INTERVAL.openAt(45));
        assertFalse(INTERVAL.openAt(46));
        assertTrue(ANY.openAt(90));
        assertEquals(SubstituteWindow.ANY, new InstantSubstitutes.Rule(SubstituteReason.ANY, 2).window());
    }

    @Test
    void anArgentineMatchOf1968ResolvesIntervalAndEveryOtherReadAny() {
        assertEquals(SubstituteWindow.ANY,
                PostwarRules.substituteWindow(EraRules.at(LocalDate.of(1968, 9, 5), "argentina", null)));
        assertEquals(SubstituteWindow.INTERVAL,
                PostwarRules.substituteWindow(EraRules.at(LocalDate.of(1968, 9, 6), "argentina", null)));
        assertEquals(SubstituteWindow.INTERVAL,
                InstantSubstitutes.rule(LocalDate.of(1969, 5, 1), null, "argentina").window());
        assertEquals(SubstituteWindow.ANY,
                PostwarRules.substituteWindow(EraRules.at(LocalDate.of(1970, 3, 20), "argentina", null)));
        assertEquals(SubstituteWindow.ANY,
                PostwarRules.substituteWindow(EraRules.at(LocalDate.of(1968, 9, 7), "england", "football-league")));
        assertEquals(SubstituteWindow.ANY, PostwarRules.substituteWindow(null));
    }
}
