package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import com.badlogic.gdx.Game;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Scaling;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.LoadProgress;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.LoadingOverlay;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.Motion;
import com.rndmodgames.futtoboru.ui.shell.ShellOptions;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-20b: the splash (docs/design/FRONTEND_MENUS.md section 3.6): the wordmark fades in and out on the theme
 * backdrop in {@value #SECONDS} s, then the main menu. Any key or click skips it. Making the front-end skin here
 * (fonts, drawables) means the menu opens on a ready skin.
 */
public class SplashScreen implements Screen {

    /** the whole splash, at most */
    static final float SECONDS = 1.4f;
    /** the wordmark fades in and out over this (none with reduced motion) */
    static final float FADE = 0.35f;

    private final Game game;
    private final Stage stage;
    private final ShellSkin skin;
    private final VisTable mark;
    private float elapsed;
    private boolean done;
    /** FIX-LOADING: what is still to load (null = nothing) and its bar */
    private final LoadProgress load;
    private LoadingPanel loadPanel;

    public SplashScreen(Game game) {
        this(game, game instanceof Futtoboru ? ((Futtoboru) game).takeStartupLoad() : null);
    }

    /** LOAD-H1: the splash over {@code load} (null: nothing to load; tests give their own steps) */
    SplashScreen(Game game, LoadProgress load) {
        this.game = game;
        this.stage = new UiStage(UiScale.newViewport());
        this.skin = ShellSkin.acquire();

        skin.backdrop(stage);
        Image vignette = new Image(skin.vignette, Scaling.stretch);
        vignette.setFillParent(true);
        stage.addActor(vignette);

        mark = new VisTable();
        mark.setFillParent(true);
        mark.add(skin.spaced(LanguageModLoader.getValue("menu_wordmark"), skin.displayStyle,
                UiTheme.size("menu.wordmark.gap"))).row();
        mark.add(skin.rule()).width(UiTheme.size("menu.column.w")).height(UiTheme.size("menu.rule.h"))
                .padTop(UiTheme.space("xs")).row();
        mark.add(new WrapLabel(LanguageModLoader.getValue(MenuEra.forSave(com.rndmodgames.futtoboru.system.save.SaveSlots.latest()).caption()), skin.headingDimStyle))
                .padTop(UiTheme.space("sm")).row();
        // FIX-LOADING: the database and the engine load behind the wordmark, a bar and the step now running
        this.load = load;
        if (load != null) {
            loadPanel = new LoadingPanel(skin, null, load, UiTheme.size("menu.column.w"));
            mark.add(loadPanel).padTop(UiTheme.space("lg"));
        }
        stage.addActor(mark);
        mark.getColor().a = alpha(0f);

        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                finish();
                return true;
            }

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                finish();
                return true;
            }
        });
    }

    /** the wordmark's alpha at {@code t} seconds: in, hold, out (always 1 with reduced motion) */
    static float alphaAt(float t, boolean reduced) {
        if (reduced) {
            return 1f;
        }
        if (t < FADE) {
            return Motion.eased(t, FADE);
        }
        if (t > SECONDS - FADE) {
            return 1f - Motion.eased(t - (SECONDS - FADE), FADE);
        }
        return 1f;
    }

    private float alpha(float t) {
        return alphaAt(t, ShellOptions.reducedMotion() || skin.motion(Motion.SCREEN_MAX) <= 0f);
    }

    /** the bar of the load (null: nothing to load) */
    LoadingPanel loadPanel() {
        return loadPanel;
    }

    Stage stage() {
        return stage;
    }

    private boolean loaded() {
        return load == null || load.finished();
    }

    private void finish() {
        if (!done && loaded()) { // a key or click skips the fade, never the load
            done = true;
            ((Futtoboru) game).changeScreen(Futtoboru.MENU_SCREEN);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        UiTheme.clearScreen("bg.splash");
        // a long first frame (building the skin) does not eat the fade
        elapsed += Math.min(delta, Motion.SCREEN_MAX);
        if (!loaded()) {
            // the wordmark holds (does not fade out) until the load is done
            elapsed = Math.min(elapsed, SECONDS - FADE);
        }
        mark.getColor().a = alpha(elapsed);
        if (loadPanel != null) {
            loadPanel.refresh(); // names the step about to run
        }
        stage.act(delta);
        stage.draw();
        if (!loaded()) {
            // after the draw: the frame shows the bar, then a time budget of steps; LOAD-H1: the build steps run on
            // their own thread, so this only starts or collects them (the engine step stays on the render thread)
            load.runFor(LoadingOverlay.FRAME_BUDGET_NANOS);
            return;
        }
        if (loadPanel != null) {
            loadPanel.refresh();
        }
        if (elapsed >= SECONDS) {
            finish();
        }
    }

    @Override
    public void resize(int width, int height) {
        UiScale.updateStageViewport(stage, width, height);
    }

    @Override
    public void pause() {
        // nothing to pause
    }

    @Override
    public void resume() {
        // nothing to resume
    }

    @Override
    public void hide() {
        Log.info(Log.SYSTEM_INIT, "HIDE WAS CALLED ON SPLASH SCREEN - DISPOSE");
        // Hide will be called after switching to a separate screen
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
        ShellSkin.release(skin);
    }
}
