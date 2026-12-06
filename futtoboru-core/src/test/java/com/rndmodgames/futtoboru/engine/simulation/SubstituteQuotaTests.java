package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * FIX-QUOTA (TRF-12): a foreign substitute never takes a side past the foreigners-per-sheet limit. The same
 * {@code decide} picks for every club (AI alike, D31), and the player's interval offer refuses him with a why line.
 * With no limit the pick is the one made before.
 */
class SubstituteQuotaTests {

    private static final InstantSubstitutes.Rule INJURY = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 1);
    private static final InstantSubstitutes.Rule ANY = new InstantSubstitutes.Rule(SubstituteReason.ANY, 2);

    private static Club club() {
        return MatchEngineContractTests.club(1, 100, 13);
    }

    /** The best eleven with the given reserves on the bench, in order. */
    private static TeamSheet sheet(Club club, List<Long> bench) {
        TeamSheet s = MatchEngineContractTests.sheet(club);
        s.setBench(new ArrayList<>(bench));
        return s;
    }

    private static List<Long> reserves(Club club, TeamSheet eleven) {
        List<Long> out = new ArrayList<>();
        for (Player p : TeamSheets.available(club)) {
            if (!eleven.isSelected(p.getId())) {
                out.add(p.getId());
            }
        }
        return out;
    }

    private static Long personAt(Club club, TeamSheet sheet, int slot) {
        return TeamSheets.squadById(club).get(sheet.getPlayerId(slot)).getPerson().getId();
    }

    private static InstantSubstitutes.Quota quota(int limit, Set<Long> foreignIds) {
        return new InstantSubstitutes.Quota(limit, p -> foreignIds.contains(p.getId()));
    }

    private static List<MatchInjury> carriedOff(Long person) {
        return List.of(new MatchInjury(person, InjuryKind.CARRIED_OFF, 30, null, 9));
    }

    @Test
    void aForeignSubIsRefusedWhenTheElevenIsFull() {
        Club club = club();
        TeamSheet eleven = MatchEngineContractTests.sheet(club);
        List<Long> bench = reserves(club, eleven);
        Long foreignSub = bench.get(0);
        Set<Long> foreign = new HashSet<>(Set.of(eleven.getPlayerId(1), eleven.getPlayerId(2), foreignSub));
        TeamSheet sheet = sheet(club, List.of(foreignSub));
        List<MatchInjury> hurt = carriedOff(personAt(club, sheet, 5)); // a home man goes off

        assertEquals(1, InstantSubstitutes.decide(INJURY, sheet, club, hurt, () -> RandomSource.seeded(3)).size(),
                "no limit: he comes on as before");
        assertTrue(InstantSubstitutes.decide(INJURY, sheet, club, hurt, () -> RandomSource.seeded(3),
                quota(2, foreign)).isEmpty(), "a third foreigner would break the limit of two: no substitution");
        assertEquals(1, InstantSubstitutes.decide(INJURY, sheet, club, hurt, () -> RandomSource.seeded(3),
                quota(3, foreign)).size(), "within a limit of three he may come on");

        // a foreigner going off makes room for a foreign substitute
        List<Substitution> swap = InstantSubstitutes.decide(INJURY, sheet, club, carriedOff(personAt(club, sheet, 1)),
                () -> RandomSource.seeded(3), quota(2, foreign));
        assertEquals(1, swap.size());
        assertEquals(foreignSub, swap.get(0).getOnId());
    }

    @Test
    void aHomeManOnTheBenchIsPickedOverAForeignerPastTheLimit() {
        Club club = club();
        TeamSheet eleven = MatchEngineContractTests.sheet(club);
        List<Long> bench = reserves(club, eleven);
        Set<Long> foreign = new HashSet<>(Set.of(eleven.getPlayerId(1), eleven.getPlayerId(2), bench.get(0)));
        TeamSheet sheet = sheet(club, bench);
        List<Substitution> made = InstantSubstitutes.decide(INJURY, sheet, club, carriedOff(personAt(club, sheet, 5)),
                () -> RandomSource.seeded(3), quota(2, foreign));
        assertEquals(1, made.size());
        assertFalse(foreign.contains(made.get(0).getOnId()), "the home man comes on");
    }

    @Test
    void theTacticalChangeAndASecondInjuryNeverTakeTheSidePastTheLimit() {
        Club club = club();
        TeamSheet eleven = MatchEngineContractTests.sheet(club);
        List<Long> bench = reserves(club, eleven);
        Set<Long> foreign = new HashSet<>(bench); // every reserve a foreigner
        foreign.add(eleven.getPlayerId(2)); // slot 1 (a home man) is the tired man on a tie
        TeamSheet sheet = sheet(club, bench);
        InstantSubstitutes.Quota q = quota(2, foreign);
        List<Substitution> made = InstantSubstitutes.decide(ANY, sheet, club, carriedOff(personAt(club, sheet, 5)),
                () -> RandomSource.seeded(3), q);
        TeamSheet field = sheet;
        for (TeamSheet after : InstantSubstitutes.sheetsAfter(sheet, made)) {
            field = after;
            int n = 0;
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                n += foreign.contains(field.getPlayerId(s)) ? 1 : 0;
            }
            assertTrue(n <= 2, "at most two foreigners on the field after each change: " + n);
        }
        assertEquals(1, made.size(), "one foreigner may come on, the second change is refused");
    }

    @Test
    void theIntervalOfferRefusesHimWithTheWhyLine() {
        Club club = club();
        TeamSheet eleven = MatchEngineContractTests.sheet(club);
        Long foreignSub = reserves(club, eleven).get(0);
        Set<Long> foreign = new HashSet<>(Set.of(eleven.getPlayerId(1), eleven.getPlayerId(2), foreignSub));
        TeamSheet sheet = sheet(club, List.of(foreignSub));
        Long back = personAt(club, sheet, 5);
        List<MatchInjury> hurt = List.of(new MatchInjury(back, InjuryKind.PASSENGER, 20, null, 7));

        assertTrue(InstantSubstitutes.atInterval(INJURY, sheet, club, hurt).offers(back), "no limit: offered");
        InstantSubstitutes.AtInterval at = InstantSubstitutes.atInterval(INJURY, sheet, club, hurt, quota(2, foreign));
        assertFalse(at.offers(back), "only a foreigner left, and the eleven holds two");
        assertEquals("interval_sub_quota", at.whyNotKey(back));
        assertTrue(InstantSubstitutes.atInterval(INJURY, sheet, club, hurt, quota(3, foreign)).offers(back));
    }
}
