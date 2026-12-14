package com.rndmodgames.futtoboru.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticSteps;
import com.rndmodgames.futtoboru.match.ecs.body.Shape;

/** TACUI-DRAW: the overlay model emits the right shapes for each chosen step, and nothing for a step the era does not offer. */
class TacticOverlayTest {

    private static final TacticCatalogue CATALOGUE = TacticCatalogue.loadDefault();

    private static List<TacticBoard.Slot> slots() {
        Shape engine = Shape.FOUR_TWO_FOUR;
        List<TacticBoard.Slot> out = new ArrayList<>();
        for (int i = 0; i < TeamShape.SLOTS; i++) {
            out.add(new TacticBoard.Slot(i, engine.slot(i).depth(), engine.slot(i).lateral(), "p" + i, "m" + i, ""));
        }
        return out;
    }

    private static TacticOverlay of(int season, String... settingStep) {
        Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
        for (int i = 0; i < settingStep.length; i += 2) {
            t.setStep(settingStep[i], settingStep[i + 1]);
        }
        return TacticOverlay.of(t, TacticSteps.offered(CATALOGUE, season, "england", false), slots());
    }

    private static List<TacticOverlay.Shape> kind(TacticOverlay o, TacticOverlay.Kind k) {
        return o.shapes().stream().filter(s -> s.kind() == k).collect(Collectors.toList());
    }

    @Test
    void zonalRingsTheZonesAndManForManLinesEachMarkerToHisMan() {
        TacticOverlay zonal = of(1965, "cornerDefence", "zonal");
        assertEquals(4, kind(zonal, TacticOverlay.Kind.ZONE).size(), "four defenders, four zones");
        assertTrue(kind(zonal, TacticOverlay.Kind.LINK).isEmpty());
        assertTrue(zonal.legend().contains("tb_ov_zonal") && !zonal.legend().contains("tb_ov_man"));

        TacticOverlay man = of(1965, "cornerDefence", "man");
        List<TacticOverlay.Shape> links = kind(man, TacticOverlay.Kind.LINK);
        assertEquals(4, links.size(), "a line for each of the four markers");
        assertTrue(kind(man, TacticOverlay.Kind.ZONE).isEmpty());
        for (TacticOverlay.Shape s : links) {
            assertTrue(s.slot() > 0 && s.slot() < TeamShape.SLOTS);
            assertTrue(s.x2() >= 0 && s.x2() <= PitchGeometry.WIDTH && s.y2() >= 0 && s.y2() <= PitchGeometry.AREA_DEPTH);
        }
        assertEquals(links.size(), links.stream().map(TacticOverlay.Shape::slot).distinct().count());
        assertTrue(man.legend().contains("tb_ov_man") && !man.legend().contains("tb_ov_zonal"));

        assertTrue(kind(of(1965, "cornerDefence", "asUsual"), TacticOverlay.Kind.ZONE).isEmpty());
    }

    @Test
    void eachClosingStepDrawsItsOwnPressLine() {
        double wait = kind(of(1965, "closing", "wait"), TacticOverlay.Kind.PRESS_LINE).get(0).y1();
        double go = kind(of(1965, "closing", "goToMan"), TacticOverlay.Kind.PRESS_LINE).get(0).y1();
        double high = kind(of(1965, "closing", "pressHigh"), TacticOverlay.Kind.PRESS_LINE).get(0).y1();
        assertEquals(PitchGeometry.LENGTH - 35, high, 1e-9, "pressFromM of the step data");
        assertTrue(go < wait && wait < high, "own third, halfway, high: " + go + " " + wait + " " + high);
    }

    @Test
    void theBackStepSetsTheLineHeightAndTheTrapIsTheHighestLine() {
        double usual = kind(of(1965, "backs", "usual"), TacticOverlay.Kind.BACK_LINE).get(0).y1();
        double stay = kind(of(1965, "backs", "stayHome"), TacticOverlay.Kind.BACK_LINE).get(0).y1();
        double up = kind(of(1965, "backs", "playUp"), TacticOverlay.Kind.BACK_LINE).get(0).y1();
        double trap = kind(of(1965, "backs", "offsideTrap"), TacticOverlay.Kind.BACK_LINE).get(0).y1();
        assertTrue(stay < usual && usual < up && up < trap, stay + " " + usual + " " + up + " " + trap);
    }

    @Test
    void eachCornerRoutineShowsItsTargetArea() {
        double mid = PitchGeometry.WIDTH / 2;
        TacticOverlay.Shape near = kind(of(1965, "corners", "nearPost"), TacticOverlay.Kind.TARGET).get(0);
        TacticOverlay.Shape far = kind(of(1965, "corners", "farPost"), TacticOverlay.Kind.TARGET).get(0);
        TacticOverlay.Shape edge = kind(of(1965, "corners", "edge"), TacticOverlay.Kind.TARGET).get(0);
        TacticOverlay.Shape shortC = kind(of(1965, "corners", "short"), TacticOverlay.Kind.TARGET).get(0);
        assertTrue(near.x1() >= mid && far.x2() <= mid, "near post on the corner's side, far post across");
        assertTrue(edge.y1() >= PitchGeometry.AREA_DEPTH, "the edge of the box is at the box line or beyond");
        assertTrue(shortC.x2() >= PitchGeometry.WIDTH - 1e-9 && shortC.y2() > near.y2(), "short: by the flag");
        assertTrue(of(1965, "corners", "nearPost").legend().contains("tb_ov_corner_near"));
        assertTrue(kind(of(1965, "corners", "asTaker"), TacticOverlay.Kind.TARGET).isEmpty());
    }

    @Test
    void aStepTheEraDoesNotOfferDrawsNothing() {
        // read from the data what 1888 offers; a step it leaves out draws nothing, whatever the tactic holds
        List<TacticSteps.Offer> offers = TacticSteps.offered(CATALOGUE, 1888, "england", false);
        int checked = 0;
        for (TacticCatalogue.Setting s : CATALOGUE.settings()) {
            if (!List.of("cornerDefence", "corners", "closing", "backs").contains(s.id())) {
                continue;
            }
            for (TacticCatalogue.Step st : s.steps()) {
                boolean offered = offers.stream().filter(o -> o.setting().id().equals(s.id()))
                        .anyMatch(o -> o.steps().stream().anyMatch(x -> x.id().equals(st.id())));
                if (offered) {
                    continue;
                }
                Tactic t = new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null);
                t.setStep(s.id(), st.id());
                TacticOverlay o = TacticOverlay.of(t, offers, slots());
                assertTrue(o.shapes().stream().noneMatch(x -> x.legend().equals(legendOf(s.id(), st.id()))),
                        "1888: " + s.id() + ":" + st.id() + " is not offered and draws nothing");
                checked++;
            }
        }
        assertTrue(checked > 0, "1888 leaves some of these steps out");
        assertTrue(TacticOverlay.of(new Tactic("t", null, TeamShape.FOUR_TWO_FOUR, null), List.of(), slots()).isEmpty());
        assertTrue(TacticOverlay.of(null, List.of(), slots()).isEmpty());
    }

    private static String legendOf(String setting, String step) {
        return switch (setting) {
        case "cornerDefence" -> step.equals("zonal") ? "tb_ov_zonal" : "tb_ov_man";
        case "closing" -> "tb_ov_press";
        case "backs" -> "tb_ov_line";
        default -> switch (step) {
            case "nearPost" -> "tb_ov_corner_near";
            case "farPost" -> "tb_ov_corner_far";
            case "short" -> "tb_ov_corner_short";
            default -> "tb_ov_corner_edge";
        };
        };
    }

    /** a picture for review (not committed): the pitch, the eleven places and what each case draws */
    @Test
    void writesReviewSvgs() throws IOException {
        Path dir = Path.of("target", "tacui-draw");
        Files.createDirectories(dir);
        String[][] cases = { { "zonal", "cornerDefence", "zonal" }, { "man", "cornerDefence", "man" },
                { "pressHigh", "closing", "pressHigh" }, { "trap", "backs", "offsideTrap" },
                { "nearPost", "corners", "nearPost" }, { "edge", "corners", "edge" }, { "short", "corners", "short" } };
        for (String[] c : cases) {
            TacticOverlay o = of(1965, c[1], c[2]);
            double s = 8;
            StringBuilder sb = new StringBuilder(String.format(
                    "<svg xmlns='http://www.w3.org/2000/svg' width='%d' height='%d'><rect width='100%%' height='100%%' fill='#2e6b3a'/>",
                    (int) (PitchGeometry.WIDTH * s), (int) (PitchGeometry.LENGTH * s)));
            for (TacticBoard.Slot sl : slots()) {
                double y = PitchGeometry.LENGTH * (PitchGeometry.KEEPER_AT
                        + sl.depth() * (PitchGeometry.FRONT_AT - PitchGeometry.KEEPER_AT));
                double x = PitchGeometry.WIDTH * (0.5 - sl.lateral() * PitchGeometry.LATERAL_REACH);
                sb.append(String.format("<circle cx='%.0f' cy='%.0f' r='9' fill='#c33'/>", x * s,
                        (PitchGeometry.LENGTH - y) * s));
            }
            for (TacticOverlay.Shape sh : o.shapes()) {
                sb.append(svg(sh, s, slots()));
            }
            Files.writeString(dir.resolve(c[0] + ".svg"), sb.append("</svg>").toString());
        }
    }

    private static String svg(TacticOverlay.Shape sh, double s, List<TacticBoard.Slot> slots) {
        double h = PitchGeometry.LENGTH;
        String ink = "stroke='#E6E2D8' fill='none' stroke-width='2'";
        return switch (sh.kind()) {
        case ZONE -> String.format("<circle cx='%.0f' cy='%.0f' r='%.0f' %s/>", sh.x1() * s, (h - sh.y1()) * s,
                sh.x2() * s, ink);
        case TARGET -> String.format("<rect x='%.0f' y='%.0f' width='%.0f' height='%.0f' %s/>", sh.x1() * s,
                (h - sh.y2()) * s, (sh.x2() - sh.x1()) * s, (sh.y2() - sh.y1()) * s, ink);
        case PRESS_LINE, BACK_LINE -> String.format("<line x1='0' x2='%.0f' y1='%.0f' y2='%.0f' %s %s/>",
                PitchGeometry.WIDTH * s, (h - sh.y1()) * s, (h - sh.y1()) * s, ink,
                sh.kind() == TacticOverlay.Kind.PRESS_LINE ? "stroke-dasharray='10 8'" : "");
        case LINK -> {
            TacticBoard.Slot sl = slots.get(sh.slot());
            double y = h * (PitchGeometry.KEEPER_AT + sl.depth() * (PitchGeometry.FRONT_AT - PitchGeometry.KEEPER_AT));
            double x = PitchGeometry.WIDTH * (0.5 - sl.lateral() * PitchGeometry.LATERAL_REACH);
            yield String.format("<line x1='%.0f' y1='%.0f' x2='%.0f' y2='%.0f' %s/>", x * s, (h - y) * s, sh.x2() * s,
                    (h - sh.y2()) * s, ink);
        }
        };
    }
}
