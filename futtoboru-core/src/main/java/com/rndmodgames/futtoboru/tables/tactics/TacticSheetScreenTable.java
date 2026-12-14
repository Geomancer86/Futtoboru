package com.rndmodgames.futtoboru.tables.tactics;

import java.io.File;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.Tactic;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Setting;
import com.rndmodgames.futtoboru.engine.tactics.TacticCatalogue.Step;
import com.rndmodgames.futtoboru.engine.tactics.TacticContext;
import com.rndmodgames.futtoboru.engine.tactics.MeasuredWhy;
import com.rndmodgames.futtoboru.engine.tactics.OffsideTrapNote;
import com.rndmodgames.futtoboru.engine.tactics.TacticEra;
import com.rndmodgames.futtoboru.engine.tactics.TacticWords;
import com.rndmodgames.futtoboru.engine.tactics.TacticFiles;
import com.rndmodgames.futtoboru.engine.tactics.TacticLibrary;
import com.rndmodgames.futtoboru.engine.tactics.TacticPresets;
import com.rndmodgames.futtoboru.engine.tactics.TacticSheetView;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.squad.TacticLedgerView;
import com.rndmodgames.futtoboru.ui.SideBySide;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapRow;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC-04 / TAC-09 (Tactics Core §5, §10): the tactic sheet. On the left the catalogue's groups, each setting a row of
 * notched steps (2-4 named buttons, no sliders; a step the season's laws do not allow is greyed with the reason); on
 * the right the familiarity (TAC-06's slot), Fit and Complexity in words and stars, the captain's comment, what the
 * step under the mouse does and what beats it, and the place notes on a small pitch of the eleven places. Above, the
 * club's library: choose, put in force, New / Save / Save as / Rename / Delete, the sourced presets, and the
 * {@code *.tactic.json} files (export, and import from the tactics folder with the catalogue and era checks).
 *
 * <p>The sheet edits a copy of the chosen library tactic; Save writes it back (and onto the standing team sheet when it
 * is the one in force). Reached from the team sheet's tactics card and the match hub's orders card.
 */
public class TacticSheetScreenTable extends VisTable {

    private static final String TAG = "TacticSheet";

    /** Actor names for the headless tests. */
    public static final String NAME = "tac-sheet", TRAP = "tac-trap", STEP = "tac-step-", LIBRARY = "tac-library",
            FAMILIARITY = "tac-familiarity", FIT = "tac-fit", COMPLEXITY = "tac-complexity", CAPTAIN = "tac-captain",
            PLACE = "tac-place-", NOTE_LINE = "tac-note-", DETAIL = "tac-detail", DETAIL_MEASURED = "tac-detail-measured", STATUS = "tac-status",
            NAME_FIELD = "tac-name", SAVE = "tac-save", SAVE_AS = "tac-save-as", NEW = "tac-new", DELETE = "tac-delete",
            RENAME = "tac-rename", SET_ACTIVE = "tac-set-active", PRESETS = "tac-presets", PRESET_LOAD = "tac-preset-load",
            EXPORT = "tac-export", IMPORT_LIST = "tac-import-list", IMPORT = "tac-import", SETTINGS = "tac-settings",
            SIDE = "tac-side", BAR = "tac-bar", LEDGER = "tac-ledger";

    private final Futtoboru game;
    private final TacticCatalogue catalogue = TacticCatalogue.loadDefault();
    private final TacticPresets presets = TacticPresets.loadDefault();

    private SaveGame save;
    private Club club;
    private MainMenuManager menu;
    private File filesDir;

    /** the library tactic being edited, and the working copy */
    private String selectedId;
    private Tactic editing;
    private boolean dirty;
    /** the setting whose step the detail panel shows when the mouse is elsewhere */
    private String focusSetting = Tactic.PASSING;
    /** one line under the sheet: what the last action did */
    private String status = "";

    private final VisLabel detailTitle = new WrapLabel("");
    private final VisLabel detailDoes = new WrapLabel("");
    private final VisLabel detailCounter = new WrapLabel("");
    private final VisLabel detailSource = new WrapLabel("");
    private final VisLabel detailMeasured = new WrapLabel(""); // TAC-WHY

    public TacticSheetScreenTable(Futtoboru game) {
        super(true);
        this.game = game;
        setName(NAME);
        // FIX-SPILL: the title wraps too ("Passing game: Dribbling and backing up" is wider than the side column)
        for (VisLabel l : new VisLabel[] { detailTitle, detailDoes, detailCounter, detailMeasured, detailSource }) {
            l.setWrap(true);
        }
        detailTitle.setColor(UiTheme.color("text.heading"));
        detailCounter.setColor(UiTheme.color("state.warning"));
        detailSource.setColor(UiTheme.color("text.muted"));
        detailMeasured.setName(DETAIL_MEASURED);
        detailMeasured.setColor(UiTheme.color("text.secondary"));
    }

    public void setMenuManager(MainMenuManager menu) {
        this.menu = menu;
    }

    public void setCurrentClub(Club club) {
        if (club != this.club) {
            selectedId = null;
            editing = null;
            dirty = false;
            status = "";
        }
        this.club = club;
    }

    /** Tests: the folder the tactic files are read from and written to (null: the game folder's {@code tactics}). */
    public void setFilesDir(File dir) {
        this.filesDir = dir;
    }

    /** Shows the sheet for {@code club} of {@code save} (tests call it directly). */
    public void show(SaveGame save, Club club, MainMenuManager menu) {
        this.save = save;
        this.menu = menu;
        setCurrentClub(club);
        rebuild();
    }

    public void updateDynamicComponents() {
        if (game != null && game.getSession() != null) {
            save = game.getSession().getGame();
        }
        rebuild();
    }

    // --------------------------------------------------------------------------------------------- the state

    private LocalDateTime today() {
        return save != null ? save.getGameDate() : null;
    }

    private int season() {
        return TacticContext.seasonOf(today());
    }

    /** TAC65-11: the club's country data id (the era gates and the book's words), null when unknown */
    private String country() {
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /** TAC65-11: true when the book reads in the modern words (from the modern sheet, 1958 placeholder) */
    private boolean modern() {
        return TacticWords.modern(season(), country());
    }

    private File dir() {
        return filesDir != null ? filesDir : TacticFiles.folder();
    }

    /** the working copy, made from the library (the one in force first time) */
    Tactic editing() {
        if (club == null) {
            return null;
        }
        if (TeamSheets.isManaged(club, save)) {
            TacticLibrary.reconcile(club, TeamSheets.standing(club), today());
        } else {
            TacticLibrary.ensure(club, today());
        }
        Tactic chosen = TacticLibrary.find(club, selectedId);
        if (chosen == null) {
            chosen = TacticLibrary.active(club);
            selectedId = chosen.getId();
            editing = null;
            dirty = false;
        }
        if (editing == null || !selectedId.equals(editing.getId())) {
            editing = chosen.copy();
            dirty = false;
        }
        return editing;
    }

    private static String nameOf(Tactic t) {
        return t.getName() != null ? t.getName() : LanguageModLoader.getValue("tac_default_name");
    }

    private TeamSheet sheet() {
        return club == null ? null : TeamSheets.isManaged(club, save) ? TeamSheets.standing(club) : club.getTeamSheet();
    }

    private void select(String id) {
        selectedId = id;
        editing = null;
        rebuild();
    }

    // -------------------------------------------------------------------------------------------- the screen

    private com.rndmodgames.futtoboru.ui.TacticBoardPanel boardPanel;
    private TacticBoardEdit boardEdit;

    /** TB-02: the rules side of the board (one per club and game, so its undo outlives a rebuild) */
    private TacticBoardEdit boardEdit() {
        if (boardEdit == null || !boardEdit.isFor(club, save)) {
            boardEdit = new TacticBoardEdit(club, this::sheet, this::editing, save,
                    TeamSheets.isManaged(club, save)).withRandom(game == null ? null : game.random());
        }
        return boardEdit;
    }

    private void rebuild() {
        TacticEmptyState.Reason none = TacticEmptyState.reasonFor(save, club);
        if (none != null) { // TACUI-BLANK: nothing to edit says why, with a way out
            clearChildren();
            top().left();
            add(TacticEmptyState.card(none, menu)).left().colspan(2).growX().row();
            return;
        }
        try {
            rebuildSheet();
        } catch (RuntimeException e) { // TACUI-BLANK: a half-built sheet is worse than a line saying so
            Log.error(Log.UI_MENU, TAG, "tactic sheet could not be built: " + e);
            clearChildren();
            top().left();
            add(TacticEmptyState.card(TacticEmptyState.Reason.UNREADABLE, menu)).left().colspan(2).growX().row();
        }
    }

    private void rebuildSheet() {
        // TB-10 (D31): read before clearChildren takes the board off the stage (after it, focus was always lost)
        boolean boardHadFocus = boardPanel != null && getStage() != null
                && getStage().getKeyboardFocus() == boardPanel;
        clearChildren();
        top().left();
        Tactic t = editing();
        VisLabel title = new WrapLabel(LanguageModLoader.format("tac_sheet_title", nameOf(t))
                + (dirty ? " " + LanguageModLoader.getValue("tac_sheet_unsaved") : ""));
        title.setColor(UiTheme.color("text.heading"));
        add(title).left().colspan(2).row();
        // UXP-10: the one obvious action (save a changed board, else pick the side for the next match), with its why
        add(TacticActionCard.of(save, club, menu, dirty, this::save, boardEdit().opposition())).left().colspan(2).growX()
                .padBottom(UiTheme.space("xs")).row();
        add(libraryBar(t)).left().colspan(2).row();
        if (modern() && save != null) { // TAC66-30: "Play like..." the famous sides of the date and country
            add(playLike(t)).left().colspan(2).growX().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        }
        // TB-01 (D90): the eleven on a pitch in the shape being edited (read-only), above the controls
        add(CompetitionUi.dim(LanguageModLoader.getValue("tac_board_title"))).left().colspan(2).row();
        // TB-05: the gauges and the captain's comment right above the pitch, rebuilt after every board move
        add(new TacticGaugesBar(save, club, sheet(), t, catalogue)).left().colspan(2).growX()
                .padBottom(UiTheme.space("xxs")).row();
        // TB-02: the board is editable: drag or keyboard moves write the standing team sheet
        com.rndmodgames.futtoboru.ui.TacticBoardPanel old = boardPanel;
        boolean hadFocus = boardHadFocus;
        boardPanel = new com.rndmodgames.futtoboru.ui.TacticBoardPanel(boardEdit(), () -> {
            dirty = !editing.equals(TacticLibrary.find(club, selectedId)); // REV65-11: a disc moved is an edit
            rebuild();
        });
        boardPanel.setSaveAction(this::save); // TB-R3: Save on the inspector card too
        // TB-06: the instructions strip under the pitch, through the same choose path as the settings column
        boardPanel.setStrip(new TacticInstructionsStrip(catalogue, t, save, season(), country(), modern(),
                UiTheme.size("tactics.board.w"), this::choose));
        if (old != null) {
            boardPanel.adopt(old);
        }
        add(boardPanel).left().colspan(2).padBottom(UiTheme.space("xs")).row();
        if (hadFocus && getStage() != null) {
            getStage().setKeyboardFocus(boardPanel);
        }
        // TB-12: how the shape in force and the passing game have gone this season, under the board
        VisTable results = new TacticResultsPanel(save, club, sheet(), t, season());
        results.setBackground(CompetitionUi.card());
        results.pad(UiTheme.space("xs"));
        add(results).left().colspan(2).growX().padBottom(UiTheme.space("xs")).row();
        // FIX-SPILL: the side column goes under the settings when the panel is too narrow for both (960x540)
        add(new SideBySide(settings(t), side(t), UiTheme.space("sm"), 0f, false)).top().left().colspan(2);
        row();
        if (modern()) { // TAC66-13: the named takers and the named man-marker of the standing sheet
            VisTable takers = new SetPieceTakersPanel(club, this::sheet, save, today(), this::rebuild);
            takers.setBackground(CompetitionUi.card());
            takers.pad(UiTheme.space("xs"));
            add(takers).left().colspan(2).padTop(UiTheme.space("xs")).row();
        }
        // TAC-05: the captain's book (the standing sheet's: written at once, not part of the tactic being edited)
        VisTable book = new CaptainsBookPanel(club, this::sheet, today(), this::rebuild);
        book.setBackground(CompetitionUi.card());
        book.pad(UiTheme.space("xs"));
        add(book).left().colspan(2).padTop(UiTheme.space("xs")).row();
        // GP-05a: results per shape and book, and since the last change
        VisTable records = new ShapeRecordsPanel(save, club, sheet());
        records.setBackground(CompetitionUi.card());
        records.pad(UiTheme.space("xs"));
        add(records).left().colspan(2).padTop(UiTheme.space("xs")).row();
        VisLabel line = new WrapLabel(status);
        line.setName(STATUS);
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        add(line).left().colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
    }

    /** a library tactic in the choice box */
    private record Choice(String id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /** a preset in its choice box */
    private record PresetChoice(TacticPresets.Preset preset, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    /** a file in the import box */
    private record FileChoice(File file, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private VisTable libraryBar(Tactic t) {
        VisTable bar = new VisTable(true);
        bar.setName(BAR);
        // row 1: choose, put in force, new, save, save as, delete
        VisTable one = new VisTable(true);
        one.add(CompetitionUi.dim(LanguageModLoader.getValue("tac_sheet_library"))).left();
        Array<Choice> items = new Array<>();
        Choice selected = null;
        for (Tactic lib : club.getTactics()) {
            boolean active = lib.getId().equals(club.getActiveTacticId());
            Choice c = new Choice(lib.getId(), nameOf(lib)
                    + (active ? " " + LanguageModLoader.getValue("tac_sheet_in_force") : ""));
            items.add(c);
            if (lib.getId().equals(selectedId)) {
                selected = c;
            }
        }
        VisSelectBox<Choice> library = new VisSelectBox<>();
        library.setName(LIBRARY);
        library.setItems(items);
        if (selected != null) {
            library.setSelected(selected);
        }
        library.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (dirty) {
                    status = LanguageModLoader.getValue("tac_sheet_dropped");
                }
                select(library.getSelected().id());
            }
        });
        one.add(library).width(UiTheme.size("col.wide"));
        boolean inForce = selectedId.equals(club.getActiveTacticId());
        VisTextButton setActive = button(SET_ACTIVE, "tac_sheet_set_active", inForce && !dirty
                ? "tip_tac_sheet_already_in_force" : "tip_tac_sheet_set_active", this::setActive);
        setActive.setDisabled(inForce && !dirty);
        one.add(setActive);
        one.add(button(NEW, "tac_sheet_new", "tip_tac_sheet_new", this::newTactic));
        VisTextButton saveButton = button(SAVE, "tac_sheet_save", dirty ? "tip_tac_sheet_save"
                : "tip_tac_sheet_nothing_to_save", this::save);
        saveButton.setDisabled(!dirty);
        one.add(saveButton);
        one.add(button(SAVE_AS, "tac_sheet_save_as", "tip_tac_sheet_save_as", this::saveAs));
        boolean last = club.getTactics().size() <= 1;
        VisTextButton delete = button(DELETE, "tac_sheet_delete", last ? "tip_tac_sheet_delete_last"
                : "tip_tac_sheet_delete", this::delete);
        delete.setDisabled(last);
        one.add(delete);
        bar.add(UiFit.fit(one)).left().row(); // FIX-SPILL: the choice box gives way at 960x540

        // row 2: name and rename; presets; files
        VisTable two = new VisTable(true);
        VisTextField name = new VisTextField(nameOf(t));
        name.setName(NAME_FIELD);
        two.add(name).width(UiTheme.size("col.label"));
        two.add(button(RENAME, "tac_sheet_rename", "tip_tac_sheet_rename", () -> rename(name.getText())));
        Array<PresetChoice> presetItems = new Array<>();
        for (TacticPresets.Preset p : presets.presets()) {
            presetItems.add(new PresetChoice(p, LanguageModLoader.getValue(p.nameKey())));
        }
        VisSelectBox<PresetChoice> presetBox = new VisSelectBox<>();
        presetBox.setName(PRESETS);
        presetBox.setItems(presetItems);
        presetBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                PresetChoice c = presetBox.getSelected();
                status = c == null ? "" : LanguageModLoader.getValue(c.preset().descKey());
                rebuild();
            }
        });
        two.add(presetBox).width(UiTheme.size("col.wide"));
        VisTextButton loadPreset = button(PRESET_LOAD, "tac_sheet_preset_load", "tip_tac_sheet_preset_load",
                () -> loadPreset(presetBox.getSelected()));
        two.add(loadPreset);
        bar.add(UiFit.fit(two)).left().row();

        // row 3: files
        VisTable three = new VisTable(true);
        three.add(button(EXPORT, "tac_sheet_export", "tip_tac_sheet_export", this::export));
        Array<FileChoice> files = new Array<>();
        for (File f : TacticFiles.list(dir())) {
            String n = f.getName();
            files.add(new FileChoice(f, n.substring(0, n.length() - TacticFiles.EXTENSION.length())));
        }
        VisSelectBox<FileChoice> fileBox = new VisSelectBox<>();
        fileBox.setName(IMPORT_LIST);
        fileBox.setItems(files);
        VisTextButton importButton = button(IMPORT, "tac_sheet_import", files.isEmpty() ? null
                : "tip_tac_sheet_import", () -> importFile(fileBox.getSelected()));
        if (files.isEmpty()) {
            fileBox.setDisabled(true);
            importButton.setDisabled(true);
            UiTooltips.tipText(importButton,
                    LanguageModLoader.format("tip_tac_sheet_import_none", dir().getPath()));
        }
        three.add(fileBox).width(UiTheme.size("col.wide"));
        three.add(importButton);
        three.add(button(LEDGER, "ledger_open", "tip_ledger_open", this::openLedger));
        bar.add(UiFit.fit(three)).left();
        return bar;
    }

    /** TAC66-30: the id of the "Play like..." entry shown */
    private String likeId;

    private VisTable playLike(Tactic t) {
        String country = country();
        boolean national = club != null && com.rndmodgames.futtoboru.engine.internationals.NationalStandIn
                .isStandIn(club.getId()); // NAT-IDENT: the national desk offers the national sides
        java.util.List<com.rndmodgames.futtoboru.engine.tactics.PlayLike.Entry> entries =
                com.rndmodgames.futtoboru.engine.tactics.PlayLike.entries(
                        com.rndmodgames.futtoboru.engine.tactics.AiLeanings.loadDefault(), today().toLocalDate(),
                        country, id -> {
                            if (national) {
                                for (com.rndmodgames.futtoboru.system.data.NationalData.Side s
                                        : com.rndmodgames.futtoboru.engine.internationals.CallUps.national().sides()) {
                                    if (s.id().equals(id)) {
                                        return new com.rndmodgames.futtoboru.engine.tactics.PlayLike.ClubInfo(
                                                com.rndmodgames.futtoboru.engine.internationals.CallUps
                                                        .countryName(s.country()), s.country());
                                    }
                                }
                                return null;
                            }
                            for (Club c : save.getAllClubs()) {
                                if (c != null && id.equals(c.getDataId())) {
                                    return new com.rndmodgames.futtoboru.engine.tactics.PlayLike.ClubInfo(c.getName(),
                                            c.getCountry() == null ? null : c.getCountry().getDataId());
                                }
                            }
                            return null;
                        }, national);
        return new PlayLikePanel(club, sheet(), t, catalogue, entries, likeId, season(), country, picked -> {
            likeId = picked;
            rebuild();
        }, this::playLike);
    }

    /** TAC66-30: puts a famous side's shape, instructions and roles on the tactic being edited (still editable) */
    void playLike(com.rndmodgames.futtoboru.engine.tactics.PlayLike.Entry entry) {
        Tactic t = editing();
        com.rndmodgames.futtoboru.engine.tactics.PlayLike.Applied done = com.rndmodgames.futtoboru.engine.tactics.PlayLike
                .apply(t, entry.identity(), sheet(), com.rndmodgames.futtoboru.engine.team.TeamSheets.squadById(club),
                        season(), country(), catalogue);
        dirty = !t.equals(TacticLibrary.find(club, selectedId));
        status = LanguageModLoader.format("tac_like_applied", PlayLikePanel.label(entry),
                String.valueOf(done.steps() + (done.shape() ? 1 : 0)), String.valueOf(done.roleSlots().size()));
        rebuild();
    }

    private VisTextButton button(String name, String labelKey, String tipKey, Runnable action) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(labelKey));
        b.setName(name);
        UiTooltips.tip(b, tipKey);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!b.isDisabled()) {
                    action.run();
                }
            }
        });
        return b;
    }

    // ----------------------------------------------------------------------------------- the settings column

    private VisTable settings(Tactic t) {
        if (modern()) { // TAC66-13: the modern sheet's instruction groups are drop-downs with a why line
            VisTable modernCol = new VisTable(true);
            modernCol.setName(SETTINGS);
            modernCol.add(new ModernInstructionsPanel(catalogue, t, save, season(), country(), this::choose,
                    this::refused)).left();
            return UiFit.fit(modernCol);
        }
        VisTable col = new VisTable(true);
        col.setName(SETTINGS);
        int season = season();
        boolean modern = modern();
        boolean anachronism = TacticEra.anachronism(save);
        float maxRow = UiTheme.size("tactics.notches.w");
        for (TacticCatalogue.Group g : catalogue.groups()) {
            VisLabel head = new WrapLabel(TacticWords.text(g.labelKey(), modern));
            head.setColor(UiTheme.color("text.heading"));
            col.add(head).left().colspan(2).padTop(UiTheme.space("xs")).row();
            for (Setting s : catalogue.settings()) {
                if (!s.group().equals(g.id())) {
                    continue;
                }
                String held = t.getStep(s.id());
                if (!TacticWords.shown(s, season, anachronism, held != null && !held.equals(s.defaultId()))) {
                    continue; // TAC65-11: the full-backs' setting from 1958
                }
                VisLabel label = new WrapLabel(TacticWords.text(s.labelKey(), modern));
                label.setWrap(true);
                col.add(label).left().top().width(UiTheme.size("tactics.label.w"));
                col.add(notches(t, s, season, maxRow)).left().row();
                OffsideTrapNote.Note trap = OffsideTrapNote.of(s, t.getShape(), season, country(), anachronism);
                if (trap != null) { // TACUI-TRAP: the trap named, with what it wins and risks, or why it is not offered
                    VisLabel line = new WrapLabel(OffsideTrapNote.line(trap));
                    line.setName(TRAP);
                    line.setWrap(true);
                    line.setColor(UiTheme.color(trap.offered() ? "text.secondary" : "text.muted"));
                    col.add(line).left().colspan(2).width(UiTheme.size("tactics.label.w") + maxRow)
                            .minWidth(WrapLabel.narrowest()).row();
                }
            }
        }
        return UiFit.fit(col); // FIX-SPILL: the wrapped labels' column narrows at 960x540
    }

    /** a setting's steps as toggle buttons, wrapped into rows no wider than {@code maxRow} */
    private VisTable notches(Tactic t, Setting s, int season, float maxRow) {
        VisTable rows = new VisTable();
        WrapRow row = new WrapRow(UiTheme.space("xs"), UiTheme.space("xxs")); // REV65-12: wraps at its width at layout
        Step current = TacticSheetView.stepOf(t, s, catalogue);
        boolean modern = modern();
        String country = country();
        boolean anachronism = TacticEra.anachronism(save);
        for (Step step : s.steps()) {
            // TAC65-11: a step of the other era's book is not shown (no greyed catenaccio in 1888)
            if (!TacticWords.shown(step, modern, country, anachronism, step == current)) {
                continue;
            }
            // TAC-13: the era's verdict; an anachronism (the world option) is playable and labelled
            TacticEra.Check era = TacticEra.checkStep(s, step.id(), step, season, country, anachronism);
            String label = TacticWords.text(step.labelKey(), modern);
            if (era.anachronism()) {
                label = LanguageModLoader.format("tac_sheet_anachronism_step", label,
                        LanguageModLoader.getValue("tac_anachronism_tag"));
            }
            VisTextButton b = new VisTextButton(label, UiTheme.style("button.toggle"));
            b.setName(STEP + s.id() + "-" + step.id());
            b.setChecked(step == current);
            if (!era.allowed()) {
                b.setDisabled(true);
                UiTooltips.tipText(b, era.reasonText());
            } else {
                UiTooltips.tipText(b, LanguageModLoader.format("tip_tac_step", TacticWords.text(step.doesKey(),
                        modern), TacticWords.text(step.counterKey(), modern)) + "\n"
                        + MeasuredWhy.loadDefault().line(s.id(), step.id()));
            }
            b.addListener(new ClickListener() {
                @Override
                public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                    showDetail(step);
                }

                @Override
                public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                    showDetail(TacticSheetView.stepOf(editing, catalogue.setting(focusSetting), catalogue));
                }
            });
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    choose(step);
                }
            });
            row.addActor(b);
        }
        rows.add(row).left().maxWidth(maxRow);
        return rows;
    }

    /** TAC66-13: a step the laws of the season do not allow was picked: say why, play on as before */
    void refused(String reason) {
        status = reason;
        rebuild();
    }

    /** chooses a step on the working copy (the shape moves no one here: the sheet takes it on Save) */
    void choose(Step step) {
        TacticSheetView.choose(editing, step, catalogue);
        focusSetting = step.setting();
        dirty = !editing.equals(TacticLibrary.find(club, selectedId));
        status = "";
        rebuild();
    }

    private void showDetail(Step step) {
        if (step == null) {
            return;
        }
        boolean modern = modern();
        detailTitle.setText(TacticWords.text(catalogue.setting(step.setting()).labelKey(), modern) + ": "
                + TacticWords.text(step.labelKey(), modern));
        detailDoes.setText(TacticWords.text(step.doesKey(), modern));
        detailCounter.setText(LanguageModLoader.format("tac_sheet_beaten_by",
                TacticWords.text(step.counterKey(), modern)));
        detailMeasured.setText(MeasuredWhy.loadDefault().line(step.setting(), step.id()));
        detailSource.setText(step.source() != null ? LanguageModLoader.format("tac_sheet_source", step.source().tag(),
                step.source().ref()) : "");
    }

    // --------------------------------------------------------------------------------------- the side column

    private VisTable side(Tactic t) {
        VisTable col = new VisTable(true);
        col.setName(SIDE);
        float w = UiTheme.size("tactics.side.w");
        // TB-05: familiarity, Fit, Complexity and the captain's comment moved to TacticGaugesBar above the board

        VisTable detail = new VisTable();
        detail.setName(DETAIL);
        detail.setBackground(CompetitionUi.card());
        detail.pad(UiTheme.space("xs"));
        detail.add(detailTitle).left().width(w - 2 * UiTheme.space("xs")).row();
        detail.add(detailDoes).left().width(w - 2 * UiTheme.space("xs")).row();
        detail.add(detailCounter).left().width(w - 2 * UiTheme.space("xs")).row();
        detail.add(detailMeasured).left().width(w - 2 * UiTheme.space("xs")).row();
        detail.add(detailSource).left().width(w - 2 * UiTheme.space("xs")).row();
        Setting focus = catalogue.setting(focusSetting);
        showDetail(focus != null ? TacticSheetView.stepOf(t, focus, catalogue) : null);
        col.add(detail).left().width(w).padTop(UiTheme.space("xs")).row();

        col.add(CompetitionUi.dim(LanguageModLoader.getValue("tac_sheet_places"))).left().padTop(UiTheme.space("xs"))
                .row();
        col.add(pitch(t)).left().row();
        if (modern()) { // TAC66-13: a role per slot, picked for the slot pressed on the pitch
            col.add(new SlotRolePanel(t, roleSlot, roleSlotLabel(t, roleSlot), season(), country(), slot -> {
                dirty = !editing.equals(TacticLibrary.find(club, selectedId));
                status = "";
                rebuild();
            })).left().width(w).padTop(UiTheme.space("xs")).row();
        }
        int i = 0;
        for (Position p : Position.values()) {
            String noteId = t.getNote(p);
            TacticCatalogue.PlaceNote note = noteId != null ? catalogue.placeNote(noteId) : null;
            if (note == null) {
                continue;
            }
            boolean modern = modern(); // TAC65-11: the place and the note in the day's words
            java.time.LocalDate day = today() != null ? today().toLocalDate() : null;
            VisLabel l = new WrapLabel(LanguageModLoader.format("tac_sheet_note_line",
                    LanguageModLoader.getValue(p.labelKey(day)), TacticWords.text(note.labelKey(), modern)));
            l.setName(NOTE_LINE + i++);
            l.setWrap(true);
            UiTooltips.tipText(l, TacticWords.text(note.doesKey(), modern));
            col.add(l).left().width(w).row();
        }
        if (i == 0) {
            col.add(CompetitionUi.dim(LanguageModLoader.getValue("tac_sheet_no_notes"))).left().row();
        }
        return col;
    }

    /** the eleven places in their lines, forwards at the top; a press cycles the note of that kind of place */
    private VisTable pitch(Tactic t) {
        VisTable pitch = new VisTable(true);
        pitch.setBackground(CompetitionUi.card());
        pitch.pad(UiTheme.space("xxs"));
        TeamShape shape = t.getShape();
        Position.Line[] lines = { Position.Line.FORWARD, Position.Line.HALF, Position.Line.BACK, Position.Line.GOAL };
        for (Position.Line line : lines) {
            VisTable row = new VisTable(true);
            for (int s = TeamShape.SLOTS - 1; s >= 0; s--) {
                Position p = shape.slot(s);
                if (p.getLine() != line) {
                    continue;
                }
                row.add(placeButton(t, p, s));
            }
            pitch.add(row).center().row();
        }
        return pitch;
    }

    /** TAC66-13: the slot whose role the modern sheet shows (pressed on the pitch) */
    private int roleSlot = TeamShape.SLOTS - 1;

    private String roleSlotLabel(Tactic t, int slot) {
        java.time.LocalDate day = today() != null ? today().toLocalDate() : null;
        return LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.positions.PlaceWords
                .slots(t.getShape().slots(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day)
                .get(slot).labelKey(day));
    }

    /** TAC66-13: a slot of the modern pitch: its place, marked when it holds a role; a press shows that slot's roles */
    private VisTextButton roleButton(Tactic t, int slot) {
        java.time.LocalDate day = today() != null ? today().toLocalDate() : null;
        com.rndmodgames.futtoboru.engine.positions.Place place = com.rndmodgames.futtoboru.engine.positions.PlaceWords
                .slots(t.getShape().slots(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day).get(slot);
        String abbr = LanguageModLoader.getValue(place.abbreviationKey());
        boolean roled = t.getRole(slot) != null;
        VisTextButton b = new VisTextButton(roled ? LanguageModLoader.format("tac_sheet_place_noted", abbr) : abbr,
                UiTheme.style("button.toggle"));
        b.setName(PLACE + slot);
        b.setChecked(slot == roleSlot);
        UiTooltips.tipText(b, LanguageModLoader.format("tip_tac_sheet_place", LanguageModLoader.getValue(
                place.labelKey(day))));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                roleSlot = slot;
                rebuild();
            }
        });
        return b;
    }

    private VisTextButton placeButton(Tactic t, Position p, int slot) {
        if (modern()) {
            return roleButton(t, slot);
        }
        java.time.LocalDate day = today() != null ? today().toLocalDate() : null; // POS-c: the slot's place of the day
        com.rndmodgames.futtoboru.engine.positions.Place place = com.rndmodgames.futtoboru.engine.positions.PlaceWords
                .slots(t.getShape().slots(), com.rndmodgames.futtoboru.engine.country.CountryContext.of(club), day).get(slot);
        String abbr = LanguageModLoader.getValue(place.abbreviationKey());
        boolean noted = t.getNote(p) != null;
        VisTextButton b = new VisTextButton(noted ? LanguageModLoader.format("tac_sheet_place_noted", abbr) : abbr,
                UiTheme.style("button.toggle"));
        b.setName(PLACE + slot);
        b.setChecked(noted);
        List<TacticCatalogue.PlaceNote> notes = notesFor(p);
        if (notes.isEmpty()) {
            b.setDisabled(true);
            UiTooltips.tip(b, "tip_tac_sheet_place_none");
            return b;
        }
        UiTooltips.tipText(b, LanguageModLoader.format("tip_tac_sheet_place", LanguageModLoader.getValue(
                place.labelKey(day))));
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                cycleNote(p);
            }
        });
        return b;
    }

    private List<TacticCatalogue.PlaceNote> notesFor(Position p) {
        List<TacticCatalogue.PlaceNote> out = new ArrayList<>();
        for (TacticCatalogue.PlaceNote n : catalogue.placeNotes()) {
            if (n.positions().contains(p)) {
                out.add(n);
            }
        }
        return out;
    }

    /** none, then each note for that kind of place in catalogue order, then none again */
    void cycleNote(Position p) {
        List<TacticCatalogue.PlaceNote> notes = notesFor(p);
        String current = editing.getNote(p);
        int at = -1;
        for (int i = 0; i < notes.size(); i++) {
            if (notes.get(i).id().equals(current)) {
                at = i;
            }
        }
        editing.setNote(p, at + 1 < notes.size() ? notes.get(at + 1).id() : null);
        dirty = !editing.equals(TacticLibrary.find(club, selectedId));
        status = "";
        rebuild();
    }

    // --------------------------------------------------------------------------------------------- actions

    /** TAC-10: the club's record of the systems in a window of its own (as from the team sheet). */
    void openLedger() {
        if (getStage() == null || save == null) {
            return;
        }
        com.kotcrab.vis.ui.widget.VisDialog dialog = new com.kotcrab.vis.ui.widget.VisDialog(
                LanguageModLoader.getValue("ledger_heading"));
        dialog.setModal(true);
        float width = getStage().getWidth() - 2 * UiTheme.space("xl");
        float height = getStage().getHeight() - 3 * UiTheme.space("xl");
        dialog.getContentTable().add(com.rndmodgames.futtoboru.ui.UiScroll.vertical(new TacticLedgerView(save, club)))
                .width(width).height(height);
        dialog.button(LanguageModLoader.getValue("ledger_close"));
        UiDialogs.show(getStage(), dialog);
    }

    void save() {
        TacticLibrary.save(club, editing);
        dirty = false;
        status = LanguageModLoader.format("tac_sheet_saved", nameOf(editing));
        rebuild();
    }

    void saveAs() {
        Tactic copy = editing.copy();
        copy.setName(LanguageModLoader.format("tac_sheet_copy_name", nameOf(editing)));
        copy.setCreated(today());
        Tactic kept = TacticLibrary.add(club, copy);
        status = LanguageModLoader.format("tac_sheet_saved", nameOf(kept));
        select(kept.getId());
    }

    void newTactic() {
        Tactic t = new Tactic(null, LanguageModLoader.format("tac_sheet_new_name", club.getTactics().size() + 1),
                TeamShape.TWO_THREE_FIVE, today());
        Tactic kept = TacticLibrary.add(club, t);
        status = LanguageModLoader.format("tac_sheet_made", nameOf(kept));
        select(kept.getId());
    }

    void rename(String name) {
        TacticLibrary.rename(club, selectedId, name);
        Tactic lib = TacticLibrary.find(club, selectedId);
        editing.setName(lib.getName());
        if (selectedId.equals(club.getActiveTacticId()) && club.getTeamSheet() != null
                && club.getTeamSheet().hasTactic()) {
            club.getTeamSheet().getTactic().setName(lib.getName());
        }
        dirty = !editing.equals(lib);
        status = LanguageModLoader.format("tac_sheet_renamed", nameOf(lib));
        rebuild();
    }

    void delete() {
        if (getStage() == null) {
            doDelete();
            return;
        }
        UiDialogs.confirm(getStage(), LanguageModLoader.getValue("tac_sheet_delete"),
                LanguageModLoader.format("tac_sheet_delete_ask", nameOf(editing)),
                new String[] { LanguageModLoader.getValue("tac_sheet_delete"),
                        LanguageModLoader.getValue("cancel") },
                new Boolean[] { true, false }, false, yes -> {
                    if (Boolean.TRUE.equals(yes)) {
                        doDelete();
                    }
                });
    }

    private void doDelete() {
        String name = nameOf(editing);
        if (TacticLibrary.remove(club, selectedId)) {
            status = LanguageModLoader.format("tac_sheet_deleted", name);
            select(club.getActiveTacticId());
        }
    }

    void setActive() {
        if (dirty) {
            TacticLibrary.save(club, editing);
            dirty = false;
        }
        TacticLibrary.setActive(club, selectedId);
        status = LanguageModLoader.format("tac_sheet_now_in_force", nameOf(editing));
        rebuild();
    }

    void loadPreset(PresetChoice choice) {
        if (choice == null) {
            return;
        }
        Tactic kept = TacticPresets.addTo(club, choice.preset(), catalogue, today());
        status = LanguageModLoader.format("tac_sheet_preset_loaded", nameOf(kept));
        select(kept.getId());
    }

    void export() {
        try {
            File f = TacticFiles.export(editing, nameOf(editing), catalogue, dir());
            status = LanguageModLoader.format("tac_sheet_exported", f.getPath());
        } catch (IOException e) {
            Log.error(Log.UI_MENU, TAG, "export failed: " + e.getMessage());
            status = LanguageModLoader.getValue("tac_sheet_export_failed");
        }
        rebuild();
    }

    void importFile(FileChoice choice) {
        if (choice == null) {
            return;
        }
        TacticFiles.Imported in = TacticFiles.read(choice.file(), catalogue, season(), TacticEra.anachronism(save),
                today());
        if (in.refused()) {
            status = LanguageModLoader.format("tac_sheet_import_refused",
                    LanguageModLoader.format(in.refusedKey(), in.refusedArg()));
            rebuild();
            return;
        }
        Tactic kept = TacticLibrary.add(club, in.tactic());
        StringBuilder sb = new StringBuilder(LanguageModLoader.format("tac_sheet_imported", nameOf(kept)));
        for (TacticEra.Check c : in.defaulted()) {
            sb.append(' ').append(c.reasonText());
        }
        status = sb.toString();
        select(kept.getId());
    }

    // ------------------------------------------------------------------------------------------- for tests

    /** @return the id of the library tactic on the sheet */
    String selectedId() {
        return selectedId;
    }

    boolean dirty() {
        return dirty;
    }

    String status() {
        return status;
    }

    /** Tests: imports the file directly (the box lists the folder). */
    void importFrom(File f) {
        importFile(new FileChoice(f, f.getName()));
    }

    /** Tests: loads the preset with this id. */
    void loadPreset(String id) {
        TacticPresets.Preset p = presets.preset(id);
        loadPreset(p == null ? null : new PresetChoice(p, id));
    }
}
