package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.CupSection;
import com.rndmodgames.futtoboru.engine.cup.CupGroups;
import com.rndmodgames.futtoboru.engine.cup.CupStructure;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * C2-12, headless: the cup page (CupDetailScreenTable) of an edition with a groups stage shows its nine sections, each
 * a table with the clubs' names and points, inside the window at 1280x720 and 960x540.
 */
@Tag("slow") // the BaseTest application and a screen: over 2 s
class CupSectionsLayoutTest extends BaseTest {

    private static boolean loadedVisUi;

    @BeforeAll
    static void ui() {
        NoGl.install();
        if (!VisUI.isLoaded()) {
            VisUI.load(Gdx.files.internal("skin/tixel.json"));
            loadedVisUi = true;
        }
    }

    @AfterAll
    static void done() {
        if (loadedVisUi) {
            VisUI.dispose(false);
        }
        NoGl.uninstall();
    }

    private static Object dflt(Class<?> type) {
        if (type == boolean.class) {
            return false;
        }
        if (type == int.class) {
            return 0;
        }
        if (type == float.class) {
            return 0f;
        }
        if (type == long.class) {
            return 0L;
        }
        return null;
    }

    private static Stage stage(int w, int h) {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(w, h, true);
        return stage;
    }

    private static void validate(Actor a) {
        if (a instanceof Layout) {
            ((Layout) a).validate();
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                validate(c);
            }
        }
    }

    private static float left(Actor a) {
        float x = 0;
        for (Actor at = a; at != null; at = at.getParent()) {
            x += at.getX();
        }
        return x;
    }

    private static boolean hasText(Actor a, String part) {
        if (a instanceof Label && ((Label) a).getText().toString().contains(part)) {
            return true;
        }
        if (a instanceof Group) {
            for (Actor c : ((Group) a).getChildren()) {
                if (hasText(c, part)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void theSectionsOfAGroupsStageShowOnTheCupPageInsideTheWindow() {
        SaveGame g = new SaveGame();
        List<Club> clubs = new ArrayList<>();
        List<Long> ids = new ArrayList<>();
        for (long i = 1; i <= 37; i++) {
            Club c = new Club();
            c.setId(i);
            c.setName(i == 1 ? "Heart of Midlothian Football Club" : "Club " + i);
            clubs.add(c);
            ids.add(i);
        }
        g.setAllClubs(clubs);
        application.setCurrentGame(g);
        CupStructure.Stage stage = new CupStructure.Stage("G", "fixed", CupStructure.GROUPS, 4, 2, 6, null, null, 1,
                "QF");
        CompetitionEdition edition = new CompetitionEdition();
        edition.setName("1965-66");
        edition.setParticipantClubsIds(ids);
        CupGroups.playEdition(stage, edition, null, null, (h, a, round, neutral, et) -> new int[] {
            (int) ((h * 7 + a) % 4), (int) ((a * 5 + h) % 3) }, 1965, id -> "Club " + id, null,
            RandomSource.seeded(1));
        Competition cup = new Competition();
        cup.setName("Scottish League Cup");
        cup.getEditions().add(edition);

        for (int[] size : new int[][] { { 1280, 720 }, { 960, 540 } }) {
            Stage st = stage(size[0], size[1]);
            try {
                CupDetailScreenTable page = new CupDetailScreenTable(application);
                page.setFillParent(true);
                st.addActor(page);
                page.setSelectedCup(cup);
                validate(st.getRoot());
                Actor sections = page.findActor(CupDetailScreenTable.SECTIONS_NAME);
                assertNotNull(sections, "the sections block at " + size[0]);
                assertTrue(hasText(sections, "Section 9"), "nine sections at " + size[0]);
                assertTrue(hasText(sections, "Club 37"), "the clubs by name at " + size[0]);
                float x = left(sections);
                assertTrue(x >= 0 && x + sections.getWidth() <= size[0] + 0.5f,
                        "inside the window at " + size[0] + "x" + size[1] + ": " + x + "+" + sections.getWidth());
                for (CupSection s : edition.getSections()) {
                    assertTrue(s.getRows().get(0).getPlayed() > 0, "section " + s.getNumber() + " played");
                }
            } finally {
                st.dispose();
            }
        }
    }
}
