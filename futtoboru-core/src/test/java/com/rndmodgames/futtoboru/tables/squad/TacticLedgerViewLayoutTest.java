package com.rndmodgames.futtoboru.tables.squad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.time.LocalDateTime;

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
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.engine.report.TacticLedger;
import com.rndmodgames.futtoboru.BaseTest;
import com.rndmodgames.futtoboru.NewGameFixture;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.Cohesion;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-10, headless: the tactics ledger shows at 1280x720 inside the window: an empty one says so; after matches played
 * with two systems it lists one row each with the verdict (words and stars once three are played), the detail of the
 * picked system with its splits, and the team sheet has the button that opens it.
 */
@Tag("slow") // D111: 3 s, over the 2 s of a per-merge test
class TacticLedgerViewLayoutTest extends BaseTest {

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
    void theLedgerListsTheSystemsAndShowsTheSplitsInsideTheWindow() {
        application.setSeed(1888L);
        SaveGame game = NewGameFixture.newGame(application);
        game.setGameDate(LocalDateTime.of(1888, 11, 10, 12, 0));
        Club club = game.getCurrentClub();
        Club other = game.getAllClubs().stream().filter(c -> c != null && !c.getId().equals(club.getId())).findFirst()
                .orElseThrow();
        Stage stage = stage();
        try {
            TacticLedgerView empty = new TacticLedgerView(game, club);
            stage.addActor(empty);
            validate(stage.getRoot());
            assertNotNull(stage.getRoot().findActor("ledgerEmpty"), "no match yet: it says so");
            empty.remove();

            TeamSheet plain = TeamSheets.standing(club).copy();
            Tactic long1 = new Tactic("t2", "The long game", TeamShape.TWO_THREE_FIVE, null);
            long1.setStep(Tactic.PASSING, "longShort");
            TeamSheet other1 = TeamSheets.standing(club).copy();
            other1.applyTactic(long1);
            for (int n = 0; n < 5; n++) {
                Match m = new Match();
                m.setId(972_000L + n);
                m.setMatchType(Match.LEAGUE_MATCH);
                m.setHomeClubId(club.getId());
                m.setAwayClubId(other.getId());
                m.setMatchDateTime(LocalDateTime.of(1888, 9, 22, 15, 0).plusDays(7L * n));
                m.setIsPlayed(true);
                m.setHomeGoals(n < 4 ? 2 : 0);
                m.setAwayGoals(1);
                m.setHomeSheet(n < 4 ? plain.copy() : other1.copy());
                m.setAwaySheet(TeamSheets.standing(other).copy());
                TacticLedger.afterMatch(game, m, null);
            }
            TacticLedgerView view = new TacticLedgerView(game, club);
            stage.addActor(view);
            validate(stage.getRoot());
            assertNotNull(stage.getRoot().findActor("ledgerRow0"), "a line for the system with the most matches");
            assertNotNull(stage.getRoot().findActor("ledgerRow1"), "and one for the other");
            Actor detail = stage.getRoot().findActor("ledgerDetail");
            assertNotNull(detail, "the detail of the picked system");
            assertTrue(inside(stage, detail), "the detail inside the window at 1280x720");
            VisLabel word = stage.getRoot().findActor("ledgerVerdict0");
            assertNotNull(word, "four matches played: judged in words");
            assertEquals(LanguageModLoader.getValue("ledger_word_5"), word.getText().toString(),
                    "four wins in four: has carried all before it");
            VisLabel few = stage.getRoot().findActor("ledgerVerdict1");
            assertEquals(LanguageModLoader.getValue("ledger_too_few"), few.getText().toString(), "one match: too few");
            assertNotNull(stage.getRoot().findActor("ledgerPer90"));
            assertNotNull(stage.getRoot().findActor("ledgerSplit_v:H"), "split by home and away");
            assertTrue(inside(stage, stage.getRoot().findActor("ledgerRow0")));

            // picking the other system shows its edited-from-less detail; the season toggle changes the label
            VisTextButton second = stage.getRoot().findActor("ledgerRow1");
            second.setChecked(true);
            second.fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
            validate(stage.getRoot());
            assertNotNull(stage.getRoot().findActor("ledgerDetail"));
            VisTextButton toggle = stage.getRoot().findActor("ledgerSeason");
            assertEquals(LanguageModLoader.getValue("ledger_this_season"), toggle.getText().toString());
            toggle.fire(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent());
            validate(stage.getRoot());
            toggle = stage.getRoot().findActor("ledgerSeason");
            assertEquals(LanguageModLoader.getValue("ledger_all_seasons"), toggle.getText().toString());
            view.remove();

            TeamSheetEditor editor = new TeamSheetEditor();
            editor.setFillParent(true);
            stage.addActor(editor);
            editor.setGame(game);
            editor.setLawsDate(LocalDate.of(1888, 10, 10));
            editor.show(club, TeamSheets.standing(club), true, null);
            validate(stage.getRoot());
            Actor open = stage.getRoot().findActor("ledgerOpen");
            assertNotNull(open, "the team sheet opens the ledger");
            assertTrue(inside(stage, open));
        } finally {
            stage.dispose();
        }
    }
}
