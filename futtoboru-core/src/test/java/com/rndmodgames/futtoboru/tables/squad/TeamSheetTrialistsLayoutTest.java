package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.Layout;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.kotcrab.vis.ui.VisUI;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Trial;
import com.rndmodgames.futtoboru.engine.recruitment.ReserveScouting;
import com.rndmodgames.futtoboru.engine.recruitment.Trials;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RES-01b, headless: the player's team sheet lists the club's trialists under the Second XI (who waits for Saturday, a
 * played one's why line with a word and stars), inside a 1280x720 window.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class TeamSheetTrialistsLayoutTest extends BaseTest {

    private static boolean loadedVisUi;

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

    private static Stage stage() {
        Batch batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[] { Batch.class },
                (proxy, method, args) -> dflt(method.getReturnType()));
        Stage stage = new Stage(new ScreenViewport(), batch);
        stage.getViewport().update(1280, 720, true);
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

    private static boolean inside(Stage stage, Actor a) {
        Actor at = a;
        float x = 0;
        while (at != null && at != stage.getRoot()) {
            x += at.getX();
            at = at.getParent();
        }
        return x >= 0 && x + a.getWidth() <= 1280 + 0.5f;
    }

    @Test
    void theTrialistLinesShowWithTheirWhyInsideTheWindow() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        Club club = game.getCurrentClub();
        club.getScheduledMatches()
                .removeIf(m -> m.getMatchType() != null && m.getMatchType() == Match.FRIENDLY_MATCH);
        Match friendly = new Match();
        friendly.setId(game.getIdAllocator().nextId());
        friendly.setMatchType(Match.FRIENDLY_MATCH);
        friendly.setHomeClubId(club.getId());
        friendly.setAwayClubId(club.getId() + 1);
        friendly.setMatchDateTime(LocalDate.of(1888, 10, 20).atTime(15, 0));
        club.getScheduledMatches().add(friendly);
        List<Candidate> men = game.getCandidates();
        Trial waiting = Trials.offer(game, club, men.get(0).getPlayer(), LocalDate.of(1888, 10, 8).atTime(9, 0));
        assertNotNull(waiting);
        Trial done = new Trial(club.getId(), men.get(1).getPlayer().getId(), friendly.getId(),
                friendly.getMatchDateTime(), LocalDate.of(1888, 10, 1).atStartOfDay());
        done.playInReserves(72, "Preston Works", "tackling");
        game.getTrials().add(done);
        Stage stage = stage();
        try {
            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setLawsDate(LocalDate.of(1888, 10, 10));
            editor.setGame(game);
            editor.show(club, TeamSheets.standing(club), true, null);
            validate(stage.getRoot());
            Actor list = stage.getRoot().findActor("secondElevenTrialists");
            assertNotNull(list, "the trialist lines under the Second XI");
            assertTrue(inside(stage, list), "inside the window at 1280x720");
            assertTrue(list instanceof Group && ((Group) list).getChildren().size >= 4, "a line per trialist");
            assertTrue(ReserveScouting.whyLine(done).contains("Preston Works"));
        } finally {
            stage.dispose();
        }
    }
}
