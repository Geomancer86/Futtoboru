package com.rndmodgames.futtoboru.match.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventType;
import com.rndmodgames.futtoboru.match.ecs.pitch.Team;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;

/** UX-D9a, headless: the full-time panel's head (scorers with minutes, links, gate, referee) at 1280x720 and 2560x1440. */
class FullTimeSummaryTest extends BaseTest {

    private static final float[][] SIZES = { { 1280, 720, 1 }, { 2560, 1440, 2 } };
    private static boolean loadedVisUi;

    private static Object dflt(Class<?> type) {
        return type == boolean.class ? (Object) false : type == int.class ? (Object) 0
                : type == float.class ? (Object) 0f : type == long.class ? (Object) 0L : null;
    }

    @BeforeAll
    static void noOpGl() {
        GL20 gl = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[] { GL20.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Gdx.gl = gl;
        Gdx.gl20 = gl;
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void dropGl() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        Gdx.gl = null;
        Gdx.gl20 = null;
    }

    private static MatchEventLog log() {
        MatchEventLog log = new MatchEventLog(10, 45, 0, 0);
        log.add(600, MatchEventType.GOAL, Team.HOME.ordinal(), MatchEvent.ref(0, 9), -1, 0, 0, 0);
        log.add(3000, MatchEventType.GOAL, Team.AWAY.ordinal(), MatchEvent.ref(0, 3), -1, 0, 0, 1); // own goal
        return log;
    }

    @Test
    void scorersCarryMinuteSideAndOwnGoal() {
        List<FullTimeSummary.Scorer> scorers = FullTimeSummary.scorersOf(log(), ref -> "Man" + ref);
        assertEquals(2, scorers.size());
        assertTrue(scorers.get(0).forHome());
        assertTrue(!scorers.get(0).own());
        assertTrue(!scorers.get(1).forHome());
        assertTrue(scorers.get(1).own());
        assertEquals("Man9", scorers.get(0).name());
    }

    @Test
    void linksAndNotesFitAtBothSizes() {
        List<String> opened = new ArrayList<>();
        FullTimeSummary.Links links = new FullTimeSummary.Links() {
            @Override
            public VisLabel club(boolean home, String text) {
                return new EntityLink(text, () -> opened.add("club " + home), "text.primary");
            }

            @Override
            public VisLabel scorer(FullTimeSummary.Scorer s, String text) {
                return new EntityLink(text, () -> opened.add("player " + s.name()), "text.primary");
            }
        };
        for (float[] size : SIZES) {
            Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                    (proxy, method, args) -> dflt(method.getReturnType()));
            Stage stage = new Stage(new ScreenViewport(), batch);
            try {
                ScreenViewport vp = (ScreenViewport) stage.getViewport();
                vp.setUnitsPerPixel(1f / size[2]);
                vp.update((int) size[0], (int) size[1], true);
                FullTimeSummary sum = new FullTimeSummary("Preston North End", "Wolverhampton Wanderers", 1, 1,
                        FullTimeSummary.scorersOf(log(), ref -> "Goodall"), "Gate 7,000, takings 312 pounds",
                        "Mr Referee", links, "text.primary", "text.secondary");
                stage.addActor(sum);
                for (int i = 0; i < 4; i++) {
                    sum.pack();
                    validate(sum);
                }
                String where = (int) size[0] + "x" + (int) size[1];
                assertTrue(sum.getWidth() <= stage.getWidth() / 2f, where + ": wider than half the stage");
                assertNotNull(sum.findActor(FullTimeSummary.GATE_NAME), where);
                assertNotNull(sum.findActor(FullTimeSummary.REFEREE_NAME), where);
                Actor scorer = sum.findActor(FullTimeSummary.SCORER_NAME);
                assertTrue(scorer instanceof EntityLink, where + ": the scorer is a link");
                List<Label> labels = new ArrayList<>();
                collect(sum, labels);
                for (Label l : labels) {
                    assertTrue(!l.getText().toString().trim().equals("-"), where + ": a bare dash");
                    Vector2 hi = l.localToStageCoordinates(new Vector2(l.getWidth(), l.getHeight()));
                    assertTrue(hi.x <= stage.getWidth() + 0.5f, where + ": label past the stage");
                }
                ((EntityLink) scorer).activate();
                assertEquals("player Goodall", opened.get(opened.size() - 1));
            } finally {
                stage.dispose();
            }
        }
    }

    @Test
    void anEmptyGateAndRefereeAreLeftOutNotDashed() {
        Stage stage = new Stage(new ScreenViewport(),
                (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                        (proxy, method, args) -> dflt(method.getReturnType())));
        try {
            FullTimeSummary sum = new FullTimeSummary("A", "B", 0, 0, List.of(), null, null, null, "text.primary",
                    "text.secondary");
            stage.addActor(sum);
            assertNull(sum.findActor(FullTimeSummary.GATE_NAME));
            assertNull(sum.findActor(FullTimeSummary.REFEREE_NAME));
            assertNull(sum.findActor(FullTimeSummary.SCORER_NAME));
        } finally {
            stage.dispose();
        }
    }

    private static void collect(Actor a, List<Label> out) {
        if (a instanceof Label) {
            out.add((Label) a);
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                collect(c, out);
            }
        }
    }

    private static void validate(Actor actor) {
        if (actor instanceof Layout) {
            ((Layout) actor).validate();
        }
        if (actor instanceof Group) {
            for (Actor c : ((Group) actor).getChildren()) {
                validate(c);
            }
        }
    }
}
