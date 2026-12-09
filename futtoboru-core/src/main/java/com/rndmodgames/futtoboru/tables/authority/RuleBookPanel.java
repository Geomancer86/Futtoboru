package com.rndmodgames.futtoboru.tables.authority;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;
import com.rndmodgames.futtoboru.engine.era.SandboxRules;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Mode;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Pick;
import com.rndmodgames.futtoboru.engine.era.SandboxRules.Picks;
import com.rndmodgames.futtoboru.engine.era.SandboxScope;
import com.rndmodgames.futtoboru.engine.season.PyramidSeason;
import com.rndmodgames.futtoboru.engine.season.Pyramids;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.system.data.GameData;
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
    /** LD-13: the rules-by-scope table, its add-row controls and a row's Remove button (+ index) */
    public static final String SCOPE_TABLE = "rulebook-scope";
    public static final String SCOPE_PARAM = "rulebook-scope-param";
    public static final String SCOPE_KIND = "rulebook-scope-kind";
    public static final String SCOPE_WHERE = "rulebook-scope-where";
    public static final String SCOPE_VALUE = "rulebook-scope-value";
    public static final String SCOPE_ADD = "rulebook-scope-add";
    public static final String SCOPE_REMOVE = "rulebook-scope-remove-";
    /** LD-13: the pyramid-link table and a link row's count box (+ link key) */
    public static final String LINK_TABLE = "rulebook-links";
    public static final String LINK = "rulebook-link-";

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
        add(intro).growX().prefWidth(w).left().padBottom(UiTheme.space("xs")).row();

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
        add(floorsHint).growX().prefWidth(w).left().padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("sm")).row();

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
        add(hazardsHint).growX().prefWidth(w).left().padTop(UiTheme.space("xxs")).padBottom(UiTheme.space("sm")).row();

        for (EraProfile.Event e : SandboxRules.rows()) {
            add(rule(e, w)).growX().prefWidth(w).left().padBottom(UiTheme.space("sm")).row();
        }
        scopeSection(w); // LD-13
        linkSection(w);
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
        row.add(name).growX().prefWidth(w).row();
        String facts = LanguageModLoader.format("sandbox_book_sourced", GameFormat.mediumDate(e.effective()),
                classWords(e));
        if ("T".equals(e.activation()) && e.earliest() != null) {
            facts += " " + LanguageModLoader.format("sandbox_book_floor", GameFormat.mediumDate(e.earliest()));
        }
        WrapLabel line = new WrapLabel(facts, skin.smallDimStyle);
        line.setWrap(true);
        row.add(line).growX().prefWidth(w).row();
        WrapLabel does = new WrapLabel(LanguageModLoader.format(e.messageKey() + ".body", e.messageArgs().toArray()),
                skin.smallDimStyle);
        does.setWrap(true);
        row.add(does).growX().prefWidth(w).padTop(UiTheme.space("xxs")).row();

        if (game != null && SandboxRules.locked(game, e, today)) {
            WrapLabel locked = new WrapLabel(LanguageModLoader.format("sandbox_book_in_force",
                    GameFormat.mediumDate(com.rndmodgames.futtoboru.engine.era.EraSchedule.dates(game).get(e.id()))),
                    skin.smallAccentStyle);
            locked.setWrap(true);
            row.add(locked).growX().prefWidth(w).padTop(UiTheme.space("xs")).row();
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
        control.add(date).prefWidth(UiTheme.size("col.label")).minWidth(UiTheme.size("col.number")).left().padLeft(UiTheme.space("sm"));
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

    // ------------------------------------------------------------------------------------------------ LD-13 scope

    /**
     * LD-13: the rules by scope. A table with a scope column (Rule, Scope, Where, Value): each row the player wrote,
     * with a Remove button, then one row of controls to add another (a rule for the world, one body or one country).
     */
    private void scopeSection(float w) {
        WrapLabel head = new WrapLabel(LanguageModLoader.getValue("sandbox_scope_heading"), skin.textStyle);
        head.setWrap(true);
        add(head).growX().prefWidth(w).left().padTop(UiTheme.space("sm")).row();
        WrapLabel hint = new WrapLabel(LanguageModLoader.getValue("sandbox_scope_hint"), skin.smallDimStyle);
        hint.setWrap(true);
        add(hint).growX().prefWidth(w).left().padBottom(UiTheme.space("xs")).row();

        VisTable table = new VisTable(false);
        table.setName(SCOPE_TABLE);
        table.defaults().left().padRight(UiTheme.space("sm")).padBottom(UiTheme.space("xxs"));
        float rule = UiTheme.size("col.label");
        float scope = UiTheme.size("col.long");
        float where = UiTheme.size("col.label");
        float value = UiTheme.size("col.mid");
        for (String key : new String[] { "sandbox_scope_col_rule", "sandbox_scope_col_scope", "sandbox_scope_col_where",
                "sandbox_scope_col_value" }) {
            WrapLabel col = new WrapLabel(LanguageModLoader.getValue(key), skin.smallDimStyle);
            col.setWrap(true);
            float cw = key.endsWith("rule") || key.endsWith("where") ? rule : key.endsWith("scope") ? scope : value;
            table.add(col).prefWidth(cw).minWidth(cw / 2);
        }
        table.add().row();
        List<SandboxScope.Rule> rows = picks.scoped();
        for (int i = 0; i < rows.size(); i++) {
            SandboxScope.Rule r = rows.get(i);
            table.add(cell(SandboxScope.paramName(r.param()))).prefWidth(rule).minWidth(rule / 2);
            table.add(cell(LanguageModLoader.getValue(r.kind().labelKey()))).prefWidth(scope).minWidth(scope / 2);
            table.add(cell(r.target() == null ? LanguageModLoader.getValue("sandbox_scope_everywhere")
                    : targetName(r.kind(), r.target()))).prefWidth(where).minWidth(where / 2);
            table.add(cell(String.valueOf(r.value()))).prefWidth(value).minWidth(value / 2);
            VisTextButton remove = new VisTextButton(LanguageModLoader.getValue("sandbox_scope_remove"));
            remove.setName(SCOPE_REMOVE + i);
            final SandboxScope.Rule gone = r;
            remove.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    picks.scoped().remove(gone);
                    rebuild();
                }
            });
            table.add(remove).row();
        }

        // the add row
        VisSelectBox<String> param = new VisSelectBox<>();
        param.setName(SCOPE_PARAM);
        String[] names = new String[SandboxScope.PARAMS.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = SandboxScope.paramName(SandboxScope.PARAMS.get(i));
        }
        param.setItems(names);
        VisSelectBox<String> kind = new VisSelectBox<>();
        kind.setName(SCOPE_KIND);
        SandboxScope.Kind[] kinds = SandboxScope.Kind.values();
        String[] kindWords = new String[kinds.length];
        for (int i = 0; i < kinds.length; i++) {
            kindWords[i] = LanguageModLoader.getValue(kinds[i].labelKey());
        }
        kind.setItems(kindWords);
        kind.setSelectedIndex(SandboxScope.Kind.COUNTRY.ordinal());
        VisSelectBox<String> target = new VisSelectBox<>();
        target.setName(SCOPE_WHERE);
        List<String[]> targetIds = new java.util.ArrayList<>();
        fillTargets(target, targetIds, SandboxScope.Kind.COUNTRY);
        kind.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                fillTargets(target, targetIds, kinds[kind.getSelectedIndex()]);
            }
        });
        VisSelectBox<String> val = new VisSelectBox<>();
        val.setName(SCOPE_VALUE);
        String[] values = new String[SandboxScope.MAX_VALUE + 1];
        for (int i = 0; i < values.length; i++) {
            values[i] = String.valueOf(i);
        }
        val.setItems(values);
        val.setSelectedIndex(3);
        table.add(param).prefWidth(rule).minWidth(rule / 2);
        table.add(kind).prefWidth(scope).minWidth(scope / 2);
        table.add(target).prefWidth(where).minWidth(where / 2);
        table.add(val).prefWidth(value).minWidth(value / 2);
        VisTextButton addButton = new VisTextButton(LanguageModLoader.getValue("sandbox_scope_add"));
        addButton.setName(SCOPE_ADD);
        addButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SandboxScope.Kind k = kinds[kind.getSelectedIndex()];
                int t = target.getSelectedIndex();
                String id = k == SandboxScope.Kind.WORLD || t < 0 || t >= targetIds.size() ? null : targetIds.get(t)[0];
                if (k != SandboxScope.Kind.WORLD && id == null) {
                    return; // nothing to scope to
                }
                addScoped(new SandboxScope.Rule(SandboxScope.PARAMS.get(param.getSelectedIndex()), k, id,
                        val.getSelectedIndex()));
            }
        });
        table.add(addButton).row();
        add(table).growX().prefWidth(w).left().padBottom(UiTheme.space("sm")).row();
    }

    /** LD-13: adds a scoped row (one with the same rule and scope is replaced) and rebuilds the book */
    void addScoped(SandboxScope.Rule rule) {
        picks.scoped().removeIf(r -> r.param().equals(rule.param()) && r.kind() == rule.kind()
                && java.util.Objects.equals(r.target(), rule.target()));
        picks.scoped().add(rule);
        rebuild();
    }

    private void fillTargets(VisSelectBox<String> box, List<String[]> ids, SandboxScope.Kind kind) {
        ids.clear();
        if (kind == SandboxScope.Kind.COUNTRY) {
            ids.addAll(countries());
        } else if (kind == SandboxScope.Kind.BODY) {
            for (String p : Pyramids.ids()) {
                String body = SandboxScope.pyramidBody(p);
                if (body != null && ids.stream().noneMatch(x -> x[0].equals(body))) {
                    ids.add(new String[] { body, body });
                }
            }
        }
        String[] words = new String[Math.max(1, ids.size())];
        if (ids.isEmpty()) {
            words[0] = LanguageModLoader.getValue("sandbox_scope_everywhere");
        }
        for (int i = 0; i < ids.size(); i++) {
            words[i] = ids.get(i)[1];
        }
        box.setItems(words);
        box.setDisabled(ids.isEmpty());
    }

    /** the countries of the loaded data: id and name */
    private static List<String[]> countries() {
        List<String[]> out = new java.util.ArrayList<>();
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data != null) {
            for (DataRecord r : data.all(GameData.COUNTRY)) {
                out.add(new String[] { r.id(), r.str("name", r.id()) });
            }
        }
        return out;
    }

    private static String targetName(SandboxScope.Kind kind, String id) {
        if (kind == SandboxScope.Kind.COUNTRY) {
            for (String[] c : countries()) {
                if (c[0].equals(id)) {
                    return c[1];
                }
            }
        }
        return id;
    }

    /**
     * LD-13: the pyramid-link rows. One row per link mechanism that moves clubs (automatic places, test matches,
     * play-offs...): the pyramid, the levels, the seasons, and how many it moves; changing the number keeps it for the
     * career (the data's number again removes the change).
     */
    private void linkSection(float w) {
        List<String[]> rows = new java.util.ArrayList<>();
        VisTable table = new VisTable(false);
        table.setName(LINK_TABLE);
        table.defaults().left().padRight(UiTheme.space("sm")).padBottom(UiTheme.space("xxs"));
        float label = w - UiTheme.size("col.mid") - UiTheme.space("sm") * 2;
        for (String pyramid : Pyramids.ids()) {
            for (PyramidSeason.Link link : Pyramids.dataLinks(pyramid)) {
                if (link.upper() == null || link.lower() == null) {
                    continue;
                }
                for (PyramidSeason.Mechanism m : SandboxScope.editable(link)) {
                    String key = SandboxScope.linkKey(pyramid, link, m.kind());
                    int data = SandboxScope.dataCount(m);
                    String seasons = com.rndmodgames.futtoboru.data.Season.label(link.from())
                            + (link.until() == Integer.MAX_VALUE ? "" : " - "
                                    + com.rndmodgames.futtoboru.data.Season.label(link.until()));
                    WrapLabel name = new WrapLabel(LanguageModLoader.format("sandbox_link_row", pyramid, link.upper(),
                            link.lower(), seasons, linkKindWords(m.kind())), skin.smallDimStyle);
                    name.setWrap(true);
                    table.add(name).growX().prefWidth(label).minWidth(UiTheme.size("col.label"));
                    VisSelectBox<String> count = new VisSelectBox<>();
                    count.setName(LINK + key);
                    String[] values = new String[SandboxScope.MAX_COUNT + 1];
                    for (int i = 0; i < values.length; i++) {
                        values[i] = String.valueOf(i);
                    }
                    count.setItems(values);
                    Integer set = picks.links().get(key);
                    count.setSelectedIndex(Math.min(SandboxScope.MAX_COUNT, set != null ? set : data));
                    count.addListener(new ChangeListener() {
                        @Override
                        public void changed(ChangeEvent event, Actor actor) {
                            setLinkCount(key, count.getSelectedIndex(), data);
                        }
                    });
                    table.add(count).width(UiTheme.size("col.mid")).row();
                    rows.add(new String[] { key });
                }
            }
        }
        if (rows.isEmpty()) {
            return;
        }
        WrapLabel head = new WrapLabel(LanguageModLoader.getValue("sandbox_links_heading"), skin.textStyle);
        head.setWrap(true);
        add(head).growX().prefWidth(w).left().padTop(UiTheme.space("sm")).row();
        WrapLabel hint = new WrapLabel(LanguageModLoader.getValue("sandbox_links_hint"), skin.smallDimStyle);
        hint.setWrap(true);
        add(hint).growX().prefWidth(w).left().padBottom(UiTheme.space("xs")).row();
        add(table).growX().prefWidth(w).left().padBottom(UiTheme.space("sm")).row();
    }

    /** LD-13: a link row's number: kept when it differs from the data's, dropped when it is the data's again */
    void setLinkCount(String key, int count, int data) {
        if (count == data) {
            picks.links().remove(key);
        } else {
            picks.links().put(key, count);
        }
        changedPick();
    }

    private static String linkKindWords(String kind) {
        return SandboxScope.linkKindWords(kind);
    }

    private WrapLabel cell(String text) {
        WrapLabel l = new WrapLabel(text, skin.smallTextStyle);
        l.setWrap(true);
        return l;
    }

    private void rebuild() {
        clearChildren();
        build();
        changedPick();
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
