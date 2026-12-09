package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Value;

/**
 * QOL2-U2: a data table never reaches outside its scroll viewport. The class of bug (club browser, retained list,
 * candidates, team sheet, match history at 1280x720): a column set with {@code width(x)} is fixed (min = pref = max),
 * so a table whose columns sum to more than the viewport cannot shrink; it keeps its width, is centred in the pane,
 * and the left and right edges are clipped (the first letter of every club, "hurst", a cut "Offer a").
 *
 * <p>The shared fix, three small calls:
 * <ul>
 * <li>{@link #fit(Table)}: after the rows are built, every fixed column may shrink to {@value #SHRINK} of its width
 * when the viewport is narrower (the table is also aligned left, so a table that still cannot fit is cut on the right
 * only, never the left);</li>
 * <li>{@link #pinRight(Cell)}: the action column keeps the right edge and takes the slack;</li>
 * <li>{@link #open(ScrollPane)}: a pane always opens at its left edge (a list rebuilt by a refresh keeps its place
 * down, never sideways).</li>
 * </ul>
 * {@code UiFitGuardTest} walks the screens at both sizes and fails if a cell lies outside its pane's viewport.
 */
public final class UiFit {

    /** how far a fixed column may shrink, as a fraction of its width */
    public static final float SHRINK = 0.6f;

    /** the name of an actor that scrolls sideways on purpose (the squad's attribute columns); the guard skips it */
    public static final String SCROLLS = "fit-scrolls";

    private UiFit() {
    }

    /** a cell that scrolls sideways on purpose (the squad's attribute columns): held in a table the guard skips */
    public static Table scrolling(Actor actor) {
        Table holder = new Table();
        holder.setName(SCROLLS);
        holder.add(actor);
        return holder;
    }

    /** lets every fixed-width column of {@code table} shrink to {@link #SHRINK} of its width, and aligns it left */
    public static <T extends Table> T fit(T table) {
        table.left();
        relaxAll(table);
        table.invalidateHierarchy();
        return table;
    }

    /** the fixed cells of the table and of the tables nested in it (not those of a nested scroll pane) */
    private static void relaxAll(Table table) {
        for (Cell<?> cell : table.getCells()) {
            // the nested table first, so the floor of this cell is the nested table's relaxed minimum
            if (cell.getActor() instanceof Table) {
                relaxAll((Table) cell.getActor());
                ((Table) cell.getActor()).invalidate();
            }
            relax(cell);
        }
    }

    /** a cell with a fixed width ({@code width(x)}) may shrink; any other cell is untouched */
    public static void relax(Cell<?> cell) {
        Value min = cell.getMinWidthValue();
        Value pref = cell.getPrefWidthValue();
        if (min instanceof Value.Fixed && pref instanceof Value.Fixed) {
            float w = pref.get(null);
            if (w > 0f && min.get(null) >= w) {
                cell.minWidth(Math.min(w, Math.max(w * SHRINK, contentFloor(cell.getActor()))));
            }
        }
    }

    /**
     * FIX-UXWALK: how narrow a cell may go for what it holds. A label clips or ellipsises (the walker catches a clipped
     * one) and a wrapped one wraps, so a label column shrinks freely; anything else (the trainer's word and stars, a
     * star rating) is drawn at its own size and would spill into the next column, so its cell keeps its minimum.
     */
    static float contentFloor(Actor actor) {
        if (actor instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout && !(actor instanceof Label)) {
            return ((com.badlogic.gdx.scenes.scene2d.utils.Layout) actor).getMinWidth();
        }
        return 0f;
    }

    /** the action column: at the right edge, taking the slack, so the buttons never float with a name's length */
    public static <T extends Actor> Cell<T> pinRight(Cell<T> cell) {
        return cell.expandX().right();
    }

    /**
     * FIX-FITPANE: the narrowest a cell holding a pane that scrolls only down may go: its content's minimum width plus
     * the pane's bar and frame, never more than {@code width}, read at each layout. A scroll pane asks for no width of
     * its own, so without this the table squeezes it and the pane cuts its content off on the right.
     */
    public static Value narrowestPane(ScrollPane pane, float width) {
        return new Value() {
            @Override
            public float get(Actor context) {
                Actor content = pane.getActor();
                float min = content instanceof com.badlogic.gdx.scenes.scene2d.utils.Layout
                        ? ((com.badlogic.gdx.scenes.scene2d.utils.Layout) content).getMinWidth() : 0f;
                float frame = pane.getScrollBarWidth();
                if (pane.getStyle() != null && pane.getStyle().background != null) {
                    frame += pane.getStyle().background.getLeftWidth() + pane.getStyle().background.getRightWidth();
                }
                return Math.min(width, min + frame);
            }
        };
    }

    /** a pane opens at its left edge */
    public static <T extends ScrollPane> T open(T pane) {
        pane.setScrollX(0f);
        pane.updateVisualScroll();
        return pane;
    }
}
