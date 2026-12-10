package com.rndmodgames.futtoboru.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.system.ProgressSource;
import com.rndmodgames.futtoboru.ui.LoadingPanel;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiStage;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * LOAD-H1: what the window draws while a save loads on its worker (main menu Continue, Load game): the backdrop, the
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
        this.poll = poll;
        this.stage = new UiStage(UiScale.newViewport());
        this.skin = ShellSkin.acquire();
        skin.backdrop(stage);
        VisTable root = new VisTable();
        root.setFillParent(true);
        panel = new LoadingPanel(skin, "load_save_title", progress, UiTheme.size("menu.column.w"));
        root.add(panel);
        stage.addActor(root);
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
        stage.draw();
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
