package com.rndmodgames.futtoboru.engine.recruitment;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSelector;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import java.util.Map;

/**
 * PT-C04b: whom a candidate would replace. Pure: reads the club's standing sheet (or, with none yet, the sheet the
 * committee would pick) and changes nothing; the screen draws both men with the usual perception words.
 */
public final class CompareData {

    private CompareData() {
    }

    /**
     * @return the first-eleven man of the candidate's own place (first such place on the sheet); failing that, the
     *         first man of his line; null when the club has nobody there
     */
    public static Player replaces(Club club, Position position) {
        if (club == null || position == null) {
            return null;
        }
        TeamSheet sheet = club.getTeamSheet();
        if (sheet == null) {
            sheet = TeamSelector.bestSheet(club.getId(), TeamSheets.available(club), null);
        }
        Map<Long, Player> squad = TeamSheets.squadById(club);
        Player sameLine = null;
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Long id = sheet.getPlayerId(s);
            Player p = id != null ? squad.get(id) : null;
            if (p == null) {
                continue;
            }
            Position slot = sheet.position(s);
            if (slot == position) {
                return p;
            }
            if (sameLine == null && slot.getLine() == position.getLine()) {
                sameLine = p;
            }
        }
        return sameLine;
    }
}
