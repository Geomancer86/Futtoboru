package com.rndmodgames.futtoboru.engine.team;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.era.PostwarRules.SubstituteReason;

/**
 * SUB-02 (docs/design/ERA_RULES_1946_1966.md 6.4): the AI's bench pick and the secretary's choice of a bench slot. On
 * the 16-man squad of {@link TeamSheetTests#squad}: ids 100..110 the eleven, 111 a reserve keeper, 112 a full back,
 * 113 a half back, 114 a centre forward, 115 a left wing.
 */
class BenchPickTests {

    private static TeamSheet eleven(Club club) {
        TeamSheet sheet = new TeamSheet(club.getId(), TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            sheet.setPlayerId(i, 100L + i);
        }
        return sheet;
    }

    private static Player man(Club club, long id) {
        return TeamSheets.squadById(club).get(id);
    }

    /** Makes {@code p} a specialist: strong in the forward line only. */
    private static void forwardOnly(Player p, float forward, float rest) {
        p.setDribbling(forward); p.setKicking(forward); p.setSpeed(forward); p.setAcceleration(forward);
        p.setTrickShots(forward); p.setOneTwos(forward);
        p.setTackling(rest); p.setMarking(rest); p.setHeading(rest); p.setStrength(rest); p.setPositioning(rest);
        p.setPassing(rest); p.setTeamwork(rest); p.setEndurance(rest); p.setStamina(rest);
    }

    @Test
    void underKeeperInjuryTheReserveKeeperIsPicked() {
        Club club = TeamSheetTests.squad(1);
        assertEquals(List.of(111L), Bench.pick(eleven(club), club, 2, SubstituteReason.GOALKEEPER_INJURY),
                "only a keeper may be named");
    }

    @Test
    void underInjuryTheUtilityManComesFirst() {
        Club club = TeamSheetTests.squad(1);
        // 112..115 are 9 everywhere (utility men); make 112 a better forward specialist and 114 a stronger utility man
        forwardOnly(man(club, 112), 14f, 6f);
        Player utility = man(club, 114);
        utility.setTackling(11f); utility.setMarking(11f); utility.setHeading(11f); utility.setStrength(11f);
        utility.setPositioning(11f); utility.setKicking(11f); utility.setPassing(11f); utility.setTeamwork(11f);
        utility.setEndurance(11f); utility.setStamina(11f); utility.setDribbling(11f); utility.setSpeed(11f);
        utility.setAcceleration(11f); utility.setTrickShots(11f); utility.setOneTwos(11f);
        assertEquals(1, Bench.versatility(man(club, 112)), "a specialist plays one line");
        assertEquals(3, Bench.versatility(utility), "a utility man plays all three");
        List<Long> bench = Bench.pick(eleven(club), club, 3, SubstituteReason.INJURY);
        assertEquals(List.of(114L, 113L, 115L), bench,
                "widest positions first, the better utility man ahead; the specialist and the keeper wait");
    }

    @Test
    void withNoUtilityManTheBestOutfieldReserveIsPicked() {
        Club club = TeamSheetTests.squad(1);
        for (long id = 112; id <= 115; id++) {
            forwardOnly(man(club, id), 8f + (id - 112), 4f);
        }
        assertEquals(List.of(115L), Bench.pick(eleven(club), club, 1, SubstituteReason.ANY),
                "all specialists: the best outfield man");
    }

    @Test
    void theReserveKeeperIsPickedOnlyWhenNoOutfieldManIsLeft() {
        Club club = TeamSheetTests.squad(1);
        List<Long> bench = Bench.pick(eleven(club), club, 5, SubstituteReason.INJURY);
        assertEquals(111L, bench.get(4), "the keeper last under the injury rule");
    }

    @Test
    void anAiBenchIgnoresWhoWasNamedBefore() {
        Club club = TeamSheetTests.squad(1);
        TeamSheet sheet = eleven(club);
        sheet.setBench(List.of(115L));
        assertEquals(List.of(112L), Bench.pick(sheet, club, 1, SubstituteReason.INJURY),
                "the pick is the rule's, not the stale bench's");
    }

    @Test
    void theSecretaryChoosesABenchSlotAndTheRestIsTheDefault() {
        Club club = TeamSheetTests.squad(1);
        TeamSheet sheet = eleven(club);
        Bench.choose(sheet, club, 1, 115L, 2, SubstituteReason.INJURY);
        assertEquals(List.of(112L, 115L), sheet.getBench(), "slot 1 his man, slot 0 the default pick");
        Bench.choose(sheet, club, 0, 115L, 2, SubstituteReason.INJURY);
        assertEquals(List.of(115L, 112L), sheet.getBench(), "a man named in another slot swaps");
        Bench.choose(sheet, club, 0, 104L, 2, SubstituteReason.INJURY);
        assertEquals(List.of(115L, 112L), sheet.getBench(), "a man of the eleven is refused");
        Bench.choose(sheet, club, 0, 113L, 1, SubstituteReason.GOALKEEPER_INJURY);
        assertEquals(List.of(111L), sheet.getBench(), "an outfield man is refused when only the keeper may go off");
        Bench.name(sheet, club, 2, SubstituteReason.INJURY);
        assertTrue(sheet.getBench().contains(111L) && sheet.benchCount() == 2, "his keeper stays, one more named");
    }
}
