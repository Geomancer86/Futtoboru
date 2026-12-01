package com.rndmodgames.futtoboru.engine.recruitment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class CompareDataTest {

    private static Player man(long id, Position pos) {
        Player p = new Player();
        p.setId(id);
        p.setPosition(pos);
        return p;
    }

    private static Club club(TeamSheet sheet, Player... men) {
        Club c = new Club();
        c.setId(1L);
        c.setPlayers(new ArrayList<>(java.util.List.of(men)));
        c.setTeamSheet(sheet);
        return c;
    }

    @Test
    void picksTheFirstElevenManOfTheSamePlaceNotTheBench() {
        Player bench = man(1, Position.CENTRE_FORWARD);
        Player starter = man(2, Position.CENTRE_FORWARD);
        Player half = man(3, Position.HALF_BACK);
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        sheet.setPlayerId(5, half.getId());
        sheet.setPlayerId(8, starter.getId());
        Club c = club(sheet, bench, starter, half);
        assertSame(starter, CompareData.replaces(c, Position.CENTRE_FORWARD));
        assertSame(half, CompareData.replaces(c, Position.HALF_BACK));
    }

    @Test
    void fallsBackToTheSameLineThenNobody() {
        Player winger = man(1, Position.RIGHT_WING);
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        sheet.setPlayerId(6, winger.getId());
        Club c = club(sheet, winger);
        assertSame(winger, CompareData.replaces(c, Position.CENTRE_FORWARD));
        assertNull(CompareData.replaces(c, Position.GOALKEEPER));
        assertNull(CompareData.replaces(null, Position.GOALKEEPER));
        assertEquals(winger.getId(), 1L);
    }
}
