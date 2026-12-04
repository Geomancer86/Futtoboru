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
import com.rndmodgames.futtoboru.system.Log;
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

    public SplashScreen(Game game) {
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
        mark.add(new WrapLabel(LanguageModLoader.getValue("menu_subtitle"), skin.headingDimStyle))
                .padTop(UiTheme.space("sm"));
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

    private void finish() {
        if (!done) {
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
        mark.getColor().a = alpha(elapsed);
        stage.act(delta);
        stage.draw();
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
