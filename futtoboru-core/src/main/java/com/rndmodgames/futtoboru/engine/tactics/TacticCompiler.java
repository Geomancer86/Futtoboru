package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Factors;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.PlaceNote;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;

/**
 * TAC-02 (Tactics Core): compiles a {@link Tactic} with the {@link TacticCatalogue} into an immutable
 * {@link TacticEffect} that each engine consumes in its own way (producer C14: one catalogue, every engine).
 *
 * <p>For every catalogue setting, in catalogue order: the step the tactic chose (the shape setting: the step of the
 * tactic's shape), else the default; a step the catalogue does not know, or that the season's laws do not allow (era
 * gate), plays the default and is listed as a {@link TacticEffect.Fallback} with its reason key. Then:
 * <ul>
 *   <li>instant: attack and defence multiply over the steps, variances add, condition factors multiply; the captain's
 *       adherence (TAC-05 hook) scales how far each step moves from neutral; the totals are kept within
 *       {@link TacticCatalogue#instantCap()} of 1;</li>
 *   <li>ECS: knob deltas add over the steps and the place notes (a note for a position it does not fit is skipped);
 *       planned moves are the union of the steps that name some.</li>
 * </ul>
 * Pure and deterministic: no dice, no clock, maps in key order, {@code StrictMath}-free arithmetic (products and
 * sums only). The default tactic compiles to exactly neutral instant numbers, so the instant result is bit for bit as
 * before TAC-02.
 */
public final class TacticCompiler {

    /** Reason keys of a fallback ({0}: the season, {1}: the step played). */
    public static final String REASON_UNTIL = "tac_gate_until", REASON_FROM = "tac_gate_from",
            REASON_UNKNOWN = "tac_gate_unknown", REASON_ENGINE = "tac_gate_engine";

    private TacticCompiler() {
    }

    /** Compiles with the core catalogue. */
    public static TacticEffect compile(Tactic tactic, TacticContext context) {
        return compile(tactic, context, TacticCatalogue.loadDefault());
    }

    public static TacticEffect compile(Tactic tactic, TacticContext context, TacticCatalogue catalogue) {
        Tactic t = tactic != null ? tactic : new Tactic(Tactic.DEFAULT_ID, null, null, null);
        TacticContext ctx = context != null ? context : TacticContext.neutral(1888);
        double familiarity = unit(ctx.familiarity().of(t));
        double cohesion = unit(ctx.cohesion().of(t));
        double adherence = unit(ctx.adherence().of(t));

        Map<String, String> steps = new TreeMap<>();
        List<TacticEffect.Fallback> fallbacks = new ArrayList<>();
        double attack = 1.0;
        double defence = 1.0;
        double variance = 0.0;
        Map<String, double[]> conditions = new TreeMap<>();
        Map<String, Double> knobs = new TreeMap<>();
        Set<String> plans = null;
        List<String> anachronisms = new ArrayList<>();
        for (Setting setting : catalogue.settings()) {
            Step step = chosen(t, setting, catalogue, ctx, fallbacks, anachronisms);
            steps.put(setting.id(), step.id());
            TacticCatalogue.Instant in = step.instant();
            attack *= scaled(in.attack(), adherence);
            defence *= scaled(in.defence(), adherence);
            variance += adherence == 1.0 ? in.variance() : in.variance() * adherence;
            for (Map.Entry<String, Factors> c : in.conditions().entrySet()) {
                double[] f = conditions.computeIfAbsent(c.getKey(), k -> new double[] {1.0, 1.0});
                f[0] *= scaled(c.getValue().attack(), adherence);
                f[1] *= scaled(c.getValue().defence(), adherence);
            }
            for (Map.Entry<String, Double> k : step.ecs().knobs().entrySet()) {
                knobs.merge(k.getKey(), k.getValue(), Double::sum);
            }
            if (step.ecs().plans() != null) {
                if (plans == null) {
                    plans = new LinkedHashSet<>();
                }
                plans.addAll(step.ecs().plans());
            }
        }
        for (Map.Entry<String, String> n : t.getNotes().entrySet()) {
            PlaceNote note = catalogue.placeNote(n.getValue());
            Position at = position(n.getKey());
            if (note == null || at == null || !note.positions().contains(at)) {
                fallbacks.add(new TacticEffect.Fallback("note:" + n.getKey(), n.getValue(), null, REASON_UNKNOWN,
                        ctx.season()));
                continue;
            }
            for (Map.Entry<String, Double> k : note.knobs().entrySet()) {
                knobs.merge(k.getKey(), k.getValue(), Double::sum);
            }
        }
        double cap = catalogue.instantCap();
        Map<String, Factors> conds = new TreeMap<>();
        for (Map.Entry<String, double[]> c : conditions.entrySet()) {
            conds.put(c.getKey(), new Factors(c.getValue()[0], c.getValue()[1]));
        }
        return new TacticEffect(t.getId(), steps, fallbacks, capped(attack, cap), capped(defence, cap), variance,
                conds, knobs, plans == null ? null : new ArrayList<>(plans), catalogue.counters(), familiarity,
                cohesion, adherence, anachronisms);
    }

    /** The step a setting plays: the tactic's choice, else the default; unknown or era-gated -> default + reason. */
    private static Step chosen(Tactic t, Setting setting, TacticCatalogue catalogue, TacticContext ctx,
            List<TacticEffect.Fallback> fallbacks, List<String> anachronisms) {
        int season = ctx.season();
        Step def = setting.defaultStep();
        String wanted;
        Step step;
        if (TacticCatalogue.SHAPE.equals(setting.id())) {
            step = catalogue.shapeStep(t.getShape());
            wanted = step != null ? step.id() : t.getShape().name();
        } else {
            wanted = t.getStep(setting.id());
            if (wanted == null) {
                return def;
            }
            step = setting.step(wanted);
        }
        // TAC-13: the era (and the engine) decide in one place, TacticEra
        TacticEra.Check check = TacticEra.checkStep(setting, wanted, step, season, ctx.anachronism());
        if (!check.allowed()) {
            fallbacks.add(new TacticEffect.Fallback(setting.id(), wanted, def.id(), check.reasonKey(), season,
                    check.gateSeason(), check.whyKey()));
            return def;
        }
        if (check.anachronism()) {
            anachronisms.add(step.ref());
        }
        return step;
    }

    /** A step's multiplier with the captain's adherence: the full step at 1, neutral at 0 (exact at 1). */
    private static double scaled(double factor, double adherence) {
        return adherence == 1.0 ? factor : 1.0 + (factor - 1.0) * adherence;
    }

    private static double capped(double x, double cap) {
        return Math.max(1.0 - cap, Math.min(1.0 + cap, x));
    }

    private static double unit(double x) {
        return Double.isNaN(x) ? 1.0 : Math.max(0.0, Math.min(1.0, x));
    }

    private static Position position(String name) {
        try {
            return Position.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
