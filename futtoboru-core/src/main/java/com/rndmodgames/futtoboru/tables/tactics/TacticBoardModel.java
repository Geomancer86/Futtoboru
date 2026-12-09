package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.country.CountryContext;
import com.rndmodgames.futtoboru.engine.positions.Place;
import com.rndmodgames.futtoboru.engine.positions.PlaceWords;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.team.AttributePlaceFit;
import com.rndmodgames.futtoboru.engine.team.SlotFit;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-01 (D90): builds the {@link TacticBoard.Model} of a tactic: the spots come from the engine's {@link Shape} of the
 * same label (one data source for the board and the match), the place words from {@link PlaceWords} for the day and
 * country, the men from the team sheet and the role chips from the tactic's slot roles. Rules stay out of the widget.
 */
public final class TacticBoardModel {

    private TacticBoardModel() {
    }

    /** The engine shape with this shape's label (same slots, same order; {@code TeamShapeTests}). */
    public static Shape engineShape(TeamShape shape) {
        for (Shape s : Shape.values()) {
            if (s.label().equals(shape.label())) {
                return s;
            }
        }
        throw new IllegalArgumentException("no engine shape " + shape.label());
    }

    /**
     * @param sheet the standing sheet (null: no men yet); its men are moved to the places of {@code tactic}'s shape
     *              on a copy when the shapes differ, so the board previews the shape being edited
     * @param day   the game day (null: the old places and words)
     */
    public static TacticBoard.Model of(Tactic tactic, TeamSheet sheet, Club club, LocalDate day) {
        return of(tactic, sheet, club, day, null);
    }

    /**
     * TB-03 (D90): as {@link #of(Tactic, TeamSheet, Club, LocalDate)} with the observer's doubt: {@code spread} is the
     * attribute points he is unsure of either side of a man's rating in a place (null or 0: his own men, exact stars;
     * see {@link #spreadOf}). Each place carries the band of the man standing in it ({@link SlotFit}) and every man of
     * the squad his band and stars in every place.
     */
    public static TacticBoard.Model of(Tactic tactic, TeamSheet sheet, Club club, LocalDate day,
            ToDoubleFunction<Player> spread) {
        TeamShape shape = tactic.getShape();
        Shape engine = engineShape(shape);
        List<Place> places = PlaceWords.slots(shape.slots(), CountryContext.of(club), day);
        TeamSheet shown = sheet;
        if (sheet != null && sheet.getShape() != shape) {
            shown = sheet.copy();
            shown.reshape(shape);
        }
        Map<Long, Player> squad = club == null ? Map.of() : TeamSheets.squadById(club);
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        List<TacticBoard.Slot> slots = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Shape.Slot spot = engine.slot(i);
            Long id = shown == null ? null : shown.getPlayerId(i);
            Player p = id == null ? null : squad.get(id);
            String man = p == null ? LanguageModLoader.getValue("tac_board_no_man") : nameOf(p);
            RoleCatalogue.Role role = tactic.getRole(i) == null ? null : roles.role(tactic.getRole(i));
            slots.add(new TacticBoard.Slot(i, spot.depth(), spot.lateral(),
                    LanguageModLoader.getValue(places.get(i).labelKey(day)), man,
                    role == null ? "" : LanguageModLoader.getValue(role.labelKey()), p == null ? null : p.getId(),
                    p == null ? 0 : SlotFit.band(p.getPosition(), shape.slots().get(i))));
        }
        List<TacticBoard.Man> men = new ArrayList<>();
        for (Player p : squad.values()) {
            List<Integer> bands = new ArrayList<>();
            List<PerceptionStars.Rating> stars = new ArrayList<>();
            int placed = -1;
            double doubt = spread == null ? 0 : spread.applyAsDouble(p);
            for (int i = 0; i < TeamShape.SLOTS; i++) {
                Position place = shape.slots().get(i);
                bands.add(SlotFit.band(p.getPosition(), place));
                stars.add(starsOf(AttributePlaceFit.INSTANCE.fit(p, place), doubt));
                if (shown != null && p.getId().equals(shown.getPlayerId(i))) {
                    placed = i;
                }
            }
            men.add(new TacticBoard.Man(p.getId(), nameOf(p), placed, bands, stars));
        }
        return new TacticBoard.Model(shape.label(), slots, men);
    }

    /** a rating on the attribute scale as stars: exact with no doubt, else the stars he is sure of and the doubtful ones */
    static PerceptionStars.Rating starsOf(double value, double doubt) {
        float v = (float) Math.max(Perception.MIN, Math.min(Perception.MAX, value));
        if (doubt <= 0) {
            return PerceptionStars.exact(v);
        }
        return PerceptionStars.of(Perception.seen((float) Math.max(Perception.MIN, v - doubt),
                (float) Math.min(Perception.MAX, v + doubt), v));
    }

    /**
     * @return the doubt (attribute points either side) a club view of a man leaves: half the mean width of the ranges
     *         it has seen (an unseen attribute counts the whole scale); his own men are known: 0
     */
    public static double spreadOf(Perception.Report report) {
        if (report == null || report.known()) {
            return 0;
        }
        double sum = 0;
        int n = 0;
        for (Perception.Range r : report.consensus().values()) {
            sum += r.seen() ? r.width() : Perception.MAX - Perception.MIN;
            n++;
        }
        return n == 0 ? Perception.MAX - Perception.MIN : sum / n / 2.0;
    }

    private static String nameOf(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String last = p.getPerson().getLastname();
        return last != null && !last.isBlank() ? last : String.valueOf(p.getPerson().getName());
    }
}
