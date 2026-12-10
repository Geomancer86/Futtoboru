package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.matchday.ScoutOrder;
import com.rndmodgames.futtoboru.engine.matchday.OppositionWatch;
import com.rndmodgames.futtoboru.engine.matchday.ScoutOrders;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateOpinions;
import com.rndmodgames.futtoboru.engine.team.ClubShape;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.data.SetPieceTakers;
import com.rndmodgames.futtoboru.engine.simulation.PenaltyKicks;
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
import com.rndmodgames.futtoboru.tables.match.preview.MatchPreviewScreenTable;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.TokenLayout;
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
            String man = p == null ? LanguageModLoader.getValue("tac_board_no_man") : plateOf(p);
            RoleCatalogue.Role role = tactic.getRole(i) == null ? null : roles.role(tactic.getRole(i));
            // REV65-11: a disc moved off its spot stands where the player left it (the match plays it there too)
            slots.add(new TacticBoard.Slot(i, Shape.offsetDepth(spot.depth(), tactic.offsetDepth(i)),
                    Shape.offsetLateral(spot.lateral(), tactic.offsetLateral(i)),
                    LanguageModLoader.getValue(places.get(i).labelKey(day)), man,
                    role == null ? "" : LanguageModLoader.getValue(role.labelKey()), p == null ? null : p.getId(),
                    p == null ? 0 : SlotFit.band(p.getPosition(), shape.slots().get(i)),
                    marksOf(p, sheet, club, day)));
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
        return new TacticBoard.Model(shape.label(), slots, men, phasesOf(engine, tactic, roles),
                club == null || day == null ? null : MatchPreviewScreenTable.kitColour(club, day));
    }

    /**
     * TB-09: the next opponent's expected eleven for the overlay, as the club's scouts know it. Read only: the opponent's
     * standing sheet is peeked (nothing stored), the stars come from the club's own view of each man
     * ({@link Perception#report}; an unseen man carries no stars, never his real figures; the spread follows the
     * observers), the danger men from the filed scout report. Without a next match or a filed scout report the overlay
     * is a muted line saying why.
     */
    public static TacticBoard.Opposition opposition(SaveGame game, Club club, RandomSource root) {
        if (game == null || club == null || game.getGameDate() == null) {
            return TacticBoard.Opposition.none(LanguageModLoader.getValue("tb_opp_no_match"));
        }
        Match next = HomeDashboard.nextMatch(club, game.getGameDate());
        Club opp = next == null ? null : OppositionWatch.opponentOf(game, club, next);
        if (opp == null) {
            return TacticBoard.Opposition.none(LanguageModLoader.getValue("tb_opp_no_match"));
        }
        ScoutOrder order = ScoutOrders.forMatch(game, club.getId(), next.getId());
        ScoutOrder.Report filed = order == null ? null : order.latest();
        if (filed == null || root == null) {
            return TacticBoard.Opposition.none(LanguageModLoader.format("tb_opp_no_report", opp.getName()));
        }
        TeamShape shape = ClubShape.of(game, opp);
        Shape engine = engineShape(shape);
        TeamSheet sheet = TeamSheets.peek(opp);
        if (sheet.getShape() != shape) {
            sheet = sheet.copy();
            sheet.reshape(shape);
        }
        Map<Long, Player> squad = TeamSheets.squadById(opp);
        List<TacticBoard.Foe> men = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Long id = sheet.getPlayerId(i);
            Player p = id == null ? null : squad.get(id);
            if (p == null) {
                continue;
            }
            Perception.Report view = Perception.report(game, p, root);
            PerceptionStars.Rating stars = !view.seen() ? PerceptionStars.NONE
                    : PerceptionStars.onScale(CandidateOpinions.abilityRange(view.consensus(), Perception.isKeeper(p)),
                            CandidateOpinions.LEVEL_CUTS);
            Shape.Slot spot = engine.slot(i);
            men.add(new TacticBoard.Foe(i, spot.depth(), spot.lateral(), nameOf(p), stars,
                    filed.getDangerIds().contains(id)));
        }
        return men.isEmpty() ? TacticBoard.Opposition.none(LanguageModLoader.format("tb_opp_no_report", opp.getName()))
                : new TacticBoard.Opposition(men, null);
    }

    /**
     * TB-07: the engine's own spots per phase for each slot ({@link Shape.Anchors}, with the roles of the tactic's slots
     * on top, as the match plays them); empty for a shape without anchors. Read only.
     */
    public static List<TacticBoard.PhaseSpot> phasesOf(Shape engine, Tactic tactic, RoleCatalogue roles) {
        Shape.Anchors anchors = engine.anchors();
        if (anchors == null) {
            return List.of();
        }
        Shape.Duty[] duties = new Shape.Duty[TeamShape.SLOTS];
        double[] widths = new double[TeamShape.SLOTS];
        java.util.Arrays.fill(widths, 1.0);
        for (int i = 1; i < TeamShape.SLOTS; i++) {
            RoleCatalogue.Role role = tactic == null || tactic.getRole(i) == null ? null : roles.role(tactic.getRole(i));
            if (role != null) {
                duties[i] = role.duty() == null ? null : Shape.Duty.valueOf(role.duty());
                Double w = role.knobs().get("width");
                widths[i] = w == null ? 1.0 : w;
            }
        }
        anchors = anchors.withRoles(duties, widths);
        List<TacticBoard.PhaseSpot> out = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            Shape.Slot slot = engine.slot(i);
            Shape.Duty duty = anchors.duty(i);
            double dd = tactic == null ? 0 : tactic.offsetDepth(i); // REV65-11: the disc's offset, as the match
            double dl = tactic == null ? 0 : tactic.offsetLateral(i);
            out.add(new TacticBoard.PhaseSpot(Shape.offsetDepth(anchors.depth(i, slot, Shape.Phase.ATTACK), dd),
                    Shape.offsetLateral(anchors.lateral(i, slot, Shape.Phase.ATTACK), dl),
                    Shape.offsetDepth(anchors.depth(i, slot, Shape.Phase.DEFEND), dd),
                    Shape.offsetLateral(anchors.lateral(i, slot, Shape.Phase.DEFEND), dl),
                    duty != null && duty.marksTight()));
        }
        return out;
    }

    /**
     * TB-08: the marks of a man on his disc: captain, penalty taker (only under laws with the kick), and the named
     * corner, free-kick and long-throw takers. Read from the standing sheet (the orders are the man's, not the place's).
     */
    static List<TacticBoard.Mark> marksOf(Player p, TeamSheet sheet, Club club, LocalDate day) {
        List<TacticBoard.Mark> marks = new ArrayList<>();
        if (p == null || sheet == null) {
            return marks;
        }
        Long id = p.getId();
        if (id.equals(sheet.getCaptainId())) {
            marks.add(mark("captain"));
        }
        if (id.equals(sheet.getPenaltyTakerId()) && PenaltyKicks.inForce(day, null, CountryContext.of(club))) {
            marks.add(mark("penalty"));
        }
        SetPieceTakers named = sheet.getSetPieceTakers();
        if (named != null) {
            if (id.equals(named.getCornerTakerId())) {
                marks.add(mark("corner"));
            }
            if (id.equals(named.getFreeKickTakerId())) {
                marks.add(mark("freekick"));
            }
            if (id.equals(named.getLongThrowTakerId())) {
                marks.add(mark("longthrow"));
            }
        }
        return marks;
    }

    private static TacticBoard.Mark mark(String id) {
        return switch (id) {
        case "captain" -> new TacticBoard.Mark(id, LanguageModLoader.getValue("tb_mark_captain_g"), "tb_mark_captain");
        case "penalty" -> new TacticBoard.Mark(id, LanguageModLoader.getValue("tb_mark_penalty_g"), "tb_mark_penalty");
        case "corner" -> new TacticBoard.Mark(id, LanguageModLoader.getValue("tb_mark_corner_g"), "tb_mark_corner");
        case "freekick" -> new TacticBoard.Mark(id, LanguageModLoader.getValue("tb_mark_freekick_g"),
                "tb_mark_freekick");
        default -> new TacticBoard.Mark(id, LanguageModLoader.getValue("tb_mark_longthrow_g"), "tb_mark_longthrow");
        };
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

    /** TB-R2: the name plate of a man: his initial and surname ("E. Marsland") */
    static String plateOf(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String plate = TokenLayout.plate(p.getPerson().getName(), p.getPerson().getLastname());
        return plate.isEmpty() ? String.valueOf(p.getId()) : plate;
    }

    private static String nameOf(Player p) {
        if (p.getPerson() == null) {
            return String.valueOf(p.getId());
        }
        String last = p.getPerson().getLastname();
        return last != null && !last.isBlank() ? last : String.valueOf(p.getPerson().getName());
    }
}
