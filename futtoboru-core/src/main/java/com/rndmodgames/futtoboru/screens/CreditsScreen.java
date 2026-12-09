package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import com.badlogic.gdx.Game;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Scaling;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * U-20b: the credits (docs/design/FRONTEND_MENUS.md section 3.6): the team, the data sources and the licences of
 * what the game ships (fonts, skin, libraries). Back or Esc returns to the main menu.
 */
public class CreditsScreen implements Screen {

    /** the licence lines, in the order shown (bundle keys) */
    static final String[] LICENCES = { "credits_licence_game", "credits_licence_libgdx", "credits_licence_visui",
            "credits_licence_freetype", "credits_licence_tixel", "credits_licence_droid", "credits_licence_inter",
            "credits_licence_cinzel" };

    private final Game game;
    private final Stage stage;
    private final ShellSkin skin;
    private boolean leaving;

    public CreditsScreen(Game game) {
        this.game = game;
        this.stage = new UiStage(UiScale.newViewport());
        this.skin = ShellSkin.acquire();

        skin.backdrop(stage);
        Image vignette = new Image(skin.vignette, Scaling.stretch);
        vignette.setFillParent(true);
        stage.addActor(vignette);

        float width = UiTheme.size("credits.w");

        VisTable panel = new VisTable();
        panel.setBackground(skin.panel);
        panel.defaults().left().width(width);

        panel.add(new WrapLabel(text("credits_title"), skin.titleStyle)).padBottom(UiTheme.space("lg")).row();

        section(panel, "credits_team");
        panel.add(wrapped(text("credits_team_text"))).padBottom(UiTheme.space("lg")).row();

        section(panel, "credits_data");
        panel.add(wrapped(text("credits_data_text"))).padBottom(UiTheme.space("lg")).row();

        section(panel, "credits_licences");
        for (String key : LICENCES) {
            panel.add(new WrapLabel(text(key), skin.textStyle)).padBottom(UiTheme.space("xxs")).row();
        }
        Label note = wrapped(text("credits_licence_note"));
        note.setStyle(skin.smallDimStyle);
        panel.add(note).padTop(UiTheme.space("sm")).padBottom(UiTheme.space("lg")).row();

        VisTextButton back = skin.primary(new VisTextButton(text("back")));
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                goBack();
            }
        });
        panel.add(back).width(UiTheme.size("col.wide")).right().expandX();

        VisTable root = new VisTable();
        root.add(panel).pad(UiTheme.space("xl"));
        VisScrollPane scroll = UiScale.addOverflowScroll(stage, root);
        scroll.setStyle(skin.scrollBareStyle);
        skin.shell(root);
        skin.pop(panel);

        // Esc and Enter do what Back does
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (keycode == Keys.ESCAPE || keycode == Keys.ENTER || keycode == Keys.BACKSPACE) {
                    goBack();
                    return true;
                }
                return false;
            }
        });
    }

    private void section(VisTable panel, String key) {
        panel.add(skin.heading(text(key))).growX().padBottom(UiTheme.space("sm")).row();
    }

    private Label wrapped(String value) {
        Label label = new WrapLabel(value, skin.dimStyle);
        label.setWrap(true);
        return label;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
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
        // nothing to pause
    }

    @Override
    public void resume() {
        // nothing to resume
    }

    @Override
    public void hide() {
        Log.info(Log.UI_MENU, "HIDE WAS CALLED ON CREDITS SCREEN - DISPOSE");
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
        ShellSkin.release(skin);
    }
}
