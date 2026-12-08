package com.rndmodgames.futtoboru.engine.positions;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.team.AttributePlaceFit;
import com.rndmodgames.futtoboru.engine.team.PlaceFit;

/**
 * POS-c: the squad depth chart's {@link PlaceFit} named by {@link Places}: where a man counts and how well he plays
 * there stay {@link AttributePlaceFit}'s (the team sheet's ratings), and a place of the shape goes by the day's place
 * words of its slots ({@link PlaceWords#slots}): a modern 4-2-4's full backs read "Right Back / Left Back", its
 * centre-halves "Centre Back". Before a modern row the names are the old words, as before.
 */
public final class PlacesFit implements PlaceFit {

    /** the one instance (no state) */
    public static final PlacesFit INSTANCE = new PlacesFit();

    private PlacesFit() {
    }

    @Override
    public double fit(Player p, Position place) {
        return AttributePlaceFit.INSTANCE.fit(p, place);
    }

    @Override
    public Position placeFor(Player p, TeamShape shape) {
        return AttributePlaceFit.INSTANCE.placeFor(p, shape);
    }

    @Override
    public List<String> labelKeys(Position place, TeamShape shape, String country, LocalDate day) {
        List<String> out = new ArrayList<>();
        if (shape == null) {
            out.add(place.labelKey(day));
            return out;
        }
        List<Place> slots = PlaceWords.slots(shape.slots(), country, day);
        for (int i = 0; i < slots.size(); i++) {
            if (shape.slot(i) == place) {
                String key = slots.get(i).labelKey(day);
                if (!out.contains(key)) {
                    out.add(key);
                }
            }
        }
        if (out.isEmpty()) {
            out.add(place.labelKey(day));
        }
        return out;
    }
}
