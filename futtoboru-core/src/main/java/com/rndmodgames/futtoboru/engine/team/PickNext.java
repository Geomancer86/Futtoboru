package com.rndmodgames.futtoboru.engine.team;

import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * Playtest bug 7: "he wants minutes" answered in one press. Puts a man in the standing eleven at his own position
 * (else the places of his line, else any place), in the place whose man is weakest there (an empty place first). The
 * man he replaces goes to the reserves. No morale rule here: it only edits the team sheet.
 */
public final class PickNext {

    private PickNext() {
    }

    /** @return the place he would take in the standing sheet, or -1 when he is already in it or cannot play */
    public static int slotFor(TeamSheet sheet, Player p, Map<Long, Player> squad) {
        if (sheet == null || p == null || p.getId() == null || sheet.isSelected(p.getId())
                || !TeamSheets.isAvailable(p)) {
            return -1;
        }
        int best = -1;
        // tier 0: his own position, 1: his line, 2: any place
        for (int tier = 0; tier <= 2 && best < 0; tier++) {
            double weakest = Double.MAX_VALUE;
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                Position slot = sheet.position(s);
                boolean fits = tier == 2 || (tier == 0 ? slot == p.getPosition()
                        : p.getPosition() != null && slot.getLine() == p.getPosition().getLine());
                if (!fits) {
                    continue;
                }
                Player in = sheet.getPlayerId(s) != null ? squad.get(sheet.getPlayerId(s)) : null;
                double value = in == null ? -1 : TeamRatings.inSlot(in, slot);
                if (value < weakest) {
                    weakest = value;
                    best = s;
                }
            }
        }
        return best;
    }

    /**
     * Puts the man in the club's standing eleven (he leaves the second eleven).
     *
     * @return the place he took, or -1 when nothing changed
     */
    public static int pick(Club club, Player p) {
        TeamSheet sheet = TeamSheets.standing(club);
        int slot = slotFor(sheet, p, TeamSheets.squadById(club));
        if (slot < 0) {
            return -1;
        }
        sheet.setPlayerId(slot, p.getId());
        SecondEleven.dropFirstTeamMen(club);
        return slot;
    }
}
