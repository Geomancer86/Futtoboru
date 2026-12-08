package com.rndmodgames.futtoboru.tables.competitions;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDateTime;

import org.junit.jupiter.api.AfterAll;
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
import com.rndmodgames.futtoboru.autotest.PlayerBot;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.engine.season.LeagueFoundingDay;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.gfx.NoGl;

/**
 * SCO-CUP, headless: the Scottish Cup's page (CupDetailScreenTable) for a secretary at Nottingham Forest in August 1890
 * shows the 1890-91 edition and the why line (Forest is not a member of Scotland's association), inside the window at
 * 1280x720 and at 2560x1440.
 */
@Tag("slow") // a new game, a founding and a screen: over 2 s
class ScottishCupLayoutTest extends BaseTest {

    @AfterAll
    static void finish() {
        DatabaseLoader.resetDatabaseLoaderInstance();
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

    private static boolean inside(Actor a, int w) {
        Actor at = a;
        float x = 0;
        while (at != null) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= w + 0.5f;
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
    void theScottishCupPageShowsItsEditionAndWhyForestIsNotInIt() {
        PlayerBot.Strategy s = new PlayerBot.Strategy();
        s.clubDataId = "nottingham-forest";
        s.alsoCountries = java.util.List.of("scotland", "ireland"); // DC-03c: an unticked Scotland founds no cup
        PlayerBot bot = PlayerBot.newGame(1888L, s);
        SaveGame g = bot.game();
        LocalDateTime founded = LocalDateTime.of(1890, 4, 30, 0, 0);
        g.setGameDate(founded);
        LeagueFoundingDay.daily(new LeagueFoundingDay.Context(g, DatabaseLoader.getInstance(), bot.app.random(), null),
                founded);
        g.setGameDate(LocalDateTime.of(1890, 8, 2, 9, 0));
        bot.app.getGameEngine().getAuthorityManager().checkCompetitionsSchedule();
        Competition sc = g.getAllCups().stream().filter(c -> "scottish-cup".equals(c.getDataId())).findFirst()
                .orElseThrow();

        NoGl.install();
        boolean loadedVisUi = false;
        try {
            if (!VisUI.isLoaded()) {
                VisUI.load(Gdx.files.internal("skin/tixel.json"));
                loadedVisUi = true;
            }
            for (int[] size : new int[][] { { 1280, 720 }, { 2560, 1440 } }) {
                Stage stage = stage(size[0], size[1]);
                try {
                    CupDetailScreenTable page = new CupDetailScreenTable(bot.app);
                    page.setFillParent(true);
                    stage.addActor(page);
                    page.setSelectedCup(sc);
                    validate(stage.getRoot());
                    assertTrue(hasText(page, "Scottish Cup 1890-91"), "the edition at " + size[0]);
                    Actor why = page.findActor("cupWhyLine");
                    assertNotNull(why, "the why line at " + size[0]);
                    String text = ((Label) why).getText().toString();
                    assertTrue(text.contains("Nottingham Forest") && text.contains("Scotland"), text);
                    assertTrue(inside(why, size[0]), "inside the window at " + size[0] + "x" + size[1]);
                } finally {
                    stage.dispose();
                }
            }
        } finally {
            if (loadedVisUi) {
                VisUI.dispose(false);
            }
            NoGl.uninstall();
        }
    }
}
