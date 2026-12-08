package com.rndmodgames.futtoboru.match.ecs.ai;

import com.rndmodgames.futtoboru.data.MurkOrder;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.match.ecs.Sight;

/**
 * ENG-SIGHT-c: the sides ADAPT to what they cannot see. In fog, where the lamps do not reach and as the light goes at
 * dusk, a side plays shorter and keeps the ball lower, its back line holds a little deeper, its keeper stays nearer his
 * line and its wingers come infield, where they can be seen. How far it goes is the day's murk ({@link #murk}, 0..1)
 * times its long game ({@link #size}): a long-ball side has the most to give up, so it changes most (and keeps less of
 * its strength). An order against it holds part of the shift back ({@link AiParams#sightOrderHold}): "long kicks to the
 * forwards" keeps the ball in the air, "backs up to halfway" the line up, "play to the wings" the wingers wide, and a
 * man's place note asking for the long ball keeps him kicking long. ORD-FOG: the secretary's order for a murky day
 * ({@link MurkOrder}) overrides that: "keep it on the ground" adapts fully, "play our usual game" holds most of it back.
 *
 * <p>The shift is a {@link TacticKnobs} delta on the tactic in force ({@link TacticKnobs#plus}), so every reader of the
 * tactic sees it and the state hash mixes it; the AI and the player's side alike (D31). A clear day changes nothing (the
 * tactic itself is returned). Pure: no random draw, no state; the numbers are {@link AiParams} placeholders (D30).
 */
public final class SightAdaptation {

    /** What made the murk: fog, unlit patches of an exhibition night, or dusk. */
    public enum Cause {
        FOG('f'), DARK('d'), DUSK('g');

        public final char code;

        Cause(char code) {
            this.code = code;
        }

        /** @return the cause of {@code code}, or null */
        public static Cause of(char code) {
            for (Cause c : values()) {
                if (c.code == code) {
                    return c;
                }
            }
            return null;
        }
    }

    private static final int KNOBS = TacticKnobs.Knob.values().length;
    private static final int POSITIONS = Position.values().length;

    private final Sight sight;
    private final AiParams p;
    private final double halfLength;
    private final double halfWidth;

    /**
     * @param sight      the day's sight (fog, unlit patches, dusk)
     * @param p          the AI's numbers
     * @param halfLength half the pitch's length, metres (the unlit share of the ground)
     * @param halfWidth  half its width, metres
     */
    public SightAdaptation(Sight sight, AiParams p, double halfLength, double halfWidth) {
        if (sight == null || p == null) {
            throw new IllegalArgumentException("sight and params are required");
        }
        this.sight = sight;
        this.p = p;
        this.halfLength = halfLength;
        this.halfWidth = halfWidth;
    }

    /**
     * True when the day can make a side adapt (fog, unlit patches or dusk); false: no side ever changes. A sight of
     * weight 0 changes nothing (ENG-FOGSTOP fix: SIGHT-c adapted to it, so SightNeutralityTest's weight-0 match moved).
     */
    public static boolean applies(Sight sight) {
        return sight != null && sight.weight() > 0 && (!sight.clear() || sight.dusky());
    }

    /** The fog's murk, 0..1: none above {@link AiParams#sightFogStartM} of visibility, full at {@code sightFogFullM}. */
    double fogMurk() {
        if (!sight.foggy()) {
            return 0;
        }
        return AiGeometry.clamp01((p.sightFogStartM - sight.visibilityM()) / (p.sightFogStartM - p.sightFogFullM));
    }

    /** The unlit patches' murk at {@code minute}, 0..1. */
    double darkMurk(double minute) {
        return AiGeometry.clamp01(sight.darkShare(minute, halfLength, halfWidth) / p.sightDarkFullShare);
    }

    /** The murk of the day at {@code minute}, 0..1: the worst of fog, unlit patches and dusk. */
    public double murk(double minute) {
        return Math.max(fogMurk(), Math.max(darkMurk(minute), sight.gloom(minute)));
    }

    /** What makes the murk at {@code minute} (the worst of the three), or null when there is none. */
    public Cause cause(double minute) {
        double fog = fogMurk();
        double dark = darkMurk(minute);
        double dusk = sight.gloom(minute);
        if (fog <= 0 && dark <= 0 && dusk <= 0) {
            return null;
        }
        return fog >= dark && fog >= dusk ? Cause.FOG : dark >= dusk ? Cause.DARK : Cause.DUSK;
    }

    /** The number of murk steps ({@link AiParams#sightSteps}). */
    public int steps() {
        return p.sightSteps;
    }

    /** The murk at {@code minute} in steps of 1 / {@link AiParams#sightSteps} (0 .. steps). */
    public int level(double minute) {
        return (int) Math.round(murk(minute) * p.sightSteps);
    }

    /**
     * The side's long game, 0..1: its tactic's lofted-pass weight over {@link AiParams#sightLongLoftRef}, plus the
     * dribbling game's long kicks forward.
     */
    public double longGame(TacticKnobs base, TeamStyle style) {
        return longGame(base, style, p);
    }

    /** ORD-FOG: {@link #longGame(TacticKnobs, TeamStyle)} with these numbers (the game reads it before the match). */
    public static double longGame(TacticKnobs base, TeamStyle style, AiParams p) {
        double loft = base == null || base.neutral() ? 0 : Math.max(0, base.value(TacticKnobs.Knob.LOFT_UTILITY));
        return AiGeometry.clamp01(loft / p.sightLongLoftRef + (style == TeamStyle.DRIBBLING ? p.sightDribblingLong : 0));
    }

    /** The size of the side's shift at murk {@code murk}: 0 on a clear day, up to 1 + gain for a long-ball side. */
    public double size(double murk, double longGame) {
        return murk * (1 + p.sightLongGain * longGame);
    }

    /** True when the order in force holds back the lower, shorter game ("long kicks to the forwards"). */
    public static boolean holdsLoft(TeamInstruction order) {
        return order == TeamInstruction.LONG_KICKS;
    }

    /**
     * ORD-FOG: true when the lower, shorter game is held back: by "long kicks to the forwards" when the murk is left
     * to the captain, always under "play our usual game", never under "keep it on the ground".
     */
    public static boolean holdsLoft(TeamInstruction order, MurkOrder murk) {
        MurkOrder call = MurkOrder.orCaptain(murk);
        return call == MurkOrder.USUAL || call == MurkOrder.CAPTAIN && holdsLoft(order);
    }

    /**
     * The tactic {@code base} as the side plays it at murk level {@code level} (0..steps), with its style and the order
     * in force: {@code base} itself at level 0.
     */
    public TacticKnobs adapt(TacticKnobs base, TeamStyle style, TeamInstruction order, int level) {
        return adapt(base, style, order, MurkOrder.CAPTAIN, level);
    }

    /**
     * ORD-FOG: as {@link #adapt(TacticKnobs, TeamStyle, TeamInstruction, int)} under the secretary's order for a murky
     * day: {@link MurkOrder#CAPTAIN} as before (an order or a place note for the long ball holds part back);
     * {@link MurkOrder#GROUND} the whole shift, whatever the orders and place notes; {@link MurkOrder#USUAL} every part
     * of it times 1 - {@link AiParams#sightUsualHold}.
     */
    public TacticKnobs adapt(TacticKnobs base, TeamStyle style, TeamInstruction order, MurkOrder murk, int level) {
        if (level <= 0) {
            return base;
        }
        MurkOrder call = MurkOrder.orCaptain(murk);
        boolean captain = call == MurkOrder.CAPTAIN;
        double size = size((double) level / p.sightSteps, longGame(base, style))
                * (call == MurkOrder.USUAL ? 1 - p.sightUsualHold : 1);
        double keep = 1 - p.sightOrderHold;
        double ball = captain && holdsLoft(order) ? keep : 1;
        double line = captain && order == TeamInstruction.BACKS_UP ? keep : 1;
        double wings = captain && order == TeamInstruction.WINGS ? keep : 1;
        double[] side = new double[KNOBS];
        side[TacticKnobs.Knob.LOFT_UTILITY.ordinal()] = p.sightLoftShift * size * ball;
        side[TacticKnobs.Knob.PASS_FACTOR.ordinal()] = p.sightPassShift * size * ball;
        side[TacticKnobs.Knob.SHORT_PASS_BIAS_M.ordinal()] = p.sightShortPassShiftM * size * ball;
        side[TacticKnobs.Knob.BACK_LINE_M.ordinal()] = p.sightBackLineShiftM * size * line;
        side[TacticKnobs.Knob.KEEPER_HOME.ordinal()] = p.sightKeeperHomeShift * size;
        side[TacticKnobs.Knob.WINGER_WIDTH.ordinal()] = p.sightWingerWidthShift * size * wings;
        // a man whose place note asks for more of the long ball than his side keeps kicking long (left to the captain)
        double[][] byPos = null;
        if (captain && !base.neutral()) {
            double sideLoft = base.value(TacticKnobs.Knob.LOFT_UTILITY);
            for (Position at : Position.values()) {
                if (base.of(TacticKnobs.Knob.LOFT_UTILITY, at) > sideLoft) {
                    if (byPos == null) {
                        byPos = new double[POSITIONS][];
                        for (int q = 0; q < POSITIONS; q++) {
                            byPos[q] = side.clone();
                        }
                    }
                    for (TacticKnobs.Knob k : new TacticKnobs.Knob[] { TacticKnobs.Knob.LOFT_UTILITY,
                            TacticKnobs.Knob.PASS_FACTOR, TacticKnobs.Knob.SHORT_PASS_BIAS_M }) {
                        byPos[at.ordinal()][k.ordinal()] = side[k.ordinal()] * keep;
                    }
                }
            }
        }
        return base.plus(side, byPos);
    }
    /**
     * A side's adaptation as the report reads it: what made the murk, the largest shift in thousandths (1000: a side
     * with no long game in full murk), whether "long kicks to the forwards" held the lower game back, and (ORD-FOG)
     * the secretary's order for the murk ({@link MurkOrder#CAPTAIN}: none given).
     */
    public record Shift(Cause cause, int permille, boolean held, MurkOrder order) {

        public Shift {
            order = MurkOrder.orCaptain(order);
        }

        /** A shift left to the captain. */
        public Shift(Cause cause, int permille, boolean held) {
            this(cause, permille, held, MurkOrder.CAPTAIN);
        }
    }

    /**
     * The two sides' adaptation in the saved form, {@code "<home>|<away>"}, each a cause letter, the largest shift in
     * thousandths, {@code h} when an order held it back and (ORD-FOG) the murk order's letter ({@link MurkOrder#code},
     * none when left to the captain); empty for a side that never adapted; null when neither did.
     */
    public static String encode(TeamTacticsComponent home, TeamTacticsComponent away) {
        String h = part(home);
        String a = part(away);
        return h.isEmpty() && a.isEmpty() ? null : h + "|" + a;
    }

    private static String part(TeamTacticsComponent tc) {
        if (tc == null || tc.sightPeakCause() == null || !(tc.sightPeak() > 0)) {
            return "";
        }
        MurkOrder murk = MurkOrder.orCaptain(tc.sightPeakOrder());
        return tc.sightPeakCause().code + Long.toString(Math.round(tc.sightPeak() * 1000)) + (tc.sightPeakHeld() ? "h" : "")
                + (murk == MurkOrder.CAPTAIN ? "" : String.valueOf(murk.code));
    }

    /** One side's adaptation from the saved form ({@link #encode}), or null when it did not adapt or cannot be read. */
    public static Shift decode(String text, boolean home) {
        if (text == null) {
            return null;
        }
        int bar = text.indexOf('|');
        String part = bar < 0 ? (home ? text : "") : (home ? text.substring(0, bar) : text.substring(bar + 1));
        if (part.length() < 2) {
            return null;
        }
        Cause cause = Cause.of(part.charAt(0));
        MurkOrder murk = MurkOrder.of(part.charAt(part.length() - 1));
        if (murk != null) {
            part = part.substring(0, part.length() - 1);
        }
        boolean held = part.endsWith("h");
        String digits = part.substring(1, held ? part.length() - 1 : part.length());
        try {
            int permille = Integer.parseInt(digits);
            return cause == null || permille <= 0 ? null : new Shift(cause, permille, held, murk);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
