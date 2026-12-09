package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.ai.MatchCommand;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamStyle;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ECS-CMD: the orders a manager may give on a watched ECS match, and which of them the era lets him give now. In an era
 * whose bench gives no orders in play ({@code rules.benchOrders} 0, 1888: B-19 V9) a new shape or style is offered only
 * at the interval (or before the kick-off); an instruction goes through the captain at the next dead ball in every era.
 * The order itself goes through the match's logged command path ({@code Live.order}), so a re-watch replays it. Pure.
 */
public final class OrderMenu {

    /** One order on the menu: a shape, a style or an instruction (ordinal {@code arg}). */
    public record Choice(MatchCommand.Kind kind, int arg) {
    }

    private OrderMenu() {
    }

    /** Every order, in the panel's order: the shapes, the styles, then the instructions ("none" first). */
    public static List<Choice> all() {
        List<Choice> out = new ArrayList<>();
        for (Shape s : Shape.values()) {
            if (!s.inMatchOrder()) {
                continue; // ERA-25: the W-M comes from the tactic, not a dead-ball reshuffle
            }
            out.add(new Choice(MatchCommand.Kind.SHAPE, s.ordinal()));
        }
        for (TeamStyle s : TeamStyle.values()) {
            out.add(new Choice(MatchCommand.Kind.STYLE, s.ordinal()));
        }
        for (TeamInstruction i : TeamInstruction.values()) {
            out.add(new Choice(MatchCommand.Kind.INSTRUCTION, i.ordinal()));
        }
        return out;
    }

    /** Whether the era keeps shape and style for the interval: the voice layer on and no bench orders in play. */
    public static boolean intervalOnly(boolean voiceEnabled, int benchOrders) {
        return voiceEnabled && benchOrders == 0;
    }

    /** Whether an order of {@code kind} may be given now: at the break every order, in play as the era allows. */
    public static boolean open(MatchCommand.Kind kind, boolean intervalOnly, boolean atBreak) {
        return switch (kind) {
            case INSTRUCTION -> true;
            case SHAPE, STYLE -> !intervalOnly || atBreak;
            default -> false;
        };
    }

    /** The orders open now, in the panel's order. */
    public static List<Choice> open(boolean intervalOnly, boolean atBreak) {
        List<Choice> out = new ArrayList<>();
        for (Choice c : all()) {
            if (open(c.kind(), intervalOnly, atBreak)) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * TAC65-05: the orders open now in a match of {@code season} (start year): as {@link #open(boolean, boolean)},
     * without the 1958-70 shapes before the season the tactic's era gate offers them ({@link #shapeOffered}).
     */
    public static List<Choice> open(boolean intervalOnly, boolean atBreak, int season, boolean anachronism) {
        return open(intervalOnly, atBreak, season, null, anachronism);
    }

    /** TAC65-06: {@link #open(boolean, boolean, int, boolean)} in {@code country} (a country data id, null unknown). */
    public static List<Choice> open(boolean intervalOnly, boolean atBreak, int season, String country,
            boolean anachronism) {
        List<Choice> out = new ArrayList<>();
        for (Choice c : open(intervalOnly, atBreak)) {
            if (c.kind() != MatchCommand.Kind.SHAPE
                    || shapeOffered(Shape.values()[c.arg()], season, country, anachronism)) {
                out.add(c);
            }
        }
        return out;
    }

    /**
     * TAC65-05: whether an in-match shape may be ordered in a match of {@code season}: the 1888 shapes always (as
     * before), a 1958-70 shape only once {@code TacticEra.shapesOffered} offers it (4-2-4 and 4-3-3 from 1958, 4-4-2
     * from 1966-67; placeholder dates until RP-40), or with the anachronism option.
     */
    public static boolean shapeOffered(Shape shape, int season, boolean anachronism) {
        return shapeOffered(shape, season, null, anachronism);
    }

    /**
     * TAC65-06: {@link #shapeOffered(Shape, int, boolean)} in {@code country} (a country data id, null: unknown, the
     * general date): catenaccio from 1960 in Italy, 1967 elsewhere (placeholder until RP-40).
     */
    public static boolean shapeOffered(Shape shape, int season, String country, boolean anachronism) {
        if (!shape.inMatchOrder()) {
            return false;
        }
        if (!shape.modern()) {
            return true;
        }
        com.rndmodgames.futtoboru.data.TeamShape own = com.rndmodgames.futtoboru.data.TeamShape.valueOf(shape.name());
        for (com.rndmodgames.futtoboru.data.TeamShape s : com.rndmodgames.futtoboru.engine.tactics.TacticEra
                .shapesOffered(season, country, anachronism, com.rndmodgames.futtoboru.data.TeamShape.TWO_THREE_FIVE)) {
            if (s == own) {
                return true;
            }
        }
        return false;
    }

    /** The words on an order's button ("No instruction" for none). */
    public static String label(Choice c) {
        if (c.kind() == MatchCommand.Kind.INSTRUCTION && c.arg() == TeamInstruction.NONE.ordinal()) {
            return LanguageModLoader.getValue("watch_order_none");
        }
        return MatchWatchView.orderLabel(c.kind(), c.arg());
    }
}
