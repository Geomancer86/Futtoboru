package com.rndmodgames.futtoboru.engine.team;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * POS-b: how a man suits a place of a shape, the one question the squad depth chart asks. Today's answer is
 * {@link AttributePlaceFit} (his season position, else his attributes); a dated per-country position resolver (POS-a)
 * plugs in by implementing this, and the depth chart ({@link SquadDepth}) needs no change.
 */
public interface PlaceFit {

    /**
     * @return the man's rating in {@code place} on the attribute scale (higher is better); ranks a place's men best to
     *         worst
     */
    double fit(Player p, Position place);

    /**
     * @return the place of {@code shape} whose depth the man counts in (a place he plays as his own, else the best one
     *         of his line), or null when nothing says where he plays (no position)
     */
    Position placeFor(Player p, TeamShape shape);
}
