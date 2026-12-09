package com.rndmodgames.futtoboru.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;

/**
 * TB-01 (D90): the graphical tactics board, one shared widget (the tactics screen now; the team sheet and the in-match
 * orders later). A pitch with the eleven places of a shape as discs: the era's place word, the picked man's name and a
 * role chip. It holds no rules and draws no random numbers: it renders the {@link Model} it is handed and lays the
 * discs out inside its own box, so it can never reach past it (the overflow guard of {@link UiStage}).
 *
 * <p>Coordinates of a {@link Slot} are the shape's kick-off spots in the team's own frame ({@code depth} 0 = own goal
 * line, 1 = the front line; {@code lateral} -1..1, positive to the left when attacking). The side attacks up the
 * board, so a positive lateral sits on the left of the screen.
 */
public class TacticBoard extends WidgetGroup {

    /** Actor names for the headless tests. */
    public static final String NAME = "tactic-board", DISC = "tactic-disc-", PLACE = "tactic-place-",
            MAN = "tactic-man-", ROLE = "tactic-role-";

    /** One place of the shape: where it stands and what to write on its disc (all text is read from the model). */
    public record Slot(int index, double depth, double lateral, String place, String man, String role, Long manId) {
    }

    /** What the board draws: the shape's name and its eleven slots. */
    public record Model(String shape, List<Slot> slots) {
        public Model {
            slots = List.copyOf(slots);
        }
    }

    /** margins as shares of the board: bottom, the front line's height, and how far a lateral of 1 reaches from the middle */
    private static final float MARGIN_BOTTOM = 0.05f, FRONT = 0.86f, LATERAL_SPAN = 0.46f;

    private final Model model;
    private final List<VisTable> discs = new ArrayList<>();
    private final List<VisLabel> labels = new ArrayList<>();
    private int cursorSlot = -1, heldSlot = -1;

    public TacticBoard(Model model) {
        this.model = model;
        setName(NAME);
        setTransform(false);
        for (Slot s : model.slots()) {
            VisTable disc = new VisTable();
            disc.setName(DISC + s.index());
            disc.setBackground(CompetitionUi.card(UiTheme.color("pitch.line")));
            disc.pad(UiTheme.space("xxs"));
            disc.add(label(PLACE + s.index(), s.place(), "text.muted")).row();
            disc.add(label(MAN + s.index(), s.man(), "text.primary")).row();
            disc.add(label(ROLE + s.index(), s.role(), "text.secondary")).row();
            discs.add(disc);
            addActor(disc);
        }
    }

    private VisLabel label(String name, String text, String color) {
        VisLabel l = new WrapLabel(text == null ? "" : text);
        l.setWrap(false);
        l.setName(name);
        l.setEllipsis(true);
        l.setAlignment(Align.center);
        l.setColor(UiTheme.color(color));
        labels.add(l);
        return l;
    }

    public Model model() {
        return model;
    }

    /** TB-02: the disc of place {@code index} (the drag source and target of the editing panel) */
    public Actor disc(int index) {
        return discs.get(index);
    }

    /** TB-02: marks the place the keyboard stands on and the one whose man was picked up (-1: none) */
    public void mark(int cursor, int held) {
        cursorSlot = cursor;
        heldSlot = held;
        for (int i = 0; i < discs.size(); i++) {
            String key = i == held ? "state.warning" : i == cursor ? "text.heading" : "pitch.line";
            discs.get(i).setBackground(CompetitionUi.card(UiTheme.color(key)));
        }
    }

    public int cursorSlot() {
        return cursorSlot;
    }

    public int heldSlot() {
        return heldSlot;
    }

    @Override
    public float getPrefWidth() {
        return UiTheme.size("tactics.board.w");
    }

    @Override
    public float getPrefHeight() {
        return UiTheme.size("tactics.board.h");
    }

    @Override
    public float getMinWidth() {
        return UiTheme.size("tactics.board.min.w");
    }

    @Override
    public float getMinHeight() {
        return getPrefHeight();
    }

    /** centre of a slot inside the board, in board coordinates (y up) */
    float centreX(Slot s) {
        return getWidth() * (0.5f - (float) s.lateral() * LATERAL_SPAN);
    }

    float centreY(Slot s) {
        return getHeight() * (MARGIN_BOTTOM + (float) s.depth() * (FRONT - MARGIN_BOTTOM));
    }

    @Override
    public void layout() {
        float w = getWidth();
        float h = getHeight();
        // a disc is as wide as the closest two places of one row allow
        float gap = w * 0.20f;
        for (Slot a : model.slots()) {
            for (Slot b : model.slots()) {
                if (a.index() < b.index() && Math.abs(a.depth() - b.depth()) < 0.12) {
                    gap = Math.min(gap, Math.abs(centreX(a) - centreX(b)));
                }
            }
        }
        float pad = UiTheme.space("xxs");
        float dw = Math.max(UiTheme.size("tactics.board.disc.min"), gap - pad);
        for (int i = 0; i < discs.size(); i++) {
            VisTable d = discs.get(i);
            Slot s = model.slots().get(i);
            for (int k = 0; k < 3; k++) {
                d.getCell(labels.get(i * 3 + k)).width(dw - 2 * pad);
            }
            d.invalidate();
            d.setSize(dw, d.getPrefHeight());
            d.validate();
            float x = Math.max(0, Math.min(w - dw, centreX(s) - dw / 2f));
            float y = Math.max(0, Math.min(h - d.getHeight(), centreY(s) - d.getHeight() / 2f));
            d.setPosition(x, y);
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float saved = batch.getPackedColor();
        Drawable white = VisUI.getSkin().getDrawable("white");
        float a = getColor().a * parentAlpha;
        Color grass = UiTheme.color("pitch.grass");
        batch.setColor(grass.r * 0.55f, grass.g * 0.55f, grass.b * 0.55f, a);
        white.draw(batch, getX(), getY(), getWidth(), getHeight());
        Color line = UiTheme.color("pitch.line");
        batch.setColor(line.r, line.g, line.b, a * 0.6f);
        float t = Math.max(1f, getHeight() / 240f);
        float top = getY() + getHeight() * (FRONT + 0.05f);
        white.draw(batch, getX() + 2, getY() + 2, getWidth() - 4, t); // own goal line
        white.draw(batch, getX() + 2, top, getWidth() - 4, t); // halfway line
        white.draw(batch, getX() + 2, getY() + 2, t, top - getY() - 2); // touch lines
        white.draw(batch, getX() + getWidth() - 2 - t, getY() + 2, t, top - getY() - 2);
        float boxW = getWidth() * 0.5f;
        float boxH = getHeight() * 0.16f;
        white.draw(batch, getX() + (getWidth() - boxW) / 2f, getY() + 2, t, boxH); // penalty area
        white.draw(batch, getX() + (getWidth() + boxW) / 2f - t, getY() + 2, t, boxH);
        white.draw(batch, getX() + (getWidth() - boxW) / 2f, getY() + 2 + boxH, boxW, t);
        batch.setPackedColor(saved);
        super.draw(batch, parentAlpha);
    }
}
