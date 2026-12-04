package com.rndmodgames.futtoboru.screens;

import com.rndmodgames.futtoboru.ui.UiStage;
import java.io.File;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.Gdx;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.system.CrashReport;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.LogFile;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * L-01 (from DarkBlade's ErrorScreen): what the player sees when a frame crashes instead of a window that closes:
 * "Something went wrong", where the crash file is, and buttons to copy its path, open its folder, or quit.
 * Nothing of the game is touched any more: a stage of its own and nothing else.
 */
public class ErrorScreen extends ScreenAdapter {

    private final Stage stage = new UiStage(UiScale.newViewport());
    private final String path;

    /** @param crash the crash file, or null when it could not be written (then the logs folder is shown) */
    public ErrorScreen(File crash, File logs) {
        final File folder = crash != null && crash.getParentFile() != null ? crash.getParentFile() : logs;
        this.path = crash != null ? crash.getAbsolutePath() : (folder != null ? folder.getAbsolutePath() : "");

        VisTable table = new VisTable(true);
        table.setFillParent(true);
        VisLabel message = new WrapLabel(text("error_message"));
        VisLabel file = new WrapLabel(path);
        message.setWrap(true);
        message.setAlignment(Align.center);
        file.setWrap(true);
        file.setAlignment(Align.center);
        table.add(new WrapLabel(text("error_title"))).padBottom(UiTheme.space("sm")).row();
        table.add(message).width(UiTheme.size("error.text.w")).row();
        table.add(file).width(UiTheme.size("error.text.w")).padBottom(UiTheme.space("sm")).row();

        VisTable buttons = new VisTable(true);
        buttons.add(button("error_copy", () -> Gdx.app.getClipboard().setContents(path)));
        buttons.add(button("error_open", () -> {
            if (folder != null) {
                Gdx.net.openURI(folder.toURI().toString());
            }
        }));
        buttons.add(button("error_quit", () -> Gdx.app.exit()));
        table.add(buttons);
        stage.addActor(table);

        // U-20h: the theme of the front end when it can be made (a crash in the skin itself keeps the plain look)
        try {
            skin = com.rndmodgames.futtoboru.ui.shell.ShellSkin.acquire();
            skin.backdrop(stage);
            skin.shell(table);
        } catch (RuntimeException | LinkageError noTheme) {
            skin = null;
        }
    }

    private com.rndmodgames.futtoboru.ui.shell.ShellSkin skin;

    /**
     * The crash goes to the log and its file and comes back as the screen that says where it is. Before the skin is
     * loaded the screen cannot be built: the crash itself goes up to the launcher's dialog.
     */
    public static ErrorScreen after(Throwable crash) {
        File file = CrashReport.record("game", crash);
        if (!VisUI.isLoaded()) {
            if (crash instanceof Error) {
                throw (Error) crash;
            }
            throw crash instanceof RuntimeException ? (RuntimeException) crash : new IllegalStateException(crash);
        }
        Gdx.input.setInputProcessor(null);
        Log.error(Log.SYSTEM_INIT, "ErrorScreen", "showing the error screen", crash);
        return new ErrorScreen(file != null ? file : CrashReport.lastFile(), LogFile.folder());
    }

    /** The text in the language of the game, or English when the bundle is not there (the crash came early). */
    static String text(String key) {
        String text;
        try {
            text = LanguageModLoader.getValue(key);
        } catch (RuntimeException e) {
            text = key;
        }
        return text == null || text.equals(key) ? english(key) : text;
    }

    static String english(String key) {
        switch (key) {
        case "error_title":
            return "Something went wrong";
        case "error_message":
            return "Futtoboru hit an error and cannot go on. What happened is written in this file:";
        case "error_copy":
            return "Copy the path";
        case "error_open":
            return "Open the folder";
        case "error_quit":
            return "Quit";
        default:
            return key;
        }
    }

    private static VisTextButton button(String key, Runnable action) {
        VisTextButton button = new VisTextButton(text(key));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return button;
    }

    /** The path shown (the crash file, or the folder of the logs). */
    public String path() {
        return path;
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
    public void dispose() {
        stage.dispose();
        com.rndmodgames.futtoboru.ui.shell.ShellSkin.release(skin);
        skin = null;
    }
}
