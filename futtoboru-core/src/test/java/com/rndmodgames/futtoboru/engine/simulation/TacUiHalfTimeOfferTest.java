package com.rndmodgames.futtoboru.engine.simulation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticCompiler;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.TacticEffect;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.match.ecs.ai.StepOrders;

/**
 * TACUI-HT: what the half-time grid of a 1965-66 match offers, and what of it the ECS engine can play mid-match
 * (the STEP order table). Writes the table to target/tacui-ht.txt. Every offered step is a stable code the ECS
 * command table holds and that changes the compiled second-half tactic.
 */
class TacUiHalfTimeOfferTest {

    private static final TacticCatalogue CAT = TacticCatalogue.loadDefault();
    private static final int SEASON = 1965;
    private static final String COUNTRY = "england";

    @Test
    void everyOfferedHalfTimeSettingReachesTheEngineAsAnOrderAndTheTableIsWritten() throws Exception {
        List<TacticSteps.Offer> offered = TacticSteps.offered(CAT, SEASON, COUNTRY, false);
        Set<String> ids = new HashSet<>();
        Tactic sheet = new Tactic();
        TacticEffect base = TacticCompiler.compile(sheet, TacticContext.neutral(SEASON), CAT);
        StepOrders table = EcsMatchEngineAdapter.stepsOf(base, SEASON, COUNTRY, false);
        for (TacticSteps.Offer o : offered) {
            ids.add(o.setting().id());
            Step other = null;
            for (Step st : o.steps()) {
                assertNotNull(table.get(TacticSteps.code(st)), "the ECS STEP table has " + st.ref());
                assertFalse(st.needsEngine(), st.ref());
                if (!st.id().equals(o.setting().defaultId())) {
                    other = st;
                }
            }
            assertNotNull(other, o.setting().id());
            Tactic second = TacticSteps.withSteps(sheet, CAT, List.of(TacticSteps.code(other)));
            assertEquals(other.id(), second.getStep(o.setting().id()), "reaches the second half's tactic");
        }
        assertTrue(ids.containsAll(Set.of("centreHalf", "wingHalves", "interchange")),
                "TACUI-HT: the shape group's knob settings are offered: " + ids);
        assertFalse(ids.contains("shape") || ids.contains("passing") || ids.contains("toss"), "" + ids);

        List<String> out = new ArrayList<>();
        out.add("TACUI-HT: half-time grid, " + SEASON + "-66 " + COUNTRY + " (setting | group | steps offered | ECS in play)");
        for (Setting s : CAT.settings()) {
            TacticSteps.Offer o = offered.stream().filter(x -> x.setting() == s).findFirst().orElse(null);
            String how;
            if (o != null) {
                boolean knobs = o.steps().stream().anyMatch(st -> !st.ecs().knobs().isEmpty());
                how = knobs ? "STEP order (knob deltas)" : "STEP order accepted, no knob: no effect on ECS";
            } else if (TacticCatalogue.SHAPE.equals(s.id())) {
                how = "SHAPE order exists in ECS; not in the instant half-time path (shape is the sheet's, not a step)";
            } else if ("passing".equals(s.id())) {
                how = "STYLE order (dribbling/combination only) in ECS; not a step";
            } else {
                how = "no in-play order";
            }
            out.add(s.id() + " | " + s.group() + " | "
                    + (o == null ? "-" : o.steps().stream().map(Step::id).toList()) + " | " + how);
        }
        out.add("Not settings: roles, takers, markers, place notes (no in-play order: TACTIC picks a captain's book plan "
                + "only); team talk = the interval word (TALK order)");
        Path p = Path.of("target", "tacui-ht.txt");
        Files.createDirectories(p.getParent());
        Files.write(p, out, StandardCharsets.UTF_8);
        assertNotEquals(0, out.size());
    }
}
