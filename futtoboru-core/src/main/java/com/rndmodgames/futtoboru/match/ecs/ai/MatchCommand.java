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
 *            the book slot of a {@link Kind#TACTIC}, or {@code benchPlace * SUB_SLOTS + slot} of a
 *            {@link Kind#SUBSTITUTE} (see {@link #subSlot()}, {@link #subBench()}), or the
 *            step code of a {@link Kind#STEP}
 */
public record MatchCommand(long tick, Team side, Kind kind, int arg) {

    public enum Kind { SHAPE, STYLE, INSTRUCTION, TALK, TACTIC, SUBSTITUTE, STEP }

    /** TAC65-08: original slots a SUBSTITUTE order can name (its arg packs the slot below this). */
    public static final int SUB_SLOTS = 32;
    /** TAC65-08: bench places a SUBSTITUTE order can name. */
    public static final int SUB_BENCH = 32;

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
            case SUBSTITUTE -> SUB_SLOTS * SUB_BENCH;
            case STEP -> Integer.MAX_VALUE; // TAC66-14: any step code (non-negative)
        };
        if (kind != Kind.STEP && arg >= max) {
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

    /**
     * TAC65-08: the manager sends bench place {@code benchPlace} (0-based, the sheet's bench order) on for the man of
     * original slot {@code slot}, at the next dead ball the rules allow it.
     */
    public static MatchCommand substitute(long tick, Team side, int slot, int benchPlace) {
        if (slot < 0 || slot >= SUB_SLOTS || benchPlace < 0 || benchPlace >= SUB_BENCH) {
            throw new IllegalArgumentException("bad substitute " + slot + " " + benchPlace);
        }
        return new MatchCommand(tick, side, Kind.SUBSTITUTE, benchPlace * SUB_SLOTS + slot);
    }

    /** TAC66-14: the side plays catalogue step {@code stepCode} (its stable code) from the next tick. */
    public static MatchCommand step(long tick, Team side, int stepCode) {
        return new MatchCommand(tick, side, Kind.STEP, stepCode);
    }

    /** TAC65-08: the original slot a SUBSTITUTE order takes off. */
    public int subSlot() {
        return arg % SUB_SLOTS;
    }

    /** TAC65-08: the bench place a SUBSTITUTE order sends on. */
    public int subBench() {
        return arg / SUB_SLOTS;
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
