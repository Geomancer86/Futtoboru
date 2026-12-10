package com.rndmodgames.futtoboru.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;

/**
 * TB-R3: one man of the tactics board's squad list, a clean row of the place word, his name (cut with an ellipsis, never
 * wrapped), his 1-5 stars (D46) and a small dot tinted by his fit band. The panel says which state the row is in (hover
 * is its own). Hover is the lighter surface, selected the soft accent with a bar at the left, lifted (the man held) is
 * faded. No rule lives here.
 */
public class SquadRow extends VisTable {

    /** what the row shows */
    public enum State {
        NORMAL, HOVER, SELECTED, LIFTED
    }

    private final VisLabel place;
    private final VisLabel name;
    private final int band;
    private State state = State.NORMAL;
    private boolean over;
    private boolean selected;
    private boolean lifted;

    /**
     * @param placeWord the short word of his place ("CF"), empty for none
     * @param man his name as the row reads it
     * @param stars his stars where he stands (may be null: none known)
     * @param band his fit band 1 (unsuited) to 5 (natural), 0 for none
     * @param reserve true for a man outside the eleven (his place word is dimmer)
     * @param unavailable true when he cannot play (his name is in the injured colour)
     */
    public SquadRow(String placeWord, String man, Actor stars, int band, boolean reserve, boolean unavailable) {
        this.band = band;
        pad(UiTheme.space("g1"), UiTheme.space("g2"), UiTheme.space("g1"), UiTheme.space("g2"));
        place = new WrapLabel(placeWord == null ? "" : placeWord);
        place.setFontScale(UiTheme.fontScale("board.small"));
        place.setColor(UiTheme.color(reserve ? "board.ink.3" : "board.ink.2"));
        add(place).left().width(UiTheme.size("board.place.w")).padRight(UiTheme.space("g1"));
        name = new WrapLabel(man == null ? "" : man);
        name.setFontScale(UiTheme.fontScale("board.body"));
        name.setEllipsis(true);
        name.setColor(UiTheme.color(unavailable ? "state.injured" : reserve ? "board.ink.2" : "board.ink"));
        add(name).growX().prefWidth(UiTheme.size("col.short")).minWidth(UiTheme.size("col.short")).left();
        if (stars != null) {
            add(stars).right().padLeft(UiTheme.space("g1"));
        }
        Image dot = new Image(VisUI.getSkin().newDrawable("white", dotColour(band)));
        add(dot).size(UiTheme.size("board.dot")).right().padLeft(UiTheme.space("g1"));
        addListener(new ClickListener() {
            @Override
            public void enter(InputEvent event, float x, float y, int pointer, Actor fromActor) {
                if (pointer == -1) {
                    over = true;
                    refresh();
                }
            }

            @Override
            public void exit(InputEvent event, float x, float y, int pointer, Actor toActor) {
                if (pointer == -1) {
                    over = false;
                    refresh();
                }
            }
        });
        refresh();
    }

    private static Color dotColour(int band) {
        return UiTheme.color(band >= 1 && band <= 5 ? "fit.glow." + band : "board.ink.3");
    }

    /** the keyboard cursor or a click is on this row */
    public void setSelected(boolean on) {
        selected = on;
        refresh();
    }

    /** the man is held (picked up): the row fades */
    public void setLifted(boolean on) {
        lifted = on;
        refresh();
    }

    /** the pointer is over the row (the row sets this itself; tests call it) */
    public void setHover(boolean on) {
        over = on;
        refresh();
    }

    /** the state shown: lifted beats selected beats hover */
    public State state() {
        return state;
    }

    /** the place word on the row ("CF") */
    public String placeWord() {
        return place.getText().toString();
    }

    /** the name on the row */
    public String nameText() {
        return name.getText().toString();
    }

    /** the fit band of the dot, 0 for none */
    public int band() {
        return band;
    }

    private void refresh() {
        state = lifted ? State.LIFTED : selected ? State.SELECTED : over ? State.HOVER : State.NORMAL;
        Drawable bg = switch (state) {
            case HOVER -> VisUI.getSkin().newDrawable("white", UiTheme.color("board.surface.2"));
            case SELECTED -> VisUI.getSkin().newDrawable("white", UiTheme.color("board.accent.soft"));
            default -> null;
        };
        setBackground(bg);
        getColor().a = state == State.LIFTED ? UiTheme.size("board.lifted.alpha.pct") / 100f : 1f;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        super.draw(batch, parentAlpha);
        if (state == State.SELECTED) { // the accent bar at the left
            Drawable bar = VisUI.getSkin().newDrawable("white", UiTheme.color("board.accent"));
            batch.setColor(tint(getColor().a * parentAlpha));
            bar.draw(batch, getX(), getY() + UiTheme.space("g1"), UiTheme.size("board.accent.bar"),
                    getHeight() - 2 * UiTheme.space("g1"));
        }
    }

    private static com.badlogic.gdx.graphics.Color tint(float alpha) {
        com.badlogic.gdx.graphics.Color c = UiTheme.color("tint.none").cpy();
        c.a = alpha;
        return c;
    }
}
