package com.rndmodgames.futtoboru.engine.team;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.SideUnderstanding;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticInstructions;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamUnderstanding;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TAC-08 (Tactics Core §5.3): the bridge from the save's familiarity (TAC-06) and cohesion (TAC-07) to the match
 * engines. At kick-off ({@code MatchSimulator}, every club, the AI's as the player's, D31) {@link #prepare} seeds a club
 * that has never played in this game and freezes its readings into a {@link SideUnderstanding}.
 *
 * <p><b>The neutral point is the start of a new game.</b> The 1888 clubs had played together before the League (the
 * Lancashire and Midland cups, friendlies), so a club's first match seeds its identity tactic (the one on its sheet) at
 * the catalogue's neutral familiarity and every pair of its first eleven at the neutral cohesion (60: "knows it well",
 * "know each other"): a new game plays as before TAC-08 on average, and the season moves the clubs from there (a
 * settled side gains a little, a chopped-and-changed one loses). Every number is a placeholder (D30) from
 * {@code tactics/options.json} ({@code understanding}).
 */
public final class Understanding {

    private Understanding() {
    }

    /**
     * The side's readings at kick-off: seeds the club first when it has never played ({@link #seed}), then
     * {@link #snapshot}. Null for a club without an id (a stand-in fixture).
     */
    public static SideUnderstanding prepare(SaveGame game, Club club, TeamSheet sheet) {
        if (game == null || club == null || club.getId() == null || sheet == null) {
            return null;
        }
        seed(game, club, sheet);
        return snapshot(game, club, sheet);
    }

    /** Seeds a club that has no familiarity book / cohesion matrix yet at the neutral points (see the class note). */
    public static void seed(SaveGame game, Club club, TeamSheet sheet) {
        TacticCatalogue.Understanding u = TacticCatalogue.loadDefault().understanding();
        if (!Familiarity.hasBook(game, club)) {
            Familiarity.seed(game, club, sheet.getTactic(), u.neutralFamiliarity() * 100);
        }
        if (!Cohesion.hasBook(game, club)) {
            List<Long> ids = new ArrayList<>();
            for (int s = 0; s < TeamShape.SLOTS; s++) {
                Long id = sheet.getPlayerId(s);
                if (id != null && !ids.contains(id)) {
                    ids.add(id);
                }
            }
            Cohesion.seed(game, club, ids, u.neutralCohesion() * 100);
        }
    }

    /** The side's readings from the save as it is now (nothing written). */
    public static SideUnderstanding snapshot(SaveGame game, Club club, TeamSheet sheet) {
        ToDoubleFunction<Tactic> reader = Familiarity.reader(game, club);
        Tactic base = sheet.getTactic();
        double kickOff = reader.applyAsDouble(base);
        double[] table = new double[TeamUnderstanding.KEYS];
        TeamStyle baseStyle = sheet.getStyle() == ClubStyle.COMBINATION ? TeamStyle.COMBINATION : TeamStyle.DRIBBLING;
        for (Shape shape : Shape.values()) {
            for (TeamStyle style : TeamStyle.values()) {
                for (TeamInstruction order : TeamInstruction.values()) {
                    table[TeamUnderstanding.key(shape, style, order)] = reader
                            .applyAsDouble(ordered(base, shape, style, baseStyle, order));
                }
            }
        }
        Cohesion.Reading r = Cohesion.reading(game, club, sheet);
        double side = r.side() / 100.0;
        Double backs = r.lines().get(Cohesion.Line.BACKS);
        if (backs == null) {
            backs = r.lines().get(Cohesion.Line.KEEPER_BACKS); // one back: he and the keeper
        }
        Double halves = r.lines().get(Cohesion.Line.HALF_BACKS);
        Double forwards = r.lines().get(Cohesion.Line.FORWARDS);
        return new SideUnderstanding(kickOff, table, Cohesion.pairsBySlot(game, club, sheet), side,
                backs != null ? backs / 100.0 : side, halves != null ? halves / 100.0 : side,
                forwards != null ? forwards / 100.0 : side);
    }

    /**
     * The tactic a side plays after the bench orders {@code shape}, {@code style} and {@code order} (as
     * {@link Familiarity#segments} counts it): the sheet's tactic with the shape and style changed only when they
     * differ from the sheet's, and the order's setting.
     */
    static Tactic ordered(Tactic base, Shape shape, TeamStyle style, TeamStyle baseStyle, TeamInstruction order) {
        Tactic plan = base.copy();
        TeamShape ts = teamShape(shape);
        if (ts != null && ts != base.getShape()) {
            plan.setShape(ts);
        }
        if (style != baseStyle) {
            plan.setLegacyStyle(style == TeamStyle.DRIBBLING ? ClubStyle.DRIBBLING : ClubStyle.COMBINATION);
        }
        return TacticInstructions.withInstruction(plan, order);
    }

    private static TeamShape teamShape(Shape s) {
        try {
            return TeamShape.valueOf(s.name());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
