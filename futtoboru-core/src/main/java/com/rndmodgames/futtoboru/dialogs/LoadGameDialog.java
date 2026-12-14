package com.rndmodgames.futtoboru.dialogs;

import java.io.File;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.screens.MenuScreen;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.LoadResult;
import com.rndmodgames.futtoboru.system.save.SaveList;
import com.rndmodgames.futtoboru.system.save.SaveSlots;
import com.rndmodgames.futtoboru.system.save.SaveSlotsData;
import com.rndmodgames.futtoboru.system.save.SaveSummary;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.gfx.PortraitArt;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Load Game Dialog v3 (U-20c; P2-5, U-06)
 *
 * A window over a scrim, in the front-end theme ({@link ShellSkin}): the saves newest first on the left (badges AUTO,
 * DAMAGED, old / newer version; club, date and league position, F-22), the selected save's details on the right (the
 * manager's portrait in the club's kit, club, manager, game date, season, league position, saved on, game and save
 * version) and one Load and one Delete... for the selected save. A save that cannot be loaded says
 * why and keeps Load off. Keys: Up / Down choose, Enter loads, Delete asks to delete, Esc closes. The main menu's
 * Load game and the in-game Options both open it; Continue loads through {@link #loadAndStart} too.
 *
 * @author Geomancer86
 */
public class LoadGameDialog extends VisDialog {

    /** the portrait in the details is drawn at twice its pixel size (F-22 art, 64 x 80) */
    private static final int PORTRAIT_SCALE = 2;

    private final Game game;
    private final VisTable body = new VisTable();

    /** the skin while the dialog is on a stage (acquired on show, given back when it is removed) */
    private ShellSkin skin;

    private List<SaveSummary> saves = new ArrayList<>();
    private final List<Button> rows = new ArrayList<>();
    private int selected = -1;
    /** the row of the save just deleted: the selection stays there when the list comes back */
    private int deletedAt = -1;

    private VisScrollPane listScroll;
    private VisTable details;
    private TextButton loadButton;
    private TextButton deleteButton;

    //
    public LoadGameDialog(Game game) {

        super(LanguageModLoader.getValue("load_game"));

        this.game = game;
        getContentTable().add(body).grow();

        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                switch (keycode) {
                case Keys.UP:
                    select(SaveList.move(selected, -1, saves.size()));
                    return true;
                case Keys.DOWN:
                    select(SaveList.move(selected, 1, saves.size()));
                    return true;
                case Keys.ENTER:
                case Keys.NUMPAD_ENTER:
                    loadSelected();
                    return true;
                case Keys.FORWARD_DEL:
                    confirmDelete();
                    return true;
                default:
                    return false;
                }
            }
        });

        // Esc = Close (U-12)
        UiDialogs.closeOnEscape(this, this::hide);
    }

    /** The list is read again every time the dialog opens, in the skin of the theme in use now. */
    @Override
    public VisDialog show(Stage stage) {
        if (skin == null) {
            skin = ShellSkin.acquire();
        } else if (!ShellSkin.isCurrent(skin)) {
            ShellSkin old = skin;
            skin = ShellSkin.acquire();
            ShellSkin.release(old);
        }

        File keep = current() != null ? current().getFile() : null;
        saves = SaveLoadSystem.listSaves();
        if (deletedAt >= 0) {
            selected = SaveList.afterDelete(deletedAt, saves.size());
            deletedAt = -1;
        } else {
            selected = SaveList.indexOf(saves, keep);
            if (keep == null && newest() >= 0) {
                selected = newest(); // UXP-21: the newest save that opens is the one the dialog offers first
            }
        }

        build();
        UiDialogs.track(this);
        super.show(stage);
        skin.dialog(this);
        select(selected);
        return this;
    }

    /** gives the skin back once the dialog left the stage */
    @Override
    public boolean remove() {
        boolean removed = super.remove();
        if (skin != null && !hasParent()) {
            ShellSkin.release(skin);
            skin = null;
        }
        return removed;
    }

    // ------------------------------------------------------------------ the window

    private void build() {

        body.clearChildren();
        rows.clear();

        VisTable top = new VisTable();
        top.add(new WrapLabel(t("load_keys"), skin.smallDimStyle)).expandX().right();
        body.add(top).growX().padBottom(UiTheme.space("sm")).row();
        body.add(skin.divider()).growX().height(skin.hairline).row();

        // the saves, newest first
        VisTable list = new VisTable();
        list.top();
        list.defaults().growX().padBottom(UiTheme.space("xxs"));
        if (saves.isEmpty()) {
            // UXP-21: an empty list says what to do: start a career
            VisTable empty = new VisTable();
            empty.setName("load-empty");
            empty.defaults().left().growX();
            empty.add(new WrapLabel(t("load_empty"), skin.headingTextStyle)).row();
            Label hint = new WrapLabel(t("uxp21_load_empty_why"), skin.dimStyle);
            hint.setWrap(true);
            empty.add(hint).padTop(UiTheme.space("xs")).row();
            TextButton fresh = skin.primary(new VisTextButton(t("uxp21_load_new_career")));
            fresh.setName("load-new-career");
            fresh.addListener(changed(() -> {
                hide();

                ((Futtoboru) game).changeScreen(Futtoboru.NEW_GAME_SCREEN);
            }));
            empty.add(fresh).left().padTop(UiTheme.space("md"));
            list.add(empty).pad(UiTheme.space("md"));
        }
        for (int i = 0; i < saves.size(); i++) {
            list.add(row(i)).row();
        }
        listScroll = new VisScrollPane(list);
        listScroll.setStyle(skin.scrollBareStyle);
        listScroll.setScrollingDisabled(true, false);
        listScroll.setFadeScrollBars(false);
        listScroll.setOverscroll(false, false);

        details = new VisTable();
        details.top().left();

        VisTable main = new VisTable();
        main.add(listScroll).width(UiTheme.size("load.list.w")).growY().padTop(UiTheme.space("sm"))
                .padRight(UiTheme.space("sm"));
        main.add(skin.divider()).width(skin.hairline).growY();
        main.add(details).grow().padTop(UiTheme.space("md")).padLeft(UiTheme.space("lg"));
        body.add(main).width(UiTheme.size("load.w")).height(UiTheme.size("load.h")).row();

        // one Delete... and one Load for the selected save
        deleteButton = skin.danger(new VisTextButton(t("load_delete")));
        VisTextButton close = new VisTextButton(t("close"));
        loadButton = skin.primary(new VisTextButton(t("load")));
        deleteButton.addListener(changed(this::confirmDelete));
        close.addListener(changed(this::hide));
        loadButton.addListener(changed(this::loadSelected));

        VisTable footer = new VisTable();
        footer.add(deleteButton);
        footer.add().expandX();
        footer.add(close).padRight(UiTheme.space("sm"));
        footer.add(loadButton);
        body.add(footer).growX().padTop(UiTheme.space("md"));

        skin.shell(body);
    }

    /** a row of the list: the name with its badges, and who, where and when (or why it cannot be loaded) */
    private Button row(final int index) {

        SaveSummary save = saves.get(index);
        Button row = new Button(skin.rowStyle);
        row.setProgrammaticChangeEvents(false);
        row.left();

        VisTable title = new VisTable();
        Label name = new WrapLabel(save.getName(), skin.textStyle);
        name.setEllipsis(true);
        UiTooltips.tipText(name, save.getName()); // the full name when the row ellipsizes it
        title.add(name).left().growX().minWidth(UiTheme.space("none"));
        for (SaveList.Badge badge : SaveList.badges(save)) {
            title.add(skin.tag(t(badgeKey(badge)), badge.problem())).padLeft(UiTheme.space("xs"));
        }
        if (save.isLoadable() && (save.getDifficulty() != null || save.isMadeEasier())) {
            Table tag = skin.tag(SaveSlotRow.difficulty(save), false); // DIFF-03: Normal needs no tag in the row
            tag.setName("difficulty-tag");
            title.add(tag).padLeft(UiTheme.space("xs"));
        }
        if (save.isLoadable() && save.isFinished()) {
            Table finished = skin.tag(t("save_finished"), false); // SUCC-09: opens on the line of men
            finished.setName("finished-tag");
            title.add(finished).padLeft(UiTheme.space("xs"));
        }
        if (save.isLoadable() && SaveSlotRow.sandbox(save) != null) {
            Table sandbox = skin.tag(LanguageModLoader.getValue("world_mode_sandbox"), false); // W-11
            sandbox.setName("sandbox-tag");
            title.add(sandbox).padLeft(UiTheme.space("xs"));
        }
        row.add(title).growX().minWidth(UiTheme.space("none")).row();

        // F-22: club · date · position in the row; the rest is in the details
        String line = save.isLoadable() ? SaveSlotRow.compact(SaveSlotsData.of(save)) : reason(save.getStatus());
        Label sub = new WrapLabel(line, save.isLoadable() ? skin.smallDimStyle : skin.smallDangerStyle);
        sub.setEllipsis(true);
        row.add(sub).left().growX().minWidth(UiTheme.space("none")).padTop(UiTheme.space("xxs")).row();
        String played = save.isLoadable() ? SaveSlotRow.savedLine(save) : null; // UXP-21: when it was last played
        if (played != null) {
            Label last = new WrapLabel(played, skin.smallDimStyle);
            last.setName("saved-line");
            last.setEllipsis(true);
            row.add(last).left().growX().minWidth(UiTheme.space("none"));
        }

        row.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                select(index);
                if (getTapCount() >= 2) {
                    loadSelected();
                }
            }
        });
        rows.add(row);
        return row;
    }

    private void select(int index) {
        selected = index;
        for (int i = 0; i < rows.size(); i++) {
            rows.get(i).setChecked(i == selected);
        }
        showDetails();
        if (selected >= 0 && selected < rows.size() && listScroll != null) {
            Button row = rows.get(selected);
            listScroll.layout();
            listScroll.scrollTo(row.getX(), row.getY(), row.getWidth(), row.getHeight());
        }
    }

    /** the right side: the selected save's details, or why it cannot be opened */
    private void showDetails() {

        details.clearChildren();
        details.defaults().left();
        SaveSummary save = current();
        loadButton.setDisabled(save == null || !save.isLoadable());
        loadButton.setText(continueText(save)); // UXP-21: the newest save is "Continue at X, Sat 14 Sep 1965"
        deleteButton.setDisabled(save == null);
        if (save == null) {
            return;
        }

        if (save.isLoadable()) {
            VisTable head = new VisTable();
            SaveSlotsData.Slot slot = SaveSlotsData.of(save);
            String club = SaveSlotRow.club(slot);
            // F-22: the manager's portrait in the club's kit; the club badge when there is no manager to draw
            Image portrait = SaveSlotRow.portrait(save, PORTRAIT_SCALE);
            if (portrait != null) {
                head.add(portrait).size(PortraitArt.W * PORTRAIT_SCALE, PortraitArt.H * PORTRAIT_SCALE)
                        .padRight(UiTheme.space("md"));
            } else {
                Table badge = skin.badge(MenuScreen.initials(club != null ? club : save.getManager()),
                        skin.headingStyle, UiTheme.size("load.badge"));
                head.add(badge).size(UiTheme.size("load.badge")).padRight(UiTheme.space("md"));
            }
            VisTable who = new VisTable();
            who.defaults().left();
            Label clubLabel = new WrapLabel(club != null && !club.isEmpty() ? club : t("menu_no_club"),
                    skin.headingTextStyle);
            clubLabel.setWrap(true);
            who.add(clubLabel).growX().row();
            String sub = join(managerAndRole(save), save.getGameDate() != null ? GameFormat.longDate(save.getGameDate()) : null);
            if (!sub.isEmpty()) {
                who.add(new WrapLabel(sub, skin.dimStyle)).padTop(UiTheme.space("xxs")).row();
            }
            if (slot.olderSave()) {
                who.add(new WrapLabel(t("save_older_header"), skin.smallDimStyle)).padTop(UiTheme.space("xxs")).row();
            }
            head.add(who).growX();
            details.add(head).growX().row();
            if (selected == newest()) {
                Label why = new WrapLabel(t("uxp21_load_newest_why"), skin.smallAccentStyle);
                why.setName("load-primary-why");
                why.setWrap(true);
                details.add(why).growX().minWidth(UiTheme.space("none")).padTop(UiTheme.space("sm")).row();
            }
        } else {
            Label name = new WrapLabel(save.getName(), skin.headingTextStyle);
            name.setEllipsis(true);
            details.add(name).growX().minWidth(UiTheme.space("none")).row();

            VisTable box = new VisTable();
            box.setBackground(skin.dangerBox);
            box.defaults().left().growX();
            box.add(new WrapLabel(t("load_cannot_open"), skin.dangerTextStyle)).row();
            String help = save.getStatus() == LoadResult.Status.UNREADABLE ? t("load_damaged_help")
                    : t("load_version_help");
            Label why = new WrapLabel(reason(save.getStatus()) + " " + help, skin.dimStyle);
            why.setWrap(true);
            box.add(why).padTop(UiTheme.space("xs"));
            details.add(box).growX().padTop(UiTheme.space("md")).row();
        }

        VisTable facts = new VisTable();
        facts.defaults().left().top().growX().padBottom(UiTheme.space("md"));
        fact(facts, "load_slot", save.getName());
        fact(facts, "load_saved_on", SaveSlotRow.savedAt(save));
        facts.row();
        if (save.isLoadable()) {
            fact(facts, "load_season", SaveSlotRow.season(save));
            fact(facts, "load_position", SaveSlotRow.positionOf(save)); // F-22
            facts.row();
            fact(facts, "load_version", version(save));
            fact(facts, "load_seed", SaveSlotRow.seed(save)); // POLISH-01
            facts.row();
            fact(facts, "career_difficulty", SaveSlotRow.difficulty(save)); // DIFF-03: Normal shows as plain Normal
            facts.row();
            if (SaveSlotRow.gameAid(save) != null) {
                fact(facts, "rpg_picks_label", SaveSlotRow.gameAid(save)); // DIFF-04
                facts.row();
            }
            if (SaveSlotRow.sandbox(save) != null) {
                fact(facts, "career_world", SaveSlotRow.sandbox(save)); // W-11
                facts.row();
            }
        }
        details.add(facts).growX().padTop(UiTheme.space("lg")).row();
    }

    private void fact(Table facts, String key, String value) {
        VisTable cell = new VisTable();
        cell.defaults().left();
        cell.add(new WrapLabel(t(key), skin.smallDimStyle)).row();
        Label label = new WrapLabel(value != null && !value.isEmpty() ? value : t("load_unknown"), skin.textStyle);
        label.setEllipsis(true);
        cell.add(label).growX().minWidth(UiTheme.space("none"));
        facts.add(cell).minWidth(UiTheme.space("none")).uniformX();
    }

    // ------------------------------------------------------------------ actions

    /** UXP-21: the row of the newest save that can be loaded (the list is newest first), -1 when none */
    private int newest() {
        for (int i = 0; i < saves.size(); i++) {
            if (saves.get(i).isLoadable()) {
                return i;
            }
        }
        return -1;
    }

    /** UXP-25: "A B, Secretary" when the save names the role, else the manager alone */
    public static String managerAndRole(SaveSummary save) {
        String manager = save.getManager();
        String role = save.getRole();
        if (role == null || manager == null || manager.isEmpty()) {
            return manager != null ? manager : role;
        }
        return LanguageModLoader.format("uxp25_manager_role", manager, role);
    }

    /** UXP-21: "Continue at Liverpool, Sat 14 Sep 1965" on the newest save, else "Load" */
    private String continueText(SaveSummary save) {
        if (save == null || !save.isLoadable() || selected != newest()) {
            return t("load");
        }
        return continueLine(save, t("menu_no_club"));
    }

    /** UXP-25: "Continue at Liverpool, Sat 14 Sep 1965" for a save (the main menu's primary says the same) */
    public static String continueLine(SaveSummary save, String noClub) {
        String club = save.getClub() != null && !save.getClub().isEmpty() ? save.getClub() : noClub;
        return save.getGameDate() != null
                ? LanguageModLoader.format("uxp21_continue_at", club, GameFormat.weekdayDate(save.getGameDate()))
                : LanguageModLoader.format("uxp21_continue_club", club);
    }

    private SaveSummary current() {
        return selected >= 0 && selected < saves.size() ? saves.get(selected) : null;
    }

    private void loadSelected() {
        SaveSummary save = current();
        Stage stage = getStage();
        if (save == null || !save.isLoadable() || stage == null) {
            return;
        }
        // at once, no fade: the next screen (or a message why it did not load) replaces the list
        remove();
        loadAndStart((Futtoboru) game, stage, save);
    }

    /**
     * Delete... (U-06): asks first (the question replaces this dialog, one modal at a time), deletes on Delete, then
     * this dialog opens again with the list read anew and the selection where the save was. Cancel just brings the
     * list back.
     */
    private void confirmDelete() {

        final SaveSummary save = current();
        final Stage stage = getStage();
        if (save == null || stage == null) {
            return;
        }
        ((Futtoboru) game).awaitAutosave(); // the autosave row's file is not deleted mid-write
        final int at = selected;
        // keeps the skin alive while the question replaces this dialog (it gives its own back on removal)
        final ShellSkin hold = ShellSkin.acquire();
        VisDialog question = UiDialogs.confirm(stage,
                t("delete_save"),
                t("delete_save_text") + "\n\n" + save.getName(),
                new String[] { t("delete"), t("cancel") },
                new Boolean[] { Boolean.TRUE, Boolean.FALSE },
                Boolean.FALSE, // Esc = Cancel: the list comes back
                confirmed -> {
                    try {
                        if (Boolean.TRUE.equals(confirmed)) {
                            if (!SaveSlots.delete(save)) {
                                UiDialogs.info(stage, t("delete_save"), t("delete_failed"));
                                return;
                            }
                            deletedAt = at;
                        }
                        show(stage);
                    } finally {
                        ShellSkin.release(hold);
                    }
                });
        hold.dialog(question);
        TextButton delete = ShellSkin.firstButton(question); // QOL2-U9: the destructive answer in the danger colour
        if (delete != null) {
            hold.danger(delete);
        }
    }

    private static ChangeListener changed(final Runnable action) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        };
    }

    /**
     * Loads a save and opens the game screen with it (Load of this dialog and the main menu's Continue, U-20b),
     * after the running autosave, if any, is on disk. A save that cannot be loaded says why in a message on
     * {@code stage}.
     *
     * @return true when the game was loaded and its screen opened
     */
    public static boolean loadAndStart(Futtoboru game, Stage stage, SaveSummary save) {
        if (LOADING.loading()) {
            return false; // PT1-13b: a second press while a save is loading
        }
        game.awaitAutosave();
        com.rndmodgames.futtoboru.screens.ErrorChoices.loadStarted(save.getFile()); // POL-12a: a crash now is during this load
        if (stage == null) {
            return startLoaded(game, null, SaveLoadSystem.loadGame(save.getFile()));
        }
        // LOAD-H1: the whole load (file read, parse, database rebuild, the game read and bound) on the worker; the
        // window meanwhile draws the loading view instead of the screen, which may read the database being rebuilt.
        // The game's screen is built on the render thread when the view polls the finished load.
        LoadPhase phase = new LoadPhase();
        game.holdScreen(new com.rndmodgames.futtoboru.screens.SaveLoadingView(phase, LOADING::poll));
        boolean started = loadOffThread(LOADING, save.getFile(), com.badlogic.gdx.utils.TimeUtils.millis(), phase,
                result -> {
                    game.releaseScreen();
                    startLoaded(game, stage, result);
                }, error -> {
                    game.releaseScreen();
                    com.rndmodgames.futtoboru.system.Log.error(com.rndmodgames.futtoboru.system.Log.SYSTEM_INIT,
                            "LoadGameDialog", "Error loading " + save.getFile(), error);
                    if (game.getSession().getGame() != null) {
                        com.rndmodgames.futtoboru.system.save.SaveCodec.rebind(game.getSession().getGame()); // FIX-CLUBREF
                    }
                    UiDialogs.info(stage, LanguageModLoader.getValue("load_game"), reason(LoadResult.Status.UNREADABLE));
                });
        if (!started) {
            game.releaseScreen();
        }
        return started;
    }

    /**
     * LOAD-H1: {@code file} read, parsed and built into a game on {@code loading}'s worker (the database rebuilt
     * there too, its steps reported through {@code phase}); {@code loaded} gets the result on the polling (render)
     * thread. The caller keeps every screen that reads the database from drawing until then
     * ({@link Futtoboru#holdScreen}). Before LOAD-H1 the rebuild ran whole on the render thread (PT1-13b) and froze
     * the window for seconds.
     */
    static boolean loadOffThread(SaveLoading<LoadResult> loading, File file, long nowMs, LoadPhase phase,
            java.util.function.Consumer<LoadResult> loaded, java.util.function.Consumer<Throwable> failed) {
        return loading.start(nowMs, () -> {
            SaveLoadSystem.PendingLoad pending = SaveLoadSystem.readSave(file);
            phase.building = true;
            return SaveLoadSystem.finishLoad(pending);
        }, loaded, failed);
    }

    /** PT1-13b: one save loads at a time (render thread). */
    private static final SaveLoading<LoadResult> LOADING = new SaveLoading<>();

    /**
     * LOAD-H1: how far a save load on the worker is, for the loading view: "Reading the save...", then the database
     * build's own steps and counts ("People: 12,400 of 31,000"), then "Building the world from the save...".
     */
    static final class LoadPhase implements com.rndmodgames.futtoboru.system.ProgressSource {
        static final String STEP_READ = "load_save_step_read";
        static final String STEP_BUILD = "load_save_step_build";

        /** the file is read and parsed: the worker builds the game now */
        volatile boolean building;
        /** the database build was seen running (render thread only) */
        private boolean sawBuild;

        @Override
        public float fraction() {
            if (!building) {
                return 0.05f;
            }
            com.rndmodgames.futtoboru.system.LoadProgress steps = com.rndmodgames.futtoboru.system.DatabaseLoader.buildProgress();
            if (steps != null) {
                sawBuild = true;
                return 0.1f + 0.8f * steps.fraction();
            }
            return sawBuild ? 0.95f : 0.1f;
        }

        @Override
        public String currentKey() {
            if (!building) {
                return STEP_READ;
            }
            com.rndmodgames.futtoboru.system.LoadProgress steps = com.rndmodgames.futtoboru.system.DatabaseLoader.buildProgress();
            String key = steps == null ? null : steps.currentKey();
            return key != null ? key : STEP_BUILD;
        }

        @Override
        public com.rndmodgames.futtoboru.system.LoadProgress.Count progressCount() {
            com.rndmodgames.futtoboru.system.LoadProgress steps = com.rndmodgames.futtoboru.system.DatabaseLoader.buildProgress();
            return building && steps != null ? steps.progressCount() : null;
        }
    }

    /** PT1-13b: true while a save is being read and decoded. */
    public static boolean isLoading() {
        return LOADING.loading();
    }

    private static boolean startLoaded(Futtoboru game, Stage stage, LoadResult result) {
        if (!result.isLoaded()) {
            // FIX-CLUBREF (D31): a save that fails after the database was rebuilt for it leaves the running game (if
            // any) on lookups that are not its own objects: bind them back to it
            if (result.getStatus() == LoadResult.Status.UNREADABLE && game.getSession().getGame() != null) {
                com.rndmodgames.futtoboru.system.save.SaveCodec.rebind(game.getSession().getGame());
            }
            if (stage != null) {
                UiDialogs.info(stage, LanguageModLoader.getValue("load_game"), SaveSlotRow.reason(result));
            }
            return false;
        }

        game.startLoadedGame(result.getGame());
        game.getSession().progress().markSaved(result.getGame());
        game.getSession().navigation().reset();

        // Redirect to Main Game Screen with Game Loaded
        game.changeScreen(Futtoboru.GAME_SCREEN);
        return true;
    }

    /** "v0.5.0 · save format 3" (the parts known) */
    private static String version(SaveSummary save) {
        if (save.getGameVersion() != null && save.getSaveVersion() != null) {
            return LanguageModLoader.format("load_version_value", save.getGameVersion(), save.getSaveVersion());
        }
        if (save.getSaveVersion() != null) {
            return LanguageModLoader.format("load_version_format", save.getSaveVersion());
        }
        return null;
    }

    private static String join(String a, String b) {
        StringBuilder sb = new StringBuilder();
        for (String part : new String[] { a, b }) {
            if (part != null && !part.isEmpty()) {
                sb.append(sb.length() > 0 ? " · " : "").append(part);
            }
        }
        return sb.toString();
    }

    private static String badgeKey(SaveList.Badge badge) {
        switch (badge) {
        case AUTO:
            return "load_badge_auto";
        case OLDER:
            return "load_badge_older";
        case NEWER:
            return "load_badge_newer";
        case CHOSEN_SEED:
            return "load_badge_seed";
        default:
            return "load_badge_damaged";
        }
    }

    private static String reason(LoadResult.Status status) {
        return SaveSlotRow.reason(status);
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }
}
