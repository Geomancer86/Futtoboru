package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/** TAC66-12 (INST-PAR): the instant result reads the named takers' skill; nobody named is exactly 1. */
class SetPieceSkillTest {

    @Test
    void namedTakersMoveTheAttackByTheirSkillAndNoneNamedIsExactlyOne() {
        TeamSheet sheet = new TeamSheet(1L, TeamShape.TWO_THREE_FIVE, ClubStyle.COMBINATION);
        Map<Long, Player> squad = new HashMap<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Player p = new Player();
            p.setId(100L + s);
            p.setCornerKicks(s == 7 ? 19f : s == 3 ? 4f : 10f);
            squad.put(p.getId(), p);
            sheet.setPlayerId(s, p.getId());
        }
        assertEquals(1.0, SetPieceSkill.factor(sheet, squad), 0.0, "no names: bit for bit");

        sheet.setSetPieceTakers(new SetPieceTakers(107L, null, null, null, null));
        double good = SetPieceSkill.factor(sheet, squad);
        sheet.setSetPieceTakers(new SetPieceTakers(103L, null, null, null, null));
        double poor = SetPieceSkill.factor(sheet, squad);
        assertTrue(good > 1.0 && poor < 1.0, good + " " + poor);
        assertTrue(good <= 1.0 + SetPieceSkill.CAP);

        // a man named who does not play: the best of the eleven by the rating takes it
        sheet.setSetPieceTakers(new SetPieceTakers(999L, null, null, null, null));
        assertEquals(good, SetPieceSkill.factor(sheet, squad), 1e-12);
    }
}
