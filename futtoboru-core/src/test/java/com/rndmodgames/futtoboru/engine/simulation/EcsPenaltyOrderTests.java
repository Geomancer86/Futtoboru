package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.InjuryRules;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.match.ecs.EcsMatchInput;

/**
 * ECS-PEN-TAKER: the order in which an ECS side takes a penalty kick, by MATCH-05's rule: the frozen sheet's penalty
 * man first, then the eleven by skill from the spot (so a missing or absent man falls back to the man
 * {@link PenaltyKicks#taker} would name); nothing before the 1891 laws.
 */
class EcsPenaltyOrderTests {

    private static final LocalDateTime BEFORE = LocalDateTime.of(1888, 12, 8, 15, 0);
    private static final LocalDateTime AFTER = LocalDateTime.of(1891, 12, 5, 15, 0);
    private static final Club HOME = MatchEngineContractTests.club(1, 100, 13);
    private static final Club AWAY = MatchEngineContractTests.club(2, 200, 13);

    private static MatchFixture fixture(LocalDateTime kickOff, TeamSheet home) {
        return new MatchFixture("pen", HOME, AWAY, kickOff, MatchWeather.DRY, false, home,
                MatchEngineContractTests.sheet(AWAY), List.of(), List.of(), InjuryRules.current(), null,
                "football-league");
    }

    private static int slotOf(TeamSheet sheet, Long playerId) {
        for (int s = 0; s < 11; s++) {
            if (playerId.equals(sheet.getPlayerId(s))) {
                return s;
            }
        }
        return -1;
    }

    @Test
    void theNamedManFirstThenTheElevenBySkill() {
        TeamSheet sheet = MatchEngineContractTests.sheet(HOME);
        Map<Long, Player> squad = TeamSheets.squadById(HOME);
        sheet.setPenaltyTakerId(sheet.getPlayerId(4));
        List<Integer> order = EcsMatchEngineAdapter.penaltyOrder(sheet, squad, fixture(AFTER, sheet));
        assertEquals(11, order.size());
        assertEquals(4, order.get(0));
        assertEquals(11, new HashSet<>(order).size(), "every man once");
        for (int k = 2; k < order.size(); k++) {
            double before = PenaltyKicks.skill(squad.get(sheet.getPlayerId(order.get(k - 1))));
            double now = PenaltyKicks.skill(squad.get(sheet.getPlayerId(order.get(k))));
            assertTrue(before >= now, "by skill from the spot: " + order);
        }
    }

    @Test
    void noNamedManOrOneOffTheSheetFallsBackToTheSameRule() {
        TeamSheet sheet = MatchEngineContractTests.sheet(HOME);
        Map<Long, Player> squad = TeamSheets.squadById(HOME);
        Player ace = squad.get(sheet.getPlayerId(7));
        Float was = ace.getPenaltyKicks();
        try {
            ace.setPenaltyKicks(23f);
            sheet.setPenaltyTakerId(null);
            List<Integer> order = EcsMatchEngineAdapter.penaltyOrder(sheet, squad, fixture(AFTER, sheet));
            assertEquals(slotOf(sheet, PenaltyKicks.taker(sheet, squad).getId()), order.get(0));
            assertEquals(7, order.get(0));
            sheet.setPenaltyTakerId(987_654L); // a man not on the sheet
            order = EcsMatchEngineAdapter.penaltyOrder(sheet, squad, fixture(AFTER, sheet));
            assertEquals(7, order.get(0));
            assertEquals(11, order.size());
        } finally {
            ace.setPenaltyKicks(was);
        }
    }

    @Test
    void nothingBeforeThe1891Laws() {
        TeamSheet sheet = MatchEngineContractTests.sheet(HOME);
        sheet.setPenaltyTakerId(sheet.getPlayerId(4));
        assertEquals(List.of(), EcsMatchEngineAdapter.penaltyOrder(sheet, TeamSheets.squadById(HOME),
                fixture(BEFORE, sheet)));
        EcsMatchEngineAdapter.Eleven[] sides = EcsMatchEngineAdapter.Eleven.pair(fixture(BEFORE, sheet));
        assertEquals(List.of(), sides[0].penaltyOrder);
        assertEquals(List.of(), EcsMatchEngineAdapter.input(fixture(BEFORE, sheet), sides[0], sides[1]).home()
                .penaltyOrder());
    }

    @Test
    void theOrderReachesTheEngineInput() {
        TeamSheet sheet = MatchEngineContractTests.sheet(HOME);
        sheet.setPenaltyTakerId(sheet.getPlayerId(9));
        EcsMatchEngineAdapter.Eleven[] sides = EcsMatchEngineAdapter.Eleven.pair(fixture(AFTER, sheet));
        EcsMatchInput in = EcsMatchEngineAdapter.input(fixture(AFTER, sheet), sides[0], sides[1]);
        assertEquals(9, in.home().penaltyOrder().get(0));
        Set<Integer> away = new HashSet<>(in.away().penaltyOrder());
        assertEquals(11, away.size(), "the AI side gets an order by the same rule");
    }

    @Test
    void aSideRefusesASlotOffTheSheet() {
        EcsMatchInput.Side stub = EcsMatchInput.Side.stub();
        assertThrows(IllegalArgumentException.class,
                () -> new EcsMatchInput.Side(stub.sheet(), stub.style(), List.of(11)));
        assertEquals(List.of(), stub.penaltyOrder());
    }
}
