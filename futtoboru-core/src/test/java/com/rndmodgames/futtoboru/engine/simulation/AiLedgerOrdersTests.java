package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.report.AiLedger;
import com.rndmodgames.futtoboru.engine.report.AiLedger.Kind;
import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/** AI-LEDGER-1: a shape order is a reshape for its side's club; a change and a talk are not. */
class AiLedgerOrdersTests {

    @AfterEach
    void off() {
        AiLedger.enable(false);
    }

    @Test
    void ordersCountAsReshapes() {
        Club home = new Club();
        home.setId(1L);
        Club away = new Club();
        away.setId(2L);
        AiLedger.enable(true);
        EcsMatchEngineAdapter.ledgerOrders(home, away, List.of(MatchCommand.shape(10, Team.HOME, Shape.values()[0]),
                MatchCommand.substitute(20, Team.AWAY, 3, 0)));
        assertEquals(1, AiLedger.count(1L, Kind.RESHAPE));
        assertEquals(0, AiLedger.count(2L, Kind.RESHAPE));
    }
}
