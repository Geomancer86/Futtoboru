package com.rndmodgames.futtoboru.engine.team;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * POS-b: {@link PlaceFit} from what the game knows today. A man counts in the place of the shape he plays as his own
 * ({@link Position#fits}: a half-back is a wing-half, a centre-forward a striker); a man whose place the shape lacks
 * (an inside right in a 4-2-4) counts in the place of his line his attributes suit best (a striker kicks and heads, a
 * winger runs, a centre-half heads and marks: placeholder weights, D30). His rating there is
 * {@link TeamRatings#inSlot}, the team sheet's own, so a 2-3-5's men rank as they always did.
 */
public final class AttributePlaceFit implements PlaceFit {

    /** the one instance (no state) */
    public static final AttributePlaceFit INSTANCE = new AttributePlaceFit();

    private AttributePlaceFit() {
    }

    @Override
    public double fit(Player p, Position place) {
        return TeamRatings.inSlot(p, place);
    }

    @Override
    public Position placeFor(Player p, TeamShape shape) {
        if (p == null || p.getPosition() == null || shape == null) {
            return null;
        }
        Position own = p.getPosition();
        for (Position slot : shape.slots()) {
            if (own.fits(slot)) {
                return slot;
            }
        }
        Position best = null;
        double bestSkill = 0;
        for (Position slot : shape.slots()) {
            if (slot.getLine() != own.getLine() || slot == best) {
                continue;
            }
            double skill = placeSkill(p, slot);
            if (best == null || skill > bestSkill + 1e-9) {
                best = slot;
                bestSkill = skill;
            }
        }
        return best;
    }

    /** The attributes a place asks for beyond its line's (placeholder, D30). */
    static double placeSkill(Player p, Position place) {
        switch (place) {
        case FULL_BACK:
            return avg(p.getTackling(), p.getSpeed(), p.getMarking(), p.getPositioning());
        case CENTRE_HALF:
            return avg(p.getHeading(), p.getStrength(), p.getMarking(), p.getTackling());
        case SWEEPER:
            return avg(p.getPositioning(), p.getTackling(), p.getPassing(), p.getTeamwork());
        case RIGHT_WING:
        case LEFT_WING:
            return avg(p.getSpeed(), p.getAcceleration(), p.getDribbling());
        case INSIDE_RIGHT:
        case INSIDE_LEFT:
            return avg(p.getDribbling(), p.getPassing(), p.getOneTwos());
        case CENTRE_FORWARD:
        case STRIKER:
            return avg(p.getKicking(), p.getHeading(), p.getStrength(), p.getTrickShots());
        default:
            return TeamRatings.line(p, place.getLine());
        }
    }

    private static double avg(Float... values) {
        double sum = 0;
        for (Float f : values) {
            sum += TeamRatings.v(f);
        }
        return sum / values.length;
    }
}
