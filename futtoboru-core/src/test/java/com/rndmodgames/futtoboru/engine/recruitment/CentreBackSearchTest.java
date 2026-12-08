package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Filter;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData.Item;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** FIX-CB65: a 1965 search for centre-backs returns men; only a placeholder back with centre-back attributes moves. */
class CentreBackSearchTest {

    private static Player back(boolean central) {
        Player p = new Player();
        p.setPosition(Position.FULL_BACK);
        p.setHeading(central ? 18f : 6f);
        p.setStrength(central ? 18f : 6f);
        p.setMarking(central ? 18f : 6f);
        p.setTackling(central ? 6f : 18f);
        p.setSpeed(central ? 6f : 18f);
        p.setEndurance(central ? 6f : 18f);
        return p;
    }

    @Test
    void argentine1965SearchFindsCentreHalvesAndSourcedBacksStay() {
        assertTrue(TacticEra.modernSheet(1965, "argentina"));
        List<Player> squad = new ArrayList<>();
        Set<Player> unsourced = Collections.newSetFromMap(new IdentityHashMap<>());
        Player sourcedCentral = back(true); // his own article says full-back: stays one
        Player placeholderCentral = back(true);
        Player placeholderWide = back(false);
        squad.addAll(List.of(sourcedCentral, placeholderCentral, placeholderWide, back(false), back(false)));
        unsourced.addAll(List.of(placeholderCentral, placeholderWide, squad.get(3), squad.get(4)));

        PositionAssigner.modernBacks(squad, unsourced);

        assertEquals(Position.FULL_BACK, sourcedCentral.getPosition());
        assertEquals(Position.CENTRE_HALF, placeholderCentral.getPosition());
        assertEquals(Position.FULL_BACK, placeholderWide.getPosition());

        List<Item<String>> items = new ArrayList<>();
        for (Player p : squad) {
            items.add(new Item<>("m", "m", 25, p.getPosition(), 0, 1.0, 1, false, "C", 0, false));
        }
        assertEquals(1, CandidateListData.apply(items, null, false, new Filter(null, false, Position.CENTRE_HALF))
                .size());
    }

    @Test
    void atLeastTwoFullBacksStay() {
        List<Player> squad = new ArrayList<>(List.of(back(true), back(true), back(true)));
        Set<Player> unsourced = Collections.newSetFromMap(new IdentityHashMap<>());
        unsourced.addAll(squad);
        PositionAssigner.modernBacks(squad, unsourced);
        assertEquals(2, squad.stream().filter(p -> p.getPosition() == Position.FULL_BACK).count());
    }
}
