package com.rndmodgames.futtoboru.ui;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.UIUtils;
import com.badlogic.gdx.scenes.scene2d.utils.DragAndDrop;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-02 (D90): the editable tactics board, layout A: the squad list on the left, the {@link TacticBoard} pitch in the
 * middle, and two reserved areas (the inspector on the right, the instructions strip below) for later cards. A man is
 * dragged from the squad onto a place (fills or swaps), a disc onto another place (swap) or off the pitch (back to the
 * squad); the same moves run from the keyboard (arrows or Tab to a place or a squad row, Enter to pick, Enter on the
 * target to drop, Esc to cancel, Ctrl+Z to undo). The panel holds no rule: every move goes to the {@link Controller},
 * which answers null (done) or the why line of its refusal, shown under the board.
 */
public class TacticBoardPanel extends VisTable {

    /** Actor names for the headless tests. */
    public static final String NAME = "tactic-panel", SQUAD = "tactic-squad-", STARS = "tactic-squad-stars-", SQUAD_LIST = "tactic-squad-list",
            STATUS = "tactic-board-status", UNDO = "tactic-undo", INSPECTOR_AREA = "tactic-inspector-area",
            OPP = "tactic-opp", OPP_WHY = "tactic-opp-why", PHASES = "tactic-phases", PHASE = "tactic-phase-", PHASE_NONE = "tactic-phase-none",
            STRIP_AREA = "tactic-strip-area", BEST = "tactic-best-", ORDER = "tactic-order-",
            INSPECT_PLACE = "tactic-inspect-place", INSPECT_ROLE = "tactic-inspect-role",
            INSPECT_DUTIES = "tactic-inspect-duties", INSPECT_COMMITTEE = "tactic-inspect-committee",
            INSPECT_OFFSET = "tactic-inspect-offset", OFFSET_RESET = "tactic-offset-reset";

    /** REV65-11: how far one Shift+arrow moves a disc off its spot (shares of half the length / width) */
    public static final double NUDGE_STEP = 0.02;

    /** One man of the squad list: his line, and why he cannot play (null: he can). */
    public record Man(long id, String label, boolean inEleven, String unavailable) {
    }

    /** What the panel draws: the board's model, the squad list and whether moves are allowed (and why not). */
    public record Content(TacticBoard.Model model, List<Man> squad, boolean editable, String readOnlyWhy) {
        public Content {
            squad = List.copyOf(squad);
        }
    }

    /**
     * TB-04: one of the best men for a place: his name, his fit as a word and 1-5 stars, and where he stands in the
     * eleven now ({@code fromSlot} -1: he is out of it).
     */
    public record Candidate(long man, String name, String word,
            com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating stars, int fromSlot, String note) {
    }

    /** TB-04: an individual order of the man of the place; {@code greyedWhy} non-null = not open (the date or why). */
    public record Order(String id, String label, boolean on, String greyedWhy) {
    }

    /**
     * TB-04: what the inspector shows for a place: its word, the role and its duties in words, the man and his orders,
     * the best men for the place, and in committee years the committee's pick ({@code committee} null: not those years).
     */
    public record Inspect(int slot, String place, String role, String duties, String man, List<Order> orders,
            String ordersNote, List<Candidate> best, String committee, String offset, boolean moved) {
        public Inspect {
            orders = List.copyOf(orders);
            best = List.copyOf(best);
        }

        /** an inspector with no word on the disc's place (REV65-11: no offset line) */
        public Inspect(int slot, String place, String role, String duties, String man, List<Order> orders,
                String ordersNote, List<Candidate> best, String committee) {
            this(slot, place, role, duties, man, orders, ordersNote, best, committee, null, false);
        }
    }

    /** The rules side: the team sheet and its legality (the panel asks, never decides). */
    public interface Controller {
        Content content();

        /** TB-04: the inspector's content for a place (null: no inspector) */
        default Inspect inspect(int slot) {
            return null;
        }

        /** TB-09: the next opponent's expected eleven (null: no overlay offered) */
        default TacticBoard.Opposition opposition() {
            return null;
        }

        /** TB-04: gives the man of {@code slot} the order, or takes it off him; null when done, else why not */
        default String toggleOrder(int slot, String orderId) {
            return null;
        }

        /** @return null when {@code man} now plays place {@code slot} (swapping), else why not */
        String place(long man, int slot);

        /** @return null when the men of the two places changed places, else why not */
        String swap(int a, int b);

        /** REV65-11: true when a disc may be dragged off its spot (the board then offers it) */
        default boolean movesDiscs() {
            return false;
        }

        /**
         * REV65-11: moves the disc of {@code slot} by {@code depth} (toward the goal attacked) and {@code lateral} (to
         * the left attacking), shares of half the length and width, within the place's bounds; null when done, else why
         * not
         */
        default String nudge(int slot, double depth, double lateral) {
            return null;
        }

        /** REV65-11: puts the disc of {@code slot} back on its spot; null when done, else why not */
        default String resetOffset(int slot) {
            return null;
        }

        /** @return null when the man of place {@code slot} is off the pitch, else why not */
        String remove(int slot);

        boolean canUndo();

        /** @return the line saying what was undone */
        String undo();

        /** the line after a move that was done (names him), by the last call */
        String lastDone();
    }

    /** What is held: a man of the squad list ({@code slot} -1) or the man of a disc. */
    public record Pick(long man, int slot) {
    }

    private enum Zone {
        SQUAD, PITCH, BEST
    }

    private final Controller controller;
    private final Runnable onChange;
    private final DragAndDrop dnd = new DragAndDrop();
    private Content content;
    public static final String SKINS = "tactic-skins", SKIN = "tactic-skin-", SKIN_LABEL = "tactic-skin-label";
    private TacticBoard board;
    private final List<VisTable> rows = new ArrayList<>();
    private VisScrollPane squadPane;
    private VisLabel status;
    private VisTextButton undo;
    private String statusText = "";
    private Zone zone = Zone.PITCH;
    private int cursor;
    private Pick held;
    private VisTable inspector;
    private Inspect inspected;
    private final List<VisTable> bestRows = new ArrayList<>();
    private int bestCursor;
    private Actor stripContent;

    /** TB-06: the instructions strip shown under the board (the screen owns its rules) */
    public void setStrip(Actor strip) {
        stripContent = strip;
        build();
    }
    private TacticBoard.View view = TacticBoard.View.SHAPE;

    /**
     * @param onChange run after every move that changed the sheet (the screen refreshes its gauges); may be null
     */
    public TacticBoardPanel(Controller controller, Runnable onChange) {
        this.controller = controller;
        this.onChange = onChange;
        setName(NAME);
        dnd.setDragActorPosition(-8f, 8f);
        addCaptureListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if (getStage() != null) {
                    getStage().setKeyboardFocus(TacticBoardPanel.this);
                }
                return false;
            }

            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                boolean ctrl = Gdx.input != null && UIUtils.ctrl();
                boolean shift = Gdx.input != null && UIUtils.shift();
                return key(keycode, ctrl, shift);
            }
        });
        build();
    }

    // ------------------------------------------------------------------------------------------------ building

    private void build() {
        content = controller.content();
        clearChildren();
        dnd.clear();
        rows.clear();
        top().left();

        VisTable squad = new VisTable();
        squad.top().left();
        squad.setName(SQUAD_LIST);
        squad.add(CompetitionUi.dim(LanguageModLoader.getValue("tac_board_squad"))).left().row();
        for (int i = 0; i < content.squad().size(); i++) {
            Man m = content.squad().get(i);
            VisTable row = new VisTable();
            row.setName(SQUAD + m.id());
            row.pad(UiTheme.space("xxs"));
            VisLabel l = new WrapLabel(m.label());
            l.setWrap(true); // FIX-UXWALKER: a long "name (POS) - in the eleven" runs to a second line, never "..."
            l.setColor(UiTheme.color(m.unavailable() != null ? "state.injured" : m.inEleven() ? "text.muted"
                    : "text.primary"));
            // REV65-12: the name beside his stars. REV65-11 (D31): the name asks for no width of its own (it wraps in what
            // the pane gives; its pref is its floor), so the list never wants more than its pane (255 of 182 px at 960x540)
            row.add(l).growX().prefWidth(UiTheme.size("col.short")).minWidth(UiTheme.size("col.short"));
            TacticBoard.Man known = boardMan(m.id()); // TB-23: his stars where he stands, or where he does best
            if (known != null) {
                Actor stars = PerceptionCard.stars(known.rating(known.bestSlot()));
                stars.setName(STARS + m.id());
                row.add(stars).right().padLeft(UiTheme.space("xs"));
            }
            row.row();
            rows.add(row);
            squad.add(row).growX().row();
        }
        squadPane = new VisScrollPane(squad);
        squadPane.setFadeScrollBars(false);
        squadPane.setScrollingDisabled(true, false);
        // TB-05 (D31): the side columns give way to their minimums, so the panel fits a 960x540 window
        add(squadPane).top().left().prefWidth(UiTheme.size("tactics.squad.w"))
                .minWidth(UiTheme.size("tactics.squad.min.w")).height(UiTheme.size("tactics.board.h"))
                .padRight(UiTheme.space("xs"));

        TacticBoard previous = board;
        board = new TacticBoard(content.model());
        board.slideFrom(previous); // TB-R2: the men who moved slide to their places
        for (TacticBoard.Slot s : content.model().slots()) { // TB-04: a click on a disc inspects its place
            board.disc(s.index()).addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    later(() -> select(s.index()));
                }
            });
        }
        add(board).top().left().growX().fillX(); // FIX-UXWALKER: takes the width left, so the discs stay wide
        inspector = new VisTable(); // TB-04
        inspector.setName(INSPECTOR_AREA);
        inspector.top().left();
        add(inspector).top().left().fillX().prefWidth(UiTheme.size("tactics.side.w"))
                .minWidth(UiTheme.size("tactics.side.min.w")).padLeft(UiTheme.space("xs"));
        row();

        add(phaseRow()).left().colspan(3).growX().padTop(UiTheme.space("xxs")).row(); // TB-07
        board.setView(view);
        add(skinRow()).left().colspan(3).growX().padTop(UiTheme.space("xxs")).row(); // TB-11

        VisTable foot = new VisTable(true);
        status = new WrapLabel(statusText);
        status.setName(STATUS);
        status.setWrap(true);
        status.setColor(UiTheme.color("text.secondary"));
        foot.add(status).left().growX().minWidth(WrapLabel.narrowest());
        undo = new VisTextButton(LanguageModLoader.getValue("tac_board_undo"));
        undo.setName(UNDO);
        undo.setDisabled(!controller.canUndo());
        undo.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                later(TacticBoardPanel.this::undoLast);
            }
        });
        foot.add(undo);
        add(foot).left().colspan(2).growX().padTop(UiTheme.space("xxs")).row();
        VisTable strip = new VisTable(); // TB-06: the instructions strip
        strip.setName(STRIP_AREA);
        strip.top().left();
        if (stripContent != null) {
            strip.add(stripContent).left().growX();
        }
        add(strip).left().colspan(3).growX().row();

        if (content.editable()) {
            wireDrag();
        } else if (content.readOnlyWhy() != null && statusText.isEmpty()) {
            status.setText(content.readOnlyWhy());
        }
        clampCursor();
        showMarks();
    }

    /** TB-11: the look of the board: one toggle per skin of the data; the pick is kept in the preferences */
    private VisTable skinRow() {
        VisTable r = new VisTable(true);
        r.setName(SKINS);
        r.add(wrap(LanguageModLoader.getValue("tb_skin_label"), "text.muted", SKIN_LABEL)).left()
                .minWidth(WrapLabel.narrowest());
        com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup<VisTextButton> group =
                new com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup<>();
        for (TacticBoardSkins.Skin sk : TacticBoardSkins.shipped().all()) {
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(sk.nameKey()), UiTheme.style("button.toggle"));
            b.setName(SKIN + sk.id());
            group.add(b);
            b.setChecked(sk.id().equals(board.skin().id()));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isChecked()) {
                        TacticBoardSkins.savePick(sk.id());
                        board.setSkin(sk);
                    }
                }
            });
            r.add(b);
        }
        return r;
    }

    /** TB-07: Shape / With the ball / Without the ball; a shape without anchors says so instead */
    private VisTable phaseRow() {
        VisTable r = new VisTable(true);
        r.setName(PHASES);
        if (!content.model().hasPhases()) {
            r.add(wrap(LanguageModLoader.getValue("tb_phase_none"), "text.muted", PHASE_NONE)).left().growX()
                    .minWidth(WrapLabel.narrowest());
            view = TacticBoard.View.SHAPE;
            addOpposition(r);
            return r;
        }
        com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup<VisTextButton> group =
                new com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup<>();
        for (TacticBoard.View v : TacticBoard.View.values()) {
            String word = LanguageModLoader.getValue(switch (v) {
                case SHAPE -> "tb_phase_shape";
                case ATTACK -> "tb_phase_attack";
                case DEFEND -> "tb_phase_defend";
            });
            VisTextButton b = new VisTextButton(word, UiTheme.style("button.toggle"));
            b.setName(PHASE + v.name().toLowerCase());
            group.add(b);
            b.setChecked(v == view);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isChecked()) {
                        showView(v);
                    }
                }
            });
            r.add(b);
        }
        addOpposition(r);
        return r;
    }

    /**
     * TB-09: the "Next opponent" toggle beside the phase buttons: the opponent's expected eleven as faint discs on the
     * far half; when there is no match or no scout report the button is off and a muted line says why.
     */
    private void addOpposition(VisTable r) {
        TacticBoard.Opposition o = controller.opposition();
        if (o == null) {
            return;
        }
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue("tb_opp_toggle"), UiTheme.style("button.toggle"));
        b.setName(OPP);
        b.setDisabled(!o.available());
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showOpposition(b.isChecked() ? o : null);
            }
        });
        r.add(b);
        if (!o.available()) {
            r.add(wrap(o.why() == null ? LanguageModLoader.getValue("tb_opp_no_match") : o.why(), "text.muted",
                    OPP_WHY)).left().growX().minWidth(WrapLabel.narrowest());
        }
    }

    private boolean oppOn;

    private VisTextButton oppButton() {
        return findActor(OPP);
    }

    /** TB-09: shows or hides the opponent's eleven on the board (null hides); read only, public for the tests */
    public void showOpposition(TacticBoard.Opposition o) {
        oppOn = o != null;
        board.setOpposition(o);
    }

    /** TB-07: the board shows the shape or a phase; the moves work in the shape view only. Public for the tests. */
    public void showView(TacticBoard.View v) {
        view = v;
        board.setView(v);
        if (v != TacticBoard.View.SHAPE) {
            held = null;
            board.mark(-1, -1);
        }
    }

    private void wireDrag() {
        for (int i = 0; i < content.squad().size(); i++) {
            Man m = content.squad().get(i);
            dnd.addSource(new DragAndDrop.Source(rows.get(i)) {
                @Override
                public DragAndDrop.Payload dragStart(InputEvent event, float x, float y, int pointer) {
                    board.focus(boardMan(m.id()));
                    return payload(new Pick(m.id(), -1), m.label());
                }
            });
        }
        for (TacticBoard.Slot s : content.model().slots()) {
            Actor disc = board.disc(s.index());
            if (s.manId() != null) {
                dnd.addSource(new DragAndDrop.Source(disc) {
                    @Override
                    public DragAndDrop.Payload dragStart(InputEvent event, float x, float y, int pointer) {
                        board.focus(boardMan(s.manId()));
                        dragFromX = event.getStageX(); // REV65-11: where the disc was picked up
                        dragFromY = event.getStageY();
                        DragAndDrop.Payload p = payload(new Pick(s.manId(), s.index()), s.man());
                        ghost = board.token(s.index()).ghost(); // TB-R2: the token itself follows the pointer
                        p.setDragActor(ghost);
                        return p;
                    }

                    @Override
                    public void dragStop(InputEvent event, float x, float y, int pointer, DragAndDrop.Payload payload,
                            DragAndDrop.Target target) {
                        board.focus(null);
                        ghost = null;
                        Pick pick = (Pick) payload.getObject();
                        if (target == null && !over(board, event.getStageX(), event.getStageY())) {
                            later(() -> TacticBoardPanel.this.drop(pick, -1)); // let go off the pitch: back to the squad
                        } else if (target == null && controller.movesDiscs()) {
                            // REV65-11: let go on the grass: the disc moves off its spot, as far as its place allows
                            float dx = event.getStageX() - dragFromX, dy = event.getStageY() - dragFromY;
                            later(() -> nudgeBy(pick.slot(), dx, dy));
                        }
                    }
                });
            }
            dnd.addTarget(new DragAndDrop.Target(disc) {
                @Override
                public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y,
                        int pointer) {
                    Pick pick = (Pick) payload.getObject();
                    boolean other = pick.slot() != s.index(); // TB-R2: a dashed ring on the place, a tag on the ghost
                    board.token(s.index()).setDropHint(other);
                    if (ghost != null) {
                        ghost.setTag(other ? dropTag(pick, s) : "");
                    }
                    return true;
                }

                @Override
                public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y,
                        int pointer) {
                    Pick pick = (Pick) payload.getObject();
                    if (pick.slot() == s.index() && controller.movesDiscs()) {
                        // REV65-11: let go on his own disc: a short drag, the disc moves off its spot
                        com.badlogic.gdx.math.Vector2 at = disc.localToStageCoordinates(
                                new com.badlogic.gdx.math.Vector2(x, y));
                        float dx = at.x - dragFromX, dy = at.y - dragFromY;
                        later(() -> nudgeBy(pick.slot(), dx, dy));
                        return;
                    }
                    later(() -> TacticBoardPanel.this.drop(pick, s.index()));
                }

                @Override
                public void reset(DragAndDrop.Source source, DragAndDrop.Payload payload) {
                    board.token(s.index()).setDropHint(false);
                    if (ghost != null) {
                        ghost.setTag("");
                    }
                }
            });
        }
        dnd.addTarget(new DragAndDrop.Target(squadPane) { // the squad list is "off the pitch"
            @Override
            public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y,
                    int pointer) {
                return ((Pick) payload.getObject()).slot() >= 0;
            }

            @Override
            public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y, int pointer) {
                Pick pick = (Pick) payload.getObject();
                later(() -> TacticBoardPanel.this.drop(pick, -1));
            }

            @Override
            public void reset(DragAndDrop.Source source, DragAndDrop.Payload payload) {
            }
        });
    }

    /** TB-R2: the ghost token being dragged (null: none, or a squad row is) */
    private TokenActor ghost;

    /** TB-R2: what the drop does, on the ghost's tag: "Swap with E. Marsland: a poor fit" or "Move to Left back: Suits them" */
    private String dropTag(Pick pick, TacticBoard.Slot at) {
        TacticBoard.Man m = boardMan(pick.man());
        int band = m == null ? 0 : m.band(at.index());
        String word = band >= 1 ? LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.team.SlotFit.wordKey(band))
                : "";
        return at.manId() == null ? LanguageModLoader.format("tb_token_move", at.place(), word)
                : LanguageModLoader.format("tb_token_swap", at.man(), word);
    }

    /** the board's knowledge of a man of the squad (his band and stars in every place), or null */
    private TacticBoard.Man boardMan(Long id) {
        if (id == null) {
            return null;
        }
        for (TacticBoard.Man m : content.model().squad()) {
            if (id.equals(m.id())) {
                return m;
            }
        }
        return null;
    }

    private static boolean over(Actor a, float stageX, float stageY) {
        com.badlogic.gdx.math.Vector2 local = a.stageToLocalCoordinates(new com.badlogic.gdx.math.Vector2(stageX,
                stageY));
        return local.x >= 0 && local.y >= 0 && local.x <= a.getWidth() && local.y <= a.getHeight();
    }

    private static DragAndDrop.Payload payload(Pick pick, String text) {
        DragAndDrop.Payload p = new DragAndDrop.Payload();
        p.setObject(pick);
        VisLabel l = new WrapLabel(text); // TB-05 (D31): WrapLabelGuard
        l.setWrap(false);
        l.setColor(UiTheme.color("text.heading"));
        p.setDragActor(l);
        return p;
    }

    // ----------------------------------------------------------------------------------------------- the moves

    /**
     * Drops {@code from} on place {@code slot}, or off the pitch ({@code slot} -1): the one path of the mouse and the
     * keyboard. Public for the headless tests.
     */
    public void drop(Pick from, int slot) {
        if (view != TacticBoard.View.SHAPE) { // TB-07: the phases are read only
            held = null;
            setStatus(LanguageModLoader.getValue("tb_phase_readonly"));
            return;
        }
        String why;
        if (slot >= 0) {
            why = from.slot() >= 0 ? controller.swap(from.slot(), slot) : controller.place(from.man(), slot);
        } else {
            why = from.slot() >= 0 ? controller.remove(from.slot()) : null;
        }
        held = null;
        statusText = why != null ? why : slot < 0 && from.slot() < 0 ? "" : controller.lastDone();
        changed(why == null && !(slot < 0 && from.slot() < 0));
    }

    private float dragFromX, dragFromY;

    /**
     * REV65-11: the disc of {@code slot} dragged {@code dx}, {@code dy} pixels on the board: it moves off its spot by as
     * much (the controller keeps it within its place's bounds). Public for the headless tests.
     */
    public void nudgeBy(int slot, float dx, float dy) {
        nudge(slot, board.depthDelta(dy), board.lateralDelta(dx));
    }

    /** REV65-11: moves the disc of {@code slot} off its spot by shares of half the length and width */
    public void nudge(int slot, double depth, double lateral) {
        if (view != TacticBoard.View.SHAPE) { // TB-07: the phases are read only
            setStatus(LanguageModLoader.getValue("tb_phase_readonly"));
            return;
        }
        if (!content.editable()) {
            setStatus(content.readOnlyWhy() == null ? "" : content.readOnlyWhy());
            return;
        }
        String why = controller.nudge(slot, depth, lateral);
        held = null;
        statusText = why != null ? why : controller.lastDone();
        changed(why == null);
    }

    /** REV65-11: the inspector's button: the disc goes back to its spot */
    public void resetOffset(int slot) {
        String why = controller.resetOffset(slot);
        statusText = why != null ? why : controller.lastDone();
        changed(why == null);
    }

    /** Undoes the last move (the button and Ctrl+Z). */
    public void undoLast() {
        held = null;
        if (!controller.canUndo()) {
            statusText = LanguageModLoader.getValue("tac_board_nothing_to_undo");
            changed(false);
            return;
        }
        statusText = controller.undo();
        changed(true);
    }

    private void changed(boolean sheetChanged) {
        build();
        if (sheetChanged && onChange != null) {
            onChange.run();
        }
    }

    /** a mouse event must not tear down the actors it is running on: the move runs on the next frame */
    private void later(Runnable r) {
        if (Gdx.app != null) {
            Gdx.app.postRunnable(r);
        } else {
            r.run();
        }
    }

    // --------------------------------------------------------------------------------------------- the keyboard

    /**
     * One key of the keyboard path. Public for the headless tests.
     *
     * @return true when the key was used
     */
    public boolean key(int keycode, boolean ctrl) {
        return key(keycode, ctrl, false);
    }

    /**
     * {@link #key(int, boolean)} with Shift: REV65-11, Shift+arrow on a place moves its disc a step off its spot (up the
     * board: toward the goal attacked). Public for the headless tests.
     */
    public boolean key(int keycode, boolean ctrl, boolean shift) {
        if (shift && zone == Zone.PITCH && controller.movesDiscs() && (keycode == Input.Keys.UP
                || keycode == Input.Keys.DOWN || keycode == Input.Keys.LEFT || keycode == Input.Keys.RIGHT)) {
            double d = keycode == Input.Keys.UP ? NUDGE_STEP : keycode == Input.Keys.DOWN ? -NUDGE_STEP : 0;
            double l = keycode == Input.Keys.LEFT ? NUDGE_STEP : keycode == Input.Keys.RIGHT ? -NUDGE_STEP : 0;
            nudge(cursor, d, l);
            return true;
        }
        if (ctrl && keycode == Input.Keys.Z) {
            undoLast();
            return true;
        }
        if (zone == Zone.BEST) {
            return bestKey(keycode);
        }
        switch (keycode) {
        case Input.Keys.TAB:
            zone = zone == Zone.PITCH ? Zone.SQUAD : Zone.PITCH;
            cursor = 0;
            break;
        case Input.Keys.I: // TB-04: into the inspector's best men
            if (zone != Zone.PITCH || inspected == null || inspected.best().isEmpty()) {
                return false;
            }
            zone = Zone.BEST;
            bestCursor = 0;
            break;
        case Input.Keys.ESCAPE:
            if (held == null) {
                return false;
            }
            held = null;
            setStatus(LanguageModLoader.getValue("tac_board_cancelled"));
            break;
        case Input.Keys.ENTER:
        case Input.Keys.NUMPAD_ENTER:
            enter();
            return true;
        case Input.Keys.UP:
        case Input.Keys.DOWN:
        case Input.Keys.LEFT:
        case Input.Keys.RIGHT:
            move(keycode);
            break;
        default:
            return false;
        }
        clampCursor();
        showMarks();
        return true;
    }

    /** the keys while the cursor is among the best men: up/down, Enter puts him there, Esc/I/Tab back to the pitch */
    private boolean bestKey(int keycode) {
        switch (keycode) {
        case Input.Keys.UP:
        case Input.Keys.DOWN:
            bestCursor += keycode == Input.Keys.DOWN ? 1 : -1;
            break;
        case Input.Keys.ENTER:
        case Input.Keys.NUMPAD_ENTER:
            if (inspected != null && bestCursor < inspected.best().size()) {
                pickBest(inspected.best().get(bestCursor));
                return true;
            }
            break;
        case Input.Keys.ESCAPE:
        case Input.Keys.TAB:
        case Input.Keys.I:
            zone = Zone.PITCH;
            break;
        default:
            return false;
        }
        showMarks();
        return true;
    }

    /** TB-04: a best man of the inspector goes to the place (a man of the eleven swaps; the moves and undo are the board's) */
    public void pickBest(Candidate c) {
        zone = Zone.PITCH;
        drop(new Pick(c.man(), c.fromSlot()), inspected.slot());
    }

    /** TB-04: the place the inspector shows (a click on its disc, or the keyboard's) */
    public void select(int slot) {
        zone = Zone.PITCH;
        cursor = slot;
        clampCursor();
        showMarks();
    }

    private void enter() {
        if (!content.editable()) {
            setStatus(content.readOnlyWhy() == null ? "" : content.readOnlyWhy());
            return;
        }
        if (held == null) {
            if (zone == Zone.SQUAD) {
                if (cursor < content.squad().size()) {
                    held = new Pick(content.squad().get(cursor).id(), -1);
                    setStatus(LanguageModLoader.format("tac_board_held", content.squad().get(cursor).label()));
                }
            } else {
                TacticBoard.Slot s = content.model().slots().get(cursor);
                if (s.manId() == null) {
                    setStatus(LanguageModLoader.getValue("tac_board_empty_place"));
                } else {
                    held = new Pick(s.manId(), s.index());
                    setStatus(LanguageModLoader.format("tac_board_held", s.man()));
                }
            }
            showMarks();
            return;
        }
        drop(held, zone == Zone.PITCH ? cursor : -1);
    }

    private void move(int keycode) {
        if (zone == Zone.SQUAD) {
            cursor += keycode == Input.Keys.DOWN ? 1 : keycode == Input.Keys.UP ? -1 : 0;
            return;
        }
        // the nearest place in that direction on the pitch (the board draws lateral to the left of the screen)
        List<TacticBoard.Slot> slots = content.model().slots();
        TacticBoard.Slot from = slots.get(cursor);
        double fx = -from.lateral(), fy = from.depth();
        int best = cursor;
        double bestD = Double.MAX_VALUE;
        for (TacticBoard.Slot s : slots) {
            double dx = -s.lateral() - fx, dy = s.depth() - fy;
            boolean ahead = switch (keycode) {
            case Input.Keys.LEFT -> dx < -1e-6;
            case Input.Keys.RIGHT -> dx > 1e-6;
            case Input.Keys.UP -> dy > 1e-6;
            default -> dy < -1e-6;
            };
            if (!ahead) {
                continue;
            }
            boolean horizontal = keycode == Input.Keys.LEFT || keycode == Input.Keys.RIGHT;
            double along = horizontal ? Math.abs(dx) : Math.abs(dy);
            double across = horizontal ? Math.abs(dy) : Math.abs(dx);
            double d = along + 3 * across;
            if (d < bestD) {
                bestD = d;
                best = s.index();
            }
        }
        cursor = best;
    }

    private void clampCursor() {
        int n = zone != Zone.SQUAD ? content.model().slots().size() : content.squad().size();
        cursor = Math.max(0, Math.min(Math.max(0, n - 1), cursor));
    }

    private void setStatus(String text) {
        statusText = text;
        status.setText(text);
    }

    private void showMarks() {
        board.mark(zone != Zone.SQUAD ? cursor : -1, held != null ? held.slot() : -1);
        // TB-23: the board glows for the man picked up, else for the man the squad cursor stands on
        board.focus(held != null ? boardMan(held.man())
                : zone == Zone.SQUAD && cursor < content.squad().size() ? boardMan(content.squad().get(cursor).id())
                        : null);
        fillInspector();
        for (int i = 0; i < rows.size(); i++) {
            boolean at = zone == Zone.SQUAD && i == cursor;
            boolean isHeld = held != null && held.slot() < 0 && held.man() == content.squad().get(i).id();
            rows.get(i).setBackground(at || isHeld
                    ? CompetitionUi.card(UiTheme.color(isHeld ? "state.warning" : "text.heading")) : null);
        }
        if (zone == Zone.SQUAD && cursor < rows.size()) {
            squadPane.scrollTo(0, rows.get(cursor).getY(), 1, rows.get(cursor).getHeight());
        }
    }

    // ------------------------------------------------------------------------------------------- the inspector

    private void fillInspector() {
        inspector.clearChildren();
        bestRows.clear();
        inspected = zone == Zone.SQUAD || cursor >= content.model().slots().size() ? null : controller.inspect(cursor);
        float w = UiTheme.size("tactics.side.w");
        if (inspected == null) {
            inspector.add(wrap(LanguageModLoader.getValue("tb_inspect_hint"), "text.muted", null)).left().width(w)
                    .minWidth(WrapLabel.narrowest()).row();
            return;
        }
        Inspect in = inspected;
        VisLabel place = wrap(in.place(), "text.heading", INSPECT_PLACE);
        inspector.add(place).left().width(w).minWidth(WrapLabel.narrowest()).row();
        inspector.add(wrap(in.man(), "text.primary", null)).left().width(w).minWidth(WrapLabel.narrowest()).row();
        inspector.add(wrap(in.role(), "text.secondary", INSPECT_ROLE)).left().width(w).minWidth(WrapLabel.narrowest())
                .row();
        inspector.add(wrap(in.duties(), "text.muted", INSPECT_DUTIES)).left().width(w).minWidth(WrapLabel.narrowest())
                .padBottom(UiTheme.space("xs")).row();
        if (in.offset() != null) { // REV65-11: where his disc stands against its spot, and why it matters
            inspector.add(wrap(in.offset(), in.moved() ? "text.secondary" : "text.muted", INSPECT_OFFSET)).left()
                    .width(w).minWidth(WrapLabel.narrowest()).row();
            if (in.moved() && content.editable()) {
                VisTextButton reset = new VisTextButton(LanguageModLoader.getValue("tb_offset_reset"));
                reset.setName(OFFSET_RESET);
                reset.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        later(() -> resetOffset(in.slot()));
                    }
                });
                inspector.add(reset).left().padBottom(UiTheme.space("xs")).row();
            }
        }
        if (!in.orders().isEmpty()) {
            inspector.add(CompetitionUi.dim(LanguageModLoader.getValue("tb_inspect_orders"))).left().row();
            WrapRow orders = new WrapRow(UiTheme.space("xs"), UiTheme.space("xxs")); // REV65-12: wraps in a narrow inspector
            for (Order o : in.orders()) {
                VisTextButton b = new VisTextButton(o.label(), UiTheme.style("button.toggle"));
                b.setName(ORDER + o.id());
                b.setChecked(o.on());
                b.setDisabled(o.greyedWhy() != null);
                b.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        if (!b.isDisabled()) {
                            later(() -> order(in.slot(), o.id()));
                        }
                    }
                });
                orders.addActor(b);
            }
            inspector.add(orders).left().growX().row();
            if (in.ordersNote() != null) {
                inspector.add(wrap(in.ordersNote(), "text.muted", null)).left().width(w)
                        .minWidth(WrapLabel.narrowest()).row();
            }
        } else if (in.ordersNote() != null) {
            inspector.add(wrap(in.ordersNote(), "text.muted", null)).left().width(w).minWidth(WrapLabel.narrowest())
                    .row();
        }
        if (!in.best().isEmpty()) {
            inspector.add(CompetitionUi.dim(LanguageModLoader.getValue("tb_inspect_best"))).left().padTop(UiTheme.space("xs"))
                    .row();
            bestCursor = Math.max(0, Math.min(in.best().size() - 1, bestCursor));
            for (int i = 0; i < in.best().size(); i++) {
                Candidate c = in.best().get(i);
                VisTable row = new VisTable();
                row.setName(BEST + i);
                row.pad(UiTheme.space("xxs"));
                VisLabel name = new WrapLabel(c.name());
                name.setWrap(false);
                name.setEllipsis(true);
                row.add(name).left().growX().minWidth(WrapLabel.narrowest()).row();
                row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(c.word(), c.stars(), null,
                        false)).left().row();
                if (c.note() != null) {
                    row.add(wrap(c.note(), "text.muted", null)).left().growX().minWidth(WrapLabel.narrowest()).row();
                }
                row.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ClickListener() {
                    @Override
                    public void clicked(InputEvent event, float x, float y) {
                        later(() -> pickBest(c));
                    }
                });
                bestRows.add(row);
                inspector.add(row).left().growX().row();
            }
            for (int i = 0; i < bestRows.size(); i++) {
                bestRows.get(i).setBackground(zone == Zone.BEST && i == bestCursor
                        ? CompetitionUi.card(UiTheme.color("text.heading")) : null);
            }
        }
        if (in.committee() != null) {
            inspector.add(wrap(in.committee(), "state.warning", INSPECT_COMMITTEE)).left().width(w)
                    .minWidth(WrapLabel.narrowest()).padTop(UiTheme.space("xs")).row();
        }
    }

    private static VisLabel wrap(String text, String color, String name) {
        VisLabel l = new WrapLabel(text == null ? "" : text);
        l.setWrap(true);
        l.setColor(UiTheme.color(color));
        if (name != null) {
            l.setName(name);
        }
        return l;
    }

    private void order(int slot, String id) {
        String why = controller.toggleOrder(slot, id);
        statusText = why != null ? why : "";
        changed(why == null);
    }

    /** The screen rebuilds the panel after a move: it keeps the keyboard's place and the last line. */
    public void adopt(TacticBoardPanel old) {
        board.slideFrom(old.board);
        zone = old.zone;
        cursor = old.cursor;
        bestCursor = old.bestCursor;
        if (old.oppOn && oppButton() != null && !oppButton().isDisabled()) {
            oppButton().setChecked(true); // fires the toggle: the overlay stays on across a rebuild
        }
        statusText = old.statusText;
        status.setText(statusText);
        clampCursor();
        showMarks();
    }

    // ------------------------------------------------------------------------------------------------- tests

    public TacticBoard board() {
        return board;
    }

    public String statusText() {
        return statusText;
    }

    public boolean holding() {
        return held != null;
    }

    public ScrollPane squadPane() {
        return squadPane;
    }
}
