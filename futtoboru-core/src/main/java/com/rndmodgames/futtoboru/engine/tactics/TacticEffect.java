package com.rndmodgames.futtoboru.engine.tactics;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Counter;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Factors;

/**
 * TAC-02: a tactic compiled for the match engines ({@link TacticCompiler#compile}). Immutable; equal inputs give an
 * equal effect.
 * <ul>
 *   <li><b>Steps</b>: the step each catalogue setting plays ("setting" -> "step"), after era gates and unknown ids fell
 *       back to the default ({@link #fallbacks()} says which and why).</li>
 *   <li><b>Instant</b> (the instant result and the other legacy modes): attack and defence multipliers (capped),
 *       a variance that widens the side's form-on-the-day range, factors by condition (mud, frost, wind, second half),
 *       and the counter table ({@link #against}).</li>
 *   <li><b>ECS</b>: knob deltas by name (place notes included) and the planned moves allowed (null: unchanged). TAC-03
 *       maps them into the engine; until then the ECS engine reads only shape and style, through the team sheet.</li>
 *   <li><b>Hooks</b>: the familiarity, cohesion and adherence the context gave (TAC-05/06/07), for TAC-08.</li>
 * </ul>
 * The default tactic compiles to multipliers of exactly 1, variance 0 and no knob: {@link #instantNeutral()}.
 */
public final class TacticEffect {

    /** A step the tactic chose that could not play: the setting, the step chosen, the step played, why. */
    public record Fallback(String setting, String chosen, String playedAs, String reasonKey, int season,
            Integer gateSeason, String whyKey) {

        /** A fallback without a gate (an unknown step or note). */
        public Fallback(String setting, String chosen, String playedAs, String reasonKey, int season) {
            this(setting, chosen, playedAs, reasonKey, season, null, null);
        }
    }

    /**
     * TAC-08: what familiarity and cohesion did to the instant numbers: the multipliers (already in {@link #attack()}
     * and {@link #defence()}), the variance (already in {@link #variance()}) and the three scores behind them (-1..1,
     * 0 at the neutral point: familiarity, the attack's cohesion, the defence's cohesion).
     */
    public record Understood(double attack, double defence, double variance, double familiarityScore,
            double attackScore, double defenceScore) {
        /** No effect (a context without readings). */
        public static final Understood NEUTRAL = new Understood(1.0, 1.0, 0.0, 0.0, 0.0, 0.0);

        public boolean neutral() {
            return attack == 1.0 && defence == 1.0 && variance == 0.0;
        }
    }

    private final String tacticId;
    private final Map<String, String> steps;
    private final List<Fallback> fallbacks;
    private final List<String> anachronisms;
    private final double attack;
    private final double defence;
    private final double variance;
    private final Map<String, Factors> conditions;
    private final Map<String, Double> ecsKnobs;
    private final List<String> ecsPlans;
    private final List<Counter> counters;
    private final double familiarity;
    private final double cohesion;
    private final double adherence;
    private final Understood understood;
    private final List<SlotRole> roles;

    /**
     * TAC66-09: a role compiled for one slot of the shape: the role id, the {@code Shape.Duty} name it plays (null: the
     * shape's own duty) and its per-man knob deltas (no engine reads them yet). Only slots with a role are listed.
     */
    public record SlotRole(int slot, String role, String duty, Map<String, Double> knobs) {
        public SlotRole {
            knobs = Collections.unmodifiableMap(new TreeMap<>(knobs));
        }
    }
    /** TAC66-07: the settings whose step plays its back-four form (the shape and the dated law allow it). */
    private final List<String> backFour;

    TacticEffect(String tacticId, Map<String, String> steps, List<Fallback> fallbacks, double attack, double defence,
            double variance, Map<String, Factors> conditions, Map<String, Double> ecsKnobs, List<String> ecsPlans,
            List<Counter> counters, double familiarity, double cohesion, double adherence,
            List<String> anachronisms, Understood understood) {
        this(tacticId, steps, fallbacks, attack, defence, variance, conditions, ecsKnobs, ecsPlans, counters,
                familiarity, cohesion, adherence, anachronisms, understood, List.of(), List.of());
    }

    TacticEffect(String tacticId, Map<String, String> steps, List<Fallback> fallbacks, double attack, double defence,
            double variance, Map<String, Factors> conditions, Map<String, Double> ecsKnobs, List<String> ecsPlans,
            List<Counter> counters, double familiarity, double cohesion, double adherence,
            List<String> anachronisms, Understood understood, List<SlotRole> roles, List<String> backFour) {
        this.roles = List.copyOf(roles);
        this.backFour = backFour == null ? List.of() : List.copyOf(backFour);
        this.tacticId = tacticId;
        this.understood = understood != null ? understood : Understood.NEUTRAL;
        this.steps = Collections.unmodifiableMap(new TreeMap<>(steps));
        this.fallbacks = List.copyOf(fallbacks);
        this.anachronisms = List.copyOf(anachronisms);
        this.attack = attack;
        this.defence = defence;
        this.variance = variance;
        this.conditions = Collections.unmodifiableMap(new TreeMap<>(conditions));
        this.ecsKnobs = Collections.unmodifiableMap(new TreeMap<>(ecsKnobs));
        this.ecsPlans = ecsPlans == null ? null : List.copyOf(ecsPlans);
        this.counters = List.copyOf(counters);
        this.familiarity = familiarity;
        this.cohesion = cohesion;
        this.adherence = adherence;
    }

    public String tacticId() {
        return tacticId;
    }

    /** setting -> the step it plays (every catalogue setting). */
    public Map<String, String> steps() {
        return steps;
    }

    /** @return the step {@code setting} plays, or null for a setting the catalogue lacks */
    public String step(String setting) {
        return steps.get(setting);
    }

    /** True when the step "setting:step" is in force. */
    public boolean plays(String ref) {
        int colon = ref.indexOf(':');
        return colon > 0 && ref.substring(colon + 1).equals(steps.get(ref.substring(0, colon)));
    }

    public List<Fallback> fallbacks() {
        return fallbacks;
    }

    /** TAC-13: the steps ("setting:step") that play outside their era because the anachronism option is on. */
    public List<String> anachronisms() {
        return anachronisms;
    }

    /** The instant attack multiplier over the whole match (conditions and counters not included). */
    public double attack() {
        return attack;
    }

    public double defence() {
        return defence;
    }

    /** Added below and above the side's form-on-the-day range (0: CAL-00's range). */
    public double variance() {
        return variance;
    }

    /** Factors by condition ({@link TacticCatalogue#CONDITIONS}); a condition not here is neutral. */
    public Map<String, Factors> conditions() {
        return conditions;
    }

    /**
     * The instant multipliers for one half: the match multipliers times the factor of each condition in force.
     *
     * @param half 1 or 2
     */
    public Factors instant(int half, boolean mud, boolean frost, boolean wind) {
        double a = attack;
        double d = defence;
        if (mud) {
            Factors f = conditions.getOrDefault(TacticCatalogue.MUD, Factors.NEUTRAL);
            a *= f.attack();
            d *= f.defence();
        }
        if (frost) {
            Factors f = conditions.getOrDefault(TacticCatalogue.FROST, Factors.NEUTRAL);
            a *= f.attack();
            d *= f.defence();
        }
        if (wind) {
            Factors f = conditions.getOrDefault(TacticCatalogue.WIND, Factors.NEUTRAL);
            a *= f.attack();
            d *= f.defence();
        }
        if (half == 2) {
            Factors f = conditions.getOrDefault(TacticCatalogue.SECOND_HALF, Factors.NEUTRAL);
            a *= f.attack();
            d *= f.defence();
        }
        return new Factors(a, d);
    }

    /**
     * The counter table: the product of every counter whose {@code side} step this tactic plays while the opponent
     * plays its {@code opponent} step (neutral when none fires).
     */
    public Factors against(TacticEffect opponent) {
        if (opponent == null) {
            return Factors.NEUTRAL;
        }
        double a = 1.0;
        double d = 1.0;
        for (Counter c : counters) {
            if (plays(c.side()) && opponent.plays(c.opponent())) {
                a *= c.factors().attack();
                d *= c.factors().defence();
            }
        }
        return new Factors(a, d);
    }

    /** ECS knob deltas by name (zero for a knob not here). */
    public Map<String, Double> ecsKnobs() {
        return ecsKnobs;
    }

    /** @return the summed delta of an ECS knob, 0 when no step moves it */
    public double ecsKnob(String name) {
        return ecsKnobs.getOrDefault(name, 0.0);
    }

    /** The planned moves the steps allow, or null when no step changes them. */
    public List<String> ecsPlans() {
        return ecsPlans;
    }

    /** TAC-06 hook value, 0..1 (1 for a context without readings). */
    public double familiarity() {
        return familiarity;
    }

    /** TAC-07 hook value (the side's), 0..1 (1 for a context without readings). */
    public double cohesion() {
        return cohesion;
    }

    /** TAC-05 hook value, 0..1 (1 until TAC-05). */
    public double adherence() {
        return adherence;
    }

    /** TAC-08: what familiarity and cohesion did ({@link Understood#NEUTRAL} for a context without readings). */
    public Understood understood() {
        return understood;
    }

    /** TAC66-09: the role each slot plays (only slots with a role; empty: every slot plays its shape's own duty). */
    public List<SlotRole> roles() {
        return roles;
    }

    /** TAC66-09: the role compiled for {@code slot}, or null (the shape's own duty). */
    public SlotRole roleOf(int slot) {
        for (SlotRole r : roles) {
            if (r.slot() == slot) {
                return r;
            }
        }
        return null;

    }

    /**
     * TAC66-07: true when {@code setting}'s step plays its back-four form ({@code backFour} in {@code options.json}):
     * both engines read it, the instant result through the multipliers already in this effect, the ECS engine through
     * the form's knobs (INST-PAR).
     */
    public boolean backFour(String setting) {
        return backFour.contains(setting);
    }

    /** TAC66-04: the factors for the second half when the side led at the interval (neutral when none). */
    public Factors ahead() {
        return conditions.getOrDefault(TacticCatalogue.AHEAD, Factors.NEUTRAL);
    }

    /** TAC66-04: {@code f} times the "ahead" factors when {@code led} (the side led at the interval), else {@code f}. */
    public Factors withAhead(Factors f, boolean led) {
        Factors a = ahead();
        return !led || a.neutral() ? f : new Factors(f.attack() * a.attack(), f.defence() * a.defence());
    }

    /** True when the instant engine plays it exactly as today: every multiplier 1, no variance, no condition. */
    public boolean instantNeutral() {
        if (attack != 1.0 || defence != 1.0 || variance != 0.0) {
            return false;
        }
        for (Factors f : conditions.values()) {
            if (!f.neutral()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TacticEffect e)) {
            return false;
        }
        return java.util.Objects.equals(tacticId, e.tacticId) && steps.equals(e.steps)
                && fallbacks.equals(e.fallbacks) && Double.compare(attack, e.attack) == 0
                && Double.compare(defence, e.defence) == 0 && Double.compare(variance, e.variance) == 0
                && conditions.equals(e.conditions) && ecsKnobs.equals(e.ecsKnobs)
                && java.util.Objects.equals(ecsPlans, e.ecsPlans) && Double.compare(familiarity, e.familiarity) == 0
                && Double.compare(cohesion, e.cohesion) == 0 && Double.compare(adherence, e.adherence) == 0
                && understood.equals(e.understood) && roles.equals(e.roles) && backFour.equals(e.backFour);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(tacticId, steps, attack, defence, variance, ecsKnobs);
    }

    @Override
    public String toString() {
        return "TacticEffect " + tacticId + " attack " + attack + " defence " + defence + " variance " + variance
                + " conditions " + conditions + " knobs " + ecsKnobs + " fallbacks " + fallbacks;
    }
}
