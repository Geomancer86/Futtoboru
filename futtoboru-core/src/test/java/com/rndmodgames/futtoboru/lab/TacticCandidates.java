package com.rndmodgames.futtoboru.lab;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.tactics.RoleCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;

/**
 * TAC-LAB-01 (D86): the seeded candidate generator. Shapes are a grid (candidate i takes the i-th shape the season's
 * gates offer, round robin); every other setting and each place's role is drawn from {@code rng}. A step or role the
 * season (and country) does not allow is never drawn, and every candidate is checked by {@link TacticEra}; a step that
 * still fails is dropped back to the default. The same seed, season and catalogue give the same list.
 */
public final class TacticCandidates {

    /** The styles a result is filed under (placeholder classification, D30). */
    public static final List<String> STYLES = List.of("attack", "possession", "counter", "press", "defend", "balanced");

    private static final Set<String> DEFENSIVE_SHAPES = Set.of("catenaccio", "liberoLine", "oneThreeSix");
    private static final Set<String> ATTACKING_SHAPES = Set.of("fourTwoFour", "twoThreeFive", "oneTwoSeven");

    private TacticCandidates() {
    }

    /** @return {@code count} candidates for {@code season} (a calendar year) in {@code country} */
    public static List<Tactic> generate(TacticCatalogue catalogue, RoleCatalogue roles, int season, String country,
            int count, RandomSource rng) {
        List<TeamShape> shapes = new ArrayList<>(List.of(TacticEra.shapesOffered(season, country, false, null)));
        List<Tactic> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            RandomSource r = rng.fork("candidate:" + i);
            Tactic t = new Tactic("lab" + i, "lab " + i, shapes.get(i % shapes.size()), null);
            for (Setting setting : catalogue.settings()) {
                if (TacticCatalogue.SHAPE.equals(setting.id())) {
                    continue;
                }
                List<Step> allowed = new ArrayList<>();
                for (Step step : setting.steps()) {
                    if (step.allowedIn(season, country)) {
                        allowed.add(step);
                    }
                }
                if (!allowed.isEmpty()) {
                    Step pick = allowed.get(r.nextInt(allowed.size()));
                    t.setStep(setting.id(), pick.id().equals(setting.defaultId()) ? null : pick.id());
                }
            }
            if (roles != null) {
                for (int slot = 0; slot < TeamShape.SLOTS; slot++) {
                    List<RoleCatalogue.Role> offered = roles.offered(t.getShape().slot(slot), season, country);
                    if (!offered.isEmpty() && r.nextBoolean()) {
                        t.setRole(slot, offered.get(r.nextInt(offered.size())).id());
                    }
                }
            }
            for (TacticEra.Check c : TacticEra.check(t, season, false, catalogue)) {
                if (!c.allowed() && !TacticCatalogue.SHAPE.equals(c.setting())) {
                    t.setStep(c.setting(), null);
                }
            }
            out.add(t);
        }
        return out;
    }

    /** The shape step id of a tactic. */
    public static String shapeId(Tactic t, TacticCatalogue catalogue) {
        Step step = catalogue.shapeStep(t.getShape());
        return step != null ? step.id() : t.getShape().name();
    }

    /** The style a tactic is filed under (placeholder rules, D30; first match wins). */
    public static String styleOf(Tactic t, TacticCatalogue catalogue) {
        String shape = shapeId(t, catalogue);
        if ("counter".equals(t.getStep("transition"))) {
            return "counter";
        }
        if ("pressHigh".equals(t.getStep("closing"))) {
            return "press";
        }
        if ("keepBall".equals(t.getStep("leadPlay")) || "patient".equals(t.getStep("tempo"))
                || "ground".equals(t.getStep("height"))) {
            return "possession";
        }
        if (DEFENSIVE_SHAPES.contains(shape) || "stayHome".equals(t.getStep("backs"))
                || "offsideTrap".equals(t.getStep("backs"))) {
            return "defend";
        }
        if ("quick".equals(t.getStep("tempo")) || "allOut".equals(t.getStep("effort"))
                || ATTACKING_SHAPES.contains(shape)) {
            return "attack";
        }
        return "balanced";
    }

    /** A short stable line of a candidate's choices, for the summary and the readme. */
    public static String describe(Tactic t, TacticCatalogue catalogue) {
        StringBuilder sb = new StringBuilder(shapeId(t, catalogue));
        for (var e : t.getSettings().entrySet()) {
            sb.append(' ').append(e.getKey()).append('=').append(e.getValue());
        }
        if (!t.getRoles().isEmpty()) {
            sb.append(" roles=").append(t.getRoles().size());
        }
        return sb.toString();
    }
}
