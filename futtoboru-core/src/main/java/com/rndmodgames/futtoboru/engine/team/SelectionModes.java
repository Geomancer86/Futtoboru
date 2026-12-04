package com.rndmodgames.futtoboru.engine.team;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.SelectionMode;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;

/**
 * XI-ROTATE: filling a team sheet by a {@link SelectionMode}. Deterministic and dice-free (same squad, same eleven,
 * every time and in any order of the men): the modes reuse the greedy best-pair fill of {@link TeamSelector#fillEmpty}
 * over the sheet's current shape, weighting or restricting the men. The player's club and the AI's fill by the very
 * same method (D31), so the AI side gets rotation and rest just as he does. The ratings and the fatigue cut are
 * {@code placeholder} (D30): they only have to rank and rest men sensibly until the ECS engine takes the match over.
 */
public final class SelectionModes {

    /** placeholder (D30): a man below this condition (0..100) is "tired" and rested by {@link SelectionMode#REST_TIRED}. */
    public static final double REST_TIRED_FROM = ConditionWords.FIT_FROM;

    /**
     * A rested man's weight: tiny but not zero, so {@link SelectionMode#REST_TIRED} still fields eleven (the greedy
     * fill puts him in only once no fresh man is left for the place).
     */
    static final double BENCHED_WEIGHT = 1e-6;

    /** A fully spent man never counts for nothing under {@link SelectionMode#ROTATION}, so the eleven stays legal. */
    static final double ROTATION_FLOOR = 0.1;

    private SelectionModes() {
    }

    /** A man's condition 0..100 by the loaded training rules (the player sees his own men exactly). */
    public static double condition(Player p) {
        return ConditionWords.conditionOf(p);
    }

    /** Fills {@code sheet} by {@code mode} for the player's club: exact condition, no day's form. */
    public static void fill(TeamSheet sheet, List<Player> available, SelectionMode mode) {
        fill(sheet, available, mode, SelectionModes::condition, null);
    }

    /**
     * Fills {@code sheet}'s eleven by {@code mode} over its current shape, from {@code available}, and stamps the mode
     * on it. Empties first, so the result is the mode's pick alone (the man the secretary moves in afterwards stays).
     *
     * @param condition a man's condition 0..100 (fatigue); null = everyone fresh
     * @param form      the day's seeded form factor per player id ({@link TeamSelector#form}); null = 1 for everyone
     */
    public static void fill(TeamSheet sheet, List<Player> available, SelectionMode mode,
            ToDoubleFunction<Player> condition, Map<Long, Double> form) {
        if (sheet == null) {
            return;
        }
        SelectionMode m = SelectionMode.orBest(mode);
        sheet.clearPlayers();
        sheet.setSelectionMode(m);
        if (m == SelectionMode.BY_LINE) {
            fillByLine(sheet, available, form);
            return;
        }
        Map<Long, Double> weights = new HashMap<>();
        for (Player p : available) {
            if (p == null || p.getId() == null) {
                continue;
            }
            double c = clamp(condition != null ? condition.applyAsDouble(p) : 100.0);
            double w;
            switch (m) {
            case ROTATION:
                // fresher men preferred, so minutes spread and the jaded rest; nobody is zeroed (the eleven stays legal)
                w = Math.max(ROTATION_FLOOR, c / 100.0);
                break;
            case REST_TIRED:
                // a man below the fatigue cut is benched unless he is needed to field eleven
                w = c >= REST_TIRED_FROM ? 1.0 : BENCHED_WEIGHT;
                break;
            default:
                w = 1.0; // BEST_XI: pure perceived rating
                break;
            }
            double f = form != null ? form.getOrDefault(p.getId(), 1.0) : 1.0;
            weights.put(p.getId(), w * f);
        }
        TeamSelector.fillEmpty(sheet, available, weights);
    }

    /**
     * BY_LINE: the best of each natural line fills that line's places of the shape (keeper, backs, half-backs,
     * forwards), each line's men by their skill in it ({@link TeamRatings#line}, ties the lower id). A line short of
     * men leaves its places for the completing fill below, so a man is never dropped and the eleven stays legal.
     */
    private static void fillByLine(TeamSheet sheet, List<Player> available, Map<Long, Double> form) {
        TeamShape shape = sheet.getShape();
        Map<Position.Line, List<Player>> byLine = new EnumMap<>(Position.Line.class);
        for (Position.Line line : Position.Line.values()) {
            byLine.put(line, new ArrayList<>());
        }
        for (Player p : available) {
            if (p == null || p.getId() == null || p.getPosition() == null) {
                continue;
            }
            byLine.get(p.getPosition().getLine()).add(p);
        }
        for (Map.Entry<Position.Line, List<Player>> e : byLine.entrySet()) {
            Position.Line line = e.getKey();
            e.getValue().sort(Comparator.comparingDouble((Player p) -> -TeamRatings.line(p, line))
                    .thenComparing(Player::getId));
        }
        Set<Long> used = new HashSet<>();
        for (int s = 0; s < TeamShape.SLOTS; s++) {
            Position.Line line = shape.slot(s).getLine();
            for (Player p : byLine.get(line)) {
                if (!used.contains(p.getId())) {
                    sheet.setPlayerId(s, p.getId());
                    used.add(p.getId());
                    break;
                }
            }
        }
        // complete any place a line could not fill (keeps the eleven legal) and name a captain
        Map<Long, Double> weights = form != null ? form : null;
        TeamSelector.fillEmpty(sheet, available, weights);
    }

    private static double clamp(double c) {
        return Math.max(0, Math.min(100, c));
    }
}
