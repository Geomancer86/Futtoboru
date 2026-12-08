package com.rndmodgames.futtoboru.match.watch;

import java.util.EnumMap;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;
import java.util.Map;
import java.util.function.IntFunction;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.report.MatchStats;
import com.rndmodgames.futtoboru.match.watch.StatPanelLayout.Panel;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * STAT-WIDGETS: the movable match-stat panels over the pitch of the watch screen (a read-only overlay: it reads the
 * event log's stats and marks, never the simulation). Each panel is a small newsprint card with a title bar the mouse
 * drags and a close button; a "Panels" menu shows or hides each and resets the layout. Where each sits is
 * {@link StatPanelLayout}, saved by {@code onChanged}. Every colour and size is a theme token, so high contrast and
 * text size follow the Accessibility tab; nothing animates.
 */
public final class StatPanels {

    /** the stat rows of each stat panel (the men panel is judged, not counted) */
    static List<MatchStats.Row> rowsOf(Panel panel) {
        switch (panel) {
            case POSSESSION:
                return List.of(MatchStats.Row.POSSESSION, MatchStats.Row.PASS_PERCENT);
            case SHOTS:
                return List.of(MatchStats.Row.SHOTS, MatchStats.Row.ON_TARGET, MatchStats.Row.SAVES);
            case SET_PIECES:
                return List.of(MatchStats.Row.CORNERS, MatchStats.Row.FREE_KICKS, MatchStats.Row.OFFSIDES);
            case FOULS:
                return List.of(MatchStats.Row.FOULS, MatchStats.Row.CHARGES, MatchStats.Row.INJURIES);
            default:
                return List.of();
        }
    }

    /** the bundle key of each mark word, poor to outstanding (D46: a word with its stars) */
    static final String[] MARK_WORDS = { "watch_mark_1", "watch_mark_2", "watch_mark_3", "watch_mark_4", "watch_mark_5" };

    /** name of the menu actor (tests) */
    public static final String MENU = "stat-panels-menu";

    private final Group host;
    private final StatPanelLayout layout;
    private final Runnable onChanged;
    private final String homeName;
    private final String awayName;
    private final IntFunction<String> surnameOf;
    private final Map<Panel, VisTable> boxes = new EnumMap<>(Panel.class);
    private final Map<Panel, VisTable> bodies = new EnumMap<>(Panel.class);
    private final Map<Panel, VisCheckBox> checks = new EnumMap<>(Panel.class);
    private final VisTable menu = new VisTable(true);
    private boolean allowed = true;
    private boolean refreshing;
    private boolean dirty = true;
    private float areaW = 1f;
    private float areaH = 1f;

    /** @param host the stage's root (or any group); @param surnameOf a man's surname from his player ref */
    public StatPanels(Group host, StatPanelLayout layout, Runnable onChanged, String homeName, String awayName,
            IntFunction<String> surnameOf) {
        this.host = host;
        this.layout = layout;
        this.onChanged = onChanged;
        this.homeName = homeName;
        this.awayName = awayName;
        this.surnameOf = surnameOf;
        for (Panel p : Panel.values()) {
            VisTable box = buildBox(p);
            boxes.put(p, box);
            host.addActor(box);
        }
        buildMenu();
        host.addActor(menu);
        refreshVisibility();
    }

    private Drawable paper() {
        return VisUI.getSkin().newDrawable("white", UiTheme.color("ticker.paper"));
    }

    private VisTable buildBox(Panel p) {
        VisTable box = new VisTable();
        box.setName("stat-panel-" + p.id());
        box.setBackground(paper());
        box.pad(UiTheme.space("xs"));
        VisTable header = new VisTable();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue(p.titleKey()));
        title.setColor(UiTheme.color("ticker.ink"));
        title.setFontScale(UiTheme.fontScale("subheading.minor"));
        title.setEllipsis(true);
        VisTextButton close = new VisTextButton(LanguageModLoader.getValue("watch_panel_hide"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(close, "tip_ux_panel_hide");
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setShown(p, false);
            }
        });
        header.add(title).growX().left().width(UiTheme.size("col.label"));
        header.add(close).padLeft(UiTheme.space("xs"));
        header.setName("stat-panel-header-" + p.id());
        header.addListener(new InputListener() {
            private float grabX;
            private float grabY;

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                grabX = x;
                grabY = y;
                return true;
            }

            @Override
            public void touchDragged(InputEvent event, float x, float y, int pointer) {
                dragBy(p, x - grabX, y - grabY);
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                onChanged.run();
            }
        });
        box.add(header).growX().row();
        VisTable body = new VisTable();
        bodies.put(p, body);
        box.add(body).growX();
        return box;
    }

    private void buildMenu() {
        menu.setName(MENU);
        menu.setBackground(paper());
        menu.pad(UiTheme.space("xs"));
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("watch_panels"));
        title.setColor(UiTheme.color("ticker.ink"));
        menu.add(title).left().row();
        for (Panel p : Panel.values()) {
            VisCheckBox check = new VisCheckBox(LanguageModLoader.getValue(p.titleKey()));
            check.setChecked(layout.isShown(p));
            check.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!refreshing) {
                        setShown(p, check.isChecked());
                    }
                }
            });
            checks.put(p, check);
            menu.add(check).left().row();
        }
        VisTextButton reset = new VisTextButton(LanguageModLoader.getValue("watch_panels_reset"));
        reset.setName("stat-panels-reset");
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(reset, "tip_ux_panels_reset");
        reset.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                resetLayout();
            }
        });
        menu.add(reset).growX().row();
        menu.pack();
        menu.setVisible(false);
    }

    // ---- control ---------------------------------------------------------------------------------------------------

    /** the panels show at all (false over the pre-match scene and under the full stats sheet) */
    public void setAllowed(boolean allowed) {
        this.allowed = allowed;
        refreshVisibility();
    }

    public void toggleMenu() {
        menu.setVisible(!menu.isVisible());
    }

    public boolean menuOpen() {
        return menu.isVisible();
    }

    /** true once after a panel was shown or the layout reset: the view then refreshes their words at once */
    public boolean consumeDirty() {
        boolean was = dirty;
        dirty = false;
        return was;
    }

    public void setShown(Panel p, boolean on) {
        layout.setShown(p, on);
        dirty = true;
        refreshVisibility();
        onChanged.run();
    }

    public void resetLayout() {
        layout.reset();
        dirty = true;
        refreshVisibility();
        place();
        onChanged.run();
    }

    private void refreshVisibility() {
        refreshing = true;
        for (Panel p : Panel.values()) {
            boxes.get(p).setVisible(allowed && layout.isShown(p));
            checks.get(p).setChecked(layout.isShown(p));
        }
        refreshing = false;
    }

    /** a drag of {@code dx, dy} (stage units, y up): moves the panel and keeps it inside the area */
    void dragBy(Panel p, float dx, float dy) {
        VisTable box = boxes.get(p);
        float x = box.getX() + dx;
        float yTop = areaH - (box.getY() + dy + box.getHeight());
        layout.moveTo(p, x, yTop, box.getWidth(), box.getHeight(), areaW, areaH);
        place(p);
    }

    // ---- content and placement -------------------------------------------------------------------------------------

    /** refreshes what the visible panels say; {@code men} are the marks of the manager's side (may be empty) */
    public void update(MatchStats stats, int year, List<MatchMarks.Mark> men) {
        for (Panel p : Panel.values()) {
            if (!layout.isShown(p)) {
                continue;
            }
            VisTable body = bodies.get(p);
            body.clear();
            if (p == Panel.MEN) {
                fillMen(body, men);
            } else {
                fillStats(body, p, stats, year);
            }
            boxes.get(p).pack();
        }
        place();
    }

    private void fillStats(VisTable body, Panel p, MatchStats stats, int year) {
        VisLabel home = new WrapLabel(homeName);
        home.setEllipsis(true);
        home.setColor(UiTheme.color("ticker.ink.soft"));
        VisLabel away = new WrapLabel(awayName);
        away.setEllipsis(true);
        away.setColor(UiTheme.color("ticker.ink.soft"));
        float side = UiTheme.size("col.mid");
        body.add(home).width(side).right();
        body.add().width(UiTheme.size("col.label") * 0.6f);
        body.add(away).width(side).left().row();
        List<MatchStats.Row> shown = MatchStats.rows(year);
        boolean any = false;
        for (MatchStats.Row row : rowsOf(p)) {
            if (!shown.contains(row) || stats.value(row, true) == MatchStats.UNKNOWN
                    || stats.value(row, false) == MatchStats.UNKNOWN) {
                continue;
            }
            any = true;
            int h = stats.value(row, true);
            int a = stats.value(row, false);
            boolean thin = row == MatchStats.Row.POSSESSION && StatsStrip.tooFewTouches(stats); // MATCH-UX-6
            body.add(thin ? dash() : value(h, row.percent(), h > a)).right().padRight(UiTheme.space("xs"));
            VisLabel label = new WrapLabel(LanguageModLoader.getValue(row.labelKey()));
            label.setColor(UiTheme.color("ticker.ink.soft"));
            label.setEllipsis(true);
            label.setAlignment(Align.center);
            body.add(label).width(UiTheme.size("col.label") * 0.6f);
            body.add(thin ? dash() : value(a, row.percent(), a > h)).left().padLeft(UiTheme.space("xs")).row();
        }
        if (!any) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("watch_panel_no_count"));
            none.setWrap(true);
            none.setColor(UiTheme.color("ticker.ink.soft"));
            body.add(none).colspan(3).growX().width(side * 2 + UiTheme.size("col.label") * 0.6f).row();
        }
    }

    /** MATCH-UX-9: a stat as the panel prints it; a percentage is clamped to 0-100, never "-1%" */
    static String valueText(int v, boolean percent) {
        return percent ? Math.max(0, Math.min(100, v)) + "%" : String.valueOf(v);
    }

    private static VisLabel dash() {
        VisLabel l = new WrapLabel(LanguageModLoader.getValue("watch_strip_unknown"));
        l.setColor(UiTheme.color("ticker.ink.soft"));
        return l;
    }

    private static VisLabel value(int v, boolean percent, boolean leads) {
        VisLabel l = new WrapLabel(valueText(v, percent));
        l.setColor(UiTheme.color(leads ? "ticker.ink" : "ticker.ink.soft"));
        return l;
    }

    private void fillMen(VisTable body, List<MatchMarks.Mark> men) {
        if (men.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("watch_panel_men_none"));
            none.setColor(UiTheme.color("ticker.ink.soft"));
            body.add(none).left().row();
            return;
        }
        for (MatchMarks.Mark m : men) {
            VisLabel name = new WrapLabel(surnameOf.apply(m.ref()));
            name.setColor(UiTheme.color("ticker.ink"));
            name.setEllipsis(true);
            body.add(name).width(UiTheme.size("col.mid")).left().padRight(UiTheme.space("xs"));
            String word = LanguageModLoader.getValue(MARK_WORDS[Math.max(1, Math.min(5, m.band())) - 1]);
            String figure = String.valueOf(Math.round(m.mark())); // shown only with "Show figures" on
            body.add(PerceptionCard.verdict(word, m.stars(), figure, false)).left().row();
        }
    }

    /** places every panel for an area of {@code areaW x areaH} stage units (the window over the pitch) */
    public void layout(float areaW, float areaH) {
        this.areaW = Math.max(1f, areaW);
        this.areaH = Math.max(1f, areaH);
        for (VisTable box : boxes.values()) {
            box.pack();
        }
        place();
    }

    private void place() {
        for (Panel p : Panel.values()) {
            place(p);
        }
        menu.pack();
        menu.setPosition(Math.max(0f, areaW - menu.getWidth() - UiTheme.space("sm")), UiTheme.space("sm"));
    }

    private void place(Panel p) {
        VisTable box = boxes.get(p);
        float w = box.getWidth();
        float h = box.getHeight();
        box.setPosition(Math.round(layout.x(p, w, areaW)), Math.round(areaH - h - layout.yFromTop(p, h, areaH)));
    }

    // ---- tests -----------------------------------------------------------------------------------------------------

    VisTable box(Panel p) {
        return boxes.get(p);
    }

    VisTable menuTable() {
        return menu;
    }
}
