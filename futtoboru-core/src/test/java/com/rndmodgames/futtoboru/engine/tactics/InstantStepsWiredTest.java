package com.rndmodgames.futtoboru.engine.tactics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;

/**
 * FIX-INSTANT-STEPS65 (D31): every step a 1965 sheet can pick changes what the instant engine reads (the compiled
 * multipliers, variance, conditions or "ahead" factors) against its setting's default step, unless the catalogue row
 * says in its {@code note} why it is instant-neutral by design.
 */
class InstantStepsWiredTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    /** Neutral by design; each carries a "neutral" note in options.json (checked below). */
    private static final Set<String> BY_DESIGN = Set.of("shape:twoTwoSix", "shape:oneTwoSeven", "passing:dribbling",
            "toss:windFirst", "toss:windLater", "toss:kickOff");

    private static TacticEffect compile(String setting, String step) {
        Tactic t = new Tactic("t", null, TeamShape.TWO_THREE_FIVE, null);
        if (step != null) {
            t.setStep(setting, step);
        }
        return TacticCompiler.compile(t, TacticContext.neutral(1965).withAnachronism(true));
    }

    private static boolean same(TacticEffect a, TacticEffect b) {
        return a.attack() == b.attack() && a.defence() == b.defence() && a.variance() == b.variance()
                && a.conditions().equals(b.conditions()) && a.ahead().equals(b.ahead());
    }

    @Test
    void noStepIsSilentlyDeadOnTheInstantEngine() {
        List<String> dead = new ArrayList<>();
        for (TacticCatalogue.Setting s : CAT.settings()) {
            if ("shape".equals(s.id())) {
                continue; // shapes compile from the tactic's shape
            }
            TacticEffect base = compile(s.id(), null);
            for (TacticCatalogue.Step step : s.steps()) {
                if (step == s.defaultStep() || step.needsEngine()) { // a step that waits for its engine card cannot be picked
                    continue;
                }
                TacticEffect e = compile(s.id(), step.id());
                assertEquals(step.id(), e.step(s.id()), step.ref() + " plays");
                if (same(base, e) && !BY_DESIGN.contains(step.ref())) {
                    dead.add(step.ref());
                }
            }
        }
        assertTrue(dead.isEmpty(), "steps with no instant effect and no by-design note: " + dead);
    }

    @Test
    void theFullBacksStayHomeOnTheInstantEngineToo() {
        TacticEffect base = compile("fullBacks", "asShape");
        TacticEffect stay = compile("fullBacks", "stay");
        assertTrue(stay.attack() < base.attack());
        assertTrue(stay.defence() > base.defence());
        assertFalse(same(base, stay));
    }

    @Test
    void theByDesignNeutralStepsSayWhyInTheCatalogue() throws Exception {
        String json;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(TacticCatalogue.RESOURCE)) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        JsonValue root = new JsonReader().parse(json);
        int found = 0;
        for (JsonValue s = root.get("settings").child; s != null; s = s.next) {
            for (JsonValue p = s.get("steps").child; p != null; p = p.next) {
                String ref = s.getString("id") + ":" + p.getString("id");
                if (BY_DESIGN.contains(ref)) {
                    found++;
                    assertTrue(p.getString("note", "").contains("neutral"), ref + " needs a neutral note");
                }
            }
        }
        assertEquals(BY_DESIGN.size(), found);
    }
}
