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
            STRIP_AREA = "tactic-strip-area";

    /** One man of the squad list: his line, and why he cannot play (null: he can). */
    public record Man(long id, String label, boolean inEleven, String unavailable) {
    }

    /** What the panel draws: the board's model, the squad list and whether moves are allowed (and why not). */
    public record Content(TacticBoard.Model model, List<Man> squad, boolean editable, String readOnlyWhy) {
        public Content {
            squad = List.copyOf(squad);
        }
    }

    /** The rules side: the team sheet and its legality (the panel asks, never decides). */
    public interface Controller {
        Content content();

        /** @return null when {@code man} now plays place {@code slot} (swapping), else why not */
        String place(long man, int slot);

        /** @return null when the men of the two places changed places, else why not */
        String swap(int a, int b);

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
        SQUAD, PITCH
    }

    private final Controller controller;
    private final Runnable onChange;
    private final DragAndDrop dnd = new DragAndDrop();
    private Content content;
    private TacticBoard board;
    private final List<VisTable> rows = new ArrayList<>();
    private VisScrollPane squadPane;
    private VisLabel status;
    private VisTextButton undo;
    private String statusText = "";
    private Zone zone = Zone.PITCH;
    private int cursor;
    private Pick held;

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
                return key(keycode, ctrl);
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
            l.setWrap(false);
            l.setEllipsis(true);
            l.setColor(UiTheme.color(m.unavailable() != null ? "state.injured" : m.inEleven() ? "text.muted"
                    : "text.primary"));
            row.add(l).growX().minWidth(WrapLabel.narrowest());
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
        add(squadPane).top().left().width(UiTheme.size("tactics.squad.w")).height(UiTheme.size("tactics.board.h"))
                .padRight(UiTheme.space("xs"));

        board = new TacticBoard(content.model());
        add(board).top().left();
        VisTable inspector = new VisTable(); // TB-04 fills this
        inspector.setName(INSPECTOR_AREA);
        add(inspector).top().left().padLeft(UiTheme.space("xs"));
        row();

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
        VisTable strip = new VisTable(); // TB-06 fills this
        strip.setName(STRIP_AREA);
        add(strip).left().colspan(3).growX().row();

        if (content.editable()) {
            wireDrag();
        } else if (content.readOnlyWhy() != null && statusText.isEmpty()) {
            status.setText(content.readOnlyWhy());
        }
        clampCursor();
        showMarks();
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
                        return payload(new Pick(s.manId(), s.index()), s.man());
                    }

                    @Override
                    public void dragStop(InputEvent event, float x, float y, int pointer, DragAndDrop.Payload payload,
                            DragAndDrop.Target target) {
                        board.focus(null);
                        Pick pick = (Pick) payload.getObject();
                        if (target == null && !over(board, event.getStageX(), event.getStageY())) {
                            later(() -> TacticBoardPanel.this.drop(pick, -1)); // let go off the pitch: back to the squad
                        }
                    }
                });
            }
            dnd.addTarget(new DragAndDrop.Target(disc) {
                @Override
                public boolean drag(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y,
                        int pointer) {
                    return true;
                }

                @Override
                public void drop(DragAndDrop.Source source, DragAndDrop.Payload payload, float x, float y,
                        int pointer) {
                    Pick pick = (Pick) payload.getObject();
                    later(() -> TacticBoardPanel.this.drop(pick, s.index()));
                }

                @Override
                public void reset(DragAndDrop.Source source, DragAndDrop.Payload payload) {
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
        VisLabel l = new VisLabel(text);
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
        if (ctrl && keycode == Input.Keys.Z) {
            undoLast();
            return true;
        }
        switch (keycode) {
        case Input.Keys.TAB:
            zone = zone == Zone.PITCH ? Zone.SQUAD : Zone.PITCH;
            cursor = 0;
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
        int n = zone == Zone.PITCH ? content.model().slots().size() : content.squad().size();
        cursor = Math.max(0, Math.min(Math.max(0, n - 1), cursor));
    }

    private void setStatus(String text) {
        statusText = text;
        status.setText(text);
    }

    private void showMarks() {
        board.mark(zone == Zone.PITCH ? cursor : -1, held != null ? held.slot() : -1);
        // TB-23: the board glows for the man picked up, else for the man the squad cursor stands on
        board.focus(held != null ? boardMan(held.man())
                : zone == Zone.SQUAD && cursor < content.squad().size() ? boardMan(content.squad().get(cursor).id())
                        : null);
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

    /** The screen rebuilds the panel after a move: it keeps the keyboard's place and the last line. */
    public void adopt(TacticBoardPanel old) {
        zone = old.zone;
        cursor = old.cursor;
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
