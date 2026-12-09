package com.rndmodgames.futtoboru.screens;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.newgame.NewCareerBuilder;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiScale;
import com.rndmodgames.futtoboru.ui.UiStage;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.Motion;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CARRY-89b: New Game > season > "Carry on my 1888-89 career". The saves of the season before (the saves folder,
 * only those dated in that season), each with its name, game date and club; one picked, Carry on loads it, lets the
 * committee finish its season, builds the new season's world for its club and opens the game screen
 * ({@link NewCareerBuilder#carryOn}). A save that cannot be carried on says why in a dialog; Back returns to New Game.
 */
public class CarryOverSavePicker implements Screen {

    private static final String TAG = "CarryOverSavePicker";

    private final Futtoboru game;
    private final Stage stage;
    private final Season target;
    private final int fromYear;
    private final NewCareerBuilder builder;
    private final List<SaveSummary> saves;
    private final List<Button> rows = new ArrayList<>();
    private ShellSkin skin;
    private int picked;
    private boolean working;
    private boolean leaving;
    private Label status;
    private com.rndmodgames.futtoboru.system.newgame.CareerCarryOver.Result carried;

    public CarryOverSavePicker(Futtoboru game, Season target, int fromYear) {
        this(game, new UiStage(UiScale.newViewport()), target, fromYear);
    }

    /** the picker on this stage (the headless tests give one with a batch that needs no GL) */
    CarryOverSavePicker(Futtoboru game, Stage stage, Season target, int fromYear) {
        this.game = game;
        this.stage = stage;
        this.target = target;
        this.fromYear = fromYear;
        this.builder = new NewCareerBuilder(game);
        this.skin = ShellSkin.acquire();
        this.saves = NewCareerBuilder.carryOverSaves(fromYear);
        this.picked = saves.isEmpty() ? -1 : 0;
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if (UiDialogs.isOpen()) {
                    return false;
                }
                if (keycode == Keys.ESCAPE) {
                    back();
                    return true;
                }
                if (keycode == Keys.ENTER || keycode == Keys.NUMPAD_ENTER) {
                    carryOn();
                    return true;
                }
                return false;
            }
        });
        build();
    }

    private String fromLabel() {
        return Season.label(fromYear);
    }

    private String toLabel() {
        return target != null && target.getStartDate() != null
                ? Season.label(SeasonCalendar.defaultStartYearOf(target.getStartDate().toLocalDate()))
                : Season.label(fromYear + 1);
    }

    private void build() {
        stage.getRoot().clearChildren();
        rows.clear();
        skin.backdrop(stage);

        VisTable root = new VisTable();
        root.top();
        float marginX = UiTheme.size("newcareer.margin.x");

        VisTable titles = new VisTable();
        titles.defaults().left();
        titles.add(new WrapLabel(text("newcareer_kicker"), skin.smallAccentStyle)).row();
        titles.add(new WrapLabel(LanguageModLoader.format("carry_picker_title", fromLabel()), skin.titleStyle))
                .padTop(UiTheme.space("xxs"));
        root.add(titles).left().growX().padTop(UiTheme.size("newcareer.margin.top")).padLeft(marginX)
                .padRight(marginX).row();
        root.add(skin.divider()).growX().height(skin.hairline).padLeft(marginX).padRight(marginX).row();

        VisTable content = new VisTable();
        content.setName("carry-saves");
        content.top().left();
        content.defaults().left();
        Label intro = new WrapLabel(LanguageModLoader.format("carry_picker_intro", fromLabel(), toLabel()),
                skin.dimStyle);
        intro.setName("carry-intro");
        intro.setWrap(true);
        content.add(intro).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("md")).row();
        if (saves.isEmpty()) {
            Label empty = new WrapLabel(LanguageModLoader.format("carry_picker_empty", fromLabel()), skin.textStyle);
            empty.setName("carry-empty");
            empty.setWrap(true);
            content.add(empty).growX().minWidth(UiTheme.space("none")).row();
        }
        for (int i = 0; i < saves.size(); i++) {
            content.add(row(i)).growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xs")).row();
        }
        VisScrollPane scroll = new VisScrollPane(content);
        scroll.setName("carry-scroll");
        scroll.setStyle(skin.scrollBareStyle);
        scroll.setFadeScrollBars(false);
        scroll.setScrollingDisabled(true, false);
        scroll.setOverscroll(false, false);
        root.add(scroll).grow().prefHeight(UiTheme.space("none")).prefWidth(UiTheme.space("none"))
                .padTop(UiTheme.space("lg")).padLeft(marginX).padRight(marginX).row();

        root.add(skin.divider()).growX().height(skin.hairline).padLeft(marginX).padRight(marginX).row();
        root.add(footer()).growX().padLeft(marginX).padRight(marginX).padTop(UiTheme.space("md"))
                .padBottom(UiTheme.space("md"));

        VisScrollPane overflow = UiScale.addOverflowScroll(stage, root);
        overflow.setStyle(skin.scrollBareStyle);
        skin.shell(root);
        skin.fadeIn(content, Motion.FADE_MAX);
        refreshRows();
    }

    /** a save: its name, then the game date and the club, then when it was saved */
    private Button row(final int index) {
        SaveSummary save = saves.get(index);
        Button row = new Button(skin.cardStyle);
        row.setName("carry-save-" + index);
        row.setProgrammaticChangeEvents(false);
        row.top().left();
        row.add(new WrapLabel(save.getName() != null ? save.getName() : save.getFile().getName(),
                skin.headingTextStyle)).left().growX().minWidth(UiTheme.space("none")).row();
        List<String> parts = new ArrayList<>();
        if (save.getGameDate() != null) {
            parts.add(GameFormat.longDate(save.getGameDate()));
        }
        if (save.getClub() != null) {
            parts.add(save.getClub());
        }
        if (save.getManager() != null) {
            parts.add(save.getManager());
        }
        Label line = new WrapLabel(String.join(" · ", parts), skin.textStyle);
        line.setWrap(true);
        row.add(line).left().growX().minWidth(UiTheme.space("none")).padTop(UiTheme.space("xxs")).row();
        if (save.getSavedAt() != null) {
            row.add(new WrapLabel(LanguageModLoader.format("carry_picker_saved", GameFormat.longDate(save.getSavedAt())),
                    skin.smallDimStyle)).left().padTop(UiTheme.space("xxs"));
        }
        row.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (actor == row) {
                    pick(index);
                }
            }
        });
        rows.add(row);
        return row;
    }

    private VisTable footer() {
        VisTable footer = new VisTable();
        TextButton back = new VisTextButton(text("back"));
        back.setName("carry-back");
        back.addListener(changed(this::back));
        status = new WrapLabel("", skin.smallDimStyle);
        status.setName("carry-status");
        status.setEllipsis(true);
        TextButton carry = skin.primary(new VisTextButton(text("carry_picker_carry")));
        carry.setName("carry-go");
        carry.setDisabled(saves.isEmpty());
        carry.addListener(changed(this::carryOn));
        footer.add(back).left();
        footer.add(status).expandX().fillX().minWidth(UiTheme.space("none")).padLeft(UiTheme.space("md"))
                .padRight(UiTheme.space("md"));
        footer.add(carry).right();
        return footer;
    }

    private void refreshRows() {
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setChecked(i == picked);
        }
    }

    // ------------------------------------------------------------------ actions

    /** the saves listed (the season before's, newest first) */
    List<SaveSummary> saves() {
        return saves;
    }

    /** a save picked */
    void pick(int index) {
        if (index >= 0 && index < saves.size()) {
            picked = index;
        }
        refreshRows();
    }

    int picked() {
        return picked;
    }

    Stage stage() {
        return stage;
    }

    void back() {
        if (leaving || working) {
            return;
        }
        leaving = true;
        Gdx.app.postRunnable(() -> game.changeScreen(Futtoboru.NEW_GAME_SCREEN));
    }

    /** Carry on: the committee's rest of the season takes some seconds, so it is played off the render thread */
    private void carryOn() {
        if (working || leaving || picked < 0) {
            return;
        }
        working = true;
        status.setText(text("carry_picker_working"));
        final SaveSummary save = saves.get(picked);
        Thread worker = new Thread(() -> {
            RuntimeException failure = null;
            try {
                builder.carryOn(save.getFile(), target);
            } catch (RuntimeException e) {
                failure = e;
            }
            final RuntimeException failed = failure;
            Gdx.app.postRunnable(() -> finish(failed));
        }, "carry-on");
        worker.setDaemon(true);
        worker.start();
    }

    /**
     * Carry on, here and now (the headless flow test): the picked save carried into the new season and the game
     * screen opened, or the dialog that says why not.
     *
     * @return true when the game screen was opened
     */
    boolean carryOnNow() {
        if (picked < 0) {
            return false;
        }
        working = true;
        RuntimeException failure = null;
        try {
            carried = builder.carryOn(saves.get(picked).getFile(), target);
        } catch (RuntimeException e) {
            failure = e;
        }
        return finish(failure);
    }

    /** What the last {@link #carryOnNow} carried (the headless flow test), or null */
    com.rndmodgames.futtoboru.system.newgame.CareerCarryOver.Result carried() {
        return carried;
    }

    private boolean finish(RuntimeException failure) {
        working = false;
        if (failure != null) {
            Log.error(Log.UI_MENU, TAG, "carry on failed", failure);
            status.setText("");
            UiDialogs.info(stage, text("carry_error_title"), message(failure));
            return false;
        }
        leaving = true;
        game.getSession().navigation().reset();
        game.changeScreen(Futtoboru.GAME_SCREEN);
        return true;
    }

    /** the dialog's text for a failure (a carry-on's own reason, else the general one) */
    static String message(RuntimeException failure) {
        if (failure instanceof NewCareerBuilder.CarryOnException) {
            NewCareerBuilder.CarryOnException e = (NewCareerBuilder.CarryOnException) failure;
            return LanguageModLoader.format(e.key(), e.argument());
        }
        return text("carry_error_failed");
    }

    private static ChangeListener changed(final Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        };
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    // ------------------------------------------------------------------ Screen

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
        if (!ShellSkin.isCurrent(skin)) {
            ShellSkin old = skin;
            skin = ShellSkin.acquire();
            ShellSkin.release(old);
            build();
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
        dispose();
    }

    @Override
    public void dispose() {
        stage.dispose();
        if (skin != null) {
            ShellSkin.release(skin);
            skin = null;
        }
    }
}
