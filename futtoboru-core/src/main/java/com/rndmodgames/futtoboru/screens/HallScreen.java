package com.rndmodgames.futtoboru.screens;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.utils.Scaling;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.engine.career.Hall;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.tables.person.HallPage;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiStage;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;

/**
 * SUCC-16: the Hall of the game from the main menu: the careers this profile has ended, newest first
 * ({@link HallPage}). Back or Esc returns to the main menu.
 */
public class HallScreen implements Screen {

    private final Game game;
    private final Stage stage;
    private final ShellSkin skin;
    private boolean leaving;

    public HallScreen(Game game) {
        this.game = game;
        this.stage = new UiStage(UiScale.newViewport());
        this.skin = ShellSkin.acquire();

        skin.backdrop(stage);
        Image vignette = new Image(skin.vignette, Scaling.stretch);
        vignette.setFillParent(true);
        stage.addActor(vignette);

        VisTable panel = new VisTable();
        panel.setBackground(skin.panel);
        panel.add(new HallPage(Hall.read(), this::goBack)).width(UiTheme.size("credits.w")).left().top();

        VisTable root = new VisTable();
        root.add(panel).pad(UiTheme.space("xl"));
        VisScrollPane scroll = UiScale.addOverflowScroll(stage, root);
        scroll.setStyle(skin.scrollBareStyle);
        skin.shell(root);
        skin.pop(panel);

        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Keys.ESCAPE) {
                    goBack();
                    return true;
                }
                return false;
            }
        });
    }

    private void goBack() {
        if (!leaving) {
            leaving = true;
            ((Futtoboru) game).changeScreen(Futtoboru.MENU_SCREEN);
        }
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(stage);
    }

    @Override
    public void render(float delta) {
        UiTheme.clearScreen();
        stage.act(delta);
        stage.draw();
    }

    @Override
    public void resize(int width, int height) {
        UiScale.updateStageViewport(stage, width, height);
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
        ShellSkin.release(skin);
    }
}
