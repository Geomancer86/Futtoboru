package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;
import com.rndmodgames.futtoboru.match.ecs.ai.TacticKnobs;

/**
 * TAC66-14 (TACTICS_MODERN.md 6): the modern sheet's in-match orders. Any step of the catalogue the era offers can be
 * ordered in play through {@code MatchCommand.Kind.STEP}, whose arg is the step's stable code ({@link #code}: from its
 * "setting:step" id, which never changes, so a saved order log replays whatever rows the catalogue gains). The classic
 * book keeps the seven {@code TeamInstruction} orders ({@link #modernOrders}).
 *
 * <p>Left out of the in-match list: the shape itself (the SHAPE order changes the shape), the passing game (the STYLE
 * order) and the toss (decided before the kick-off). TACUI-HT: the other settings of the shape group (centre half,
 * wing halves, interchange) are knob steps like any other and are ordered in play. A step is offered when its era gate allows it in the match's
 * season and country ({@link TacticEra#checkStep}: a step still flagged {@code needsEngine} is not), the sheet of that
 * book shows it ({@link TacticWords#shown}), and its setting has another step to go to.
 */
public final class TacticSteps {

    /** The settings no in-match step order touches (each has its own order, or none in play). */
    static final Set<String> NOT_IN_PLAY = Set.of(Tactic.PASSING, "toss");

    /** One setting on the in-match list and its steps offered, in catalogue order. */
    public record Offer(Setting setting, List<Step> steps) {
        public Offer {
            steps = List.copyOf(steps);
        }
    }

    private TacticSteps() {
    }

    /** The stable code of step {@code ref} ("setting:step"): non-negative, the same in every run and version. */
    public static int code(String ref) {
        return ref.hashCode() & Integer.MAX_VALUE;
    }

    public static int code(Step step) {
        return code(step.ref());
    }

    /** @return the catalogue step of {@code code}, or null when none has it */
    public static Step stepOf(TacticCatalogue catalogue, int code) {
        for (Setting s : catalogue.settings()) {
            for (Step st : s.steps()) {
                if (code(st) == code) {
                    return st;
                }
            }
        }
        return null;
    }

    /** True when the match is ordered from the modern book (step orders), false: the seven classic orders. */
    public static boolean modernOrders(int season, String country) {
        return TacticWords.modern(season, country);
    }

    /** The settings and steps a side may be ordered in play in {@code season} in {@code country}. */
    public static List<Offer> offered(TacticCatalogue catalogue, int season, String country, boolean anachronism) {
        return offers(catalogue, season, country, anachronism, false);
    }

    /**
     * TACUI-HT-B: the half-time panel's offer: {@link #offered} plus the shape and the passing game, each with the steps
     * the era allows. They are not knob steps: the panel sends them as a SHAPE / STYLE order on the ECS engine (the
     * match's own order path), and as steps of the second half's tactic on the instant engine ({@link #withSteps}).
     */
    public static List<Offer> offeredAtInterval(TacticCatalogue catalogue, int season, String country,
            boolean anachronism) {
        return offers(catalogue, season, country, anachronism, true);
    }

    private static List<Offer> offers(TacticCatalogue catalogue, int season, String country, boolean anachronism,
            boolean withShapeAndPassing) {
        boolean modern = modernOrders(season, country);
        List<Offer> out = new ArrayList<>();
        for (Setting s : catalogue.settings()) {
            boolean shapeOrPassing = TacticCatalogue.SHAPE.equals(s.id()) || Tactic.PASSING.equals(s.id());
            if (shapeOrPassing ? !withShapeAndPassing
                    : NOT_IN_PLAY.contains(s.id()) || !TacticWords.shown(s, season, anachronism, false)) {
                continue;
            }
            List<Step> steps = new ArrayList<>();
            for (Step st : s.steps()) {
                if (TacticEra.checkStep(s, st.id(), st, season, country, anachronism).allowed()
                        && TacticWords.shown(st, modern, country, anachronism, st.id().equals(s.defaultId()))) {
                    steps.add(st);
                }
            }
            if (steps.size() >= 2) {
                out.add(new Offer(s, steps));
            }
        }
        return out;
    }

    /**
     * The engine's table of the steps offered: each step's knob deltas against the step the compiled tactic holds in
     * its setting, so ordering it plays that setting at the step ordered. {@link StepOrders#NONE} when none.
     */
    public static StepOrders orders(TacticEffect effect, TacticCatalogue catalogue, List<Offer> offers) {
        Map<Integer, StepOrders.Entry> table = new TreeMap<>();
        for (Offer o : offers) {
            Step held = effect == null ? null : catalogue.step(o.setting().id(), effect.step(o.setting().id()));
            double[] base = TacticKnobs.deltas(held != null ? held.ecs().knobs() : null);
            for (Step st : o.steps()) {
                double[] d = TacticKnobs.deltas(st.ecs().knobs());
                for (int k = 0; k < d.length; k++) {
                    d[k] -= base[k];
                }
                table.put(code(st), new StepOrders.Entry(o.setting().id(), d));
            }
        }
        return StepOrders.of(table);
    }

    /**
     * INST-PAR: {@code tactic} with the steps of {@code codes} put in force (a later code in the same setting wins), as
     * the instant result plays a second half ordered at the interval; {@code tactic} itself when no code is known.
     */
    public static Tactic withSteps(Tactic tactic, TacticCatalogue catalogue, List<Integer> codes) {
        if (tactic == null || codes == null || codes.isEmpty()) {
            return tactic;
        }
        Tactic out = null;
        for (int c : codes) {
            Step st = stepOf(catalogue, c);
            if (st == null) {
                continue;
            }
            if (out == null) {
                out = tactic.copy();
            }
            if (TacticCatalogue.SHAPE.equals(st.setting())) {
                TacticSheetView.choose(out, st, catalogue); // TACUI-HT-B: the shape is the tactic's, not a step
                continue;
            }
            out.setStep(st.setting(), st.id());
        }
        return out != null ? out : tactic;
    }
}
