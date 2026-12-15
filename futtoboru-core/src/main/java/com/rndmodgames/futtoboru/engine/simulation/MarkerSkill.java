package com.rndmodgames.futtoboru.engine.simulation;

import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;

/**
 * TAC66-29 (INST-PAR): the instant result reads a named man-marker (TAC66-12) as the ECS engine does (TAC66-24: the
 * marker follows his man; the marked man loses touches, the space he leaves costs). The side with a marker and a target
 * both in its eleven moves by the dated {@code namedMarker} factors of {@code roles.json}: a little surer at the back
 * and a little less free going forward. A sheet with none named (or before the season) gives exactly 1. No draw.
 */
final class MarkerSkill {

    private MarkerSkill() {
    }

    /** @return {attack, defence} for the side's sheet in the season ({@code {1, 1}} when no marker plays) */
    static double[] factors(TeamSheet sheet, int season, boolean anachronism) {
        RoleCatalogue.NamedMarker nm = RoleCatalogue.loadDefault().namedMarker();
        SetPieceTakers named = sheet != null ? sheet.getSetPieceTakers() : null;
        if (nm == null || named == null || named.getMarkerId() == null || named.getMarkTargetId() == null
                || !anachronism && season < nm.fromSeason()) {
            return new double[] {1.0, 1.0};
        }
        for (int s = 1; s < TeamShape.SLOTS; s++) { // the marker must be on the pitch for the side
            if (named.getMarkerId().equals(sheet.getPlayerId(s))) {
                return new double[] {nm.attack(), nm.defence()};
            }
        }
        return new double[] {1.0, 1.0};
    }
}
