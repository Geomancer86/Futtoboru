package com.rndmodgames.futtoboru.match.ecs.ai;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.match.ecs.body.Shape;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;

/**
 * An order the manager gave while watching his match (F-01): at {@code tick}, side {@code side} changes its shape, its
 * style or its instruction. The sim applies the logged list at the given ticks, so the same seed and the same commands
 * play the same match; an unwatched match has none. The change is held by the side's {@link TeamTacticsComponent} and
 * takes effect at the next dead ball (a restart, half-time).
 *
 * <p>TAC-05: {@link Kind#TACTIC} switches the side to a plan of its captain's book ({@link CaptainBook#PLAN},
 * {@link CaptainBook#CHASING}, {@link CaptainBook#HOLDING}); appended last, so every saved log decodes as before.
 *
 * @param arg ordinal of the {@link Shape}, {@link TeamStyle} or {@link TeamInstruction} or {@link TeamTalk} chosen, or
 *            the book slot of a {@link Kind#TACTIC}
 */
public record MatchCommand(long tick, Team side, Kind kind, int arg) {

    public enum Kind { SHAPE, STYLE, INSTRUCTION, TALK, TACTIC }

    public MatchCommand {
        if (tick < 0 || side == null || kind == null || arg < 0) {
            throw new IllegalArgumentException("bad command " + tick + " " + side + " " + kind + " " + arg);
        }
        int max = switch (kind) {
            case SHAPE -> Shape.values().length;
            case STYLE -> TeamStyle.values().length;
            case INSTRUCTION -> TeamInstruction.values().length;
            case TALK -> TeamTalk.values().length;
            case TACTIC -> CaptainBook.SLOTS;
        };
        if (arg >= max) {
            throw new IllegalArgumentException(kind + " has no choice " + arg);
        }
    }

    public static MatchCommand shape(long tick, Team side, Shape shape) {
        return new MatchCommand(tick, side, Kind.SHAPE, shape.ordinal());
    }

    public static MatchCommand style(long tick, Team side, TeamStyle style) {
        return new MatchCommand(tick, side, Kind.STYLE, style.ordinal());
    }

    public static MatchCommand instruction(long tick, Team side, TeamInstruction instruction) {
        return new MatchCommand(tick, side, Kind.INSTRUCTION, instruction.ordinal());
    }

    /** F-16: the half-time team talk; takes hold at the first dead ball of the second half. */
    public static MatchCommand talk(long tick, Team side, TeamTalk talk) {
        return new MatchCommand(tick, side, Kind.TALK, talk.ordinal());
    }

    /** TAC-05: the captain switches to a plan of his book (a book slot), as the era allows. */
    public static MatchCommand tactic(long tick, Team side, int bookSlot) {
        return new MatchCommand(tick, side, Kind.TACTIC, bookSlot);
    }

    /** Compact saved form: {@code tick:side:kind:arg}, commands joined by {@code ;}. */
    public String encode() {
        return tick + ":" + side.ordinal() + ":" + kind.ordinal() + ":" + arg;
    }

    public static String encode(List<MatchCommand> commands) {
        StringBuilder sb = new StringBuilder();
        for (MatchCommand c : commands) {
            if (sb.length() > 0) {
                sb.append(';');
            }
            sb.append(c.encode());
        }
        return sb.toString();
    }

    public static List<MatchCommand> decode(String text) {
        List<MatchCommand> out = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        for (String part : text.split(";")) {
            String[] f = part.split(":");
            out.add(new MatchCommand(Long.parseLong(f[0]), Team.values()[Integer.parseInt(f[1])],
                    Kind.values()[Integer.parseInt(f[2])], Integer.parseInt(f[3])));
        }
        return out;
    }
}
