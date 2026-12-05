package com.rndmodgames.futtoboru.tables.authority;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.engine.era.SandboxRules;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Mode;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Pick;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.ui.shell.ShellChoice;
import com.rndmodgames.futtoboru.ui.shell.ShellSkin;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-11: the Sandbox rule book. One block per law or rule the career may write: its name, what it does, and four plain
 * choices (from the start, on a date, on its historical date, never), plus one tick to ignore the technology floors.
 * At New Career it edits the choices' {@link Picks}; in a career under way ({@code game} given) a rule already in force
 * is shown as history and the rest are saved with the button.
 */
public final class RuleBookPanel extends VisTable {

    public static final String FLOORS = "rulebook-floors";
    public static final String HAZARDS = "rulebook-hazards";
    public static final String ROW = "rulebook-row-";
    public static final String PICK = "rulebook-pick-";
    public static final String DATE = "rulebook-date-";
    public static final String SAVE = "rulebook-save";

    private static final Mode[] MODES = { Mode.START, Mode.DATE, Mode.HISTORICAL, Mode.NEVER };

    private final ShellSkin skin;
    private final Picks picks;
    private final SaveGame game;
    private final LocalDate today;
    private final Runnable onChange;

    /**
     * @param picks    the picks edited (New Career: the choices'; in game: a copy of the save's)
     * @param game     the career under way, or null at New Career
     * @param onChange called after a pick changes or is saved (the summary refreshes), may be null
     */
    public RuleBookPanel(Picks picks, SaveGame game, Runnable onChange) {
        super(false);
        this.skin = ShellSkin.acquire();
        this.picks = picks;
        this.game = game;
        this.today = game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        this.onChange = onChange;
        top().left();
        defaults().left();
        build();
    }

    private void build() {
        float w = UiTheme.size("newcareer.content.w");
        WrapLabel intro = new WrapLabel(LanguageModLoader.getValue("sandbox_book_intro"), skin.smallDimStyle);
        intro.setWrap(true);
        add(intro).width(w).left().padBottom(UiTheme.space("xs")).row();

        VisCheckBox floors = new VisCheckBox(LanguageModLoader.getValue("sandbox_book_floors"));
        floors.setName(FLOORS);
        floors.setProgrammaticChangeEvents(false);
        floors.setChecked(picks.ignoreFloors());
        floors.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                picks.ignoreFloors(floors.isChecked());
                changedPick();
            }
        });
        add(floors).left().row();
        WrapLabel floorsHint = new WrapLabel(LanguageModLoader.getValue("sandbox_book_floors_hint"),
                skin.smallDimStyle);
        floorsHint.setWrap(true);
        add(floorsHint).width(w).left().padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("sm")).row();

        VisCheckBox hazards = new VisCheckBox(LanguageModLoader.getValue("sandbox_book_hazards")); // W-10
        hazards.setName(HAZARDS);
        hazards.setProgrammaticChangeEvents(false);
        hazards.setChecked(picks.hazards());
        hazards.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                picks.hazards(hazards.isChecked());
                changedPick();
            }
        });
        add(hazards).left().row();
        WrapLabel hazardsHint = new WrapLabel(LanguageModLoader.getValue("sandbox_book_hazards_hint"),
                skin.smallDimStyle);
        hazardsHint.setWrap(true);
        add(hazardsHint).width(w).left().padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("sm")).row();

        for (EraProfile.Event e : SandboxRules.rows()) {
            add(rule(e, w)).width(w).left().padBottom(UiTheme.space("sm")).row();
        }
        if (game != null) {
            VisTextButton save = new VisTextButton(LanguageModLoader.getValue("sandbox_book_save"));
            save.setName(SAVE);
            save.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    SandboxRules.edit(game, picks, today);
                    clearChildren();
                    build();
                    changedPick();
                }
            });
            add(save).left().padTop(UiTheme.space("xs")).row();
        }
    }

    private VisTable rule(EraProfile.Event e, float w) {
        VisTable row = new VisTable(false);
        row.setName(ROW + e.id());
        row.defaults().left();
        WrapLabel name = new WrapLabel(SandboxRules.name(e), skin.textStyle);
        name.setWrap(true);
        row.add(name).width(w).row();
        String facts = LanguageModLoader.format("sandbox_book_sourced", GameFormat.mediumDate(e.effective()),
                classWords(e));
        if ("T".equals(e.activation()) && e.earliest() != null) {
            facts += " " + LanguageModLoader.format("sandbox_book_floor", GameFormat.mediumDate(e.earliest()));
        }
        WrapLabel line = new WrapLabel(facts, skin.smallDimStyle);
        line.setWrap(true);
        row.add(line).width(w).row();
        WrapLabel does = new WrapLabel(LanguageModLoader.format(e.messageKey() + ".body", e.messageArgs().toArray()),
                skin.smallDimStyle);
        does.setWrap(true);
        row.add(does).width(w).padTop(UiTheme.space("xxs")).row();

        if (game != null && SandboxRules.locked(game, e, today)) {
            WrapLabel locked = new WrapLabel(LanguageModLoader.format("sandbox_book_in_force",
                    GameFormat.mediumDate(com.rndmodgames.futtoboru.engine.era.EraSchedule.dates(game).get(e.id()))),
                    skin.smallAccentStyle);
            locked.setWrap(true);
            row.add(locked).width(w).padTop(UiTheme.space("xs")).row();
            return row;
        }

        Pick current = picks.get(e);
        String[] labels = new String[MODES.length];
        for (int i = 0; i < MODES.length; i++) {
            labels[i] = LanguageModLoader.getValue(MODES[i].labelKey());
        }
        VisTextField date = new VisTextField(
                current.date() != null ? current.date().toString() : e.effective().toString());
        date.setName(DATE + e.id());
        date.setVisible(current.mode() == Mode.DATE);
        VisTable control = new VisTable(false);
        ShellChoice choice = skin.segmented(labels, indexOf(current.mode()), i -> {
            Mode mode = MODES[i];
            picks.put(e.id(), mode == Mode.DATE ? parse(date.getText(), e) : Pick.of(mode));
            date.setVisible(mode == Mode.DATE);
            changedPick();
        });
        choice.setName(PICK + e.id());
        control.add(choice).left();
        control.add(date).width(UiTheme.size("col.label")).left().padLeft(UiTheme.space("sm"));
        row.add(control).left().padTop(UiTheme.space("xs")).row();
        date.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (date.isVisible()) {
                    picks.put(e.id(), parse(date.getText(), e));
                    changedPick();
                }
            }
        });
        return row;
    }

    private static String classWords(EraProfile.Event e) {
        if ("T".equals(e.activation())) {
            return LanguageModLoader.getValue("sandbox_class_T");
        }
        return "S".equals(e.activation()) ? LanguageModLoader.getValue("sandbox_class_S")
                : LanguageModLoader.getValue("sandbox_class_V");
    }

    private static int indexOf(Mode mode) {
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i] == mode) {
                return i;
            }
        }
        return 2;
    }

    /** a date as typed: a full date, or a year (its September 1st, the season's start); unreadable: the sourced date */
    static Pick parse(String text, EraProfile.Event e) {
        String t = text == null ? "" : text.trim();
        try {
            if (t.matches("\\d{4}")) {
                return Pick.on(LocalDate.of(Integer.parseInt(t), 9, 1));
            }
            return Pick.on(LocalDate.parse(t));
        } catch (DateTimeParseException ex) {
            return Pick.on(e.effective());
        }
    }

    private void changedPick() {
        if (onChange != null) {
            onChange.run();
        }
    }

    /** the rows of the rule book, for the headless tests */
    public List<EraProfile.Event> rows() {
        return SandboxRules.rows();
    }
}
