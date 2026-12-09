package com.rndmodgames.futtoboru.engine.tactics;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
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
 * TAC-08: then the side's familiarity with the tactic and its men's understanding (the context's readings) move the
 * capped multipliers and the variance ({@link #understood}; never more than the catalogue's understanding cap).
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
        List<Setting> withFour = new ArrayList<>();
        for (Setting setting : catalogue.settings()) {
            Step step = chosen(t, setting, catalogue, ctx, fallbacks, anachronisms);
            steps.put(setting.id(), step.id());
            if (step.backFour() != null) {
                withFour.add(setting);
            }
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
        // TAC66-07: a step's back-four form plays on top of it when the shape played is a flat back four and the form's
        // own dated law is in force (the offside trap's step-up: two-opponent offside, D84 Q-4)
        List<String> backFour = new ArrayList<>();
        TeamShape played = playedShape(t, steps, catalogue);
        for (Setting setting : withFour) {
            Step four = setting.step(steps.get(setting.id())).backFour();
            if (played == null || !played.backFour() || !TacticEra.checkStep(setting, four.id(), four, ctx.season(),
                    ctx.country(), ctx.anachronism()).allowed()) {
                continue;
            }
            backFour.add(setting.id());
            TacticCatalogue.Instant in = four.instant();
            attack *= scaled(in.attack(), adherence);
            defence *= scaled(in.defence(), adherence);
            variance += adherence == 1.0 ? in.variance() : in.variance() * adherence;
            for (Map.Entry<String, Double> k : four.ecs().knobs().entrySet()) {
                knobs.merge(k.getKey(), k.getValue(), Double::sum);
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
        double[] roleFactors = {1.0, 1.0};
        List<TacticEffect.SlotRole> roles = compileRoles(t, ctx, fallbacks, roleFactors);
        if (!roles.isEmpty()) {
            // TAC66-10 (INST-PAR): the same compiled roles the ECS side plays, as the instant multipliers of each role
            attack *= scaled(roleFactors[0], adherence);
            defence *= scaled(roleFactors[1], adherence);
        }
        double cap = catalogue.instantCap();
        Map<String, Factors> conds = new TreeMap<>();
        for (Map.Entry<String, double[]> c : conditions.entrySet()) {
            conds.put(c.getKey(), new Factors(c.getValue()[0], c.getValue()[1]));
        }
        TacticEffect.Understood u = understood(t, ctx, steps, catalogue.understanding());
        double a = capped(attack, cap);
        double d = capped(defence, cap);
        if (!u.neutral()) {
            a *= u.attack();
            d *= u.defence();
            variance += u.variance();
        }
        return new TacticEffect(t.getId(), steps, fallbacks, a, d, variance, conds, knobs,
                plans == null ? null : new ArrayList<>(plans), catalogue.counters(), familiarity, cohesion, adherence,
                anachronisms, u, roles, backFour);
    }

    /**
     * TAC66-09: the role of each slot of the shape, in slot order. A role the catalogue does not know, that the slot
     * does not fit, or that the season's laws do not allow (the anachronism option lifts the dates) is dropped: the slot
     * plays its shape's own duty, and the fallback says why ({@code setting} "role:slot"). TAC66-10: the ECS adapter
     * reads the list per slot; {@code factors} (attack, defence) take the product of the kept roles' instant multipliers.
     */
    private static List<TacticEffect.SlotRole> compileRoles(Tactic t, TacticContext ctx,
            List<TacticEffect.Fallback> fallbacks, double[] factors) {
        List<TacticEffect.SlotRole> out = new ArrayList<>();
        if (t.getRoles().isEmpty()) {
            return out;
        }
        RoleCatalogue roles = RoleCatalogue.loadDefault();
        for (int slot = 0; slot < t.getShape().slots().size(); slot++) {
            String id = t.getRole(slot);
            if (id == null) {
                continue;
            }
            RoleCatalogue.Role role = roles.role(id);
            String ref = "role:" + slot;
            if (role == null || !role.fits(t.getShape().slot(slot))) {
                fallbacks.add(new TacticEffect.Fallback(ref, id, null, REASON_UNKNOWN, ctx.season()));
            } else if (!ctx.anachronism() && !role.allowedIn(ctx.season(), ctx.country())) {
                fallbacks.add(new TacticEffect.Fallback(ref, id, null, REASON_FROM, ctx.season(), role.fromSeason(),
                        role.whyKey()));
            } else {
                out.add(new TacticEffect.SlotRole(slot, role.id(), role.duty(), role.knobs()));
                factors[0] *= role.instantAttack();
                factors[1] *= role.instantDefence();
            }
        }
        return out;

    }
    /** TAC66-07: the shape the compiled tactic plays (its shape step's, the era fallback included). */
    private static TeamShape playedShape(Tactic t, Map<String, String> steps, TacticCatalogue catalogue) {
        String id = steps.get(TacticCatalogue.SHAPE);
        Step step = id == null ? null : catalogue.step(TacticCatalogue.SHAPE, id);
        return step != null && step.shape() != null ? step.shape() : t.getShape();
    }

    /**
     * TAC-08 (C5/C6): what the side's familiarity with this tactic and its men's understanding do to the instant
     * numbers ({@link TacticCatalogue.Understanding}). A hook left at its FULL default reads nothing (no effect from
     * it), so a neutral context compiles exactly as before. Pure: products and sums of the readings.
     */
    static TacticEffect.Understood understood(Tactic t, TacticContext ctx, Map<String, String> steps,
            TacticCatalogue.Understanding u) {
        boolean readF = ctx.familiarity() != TacticContext.FULL_FAMILIARITY;
        boolean readC = ctx.cohesion() != TacticContext.FULL_COHESION;
        if (!readF && !readC || u.cap() <= 0) {
            return TacticEffect.Understood.NEUTRAL;
        }
        double sF = readF ? TacticCatalogue.Understanding.score(unit(ctx.familiarity().of(t)), u.neutralFamiliarity())
                : 0.0;
        double sA = 0.0;
        double sD = 0.0;
        double sC = 0.0;
        if (readC) {
            TacticContext.Cohesion c = ctx.cohesion();
            String passing = steps.get(Tactic.PASSING);
            double wPass = "combination".equals(passing) || "longShort".equals(passing) ? u.combinationWeight()
                    : u.otherPassingWeight();
            double wDef = "combined".equals(steps.get("defence")) ? u.combinedWeight() : u.independentWeight();
            double fwd = unit(c.line(TacticContext.Line.FORWARDS, t));
            double back = (unit(c.line(TacticContext.Line.BACKS, t)) + unit(c.line(TacticContext.Line.HALF_BACKS, t)))
                    / 2;
            sA = wPass * TacticCatalogue.Understanding.score(fwd, u.neutralCohesion());
            sD = wDef * TacticCatalogue.Understanding.score(back, u.neutralCohesion());
            sC = TacticCatalogue.Understanding.score(unit(c.of(t)), u.neutralCohesion());
        }
        double fPart = part(sF, u.lossFamiliarity(), u.liftFamiliarity());
        double attack = bounded(1.0 + fPart + part(sA, u.lossCohesion(), u.liftCohesion()), u);
        double defence = bounded(1.0 + fPart + part(sD, u.lossCohesion(), u.liftCohesion()), u);
        double mean = readF && readC ? (sF + sC) / 2 : readF ? sF : sC;
        double variance = mean < 0 ? -mean * u.varianceLoss() : -mean * u.varianceLift();
        if (variance == 0.0) {
            variance = 0.0; // never -0.0: a neutral side adds nothing
        }
        return new TacticEffect.Understood(attack, defence, variance, sF, sA, sD);
    }

    /** A score's share of the multiplier: {@code loss} per unit below neutral, {@code lift} per unit above. */
    private static double part(double score, double loss, double lift) {
        return score < 0 ? score * loss : score * lift;
    }

    private static double bounded(double x, TacticCatalogue.Understanding u) {
        return Math.max(1.0 - u.cap(), Math.min(1.0 + u.liftCap(), x));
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
        TacticEra.Check check = TacticEra.checkStep(setting, wanted, step, season, ctx.country(), ctx.anachronism()); // TAC65-04: country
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
