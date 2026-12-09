package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.InjuryKind;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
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

    /**
     * FIX-QUOTA2: two hurt men called off at the interval and one place left for a foreigner: the second call is
     * refused, and the record says so (his call is no substitution, he stays in the eleven, the why line names the
     * limit), for every club alike (settle is every side's).
     */
    @Test
    void twoCallsAtTheIntervalOneFitsTheRecordMatchesTheEleven() {
        InstantSubstitutes.Rule two = new InstantSubstitutes.Rule(SubstituteReason.INJURY, 2);
        Club club = club();
        TeamSheet eleven = MatchEngineContractTests.sheet(club);
        List<Long> bench = reserves(club, eleven).subList(0, 2);
        Set<Long> foreign = new HashSet<>(bench); // both reserves foreigners
        foreign.add(eleven.getPlayerId(1)); // one on the field: a limit of two leaves one place
        TeamSheet sheet = sheet(club, bench);
        Long a = personAt(club, sheet, 5);
        Long b = personAt(club, sheet, 6);
        List<MatchInjury> hurt = List.of(new MatchInjury(a, InjuryKind.PASSENGER, 20, null, 7),
                new MatchInjury(b, InjuryKind.PASSENGER, 30, null, 7));
        Map<Long, HurtCall> calls = Map.of(a, HurtCall.SUBSTITUTE, b, HurtCall.SUBSTITUTE);
        InstantSubstitutes.Quota q = quota(2, foreign);
        InstantSubstitutes.AtInterval at = InstantSubstitutes.atInterval(two, sheet, club, hurt, q);
        assertTrue(at.offers(a) && at.offers(b), "each man on his own may be replaced");

        InstantSubstitutes.Settled settled = InstantSubstitutes.settle(at, sheet, club, hurt, q, calls,
                () -> RandomSource.seeded(3));
        Long first = a < b ? a : b;
        Long second = a < b ? b : a;
        Long firstPlayer = sheet.getPlayerId(InstantSubstitutes.slotOf(sheet, TeamSheets.squadById(club), first));
        Long secondPlayer = sheet.getPlayerId(InstantSubstitutes.slotOf(sheet, TeamSheets.squadById(club), second));
        assertEquals(1, settled.subs().size(), "one foreigner comes on");
        assertEquals(firstPlayer, settled.subs().get(0).getOffId());
        assertEquals(HurtCall.SUBSTITUTE, settled.calls().get(first));
        assertTrue(settled.calls().get(second) != HurtCall.SUBSTITUTE, "the refused call is no substitution");
        assertEquals(Set.of(second), settled.refused());
        assertEquals("interval_sub_quota", settled.whyNotKey(second));
        assertEquals(null, settled.whyNotKey(first));

        // the record and the eleven agree: the refused man is still on, and his injury record keeps him on
        TeamSheet field = InstantSubstitutes.sheetsAfter(sheet, settled.subs()).get(0);
        assertTrue(field.isSelected(secondPlayer), "he stays on");
        assertFalse(field.isSelected(firstPlayer), "the man replaced is off");
        for (MatchInjury i : HurtMen.secondHalf(hurt, settled.calls(), InjuryRules.current(),
                RandomSource.seeded(4))) {
            if (i.getPersonId().equals(second)) {
                assertTrue(!HurtMen.offBy(i, 60) || i.getWorsenedMinute() != null, "the record keeps him on");
            } else {
                assertTrue(HurtMen.offBy(i, 60), "the record takes the replaced man off");
            }
        }

        // the same draws as the granted call alone; with no limit both come on
        InstantSubstitutes.Settled alone = InstantSubstitutes.settle(at, sheet, club, hurt, q,
                Map.of(first, HurtCall.SUBSTITUTE, second, HurtCall.KEEP), () -> RandomSource.seeded(3));
        assertEquals(1, alone.subs().size());
        assertEquals(alone.subs().get(0).getMinute(), settled.subs().get(0).getMinute());
        assertEquals(alone.subs().get(0).getOnId(), settled.subs().get(0).getOnId());
        InstantSubstitutes.AtInterval free = InstantSubstitutes.atInterval(two, sheet, club, hurt);
        InstantSubstitutes.Settled both = InstantSubstitutes.settle(free, sheet, club, hurt,
                InstantSubstitutes.Quota.NONE, calls, () -> RandomSource.seeded(3));
        assertEquals(2, both.subs().size());
        assertTrue(both.refused().isEmpty());
    }
}
