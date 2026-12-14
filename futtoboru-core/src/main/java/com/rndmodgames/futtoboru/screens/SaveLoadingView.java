package com.rndmodgames.futtoboru.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.system.ProgressSource;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiStage;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * LOAD-H1: what the window draws while a save loads on its worker (main menu Continue, Load game; LOAD-H3: a new
 * career's world built off the render thread): the backdrop, the
 * title, the bar, the step and its count. It stands in for the screen ({@link com.rndmodgames.futtoboru.game.Futtoboru#holdScreen}),
 * which is not drawn meanwhile because the database it reads is being rebuilt; it takes every press. Each frame, after
 * the draw, {@code poll} hands a finished load back on the render thread.
 */
public class SaveLoadingView implements Screen {

    private final Stage stage;
    private final ShellSkin skin;
    private final LoadingPanel panel;
    private final Runnable poll;
    private boolean disposed;

    public SaveLoadingView(ProgressSource progress, Runnable poll) {
        this("load_save_title", progress, poll, null);
    }

    /**
     * LOAD-H3: the same view for another long build (New Career's "Building the world..."): {@code titleKey} over the
     * bar; {@code batch} is the held screen's own (null: a batch of its own), which this view never disposes.
     */
    public SaveLoadingView(String titleKey, ProgressSource progress, Runnable poll, Batch batch) {
        this(titleKey, null, progress, poll, batch);
    }

    /** FIX-LOADING: a title already in words (a new career's why line) instead of a language key */
    public SaveLoadingView(String titleKey, String titleText, ProgressSource progress, Runnable poll, Batch batch) {
        this.poll = poll;
        this.stage = batch == null ? new UiStage(UiScale.newViewport()) : new UiStage(UiScale.newViewport(), batch);
        this.skin = ShellSkin.acquire();
        skin.backdrop(stage);
        VisTable root = new VisTable();
        root.setFillParent(true);
        panel = new LoadingPanel(skin, titleKey, titleText, progress, UiTheme.size("menu.column.w"));
        root.add(panel);
        stage.addActor(root);
    }

    /** FIX-LOADING: Esc on this view calls {@code onEscape} (a new career's start stops on the day reached) */
    public SaveLoadingView onEscape(Runnable onEscape) {
        stage.addListener(new com.badlogic.gdx.scenes.scene2d.InputListener() {
            @Override
            public boolean keyDown(com.badlogic.gdx.scenes.scene2d.InputEvent event, int keycode) {
                if (keycode == com.badlogic.gdx.Input.Keys.ESCAPE) {
                    onEscape.run();
                    return true;
                }
                return false;
            }
        });
        return this;
    }

    /** LOAD-H3: the frame's work without the draw (a headless test on a stub batch drives a held build to its end) */
    public void poll() {
        if (!disposed) {
            panel.refresh();
            poll.run();
        }
    }

    public LoadingPanel panel() {
        return panel;
    }

    public Stage stage() {
        return stage;
    }

    @Override
    public void show() {
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(stage); // the held screen gets no press while its game is replaced
        }
    }

    @Override
    public void render(float delta) {
        UiTheme.clearScreen("bg.splash");
        panel.refresh();
        stage.act(delta);
        if (stage.getBatch().getTransformMatrix() != null) { // LOAD-H3: a held screen's stub batch (headless tests) draws nothing
            stage.draw();
        }
        poll.run(); // after the draw: may release this view (and dispose it)
    }

    @Override
    public void resize(int width, int height) {
        if (!disposed) {
            UiScale.updateStageViewport(stage, width, height);
        }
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
        // the game disposes it when it lets the screen back
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        stage.dispose();
        ShellSkin.release(skin);
    }
}
