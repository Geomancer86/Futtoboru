package com.rndmodgames.futtoboru.ui.shell;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.SnapshotArray;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.Separator;
import com.kotcrab.vis.ui.widget.Tooltip;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisTextField;

/**
 * U-20h: the in-game walker of {@link ShellSkin#dressGame}. Every frame, before the game stage draws, it puts the theme
 * on what the screens built with plain VisUI widgets (idempotent: a widget already dressed is skipped at once):
 *
 * <ul>
 * <li>labels in the skin's bitmap font get the theme font of their UiTheme font role, read from the font scale the
 * screen set ({@code display} 1.5 ... {@code small} 0.9); plain white text gets the theme's text colour;</li>
 * <li>buttons: VisUI's toggle style becomes the theme toggle, "blue" the primary, the rest the plain button; check
 * boxes become switches; select boxes, lists, fields and scroll panes the theme's; separators a 1 px hairline; tooltips a
 * small panel; the old dark "button" box a thin rimmed box;</li>
 * <li>data tables (four columns or more, several rows): the header row in the small dim font, every other row a faint
 * band, the row under the mouse in the accent wash, columns of numbers aligned right. Both shapes the screens use are
 * found: one table with a row per line (the squad list), and a column of one-row tables (the league standings).</li>
 * </ul>
 */
final class GameDress {

    static final String DISPLAY = "display";
    static final String TITLE = "title";
    static final String HEADING = "heading";
    static final String SUBHEADING = "subheading";
    static final String BODY = "body";
    static final String SMALL = "small";

    /** the UiTheme scale of the small role (a VisUI "small" label without a scale of its own) */
    private static final float SMALL_ROLE = 0.9f;
    private static final float EPSILON = 0.001f;
    private static final int MIN_COLUMNS = 4;
    private static final int MIN_ROWS = 3;

    private static final Pattern NUMBER = Pattern.compile("[+\\-−]?£?\\d[\\d,.]*%?");

    private final ShellSkin skin;
    /** the tables already looked at, with the shape they had (looked at again when it changes) */
    private final Map<Table, Integer> seen = new WeakHashMap<>();
    private final Vector2 pointer = new Vector2();

    GameDress(ShellSkin skin) {
        this.skin = skin;
    }

    /** the UiTheme font role of a font scale */
    static String role(float scale) {
        if (scale >= 1.45f) {
            return DISPLAY;
        }
        if (scale >= 1.25f) {
            return TITLE;
        }
        if (scale >= 1.15f) {
            return HEADING;
        }
        if (scale >= 1.03f) {
            return SUBHEADING;
        }
        if (scale <= 0.95f) {
            return SMALL;
        }
        return BODY;
    }

    /** whether a cell's text is a number (a count, money, a percentage, a signed difference) */
    static boolean isNumeric(CharSequence text) {
        return text != null && NUMBER.matcher(text.toString().trim()).matches();
    }

    /** a placeholder for "no value" in a number column ("-", empty): it neither makes nor breaks a number column */
    static boolean isBlank(CharSequence text) {
        String t = text == null ? "" : text.toString().trim();
        return t.isEmpty() || t.equals("-") || t.equals("–");
    }

    // ------------------------------------------------------------------ the walk

    void walk(Actor actor) {
        walk(actor, false);
    }

    private void walk(Actor actor, boolean inButton) {
        if (actor instanceof VisCheckBox) {
            VisCheckBox box = (VisCheckBox) actor;
            if (box.getStyle() != skin.gameSwitchStyle && box.getStyle() != skin.switchStyle) {
                box.setStyle(skin.gameSwitchStyle);
                box.setFocusBorderEnabled(false);
                box.getBackgroundImage().setDrawable(skin.gameSwitchStyle.checkBackground);
                box.getTickImage().setDrawable(skin.gameSwitchStyle.tick);
                box.getImageStackCell().size(SWITCH_W, SWITCH_H);
                box.invalidateHierarchy();
            }
            return;
        }
        if (actor instanceof TextButton) {
            dressButton((TextButton) actor);
            return;
        }
        if (actor instanceof SelectBox) {
            SelectBox<?> select = (SelectBox<?>) actor;
            if (select.getStyle() != skin.gameSelectStyle && select.getStyle() != skin.selectStyle) {
                select.setStyle(skin.gameSelectStyle);
                select.getList().validate();
            }
            return;
        }
        if (actor instanceof ScrollPane) {
            ScrollPane scroll = (ScrollPane) actor;
            ScrollPane.ScrollPaneStyle style = scroll.getStyle();
            if (style != skin.scrollStyle && style != skin.scrollBareStyle && style != skin.selectStyle.scrollStyle) {
                // the game screen's own scroll panes have no background: keep them bare
                scroll.setStyle(style.background == null ? skin.scrollBareStyle : skin.scrollStyle);
            }
            if (scroll.getActor() != null) {
                walk(scroll.getActor(), inButton);
            }
            return;
        }
        if (actor instanceof VisTextField) {
            VisTextField field = (VisTextField) actor;
            if (field.getStyle() != skin.gameTextFieldStyle && field.getStyle() != skin.textFieldStyle) {
                field.setStyle(skin.gameTextFieldStyle);
                field.setFocusBorderEnabled(false);
            }
            return;
        }
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.ui.List) {
            com.badlogic.gdx.scenes.scene2d.ui.List<?> list = (com.badlogic.gdx.scenes.scene2d.ui.List<?>) actor;
            if (list.getStyle() != skin.gameListStyle && list.getStyle() != skin.listStyle) {
                list.setStyle(skin.gameListStyle);
            }
            return;
        }
        if (actor instanceof LinkLabel) {
            LinkLabel link = (LinkLabel) actor;
            if (link.getStyle() != skin.linkStyle) {
                link.setStyle(skin.linkStyle);
            }
            return;
        }
        if (actor instanceof Label) {
            dressLabel((Label) actor, inButton);
            return;
        }
        if (actor instanceof Separator) {
            Separator separator = (Separator) actor;
            if (skin.separatorStyle != null && separator.getStyle() != skin.separatorStyle
                    && restyle(separator, skin.separatorStyle)) {
                separator.invalidateHierarchy();
            }
            Color tint = skin.dividerTint;
            if (tint != null && !actor.getColor().equals(tint)) {
                actor.setColor(tint);
            }
            return;
        }
        if (actor instanceof Tooltip) {
            Tooltip tip = (Tooltip) actor;
            if (skin.tooltipBackground != null && tip.getBackground() != skin.tooltipBackground) {
                tip.setBackground(skin.tooltipBackground);
            }
        }
        if (actor instanceof Table && !(actor instanceof Window) && !(actor instanceof Tooltip)) {
            Table table = (Table) actor;
            if (table.getBackground() != null && table.getBackground() == skin.visButton && skin.box != null) {
                table.setBackground(skin.box);
            }
            look(table);
        }
        if (actor instanceof Group) {
            boolean button = inButton || actor instanceof Button;
            SnapshotArray<Actor> children = ((Group) actor).getChildren();
            Actor[] items = children.begin();
            for (int i = 0, n = children.size; i < n; i++) {
                walk(items[i], button);
            }
            children.end();
        }
    }

    /** VisUI's Separator has no setStyle: its style field is set directly (VisUI's own is 4 px thick, a bar) */
    private static java.lang.reflect.Field separatorStyleField;
    private static boolean separatorStyleMissing;

    /** gives {@code separator} {@code style} (the 1 px hairline); false when the field cannot be reached */
    static boolean restyle(Separator separator, Separator.SeparatorStyle style) {
        if (separatorStyleMissing) {
            return false;
        }
        try {
            if (separatorStyleField == null) {
                java.lang.reflect.Field f = Separator.class.getDeclaredField("style");
                f.setAccessible(true);
                separatorStyleField = f;
            }
            separatorStyleField.set(separator, style);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            separatorStyleMissing = true; // keep VisUI's separator, tinted
            return false;
        }
    }

    private static final int SWITCH_W = 40;
    private static final int SWITCH_H = 20;

    private void dressButton(TextButton button) {
        Button.ButtonStyle style = button.getStyle();
        if (skinRanked(style)) {
            return;
        }
        if (style == skin.visToggle) {
            button.setStyle(skin.gameToggleStyle);
        } else if (style == skin.visBlue) {
            button.setStyle(skin.gamePrimaryStyle);
        } else {
            button.setStyle(skin.gameButtonStyle);
        }
        if (button instanceof VisTextButton) {
            ((VisTextButton) button).setFocusBorderEnabled(false);
        }
    }

    private boolean skinRanked(Button.ButtonStyle style) {
        return style == skin.gameButtonStyle || style == skin.gameToggleStyle || style == skin.gamePrimaryStyle
                || style == skin.gameQuietStyle || style == skin.navStyle || style == skin.buttonStyle
                || style == skin.buttonFocusStyle || style == skin.primaryStyle || style == skin.primaryFocusStyle
                || style == skin.quietStyle || style == skin.quietFocusStyle || style == skin.segmentStyle
                || style == skin.tabStyle || style == skin.dangerStyle || style == skin.chipStyle
                || style == skin.stepStyle || style == skin.stepDoneStyle;
    }

    /** the font of the label's role, its scale back to the font's own, plain white text in the theme text */
    private void dressLabel(Label label, boolean inButton) {
        if (label.getUserObject() == ShellSkin.KEEP_FONT) {
            return;
        }
        LabelStyle style = label.getStyle();
        BitmapFont font = style.font;
        float scale = label.getFontScaleX();
        if (font == skin.skinFont) {
            float roleScale = style == skin.visSmallLabel && Math.abs(scale - 1f) < EPSILON ? SMALL_ROLE : scale;
            BitmapFont target = label.getUserObject() == ShellSkin.MONEY ? skin.gameMoneyFont(roleScale)
                    : skin.gameRoleFont(roleScale);
            if (target != skin.skinFont) { // no FreeType (a headless run): leave the bitmap font as it is
                label.setStyle(skin.restyle(style, target));
                fixScale(label, target);
            }
        } else if (skin.isGameFont(font)) {
            if (Math.abs(scale - 1f) > EPSILON && Math.abs(scale - skin.baseScale(font)) > EPSILON) {
                // a role scale the screen set after the label was dressed (a heading updated in place)
                BitmapFont target = label.getUserObject() == ShellSkin.MONEY ? skin.gameMoneyFont(scale)
                        : skin.gameRoleFont(scale);
                if (target != font) {
                    label.setStyle(skin.restyle(style, target));
                }
                fixScale(label, target);
            } else if (Math.abs(scale - skin.baseScale(font)) > EPSILON) {
                fixScale(label, font);
            }
        }
        if (!inButton) {
            plainText(label);
        }
    }

    /** the label drawn at the font's own scale (a role scale on a FreeType font made at 2x would draw it double) */
    private void fixScale(Label label, BitmapFont font) {
        float base = skin.baseScale(font);
        if (Math.abs(label.getFontScaleX() - base) > EPSILON || Math.abs(label.getFontScaleY() - base) > EPSILON) {
            label.setFontScale(base);
        }
    }

    /** white text (the skin's colour, never set by the screen) in the theme's text colour */
    private void plainText(Label label) {
        Color c = label.getColor();
        Color f = label.getStyle().fontColor;
        if (c.r == 1f && c.g == 1f && c.b == 1f && (f == null || f.r == 1f && f.g == 1f && f.b == 1f)) {
            label.setColor(skin.text.r, skin.text.g, skin.text.b, c.a);
        }
    }

    // ------------------------------------------------------------------ data tables

    /** looks at a table when its shape changed: a grid of data, or the parent of one-row data tables */
    private void look(Table table) {
        int shape = table.getCells().size * 31 + table.getChildren().size;
        Integer before = seen.get(table);
        if (before != null && before == shape) {
            return;
        }
        seen.put(table, shape);
        if (table.getBackground() == null && table.getUserObject() != ShellSkin.KEEP_FONT && isGrid(table)) {
            grid(table);
        }
        rowTables(table);
    }

    private static boolean isGrid(Table table) {
        if (table.getColumns() < MIN_COLUMNS || table.getRows() < MIN_ROWS) {
            return false;
        }
        int labels = 0;
        int actors = 0;
        for (Cell<?> cell : table.getCells()) {
            Actor a = cell.getActor();
            if (a == null) {
                continue;
            }
            actors++;
            if (a instanceof Label) {
                labels++;
            }
        }
        return actors >= MIN_COLUMNS * MIN_ROWS && labels * 10 >= actors * 6;
    }

    /** a grid: header style, numbers right, the bands drawn behind */
    private void grid(Table table) {
        List<List<Cell<?>>> rows = rows(table);
        int header = headerRow(rows, table.getColumns());
        if (header >= 0) {
            for (Cell<?> cell : rows.get(header)) {
                if (cell.getActor() instanceof Label && !(cell.getActor() instanceof LinkLabel)) {
                    header((Label) cell.getActor());
                }
            }
        }
        alignNumbers(rows, header);
        table.setBackground(new RowBands(table, header));
        table.invalidate();
    }

    /** a column of one-row tables of the same shape (a league table): each row its band, the header styled */
    private void rowTables(Table parent) {
        // grouped by their number of cells (a screen can hold a fixtures list and a league table)
        Map<Integer, List<Table>> groups = new java.util.LinkedHashMap<>();
        for (Actor child : parent.getChildren()) {
            if (!(child instanceof Table) || child instanceof Button || child instanceof Window) {
                continue;
            }
            Table t = (Table) child;
            if (t.getUserObject() == ShellSkin.KEEP_FONT) {
                continue; // the screen says this row is not a data-table row (e.g. a fixture line)
            }
            int cells = t.getCells().size;
            if (t.getRows() != 1 || cells < MIN_COLUMNS) {
                continue;
            }
            groups.computeIfAbsent(cells, k -> new ArrayList<>()).add(t);
        }
        for (List<Table> rows : groups.values()) {
            if (rows.size() >= MIN_ROWS) {
                rowGroup(rows);
            }
        }
    }

    private void rowGroup(List<Table> rows) {
        // the header: the first row if all its labels are words (no numbers)
        Table header = null;
        List<Cell<?>> first = new ArrayList<>();
        for (Cell<?> c : rows.get(0).getCells()) {
            first.add(c);
        }
        if (isHeader(first)) {
            header = rows.get(0);
            for (Cell<?> cell : first) {
                if (cell.getActor() instanceof Label && !(cell.getActor() instanceof LinkLabel)) {
                    header((Label) cell.getActor());
                }
            }
        }
        // numbers right, in the rows and in the header above them
        List<List<Cell<?>>> asRows = new ArrayList<>();
        for (Table row : rows) {
            List<Cell<?>> cells = new ArrayList<>();
            for (Cell<?> c : row.getCells()) {
                cells.add(c);
            }
            asRows.add(cells);
        }
        alignNumbers(asRows, header != null ? 0 : -1);
        int index = 0;
        for (Table row : rows) {
            if (row == header) {
                continue;
            }
            if (row.getBackground() == null) {
                row.setBackground(new RowFill(row, index % 2 == 1));
            }
            row.invalidate();
            index++;
        }
    }

    /** the header label: the small font, dim unless the screen coloured it */
    private void header(Label label) {
        if (label.getStyle() != skin.gameHeaderStyle) {
            label.setStyle(skin.gameHeaderStyle);
            label.setFontScale(skin.baseScale(skin.gameSmallFont));
        }
        Color c = label.getColor();
        if (c.r == 1f && c.g == 1f && c.b == 1f || c.r == skin.text.r && c.g == skin.text.g && c.b == skin.text.b) {
            label.setColor(skin.textDim.r, skin.textDim.g, skin.textDim.b, c.a);
        }
    }

    /** the cells of a table by row */
    private static List<List<Cell<?>>> rows(Table table) {
        List<List<Cell<?>>> rows = new ArrayList<>();
        for (Cell<?> cell : table.getCells()) {
            int r = cell.getRow();
            while (rows.size() <= r) {
                rows.add(new ArrayList<>());
            }
            rows.get(r).add(cell);
        }
        return rows;
    }

    /** the first row (of the first two) that spans the table with words only, or -1 */
    private static int headerRow(List<List<Cell<?>>> rows, int columns) {
        for (int r = 0; r < Math.min(2, rows.size()); r++) {
            List<Cell<?>> row = rows.get(r);
            if (row.size() >= columns - 1 && isHeader(row)) {
                return r;
            }
        }
        return -1;
    }

    private static boolean isHeader(List<Cell<?>> row) {
        int words = 0;
        for (Cell<?> cell : row) {
            Actor a = cell.getActor();
            if (a == null) {
                continue;
            }
            if (!(a instanceof Label)) {
                return false;
            }
            CharSequence text = ((Label) a).getText();
            if (isNumeric(text)) {
                return false;
            }
            if (!isBlank(text)) {
                words++;
            }
        }
        return words >= 2;
    }

    /** a column whose cells (under the header) are all numbers or blanks, two at least, is aligned right */
    private static void alignNumbers(List<List<Cell<?>>> rows, int header) {
        int columns = 0;
        for (List<Cell<?>> row : rows) {
            columns = Math.max(columns, row.size());
        }
        for (int c = 0; c < columns; c++) {
            int numbers = 0;
            boolean words = false;
            for (int r = header + 1; r < rows.size() && !words; r++) {
                List<Cell<?>> row = rows.get(r);
                Cell<?> cell = column(row, c);
                if (cell == null || cell.getColspan() > 1) {
                    continue;
                }
                Actor a = cell.getActor();
                if (!(a instanceof Label) || a instanceof LinkLabel) {
                    words |= a != null;
                    continue;
                }
                CharSequence text = ((Label) a).getText();
                if (isNumeric(text)) {
                    numbers++;
                } else if (!isBlank(text)) {
                    words = true;
                }
            }
            if (words || numbers < 2) {
                continue;
            }
            for (int r = Math.max(0, header); r < rows.size(); r++) {
                Cell<?> cell = column(rows.get(r), c);
                if (cell != null && cell.getColspan() == 1 && cell.getActor() instanceof Label) {
                    cell.right();
                    ((Label) cell.getActor()).setAlignment(Align.right);
                }
            }
        }
    }

    /** the cell of a row in column {@code c} (colspans counted) */
    private static Cell<?> column(List<Cell<?>> row, int c) {
        for (Cell<?> cell : row) {
            if (cell.getColumn() == c) {
                return cell;
            }
        }
        return null;
    }

    /** whether the mouse is over {@code actor} and nothing else (a dialog) covers it there */
    private boolean pointerOver(Actor actor) {
        Stage stage = actor.getStage();
        if (stage == null || Gdx.input == null) {
            return false;
        }
        stage.screenToStageCoordinates(pointer.set(Gdx.input.getX(), Gdx.input.getY()));
        float sx = pointer.x;
        float sy = pointer.y;
        actor.stageToLocalCoordinates(pointer);
        if (pointer.x < 0 || pointer.y < 0 || pointer.x >= actor.getWidth() || pointer.y >= actor.getHeight()) {
            return false;
        }
        Actor hit = stage.hit(sx, sy, true);
        return hit == null || hit.isDescendantOf(actor) || actor.isDescendantOf(hit);
    }

    /**
     * The rows of a grid as bands from top to bottom: {@code [top0, bottom0, top1, bottom1...]} in the table's y (up),
     * each band meeting the next halfway between them. {@code minY[r]}/{@code maxY[r]} are the lowest and highest
     * actor edges of row {@code r} (rows from the top); a row without actors has NaN.
     */
    static float[] bands(float[] minY, float[] maxY) {
        int n = minY.length;
        float[] out = new float[n * 2];
        for (int r = 0; r < n; r++) {
            if (Float.isNaN(minY[r])) {
                out[2 * r] = Float.NaN;
                out[2 * r + 1] = Float.NaN;
                continue;
            }
            float top = maxY[r];
            float bottom = minY[r];
            int above = r - 1;
            while (above >= 0 && Float.isNaN(minY[above])) {
                above--;
            }
            int below = r + 1;
            while (below < n && Float.isNaN(minY[below])) {
                below++;
            }
            if (above >= 0) {
                top = (top + minY[above]) / 2f;
            }
            if (below < n) {
                bottom = (bottom + maxY[below]) / 2f;
            }
            out[2 * r] = top;
            out[2 * r + 1] = bottom;
        }
        return out;
    }

    /** the bands behind a grid: every other row faint, the row under the mouse in the accent */
    private final class RowBands extends BaseDrawable {

        private final Table table;
        private final int header;

        RowBands(Table table, int header) {
            this.table = table;
            this.header = header;
        }

        @Override
        public void draw(Batch batch, float x, float y, float width, float height) {
            List<List<Cell<?>>> rows = rows(table);
            int n = rows.size();
            float[] minY = new float[n];
            float[] maxY = new float[n];
            for (int r = 0; r < n; r++) {
                minY[r] = Float.NaN;
                maxY[r] = Float.NaN;
                if (r <= header || rows.get(r).size() < 2) {
                    continue; // the header, a title or a separator across the table
                }
                for (Cell<?> cell : rows.get(r)) {
                    if (cell.getActor() == null) {
                        continue;
                    }
                    float lo = cell.getActorY();
                    float hi = lo + cell.getActorHeight();
                    minY[r] = Float.isNaN(minY[r]) ? lo : Math.min(minY[r], lo);
                    maxY[r] = Float.isNaN(maxY[r]) ? hi : Math.max(maxY[r], hi);
                }
            }
            float[] bands = bands(minY, maxY);
            float hover = Float.NaN;
            if (pointerOver(table)) {
                hover = pointer.y;
            }
            int index = 0;
            for (int r = 0; r < n; r++) {
                float top = bands[2 * r];
                float bottom = bands[2 * r + 1];
                if (Float.isNaN(top)) {
                    continue;
                }
                Drawable fill = !Float.isNaN(hover) && hover <= top && hover >= bottom ? skin.rowHover
                        : index % 2 == 1 ? skin.rowZebra : null;
                if (fill != null) {
                    fill.draw(batch, x, y + bottom, width, top - bottom);
                }
                index++;
            }
        }
    }

    /** the band of a one-row table: faint when it is an odd row, the accent under the mouse */
    private final class RowFill extends BaseDrawable {

        private final Table row;
        private final boolean odd;

        RowFill(Table row, boolean odd) {
            this.row = row;
            this.odd = odd;
        }

        @Override
        public void draw(Batch batch, float x, float y, float width, float height) {
            Drawable fill = pointerOver(row) ? skin.rowHover : odd ? skin.rowZebra : null;
            if (fill != null) {
                fill.draw(batch, x, y, width, height);
            }
        }
    }
}
