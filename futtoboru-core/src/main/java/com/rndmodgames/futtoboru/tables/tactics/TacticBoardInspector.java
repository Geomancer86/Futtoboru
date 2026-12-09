package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.positions.PlacesFit;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-04 (D90): the pure side of the board's inspector. The best men for a place are ranked by the squad depth chart's own
 * fit ({@link PlacesFit}, the team sheet's ratings), and each is told in the game's words and 1-5 stars (D46: the club's
 * own men are known fully, so the stars are exact). No rule lives in the widget.
 */
public final class TacticBoardInspector {

    /** how many men the inspector offers */
    public static final int BEST = 3;

    private TacticBoardInspector() {
    }

    /** One man's fit for a place: the figure behind the word and the stars. */
    public record Fit(Player man, double value) {
    }

    /**
     * The best {@link #BEST} of {@code men} for {@code place}, best first (ties to the lower id), among those {@code ok}
     * accepts (availability, legality).
     */
    public static List<Fit> best(List<Player> men, Position place, Predicate<Player> ok) {
        List<Fit> fits = new ArrayList<>();
        for (Player p : men) {
            if (p != null && p.getId() != null && ok.test(p)) {
                fits.add(new Fit(p, PlacesFit.INSTANCE.fit(p, place)));
            }
        }
        fits.sort(Comparator.comparingDouble((Fit f) -> -f.value()).thenComparing(f -> f.man().getId()));
        return fits.size() > BEST ? new ArrayList<>(fits.subList(0, BEST)) : fits;
    }

    /** the band word of a fit ("good") */
    public static String word(double value) {
        return LanguageModLoader.getValue(Perception.bandKey(Perception.exact((float) value)));
    }

    /** the exact stars of a fit of the club's own man */
    public static PerceptionStars.Rating stars(double value) {
        return PerceptionStars.exact((float) value);
    }

    /** the first day of the modern book's season, as the year the greyed orders say ("from 1958") */
    public static String modernFrom() {
        return String.valueOf(com.rndmodgames.futtoboru.engine.tactics.TacticWords.modernFrom());
    }

    // ------------------------------------------------------------------------- REV65-11: the disc off its spot

    /** {@code v} kept within {@code -bound..bound}, in the hundredths the tactic stores */
    public static double clampOffset(double v, double bound) {
        double c = Math.max(-bound, Math.min(bound, v));
        return Math.round(c * 100) / 100.0;
    }

    /** the words for how far an offset goes: a yard or two, a few yards, well (a share of its bound, no numbers) */
    static String amount(double offset, double bound) {
        double share = bound <= 0 ? 0 : Math.abs(offset) / bound;
        return LanguageModLoader.getValue(share < 0.34 ? "tb_offset_amount_small"
                : share < 0.67 ? "tb_offset_amount_mid" : "tb_offset_amount_big");
    }

    /**
     * The inspector's why line for a disc moved off its spot ("Pushed a few yards wider: more room for the overlap,
     * less cover inside."), or null when he stands on it. {@code baseLateral} is the spot's own lateral: a move away
     * from the middle is wider, toward it inside.
     */
    public static String offsetLine(double baseLateral, double depth, double lateral, double depthBound,
            double lateralBound) {
        List<String> moves = new ArrayList<>();
        List<String> whys = new ArrayList<>();
        if (lateral != 0) {
            boolean wider = Math.abs(baseLateral + lateral) >= Math.abs(baseLateral);
            moves.add(LanguageModLoader.format(wider ? "tb_offset_wider" : "tb_offset_inside",
                    amount(lateral, lateralBound)));
            whys.add(LanguageModLoader.getValue(wider ? "tb_offset_why_wider" : "tb_offset_why_inside"));
        }
        if (depth != 0) {
            boolean up = depth > 0;
            moves.add(LanguageModLoader.format(up ? "tb_offset_up" : "tb_offset_deeper", amount(depth, depthBound)));
            whys.add(LanguageModLoader.getValue(up ? "tb_offset_why_up" : "tb_offset_why_deeper"));
        }
        if (moves.isEmpty()) {
            return null;
        }
        String move = moves.size() == 1 ? moves.get(0) : LanguageModLoader.format("tb_offset_and", moves.get(0), moves.get(1));
        String why = whys.size() == 1 ? whys.get(0) : LanguageModLoader.format("tb_offset_whys", whys.get(0), whys.get(1));
        return LanguageModLoader.format("tb_offset_line", move, why);
    }

    static LocalDate dayOf(com.rndmodgames.futtoboru.system.SaveGame save) {
        return save != null && save.getGameDate() != null ? save.getGameDate().toLocalDate() : null;
    }
}
