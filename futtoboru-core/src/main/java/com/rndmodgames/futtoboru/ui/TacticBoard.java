package com.rndmodgames.futtoboru.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.VisUI;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.LanguageModLoader;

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
            FOE = "tactic-foe-", MAN = "tactic-man-", ROLE = "tactic-role-", FIT = "tactic-fit-", MARK = "tactic-mark-";

    /** One place of the shape: where it stands and what to write on its disc (all text is read from the model). */
    public record Slot(int index, double depth, double lateral, String place, String man, String role, Long manId,
            int fit, List<Mark> marks) {
        public Slot {
            marks = marks == null ? List.of() : List.copyOf(marks);
        }

        /** a slot nobody judges (no fit band, no glow) */
        public Slot(int index, double depth, double lateral, String place, String man, String role) {
            this(index, depth, lateral, place, man, role, null, 0, List.of());
        }

        public Slot(int index, double depth, double lateral, String place, String man, String role, Long manId) {
            this(index, depth, lateral, place, man, role, manId, 0, List.of());
        }

        public Slot(int index, double depth, double lateral, String place, String man, String role, int fit) {
            this(index, depth, lateral, place, man, role, null, fit, List.of());
        }

        public Slot(int index, double depth, double lateral, String place, String man, String role, Long manId,
                int fit) {
            this(index, depth, lateral, place, man, role, manId, fit, List.of());
        }
    }

    /** TB-08: a small mark on a disc: the glyph shown and the language key of the word its tooltip says (no numbers) */
    public record Mark(String id, String glyph, String tipKey) {
    }

    /**
     * TB-03: one man of the squad as the board knows him: the band he gets in each of the eleven places (1 unsuited ..
     * 5 natural, from the model, never worked out here) and his stars there as his observer sees them.
     */
    public record Man(Long id, String name, int placedSlot, List<Integer> bands,
            List<PerceptionStars.Rating> stars) {
        public Man {
            bands = List.copyOf(bands);
            stars = List.copyOf(stars);
        }

        /** @return his band in a place (0 when the model has none) */
        public int band(int slot) {
            return slot >= 0 && slot < bands.size() ? bands.get(slot) : 0;
        }

        /** @return his stars in a place (none when unknown) */
        public PerceptionStars.Rating rating(int slot) {
            return slot >= 0 && slot < stars.size() ? stars.get(slot) : PerceptionStars.NONE;
        }

        /** @return the place he does best (the first of the best), or his own when placed */
        public int bestSlot() {
            if (placedSlot >= 0) {
                return placedSlot;
            }
            int best = 0;
            for (int i = 1; i < bands.size(); i++) {
                if (bands.get(i) > bands.get(best)) {
                    best = i;
                }
            }
            return best;
        }
    }

    /**
     * TB-07: where the engine puts a man in the two phases of the ball (attack: his side has it; defend: the other
     * side has it), as depth and lateral in the same frame as a {@link Slot}; {@code marks}: he marks his man.
     */
    public record PhaseSpot(double attackDepth, double attackLateral, double defendDepth, double defendLateral,
            boolean marks) {
    }

    /**
     * TB-09: one man of the next opponent's expected eleven: where he stands in HIS frame (depth 0 = his own goal),
     * the name as the player knows him, his stars as the club's scouts see them (unseen: no stars, never a number) and
     * whether the scout report names him a danger man.
     */
    public record Foe(int slot, double depth, double lateral, String name, PerceptionStars.Rating stars,
            boolean danger) {
    }

    /** TB-09: the opposition overlay: the men, or (when {@code why} is set) the muted line saying why there is none */
    public record Opposition(List<Foe> men, String why) {
        public Opposition {
            men = men == null ? List.of() : List.copyOf(men);
        }

        public static Opposition none(String why) {
            return new Opposition(List.of(), why);
        }

        public boolean available() {
            return why == null && !men.isEmpty();
        }
    }

    /** TB-07: what the board shows: the shape's own spots, or the spots of a phase of play. */
    public enum View { SHAPE, ATTACK, DEFEND }

    /**
     * What the board draws: the shape's name, its eleven slots and the squad's fit in each of them. TB-07:
     * {@code phases} the per-slot phase spots (empty: the shape has none).
     */
    public record Model(String shape, List<Slot> slots, List<Man> squad, List<PhaseSpot> phases, Color shirt,
            TacticOverlay overlay) {
        public Model {
            overlay = overlay == null ? TacticOverlay.NONE : overlay;
            slots = List.copyOf(slots);
            squad = List.copyOf(squad);
            phases = phases == null || phases.size() != slots.size() ? List.of() : List.copyOf(phases);
        }

        public Model(String shape, List<Slot> slots, List<Man> squad, List<PhaseSpot> phases, Color shirt) {
            this(shape, slots, squad, phases, shirt, null);
        }

        public Model(String shape, List<Slot> slots, List<Man> squad, List<PhaseSpot> phases) {
            this(shape, slots, squad, phases, null, null);
        }

        public Model(String shape, List<Slot> slots, List<Man> squad) {
            this(shape, slots, squad, List.of(), null, null);
        }

        public Model(String shape, List<Slot> slots) {
            this(shape, slots, List.of(), List.of(), null, null);
        }

        /** TB-R2: the same board in a club's shirt colour (the kit data; null: the skin's own disc colour) */
        public Model withShirt(Color shirt) {
            return new Model(shape, slots, squad, phases, shirt, overlay);
        }

        /** TACUI-DRAW: the same board with what the chosen steps mean drawn on the pitch */
        public Model withOverlay(TacticOverlay overlay) {
            return new Model(shape, slots, squad, phases, shirt, overlay);
        }

        /** @return true when the engine has phase spots for this shape */
        public boolean hasPhases() {
            return !phases.isEmpty();
        }
    }


    /** TB-R2: how long a token takes to slide to its new place after a swap */
    public static final float SWAP_SECONDS = 0.15f;

    private final Model model;
    private final List<TokenActor> discs = new ArrayList<>();
    private final TokenArt art = new TokenArt();
    private int cursorSlot = -1, heldSlot = -1;
    /** TB-R2: where the men stood before a swap (by man id, board coordinates): the tokens slide from there */
    private java.util.Map<Long, float[]> slideFrom = new java.util.HashMap<>();
    private Man focus;
    private View view = View.SHAPE;
    private final List<VisTable> foes = new ArrayList<>();
    private final List<VisLabel> foeLabels = new ArrayList<>();
    private Opposition opposition;
    private TacticBoardSkins.Skin skin;
    /** TB-R1: the pitch texture of the skin shown (made on the first draw, on the render thread) */
    private final PitchTexture pitch = new PitchTexture();

    public TacticBoard(Model model) {
        this.model = model;
        TacticBoardSkins looks = TacticBoardSkins.shipped();
        this.skin = looks.choose(TacticBoardSkins.savedPick(),
                com.rndmodgames.futtoboru.engine.positions.PlaceWords.today());
        setName(NAME);
        setTransform(false);
        for (Slot s : model.slots()) {
            TokenActor token = new TokenActor(art, s.index(), s.place(), s.man(), s.role(), s.marks(), false);
            discs.add(token);
            addActor(token);
        }
        setSkin(skin);
        focus(null);
    }

    /** the band (0..5) place {@code i} shows: the focused man's there, else the man standing in it */
    public int bandAt(int i) {
        return focus != null ? focus.band(i) : model.slots().get(i).fit();
    }

    /**
     * TB-03: glow every place by how this man would do there (a man dragged or picked in the squad list); null goes
     * back to the men standing in the places.
     */
    public void focus(Man man) {
        this.focus = man;
        for (int i = 0; i < discs.size(); i++) {
            int band = bandAt(i);
            discs.get(i).setBand(band, band >= 1
                    ? LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.team.SlotFit.wordKey(band)) : "");
        }
        invalidateHierarchy();
    }

    /** TB-11: the look of the board now */
    public TacticBoardSkins.Skin skin() {
        return skin;
    }

    /** TB-11: shows the board in another skin (colours only; nothing moves) */
    public void setSkin(TacticBoardSkins.Skin next) {
        if (next == null) {
            return;
        }
        if (next != skin) {
            pitch.dispose(); // the texture of the old skin goes now; the new one is made at the next draw
        }
        skin = next;
        TokenActor.Look look = look();
        for (TokenActor t : discs) {
            t.setLook(look);
        }
        mark(cursorSlot, heldSlot);
        invalidateHierarchy();
    }

    /** TB-R2: the colours of a token on this skin: the shirt (faded into the ground on chalk), plate, ink and accent */
    public TokenActor.Look look() {
        Color ground = skin.ground().color();
        Color shirt = model.shirt() != null ? model.shirt().cpy()
                : skin.discFill() != null ? skin.discFill().color() : UiTheme.color("text.muted");
        if (skin.shirtFade() > 0f) {
            shirt = TokenLayout.faded(shirt, skin.runoff() != null ? skin.runoff().color() : ground, skin.shirtFade());
        }
        return new TokenActor.Look(shirt, ground, skin.plate().color(), skin.plateInk().color(),
                UiTheme.color("board.accent"), UiTheme.color("state.warning"), skin.glowAdditive());
    }

    /** TB-R2: the glow a place shows now: its band's colour and blend on this skin; null for no band */
    public TokenLayout.Glow glowAt(int i) {
        return TokenLayout.glow(bandAt(i), skin.glowAdditive());
    }

    private VisLabel label(String name, String text, String color) {
        VisLabel l = new DiscLabel(text == null ? "" : text);
        l.setWrap(false);
        l.setName(name);
        l.setEllipsis(true);
        l.setAlignment(Align.center);
        l.setColor(UiTheme.color(color));
        return l;
    }

    public Model model() {
        return model;
    }

    /**
     * TB-09: draws the next opponent's eleven as faint discs mirrored on the far half (their goal at the top, their
     * front line at the middle of the board); null or an unavailable overlay removes them. Read only: they take no touch.
     */
    public void setOpposition(Opposition o) {
        for (VisTable f : foes) {
            f.remove();
        }
        foes.clear();
        foeLabels.clear();
        opposition = o != null && o.available() ? o : null;
        if (opposition != null) {
            for (Foe m : opposition.men()) {
                VisTable d = new VisTable();
                d.setName(FOE + m.slot());
                d.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.disabled);
                d.setBackground(CompetitionUi.card(UiTheme.color(m.danger() ? "state.warning" : "text.muted")));
                d.pad(UiTheme.space("xxs"));
                d.getColor().a = 0.5f;
                VisLabel name = label(FOE + "name-" + m.slot(),
                        (m.danger() ? LanguageModLoader.getValue("tb_opp_danger_g") + " " : "") + m.name(),
                        m.danger() ? "state.warning" : "text.secondary");
                foeLabels.add(name);
                d.add(name).row();
                Actor stars = m.stars().seen()
                        ? com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(m.stars())
                        : label(FOE + "stars-" + m.slot(), LanguageModLoader.getValue("tb_opp_unseen"), "text.muted");
                d.add(stars).row();
                foes.add(d);
                addActor(d);
            }
        }
        invalidateHierarchy();
    }

    public Opposition opposition() {
        return opposition;
    }

    /** TB-09: the ghost disc of the opponent's man in {@code slot} (null when the overlay is off) */
    public Actor foe(int slot) {
        for (VisTable f : foes) {
            if (f.getName().equals(FOE + slot)) {
                return f;
            }
        }
        return null;
    }

    /** TB-02: the token of place {@code index} (the drag source and target of the editing panel) */
    public Actor disc(int index) {
        return discs.get(index);
    }

    /** TB-R2: the token of place {@code index} */
    public TokenActor token(int index) {
        return discs.get(index);
    }

    /**
     * TB-R2: after a swap the tokens slide (0.15 s) from where the same men stood on the board {@code old} to their new
     * places. Only men who moved slide; call before the first layout.
     */
    public void slideFrom(TacticBoard old) {
        slideFrom = new java.util.HashMap<>();
        if (old == null) {
            return;
        }
        if (old.getWidth() <= 0f) { // not laid out yet: it still owes its own slides
            slideFrom.putAll(old.slideFrom);
            return;
        }
        for (Slot s : old.model.slots()) {
            TokenActor t = old.discs.get(s.index());
            if (s.manId() != null && t.getWidth() > 0f) {
                slideFrom.put(s.manId(), new float[] { t.getX(), t.getY() });
            }
        }
    }

    /** TB-02: marks the place the keyboard stands on and the one whose man was picked up (-1: none) */
    public void mark(int cursor, int held) {
        cursorSlot = cursor;
        heldSlot = held;
        for (int i = 0; i < discs.size(); i++) {
            discs.get(i).setState(i == cursor && i != held, i == held);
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

    /** TB-07: shows the shape's spots or a phase's; a shape without phase spots stays on its own */
    public void setView(View v) {
        View next = v == null || !model.hasPhases() ? View.SHAPE : v;
        if (next != view) {
            view = next;
            invalidateHierarchy();
        }
    }

    public View view() {
        return view;
    }

    /** TB-07: the depth of a slot in the view shown */
    public double depthOf(Slot s) {
        if (view == View.SHAPE) {
            return s.depth();
        }
        PhaseSpot p = model.phases().get(s.index());
        return view == View.ATTACK ? p.attackDepth() : p.defendDepth();
    }

    /** TB-07: the lateral of a slot in the view shown */
    public double lateralOf(Slot s) {
        if (view == View.SHAPE) {
            return s.lateral();
        }
        PhaseSpot p = model.phases().get(s.index());
        return view == View.ATTACK ? p.attackLateral() : p.defendLateral();
    }

    /** centre of a slot inside the board, in board coordinates (y up) */
    float centreX(Slot s) {
        return xAt(lateralOf(s));
    }

    float centreY(Slot s) {
        return yAt(depthOf(s));
    }

    /** REV65-11: the lateral a drag of {@code dx} pixels to the right moves a disc by (positive: to the left) */
    public double lateralDelta(float dx) {
        float span = fit().pitchW() * PitchGeometry.LATERAL_REACH;
        return span <= 0 ? 0 : -dx / span;
    }

    /** REV65-11: the depth a drag of {@code dy} pixels up the board moves a disc by (positive: toward the goal attacked) */
    public double depthDelta(float dy) {
        float span = fit().pitchH() * (PitchGeometry.FRONT_AT - PitchGeometry.KEEPER_AT);
        return span <= 0 ? 0 : dy / span;
    }

    /** TB-R1: the full pitch (68 x 105 m plus run-off) fitted into the board's box */
    public PitchGeometry.Fit fit() {
        return PitchGeometry.fit(getWidth(), getHeight());
    }

    private float pixelsPerUnit() {
        com.badlogic.gdx.scenes.scene2d.Stage st = getStage();
        return st == null || st.getViewport().getWorldHeight() <= 0 ? 1f
                : st.getViewport().getScreenHeight() / st.getViewport().getWorldHeight();
    }

    @Override
    protected void setStage(com.badlogic.gdx.scenes.scene2d.Stage stage) {
        if (stage == null) {
            pitch.dispose(); // off the screen: the texture goes with it
            art.dispose();
        }
        super.setStage(stage);
    }

    /** TB-R1: frees the pitch texture (the screen's dispose) */
    public void dispose() {
        pitch.dispose();
        art.dispose();
    }

    private float xAt(double lateral) {
        return PitchGeometry.xOfLateral(fit(), lateral);
    }

    private float yAt(double depth) {
        return PitchGeometry.yOfDepth(fit(), depth);
    }

    @Override
    public void layout() {
        float w = getWidth();
        float h = getHeight();
        // a token is as wide as the closest two places of one row allow
        float gap = fit().pitchW() * 0.20f;
        for (Slot a : model.slots()) {
            for (Slot b : model.slots()) {
                if (a.index() < b.index() && Math.abs(depthOf(a) - depthOf(b)) < 0.12) {
                    gap = Math.min(gap, Math.abs(centreX(a) - centreX(b)));
                }
            }
        }
        float pad = UiTheme.space("xxs");
        // TB-05 (D31): a token is never wider than the gap, so two close places (4-2-4's strikers on a narrow board)
        // don't overlap; its words shrink and ellipsise instead
        float dw = Math.max(1f, gap - pad);
        for (int i = 0; i < discs.size(); i++) {
            TokenActor d = discs.get(i);
            Slot s = model.slots().get(i);
            d.arrange(dw);
            float x = Math.max(0, Math.min(w - dw, centreX(s) - dw / 2f));
            float y = Math.max(0, Math.min(h - d.getHeight(), centreY(s) - d.discCentreY()));
            float[] from = s.manId() == null ? null : slideFrom.remove(s.manId());
            if (from != null && (Math.abs(from[0] - x) > 0.5f || Math.abs(from[1] - y) > 0.5f)) {
                d.setPosition(from[0], from[1]);
                d.clearActions();
                d.addAction(com.badlogic.gdx.scenes.scene2d.actions.Actions.moveTo(x, y, SWAP_SECONDS,
                        com.badlogic.gdx.math.Interpolation.smooth));
            } else if (d.getActions().size == 0) {
                d.setPosition(x, y);
            }
        }
        layoutFoes(w, h, pad);
    }

    /** FIX-UXWALKER: the font floor of a disc word on a narrow board (below it the word ellipsises) */
    private static final float MIN_FONT = 0.3f; // at 2560 the font is twice its 1280 size on the same logical board, so 0.5 was too high

    /**
     * FIX-UXWALKER: a disc word that shrinks its font to the cell it was given (down to {@link #MIN_FONT}) instead of
     * ending in "..."; it works from the unscaled width, so it holds when the font's own scale changes later.
     */
    private static final class DiscLabel extends WrapLabel {
        private float cell = -1f;

        DiscLabel(CharSequence text) {
            super(text);
        }

        void fit(float width) {
            if (width != cell) {
                cell = width;
                invalidate();
            }
        }

        private float natural() {
            float sx = getFontScaleX();
            return sx == 0f ? 0f : super.getPrefWidth() / sx;
        }

        private float target() {
            float nat = natural();
            return cell > 0f && nat > cell ? Math.max(MIN_FONT, (cell - 1f) / nat) : 1f;
        }

        @Override
        public float getPrefWidth() {
            float t = target();
            return natural() * t;
        }

        @Override
        public void layout() {
            float t = target();
            if (Math.abs(t - getFontScaleX()) > 0.001f) {
                setFontScale(t);
            }
            super.layout();
        }
    }

    /** TB-09: the ghosts stand mirrored in the upper half: their goal line at the top, their front line short of the halfway line */
    private void layoutFoes(float w, float h, float pad) {
        if (opposition == null) {
            return;
        }
        PitchGeometry.Fit fit = fit();
        float dw = Math.max(1f, fit.pitchW() / 6f);
        for (int i = 0; i < foes.size(); i++) {
            Foe m = opposition.men().get(i);
            VisTable d = foes.get(i);
            d.getCell(foeLabels.get(i)).width(dw - 2 * pad);
            d.invalidate();
            d.setSize(dw, d.getPrefHeight());
            d.validate();
            float cx = xAt(-m.lateral());
            float cy = fit.pitchY() + fit.pitchH() * (1f - PitchGeometry.KEEPER_AT
                    - (float) m.depth() * (PitchGeometry.FRONT_AT - PitchGeometry.KEEPER_AT));
            d.setPosition(Math.max(0, Math.min(w - dw, cx - dw / 2f)),
                    Math.max(0, Math.min(h - d.getHeight(), cy - d.getHeight() / 2f)));
        }
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float saved = batch.getPackedColor();
        Drawable white = VisUI.getSkin().getDrawable("white");
        float a = getColor().a * parentAlpha;
        Color runoff = skin.runoff() != null ? skin.runoff().color() : skin.ground().color();
        batch.setColor(runoff.r, runoff.g, runoff.b, a);
        white.draw(batch, getX(), getY(), getWidth(), getHeight()); // the run-off fills the letterbox too
        PitchGeometry.Fit fit = fit();
        Color none = UiTheme.color("tint.none"); // the texture is drawn as it is
        batch.setColor(none.r, none.g, none.b, a);
        batch.draw(pitch.get(skin, fit.boxH() * pixelsPerUnit()), getX() + fit.boxX(), getY() + fit.boxY(),
                fit.boxW(), fit.boxH());
        drawGlows(batch, a);
        drawOverlay(batch, white, a, fit);
        if (view != View.SHAPE) {
            drawPhase(batch, white, a);
        }
        batch.setPackedColor(saved);
        super.draw(batch, parentAlpha);
    }

    /**
     * TB-R2: one radial glow sprite under each place, tinted by its fit band; added to the ground on a dark skin, laid
     * over it on a light one. The sprite follows its token (it slides with it after a swap).
     */
    private void drawGlows(Batch batch, float a) {
        int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
        for (int i = 0; i < discs.size(); i++) {
            TokenLayout.Glow g = glowAt(i);
            if (g == null) {
                continue;
            }
            TokenActor t = discs.get(i);
            Color c = UiTheme.color(g.token());
            float size = Math.max(t.diameter() * 2.8f, 1f);
            if (g.additive()) {
                batch.setBlendFunction(com.badlogic.gdx.graphics.GL20.GL_SRC_ALPHA, com.badlogic.gdx.graphics.GL20.GL_ONE);
            } else {
                batch.setBlendFunction(src, dst);
            }
            batch.setColor(c.r, c.g, c.b, a * g.alpha());
            batch.draw(art.glowTex(), getX() + t.getX() + t.discCentreX() - size / 2f,
                    getY() + t.getY() + t.discCentreY() - size / 2f, size, size);
        }
        batch.setBlendFunction(src, dst);
    }

    /** TB-07: an arrow from each shape spot to the phase spot, and (defending) a faint line up from a marking man */
    private void drawPhase(Batch batch, Drawable white, float a) {
        Color c = UiTheme.color("text.heading");
        float dot = Math.max(2f, getHeight() / 120f);
        for (Slot s : model.slots()) {
            float x0 = getX() + xAt(s.lateral());
            float y0 = getY() + yAt(s.depth());
            float x1 = getX() + centreX(s);
            float y1 = getY() + centreY(s);
            float len = (float) Math.hypot(x1 - x0, y1 - y0);
            if (len > 3 * dot) {
                batch.setColor(c.r, c.g, c.b, a * 0.8f);
                int n = (int) (len / (2 * dot));
                for (int k = 0; k < n; k++) {
                    float f = (float) k / n;
                    white.draw(batch, x0 + (x1 - x0) * f - dot / 2, y0 + (y1 - y0) * f - dot / 2, dot, dot);
                }
                white.draw(batch, x1 - dot, y1 - dot, 2 * dot, 2 * dot); // the head
            }
            if (view == View.DEFEND && model.phases().get(s.index()).marks()) {
                Color m = UiTheme.color("state.warning");
                batch.setColor(m.r, m.g, m.b, a * 0.35f);
                float top = getY() + yAt(0.95);
                white.draw(batch, x1 - dot / 4, y1, Math.max(1f, dot / 2), Math.max(0, top - y1));
            }
        }
    }

    /** TACUI-DRAW: the shapes of what the chosen steps mean; a dark halo under each stroke keeps it legible on any skin */
    private void drawOverlay(Batch batch, Drawable white, float a, PitchGeometry.Fit fit) {
        Color halo = UiTheme.color("board.surface");
        float t = Math.max(1.5f, fit.scale() * 0.35f);
        for (TacticOverlay.Shape s : model.overlay().shapes()) {
            Color ink = UiTheme.color(s.ink());
            switch (s.kind()) {
            case ZONE -> ring(batch, white, halo, ink, a, fit.x((float) s.x1()), fit.y((float) s.y1()),
                    (float) s.x2() * fit.scale(), t);
            case TARGET -> box(batch, white, halo, ink, a, fit.x((float) s.x1()), fit.y((float) s.y1()),
                    fit.x((float) s.x2()), fit.y((float) s.y2()), t);
            case PRESS_LINE -> dashes(batch, white, halo, ink, a, fit.pitchX(), fit.y((float) s.y1()),
                    fit.pitchX() + fit.pitchW(), fit.y((float) s.y1()), t, true);
            case BACK_LINE -> dashes(batch, white, halo, ink, a, fit.pitchX(), fit.y((float) s.y1()),
                    fit.pitchX() + fit.pitchW(), fit.y((float) s.y1()), t * 0.7f, false);
            case LINK -> {
                Slot from = model.slots().get(s.slot());
                float x0 = centreX(from), y0 = centreY(from);
                float x1 = fit.x((float) s.x2()), y1 = fit.y((float) s.y2());
                dashes(batch, white, halo, ink, a, x0, y0, x1, y1, t * 0.7f, false);
                square(batch, white, halo, ink, a, x1, y1, t * 2.5f);
            }
            }
        }
    }

    /** a stroke between two points in board coordinates (y up; the fit's metres are already board-relative) */
    private void stroke(Batch batch, Drawable white, Color c, float alpha, float x0, float y0, float x1, float y1,
            float t, boolean dashed) {
        batch.setColor(c.r, c.g, c.b, alpha);
        float len = (float) Math.hypot(x1 - x0, y1 - y0);
        float step = dashed ? t * 4f : t;
        int n = Math.max(1, (int) (len / step));
        float dot = dashed ? t * 2.5f : t;
        for (int k = 0; k < n; k += dashed ? 2 : 1) {
            float f = (float) k / n;
            white.draw(batch, getX() + x0 + (x1 - x0) * f - dot / 2, getY() + y0 + (y1 - y0) * f - dot / 2,
                    dashed ? Math.min(dot * 1.6f, step * 1.5f) : dot, dot);
        }
    }

    private void dashes(Batch batch, Drawable white, Color halo, Color ink, float a, float x0, float y0, float x1,
            float y1, float t, boolean dashed) {
        stroke(batch, white, halo, a * 0.6f, x0, y0 - 1, x1, y1 - 1, t + 1, dashed);
        stroke(batch, white, ink, a * 0.95f, x0, y0, x1, y1, t, dashed);
    }

    private void ring(Batch batch, Drawable white, Color halo, Color ink, float a, float cx, float cy, float r,
            float t) {
        for (int pass = 0; pass < 2; pass++) {
            Color c = pass == 0 ? halo : ink;
            batch.setColor(c.r, c.g, c.b, a * (pass == 0 ? 0.6f : 0.95f));
            float d = pass == 0 ? t + 1 : t;
            int n = Math.max(12, (int) (r * 2));
            for (int k = 0; k < n; k++) {
                double ang = Math.PI * 2 * k / n;
                white.draw(batch, getX() + cx + (float) Math.cos(ang) * r - d / 2,
                        getY() + cy + (float) Math.sin(ang) * r - d / 2, d, d);
            }
        }
    }

    private void box(Batch batch, Drawable white, Color halo, Color ink, float a, float x0, float y0, float x1,
            float y1, float t) {
        dashes(batch, white, halo, ink, a, x0, y0, x1, y0, t, false);
        dashes(batch, white, halo, ink, a, x0, y1, x1, y1, t, false);
        dashes(batch, white, halo, ink, a, x0, y0, x0, y1, t, false);
        dashes(batch, white, halo, ink, a, x1, y0, x1, y1, t, false);
    }

    private void square(Batch batch, Drawable white, Color halo, Color ink, float a, float x, float y, float size) {
        batch.setColor(halo.r, halo.g, halo.b, a * 0.6f);
        white.draw(batch, getX() + x - size / 2 - 1, getY() + y - size / 2 - 1, size + 2, size + 2);
        batch.setColor(ink.r, ink.g, ink.b, a * 0.95f);
        white.draw(batch, getX() + x - size / 2, getY() + y - size / 2, size, size);
    }
}
