package com.rndmodgames.futtoboru.dialogs;

import com.rndmodgames.futtoboru.ui.SaveProgressOverlay;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.SaveLoadSystem;
import com.rndmodgames.futtoboru.system.save.SaveJob;
import com.rndmodgames.futtoboru.system.save.SaveSlots;
import com.rndmodgames.futtoboru.system.save.SaveSlotsData;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.system.Log;

/**
 * Save Game Dialog v3 (P2-5, U-06; U-20c: the window frame of the load window)
 *
 * A name for the save slot: a new save, or an existing one picked from the list to overwrite it.
 *
 * @author Geomancer86
 */
public class SaveGameDialog extends VisDialog {

    private final SaveGame saveGame;

    private final VisTable body = new VisTable();

    /** the skin while the dialog is on a stage (acquired on show, given back when it is removed) */
    private ShellSkin skin;

    // made again on every show, in the skin of the theme in use
    private VisTextField nameField;
    private VisTable savesTable;
    private VisTextButton saveGameButton;

    /** Why the typed name was refused (an empty name, U-06); empty otherwise. */
    private Label problemLabel;
    private final VisTextButton continueGameButton;

    /** Run once after the next successful save (U-04d "save first, then quit"); cleared on every show. */
    private Runnable onSaved;

    /** RF-01: which game was last saved, kept by the session */
    private final com.rndmodgames.futtoboru.menu.UnsavedProgress progress;

    public SaveGameDialog(com.rndmodgames.futtoboru.game.GameSession session, VisTextButton continueGameButton) {

        super(LanguageModLoader.getValue("save_game"));

        this.saveGame = session.getGame();
        this.progress = session.progress();
        this.continueGameButton = continueGameButton;

        getContentTable().add(body).grow();

        // Esc = Cancel (U-12), also while typing the name
        UiDialogs.closeOnEscape(this, this::hide);
    }

    /** The list of saves and the suggested name are read again every time the dialog opens. */
    @Override
    public VisDialog show(Stage stage) {
        return showThen(stage, null);
    }

    /** Shows the dialog; {@code afterSave} runs once if the player saves (not on Cancel). */
    public VisDialog showThen(Stage stage, Runnable afterSave) {
        onSaved = afterSave;
        if (skin == null) {
            skin = ShellSkin.acquire();
        } else if (!ShellSkin.isCurrent(skin)) {
            ShellSkin old = skin;
            skin = ShellSkin.acquire();
            ShellSkin.release(old);
        }
        build();
        refresh();
        UiDialogs.track(this);
        super.show(stage);
        skin.dialog(this);
        stage.setKeyboardFocus(nameField);
        nameField.selectAll();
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

    private void build() {

        body.clearChildren();

        nameField = new VisTextField();
        nameField.setTextFieldListener((field, c) -> updateSaveButton());
        savesTable = new VisTable();
        savesTable.top();
        savesTable.defaults().growX().padBottom(UiTheme.space("xxs"));
        saveGameButton = skin.primary(new VisTextButton(t("save_game")));
        problemLabel = new WrapLabel("", skin.smallDangerStyle);
        VisTextButton cancelButton = new VisTextButton(t("cancel"));

        saveGameButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (saveGame != null) {
                    attemptSave();
                }
            }
        });
        cancelButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                hide();
            }
        });

        VisScrollPane scrollPane = new VisScrollPane(savesTable);
        scrollPane.setStyle(skin.scrollBareStyle);
        scrollPane.setOverscroll(false, false);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setFadeScrollBars(false);

        float width = UiTheme.size("save.w");
        VisTable nameRow = new VisTable();
        nameRow.add(new WrapLabel(t("save_name"), skin.textStyle)).padRight(UiTheme.space("sm"));
        nameRow.add(nameField).growX();

        body.add(nameRow).width(width).row();
        body.add(problemLabel).left().padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("xs")).row();
        body.add(skin.divider()).growX().height(skin.hairline).row();
        body.add(scrollPane).width(width).height(UiTheme.size("save.list.h")).padTop(UiTheme.space("xs")).row();
        body.add(skin.divider()).growX().height(skin.hairline).row();

        VisTable footer = new VisTable();
        footer.add().expandX();
        footer.add(cancelButton).padRight(UiTheme.space("sm"));
        footer.add(saveGameButton);
        body.add(footer).growX().padTop(UiTheme.space("md"));

        skin.shell(body);
    }

    /**
     * The Save button (U-06): an empty name is refused with a message; an existing save's name asks "Overwrite?"
     * first (the question replaces this dialog; Cancel brings it back with the typed name); a new name is written.
     */
    private void attemptSave() {
        final Stage stage = getStage();
        final String name = nameField.getText();
        final Runnable after = onSaved;

        switch (SaveSlots.check(name)) {
        case EMPTY:
            problemLabel.setText(t("save_name_empty"));
            return;
        case OVERWRITE:
            // keeps the skin alive while the question replaces this dialog
            final ShellSkin hold = ShellSkin.acquire();
            VisDialog question = UiDialogs.confirm(stage,
                    t("overwrite_save"),
                    t("overwrite_save_text") + "\n\n" + name.trim(),
                    new String[] { t("overwrite"), t("cancel") },
                    new Boolean[] { Boolean.TRUE, Boolean.FALSE },
                    Boolean.FALSE, // Esc = Cancel: back to the save dialog with the typed name
                    confirmed -> {
                        try {
                            if (Boolean.TRUE.equals(confirmed)) {
                                write(stage, name, after);
                            } else {
                                reopen(stage, name, after);
                            }
                        } finally {
                            ShellSkin.release(hold);
                        }
                    });
            hold.dialog(question);
            return;
        default:
            write(stage, name, after);
        }
    }

    /**
     * Writes the save on the save worker (FIX-SAVE-HANG-a) behind the progress overlay, the world frozen meanwhile; on
     * success runs {@code after}, on failure tells the player (the slot's previous save is left as it was).
     */
    private void write(Stage stage, String name, Runnable after) {
        if (SaveJob.worldFrozen()) {
            return; // a save is already being written
        }
        SaveJob job;
        try {
            job = SaveLoadSystem.startSave(saveGame, name);
        } catch (RuntimeException e) {
            failed(stage, name, e);
            return;
        }
        onSaved = null;
        if (hasParent()) {
            remove(); // at once, no fade: the overlay replaces the dialog
        }
        SaveProgressOverlay.show(stage, job, done -> {
            if (done.error() != null) {
                failed(stage, name, done.error());
                return;
            }
            progress.markSaved(saveGame);
            // Enable the Continue Game Button
            if (continueGameButton != null) {
                continueGameButton.setDisabled(false);
            }
            if (after != null) {
                after.run();
            }
        });
    }

    private static void failed(Stage stage, String name, Throwable e) {
        Log.error(Log.SYSTEM_INIT, "SaveGameDialog", "save failed: " + name, e);
        if (stage != null) {
            UiDialogs.info(stage, t("save_game"), t("save_failed"));
        }
    }

    /** Shows the dialog again after a cancelled overwrite, with the name the player typed. */
    private void reopen(Stage stage, String name, Runnable after) {
        if (stage == null) {
            return;
        }
        showThen(stage, after);
        nameField.setText(name);
        updateSaveButton();
    }

    private void refresh() {
        problemLabel.setText("");
        nameField.setText(saveGame != null && saveGame.getSaveName() != null ? saveGame.getSaveName() : defaultName());

        savesTable.clearChildren();
        // F-22: only the loadable slots, never the autosave; club · date · position · saved time on each row
        List<SaveSlotsData.Slot> slots = SaveSlotsData.overwritable();
        if (slots.isEmpty()) {
            savesTable.add(new WrapLabel(t("no_saves"), skin.dimStyle)).pad(UiTheme.space("md")).row();
        }
        for (SaveSlotsData.Slot slot : slots) {
            final String name = slot.summary().getName();
            Button pick = new Button(skin.rowStyle);
            pick.setProgrammaticChangeEvents(false);
            Label title = new WrapLabel(name, skin.textStyle);
            title.setEllipsis(true);
            pick.add(title).left().growX().minWidth(UiTheme.space("none")).row();
            Label line = new WrapLabel(SaveSlotRow.join(SaveSlotRow.compact(slot), SaveSlotRow.savedLine(slot.summary())),
                    skin.smallDimStyle);
            line.setEllipsis(true);
            pick.add(line).left().growX().minWidth(UiTheme.space("none"));
            pick.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    nameField.setText(name);
                    updateSaveButton();
                }
            });
            savesTable.add(pick).row();
        }
        updateSaveButton();
    }

    /** "Save Game" for a new slot, "Overwrite" when that slot's file exists. */
    private void updateSaveButton() {
        SaveSlots.NameCheck check = SaveSlots.check(nameField.getText());
        if (check != SaveSlots.NameCheck.EMPTY) {
            problemLabel.setText("");
        }
        boolean exists = check == SaveSlots.NameCheck.OVERWRITE;
        saveGameButton.setText(exists ? t("overwrite") : t("save_game"));
    }

    /** @return the manager's name and the in-game date, e.g. "Test Manager 1888-05-30" */
    private String defaultName() {
        return defaultNameFor(saveGame);
    }

    /** POL-13: the same name for the quick save */
    public static String defaultNameFor(SaveGame saveGame) {
        StringBuilder sb = new StringBuilder();
        if (saveGame != null && saveGame.getOwner() != null) {
            if (saveGame.getOwner().getName() != null) {
                sb.append(saveGame.getOwner().getName()).append(' ');
            }
            if (saveGame.getOwner().getLastname() != null) {
                sb.append(saveGame.getOwner().getLastname()).append(' ');
            }
        }
        if (saveGame != null && saveGame.getGameDate() != null) {
            sb.append(saveGame.getGameDate().toLocalDate());
        }
        String name = sb.toString().trim();
        return name.isEmpty() ? "save" : name;
    }

    private static String t(String key) {
        return LanguageModLoader.getValue(key);
    }
}
