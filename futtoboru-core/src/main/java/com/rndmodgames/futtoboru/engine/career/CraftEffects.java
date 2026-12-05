package com.rndmodgames.futtoboru.engine.career;

import java.util.List;

import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.SecretaryCraft;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;

/**
 * CAREER-04b (DIFFICULTY.md section 2, SECRETARY_CAREER.md section 3.3): what the secretary's skills do. Small
 * placeholder effects (D30), centred on {@link SecretaryCraft#DEFAULT_OTHER} (a man of the start level moves
 * nothing, so old expectations hold), the same function for the player's man and every AI secretary (D31), no draw.
 * <ul>
 * <li><b>Judging</b>: read where it always was, by {@code Perception.sigma} (a better judge's range is narrower); the
 * four groups grow in {@link CraftLearning}, so a learned eye narrows every range he gives, his own and an AI's.</li>
 * <li><b>Negotiating</b>: a man's chance to accept the terms ({@link #handTerm}).</li>
 * <li><b>Press handling</b>: a statement's move to a paper's relation ({@link #pressFactor}).</li>
 * <li><b>Administration</b> and <b>coaching and tactics</b>: no reader yet (no obvious one; CAREER-04c or later).</li>
 * </ul>
 */
public final class CraftEffects {

    /** the chance added per negotiating point above the start level (placeholder): 23 adds 0.068 */
    public static final double HAND_PER_POINT = 0.004;
    /** the share of a statement's move gained per press point above the start level (placeholder): 23 adds 51% */
    public static final double PRESS_PER_POINT = 0.03;
    /** a term this small is not worth a line */
    public static final double LINE_MIN = 0.01;

    private CraftEffects() {
    }

    /** @return the chance he adds to a man's acceptance: positive for a practised hand, negative for a green one */
    public static double handTerm(Person secretary) {
        if (secretary == null) {
            return 0;
        }
        return (CraftLearning.level(secretary, CraftLearning.NEGOTIATING) - SecretaryCraft.DEFAULT_OTHER)
                * HAND_PER_POINT;
    }

    /**
     * @return what his press handling does to a statement's relation move: a better hand makes praise land harder and
     *         a blow softer; a green one the reverse. 1 at the start level or with no secretary.
     */
    public static double pressFactor(Person secretary, double move) {
        if (secretary == null || move == 0) {
            return 1;
        }
        double f = (CraftLearning.level(secretary, CraftLearning.PRESS) - SecretaryCraft.DEFAULT_OTHER)
                * PRESS_PER_POINT;
        return move > 0 ? 1 + f : 1 - f;
    }

    /** Puts a why line on the man's page unless his newest line is the same. Draw-free. */
    public static void say(Person man, String spec) {
        if (man == null || spec == null) {
            return;
        }
        List<String> why = man.craft().getWhy();
        if (!why.isEmpty() && why.get(why.size() - 1).equals(spec)) {
            return;
        }
        CraftLearning.why(man, spec);
    }

    /** @return the why line of a negotiating term (whole percent points), or null when too small to name */
    public static String handWhy(double term) {
        if (Math.abs(term) < LINE_MIN) {
            return null;
        }
        return WhyLine.of(term > 0 ? "craft_effect_hand_good" : "craft_effect_hand_poor",
                String.valueOf(Math.round(Math.abs(term) * 100)));
    }

    /** @return the why line of a press statement that landed differently, or null when it did not */
    public static String pressWhy(double factor) {
        if (Math.abs(factor - 1) < LINE_MIN) {
            return null;
        }
        return WhyLine.of(factor > 1 ? "craft_effect_press_good" : "craft_effect_press_poor");
    }
}
