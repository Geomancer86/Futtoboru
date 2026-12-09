package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.match.ecs.ai.TeamInstruction;

/**
 * TAC-01: the ordinal map between today's seven in-match instructions ({@link TeamInstruction}, saved by ordinal in
 * every order log: {@code MatchCommand.arg}) and the catalogue steps they become. Saved orders keep replaying: an
 * ordinal decodes to the same instruction as before, and each instruction names one catalogue step.
 * <pre>
 *   1 PRESS       = closing:goToMan      5 STAY_HOME   = backs:stayHome
 *   2 KEEP_TIGHT  = wings:centre         6 LONG_KICKS  = passing:longRushes
 *   3 WINGS       = wings:toWings        7 MAN_FOR_MAN = defence:combined
 *   4 BACKS_UP    = backs:playUp         0 NONE        = no step
 * </pre>
 * The catalogue carries the same map ({@code instruction} on a step); {@code TacticInstructionsTest} and
 * {@code validate.py} check that they agree.
 */
public final class TacticInstructions {

    /** instruction -> "setting:step" (NONE has none). Never reorder: the ordinals are in saves. */
    private static final Map<TeamInstruction, String> STEPS;
    static {
        Map<TeamInstruction, String> m = new EnumMap<>(TeamInstruction.class);
        m.put(TeamInstruction.PRESS, "closing:goToMan");
        m.put(TeamInstruction.KEEP_TIGHT, "wings:centre");
        m.put(TeamInstruction.WINGS, "wings:toWings");
        m.put(TeamInstruction.BACKS_UP, "backs:playUp");
        m.put(TeamInstruction.STAY_HOME, "backs:stayHome");
        m.put(TeamInstruction.LONG_KICKS, "passing:longRushes");
        m.put(TeamInstruction.MAN_FOR_MAN, "defence:combined");
        STEPS = Collections.unmodifiableMap(m);
    }

    private TacticInstructions() {
    }

    /** The whole map (read-only), in instruction order. */
    public static Map<TeamInstruction, String> map() {
        return STEPS;
    }

    /** @return "setting:step" of an instruction, or null for NONE / null */
    public static String step(TeamInstruction instruction) {
        return instruction == null ? null : STEPS.get(instruction);
    }

    /** @return the step of a saved instruction ordinal ({@code MatchCommand.arg}), or null (NONE, out of range) */
    public static String stepOfOrdinal(int ordinal) {
        TeamInstruction[] all = TeamInstruction.values();
        return ordinal < 0 || ordinal >= all.length ? null : step(all[ordinal]);
    }

    /** @return the instruction a step stands for, or NONE when no instruction maps to it */
    public static TeamInstruction instruction(String setting, String step) {
        String ref = setting + ":" + step;
        for (Map.Entry<TeamInstruction, String> e : STEPS.entrySet()) {
            if (e.getValue().equals(ref)) {
                return e.getKey();
            }
        }
        return TeamInstruction.NONE;
    }

    /** A copy of {@code tactic} with the instruction's step chosen (NONE: an unchanged copy). */
    public static Tactic withInstruction(Tactic tactic, TeamInstruction instruction) {
        Tactic c = tactic.copy();
        String ref = step(instruction);
        if (ref != null) {
            int colon = ref.indexOf(':');
            c.setStep(ref.substring(0, colon), ref.substring(colon + 1));
        }
        return c;
    }

    /** The instructions the tactic's chosen steps stand for, in instruction order (empty: none). */
    public static List<TeamInstruction> instructions(Tactic tactic) {
        List<TeamInstruction> out = new ArrayList<>();
        for (Map.Entry<TeamInstruction, String> e : STEPS.entrySet()) {
            String ref = e.getValue();
            int colon = ref.indexOf(':');
            if (ref.substring(colon + 1).equals(tactic.getStep(ref.substring(0, colon)))) {
                out.add(e.getKey());
            }
        }
        return out;
    }
}
