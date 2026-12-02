package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.ClubStyle;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;

/**
 * MD-01c (PT1-07): orders to the captain, the hub's step 3. The orders are the team sheet's own shape, style and
 * captain (one source of truth: changing them on the card changes the sheet); the captain answers each in a line of
 * period words. The warnings are the sheet's {@link TeamSheets.Check}: no captain, a short side, men out of position.
 *
 * <p>Today the orders feed only what the instant result already reads (shape, style and the captain's leadership,
 * through {@code TeamStrength}); MATCH-02 makes them act on the result. AI clubs keep their own path (their sheet is
 * picked by {@code TeamSelector}). No UI code, so it is tested headless. The leadership bands are
 * <b>placeholders</b> (D30).
 */
public final class CaptainOrders {

    private CaptainOrders() {
    }

    /** Leadership at or above this: the men follow him (placeholder, D30). */
    static final float LEADER = 14f;
    /** Leadership at or below this: not all of them heed him (placeholder, D30). */
    static final float DOUBTFUL = 8f;

    /**
     * One line of the card.
     *
     * @param key  the bundle key
     * @param args its {0}, {1}... values
     */
    public record Line(String key, List<Object> args) {
    }

    /** {@code orders_answer_shape_two_three_five}: the captain's answer to the shape. */
    public static String shapeAnswerKey(TeamShape shape) {
        TeamShape s = shape != null ? shape : TeamShape.TWO_THREE_FIVE;
        return "orders_answer_shape_" + s.name().toLowerCase(Locale.ROOT);
    }

    /** {@code orders_answer_style_dribbling}: the captain's answer to the style. */
    public static String styleAnswerKey(ClubStyle style) {
        ClubStyle s = style != null ? style : ClubStyle.COMBINATION;
        return "orders_answer_style_" + s.name().toLowerCase(Locale.ROOT);
    }

    /**
     * The captain's answer to being given the armband, by his leadership: the men follow him, he will see it done,
     * or not all of them heed him.
     */
    public static String captainAnswerKey(Player captain) {
        if (captain == null) {
            return "orders_answer_no_captain";
        }
        Float lead = captain.getLeadership();
        if (lead != null && lead >= LEADER) {
            return "orders_answer_captain_leader";
        }
        if (lead != null && lead <= DOUBTFUL) {
            return "orders_answer_captain_doubtful";
        }
        return "orders_answer_captain_steady";
    }

    /**
     * The captain's three lines, one per choice: the shape, the style, and the armband. With no captain the first two
     * come from nobody: only the "nobody to take your orders" line.
     *
     * @param captain the sheet's captain (one of the eleven), or null
     */
    public static List<Line> answers(TeamSheet sheet, Player captain) {
        List<Line> lines = new ArrayList<>();
        if (captain == null || sheet == null) {
            lines.add(new Line("orders_answer_no_captain", List.of()));
            return lines;
        }
        lines.add(new Line(shapeAnswerKey(sheet.getShape()), List.of()));
        lines.add(new Line(styleAnswerKey(sheet.getStyle()), List.of()));
        lines.add(new Line(captainAnswerKey(captain), List.of(TeamSheets.nameOf(captain))));
        return lines;
    }

    /**
     * The card's warnings, from the sheet's check, in order: no captain, a short side (too few fit men or empty
     * places), men out of position. Empty when there is nothing to look at.
     */
    public static List<Line> warnings(TeamSheets.Check check) {
        List<Line> lines = new ArrayList<>();
        if (check == null || check.filled() == 0) {
            lines.add(new Line("orders_warn_no_eleven", List.of()));
            return lines;
        }
        if (check.noCaptain()) {
            lines.add(new Line("hub_sheet_no_captain", List.of()));
        }
        if (check.playsShort()) {
            lines.add(new Line("hub_sheet_short", List.of(check.fitMen())));
        } else if (check.hasEmptyPlaces()) {
            lines.add(new Line("hub_sheet_empty", List.of(check.filled())));
        }
        if (!check.outOfPosition().isEmpty()) {
            lines.add(new Line("hub_sheet_out_of_position", List.of(check.outOfPosition().size())));
        }
        return lines;
    }

    /** @return true when orders were given for {@code match} on this sheet (whether or not they still hold) */
    public static boolean given(TeamSheet sheet, Match match) {
        return sheet != null && match != null && match.getId() != null
                && match.getId().equals(sheet.getOrdersMatchId());
    }

    /**
     * @return true when the orders given for {@code match} still hold: the sheet's shape, style and captain are the
     *         ones ordered (a change from the card or the team sheet editor undoes them)
     */
    public static boolean confirmed(TeamSheet sheet, Match match) {
        return given(sheet, match) && sheet.getOrdersShape() == sheet.getShape()
                && sheet.getOrdersStyle() == sheet.getStyle()
                && java.util.Objects.equals(sheet.getOrdersCaptainId(), sheet.getCaptainId());
    }

    /** @return true when orders were given for {@code match} but the sheet has changed since */
    public static boolean changedSince(TeamSheet sheet, Match match) {
        return given(sheet, match) && !confirmed(sheet, match);
    }

    /** The player gives his orders for {@code match}: what the sheet orders now is recorded; the step is done. */
    public static void confirm(TeamSheet sheet, Match match) {
        if (sheet != null && match != null) {
            sheet.recordOrders(match.getId());
        }
    }

    /** Sets the sheet's shape from the card (the editor's reshape); the orders given no longer hold. */
    public static void setShape(TeamSheet sheet, TeamShape shape) {
        if (sheet != null && shape != null) {
            sheet.reshape(shape);
        }
    }

    /** Sets the sheet's style from the card; the orders given no longer hold. */
    public static void setStyle(TeamSheet sheet, ClubStyle style) {
        if (sheet != null && style != null) {
            sheet.setStyle(style);
        }
    }

    /** MATCH-02: the captain's answer to the standing order ({@code orders_answer_standing_ahead_tight}). */
    public static String standingAnswerKey(StandingOrder order) {
        return "orders_answer_standing_" + StandingOrder.orNone(order).name().toLowerCase(Locale.ROOT);
    }

    /**
     * MATCH-02: sets the standing order for the change of ends from the card (kept on the sheet with the other orders;
     * it does not undo the orders given: it is a separate instruction).
     */
    public static void setStandingOrder(TeamSheet sheet, StandingOrder order) {
        if (sheet != null) {
            sheet.setStandingOrder(StandingOrder.orNone(order));
        }
    }

    /** Names the captain from the card (one of the eleven, or null; anybody else is refused). */
    public static void setCaptain(TeamSheet sheet, Long captainId) {
        if (sheet != null) {
            sheet.setCaptainId(captainId);
        }
    }
}
