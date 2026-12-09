package com.rndmodgames.futtoboru.match.watch;

import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.match.ecs.body.SubstitutionSystem.Refusal;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TAC65-09: the watch screen's Substitute button and its picker. The bar (this table) holds the button and, when it is
 * greyed out, the referee's why line; it is empty and hidden when the side names no bench ({@link SubstituteMenu#HIDDEN},
 * every match before 1965). Pressing the button opens the {@link #picker()}: the men on the field, the bench men, and
 * "Send on", which is open only for a pair the referee allows (else the pair's why); the screen shows the picker in the
 * place of the orders while it is open. Nothing is ordered until "Send on".
 */
public final class SubstitutePanel extends VisTable {

    /** names (tests) */
    public static final String NAME = "watch-sub";
    public static final String BUTTON_NAME = "watch-sub-button";
    public static final String WHY_NAME = "watch-sub-why";
    public static final String PICKER_NAME = "watch-sub-picker";

    /** off-men per row of the picker */
    static final int PER_ROW = 3;

    /** What the screen does with the panel's choices. */
    public interface Listener {
        /** the picker opened (true) or closed (false): the screen swaps it with the orders */
        void picking(boolean open);

        /** "Send on": bench place {@code benchPlace} on for original slot {@code slot} */
        void send(int slot, int benchPlace);

        /** TB-10b: the picker's Board button: the shared tactics board over the pitch */
        default void board() {
        }
    }

    public static final String BOARD_BUTTON_NAME = "watch-sub-board-button";

    private final String ink;
    private final String soft;
    private final Listener listener;
    private final VisTextButton button = new VisTextButton(LanguageModLoader.getValue("watch_sub_button"));
    private final VisLabel why = new WrapLabel();
    private final VisTable picker = new VisTable(true);
    private final List<VisTextButton> offButtons = new ArrayList<>();
    private final List<VisTextButton> benchButtons = new ArrayList<>();
    private final VisTextButton sendButton = new VisTextButton(LanguageModLoader.getValue("watch_sub_send"));
    private final VisLabel pairWhy = new WrapLabel();
    private SubstituteMenu.State state = SubstituteMenu.HIDDEN;
    private String waitingKey;
    private boolean picking;
    private int built = -1; // 0 hidden, 1 shown
    /** MATCH-UX-5: "Substitute 0/1" and the laws' why, read from the era's rules (null: the plain button) */
    private SubCount count;

    public SubstitutePanel(String ink, String soft, Listener listener) {
        super(true);
        this.ink = ink;
        this.soft = soft;
        this.listener = listener;
        setName(NAME);
        button.setName(BUTTON_NAME);
        button.setProgrammaticChangeEvents(false);
        UiTooltips.tip(button, "watch_sub_tip");
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setPicking(!picking);
            }
        });
        why.setName(WHY_NAME);
        why.setWrap(true);
        why.setColor(UiTheme.color(soft));
        pairWhy.setWrap(true);
        pairWhy.setColor(UiTheme.color(soft));
        picker.setName(PICKER_NAME);
        sendButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int slot = chosen(offButtons, state.off());
                int place = chosen(benchButtons, state.bench());
                if (slot >= 0 && place >= 0 && state.check(slot, place) == null) {
                    listener.send(slot, place);
                    setPicking(false);
                }
            }
        });
        refresh(SubstituteMenu.HIDDEN, null);
    }

    /** MATCH-UX-5: the count the button reads and the laws' why shown as its second line when nothing else is said */
    void setCount(SubCount next) {
        this.count = next;
    }

    /** the Substitute button */
    public VisTextButton button() {
        return button;
    }

    /** the why line under the button (empty when open) */
    public VisLabel why() {
        return why;
    }

    /** the picker the screen shows in the place of the orders while it is open */
    public VisTable picker() {
        return picker;
    }

    public VisTextButton sendButton() {
        return sendButton;
    }

    public List<VisTextButton> offButtons() {
        return offButtons;
    }

    public List<VisTextButton> benchButtons() {
        return benchButtons;
    }

    public boolean picking() {
        return picking;
    }

    public SubstituteMenu.State state() {
        return state;
    }

    /**
     * Reads the state again: hidden without a bench; greyed with the why when no change is allowed, or with
     * {@code waitingKey}'s line while an order sent waits for the dead ball (null: none).
     */
    public void refresh(SubstituteMenu.State next, String waitingKey) {
        this.state = next == null ? SubstituteMenu.HIDDEN : next;
        this.waitingKey = waitingKey;
        int want = state.shown() ? 1 : 0;
        if (want != built) {
            built = want;
            clearChildren();
            if (want == 1) {
                add(button).growX().row();
                add(why).growX().row();
            }
            setVisible(want == 1);
            invalidateHierarchy();
        }
        boolean open = state.open() && waitingKey == null;
        button.setDisabled(!open && !picking);
        String text = count != null ? count.label() : LanguageModLoader.getValue("watch_sub_button");
        if (!text.equals(String.valueOf(button.getText()))) {
            button.setText(text);
        }
        String line = waitingKey != null ? LanguageModLoader.getValue(waitingKey)
                : state.line() != null ? state.line() // CONT-12: the competition's own why
                : state.why() != null ? LanguageModLoader.getValue(SubstituteMenu.whyKey(state.why()))
                : count != null ? count.why() : ""; // MATCH-UX-5: the laws' why as the second line
        if (!line.equals(String.valueOf(why.getText()))) {
            why.setText(line);
            why.invalidateHierarchy();
        }
        if (picking && !open) {
            setPicking(false);
        } else if (picking) {
            updateSend();
        }
    }

    /** Opens or closes the picker (built from the state at the moment it opens). */
    public void setPicking(boolean open) {
        if (open && !(state.open() && waitingKey == null)) {
            return;
        }
        if (open == picking) {
            return;
        }
        picking = open;
        button.setChecked(false);
        if (open) {
            buildPicker();
        }
        button.setDisabled(!open && !(state.open() && waitingKey == null));
        if (listener != null) {
            listener.picking(open);
        }
    }

    private void buildPicker() {
        picker.clearChildren();
        offButtons.clear();
        benchButtons.clear();
        VisLabel offTitle = new WrapLabel(LanguageModLoader.getValue("watch_sub_off"));
        offTitle.setColor(UiTheme.color(ink));
        picker.add(offTitle).colspan(PER_ROW).left().row();
        ButtonGroup<VisTextButton> offGroup = new ButtonGroup<>();
        offGroup.setMinCheckCount(0);
        int n = 0;
        for (SubstituteMenu.Man m : state.off()) {
            VisTextButton b = manButton(m, offButtons, offGroup);
            picker.add(b).minWidth(Value.zero).prefWidth(Value.zero).growX().uniformX(); // names ellipsise, never widen the column
            if (++n % PER_ROW == 0) {
                picker.row();
            }
        }
        picker.row();
        VisLabel onTitle = new WrapLabel(LanguageModLoader.getValue("watch_sub_on"));
        onTitle.setColor(UiTheme.color(ink));
        picker.add(onTitle).colspan(PER_ROW).left().row();
        ButtonGroup<VisTextButton> benchGroup = new ButtonGroup<>();
        benchGroup.setMinCheckCount(0);
        n = 0;
        for (SubstituteMenu.Man m : state.bench()) {
            VisTextButton b = manButton(m, benchButtons, benchGroup);
            picker.add(b).minWidth(Value.zero).prefWidth(Value.zero).growX().uniformX(); // names ellipsise, never widen the column
            if (++n % PER_ROW == 0) {
                picker.row();
            }
        }
        picker.row();
        picker.add(pairWhy).colspan(PER_ROW).growX().row();
        VisTable go = new VisTable(true);
        VisTextButton cancel = new VisTextButton(LanguageModLoader.getValue("watch_sub_cancel"));
        cancel.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setPicking(false);
            }
        });
        VisTextButton board = new VisTextButton(LanguageModLoader.getValue("watch_sub_board"));
        board.setName(BOARD_BUTTON_NAME);
        board.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (listener != null) {
                    listener.board();
                }
            }
        });
        picker.add(board).colspan(PER_ROW).growX().row();
        go.add(sendButton).growX().uniformX();
        go.add(cancel).growX().uniformX();
        picker.add(go).colspan(PER_ROW).growX();
        // one free bench man: chosen already
        if (benchButtons.size() == 1 && !benchButtons.get(0).isDisabled()) {
            benchButtons.get(0).setChecked(true);
        }
        updateSend();
    }

    private VisTextButton manButton(SubstituteMenu.Man m, List<VisTextButton> into, ButtonGroup<VisTextButton> group) {
        VisTextButton b = new VisTextButton(m.name(), UiTheme.style("button.toggle"));
        b.getLabel().setEllipsis(true);
        b.setDisabled(m.why() != null);
        if (m.why() != null) {
            UiTooltips.tipText(b, LanguageModLoader.getValue(SubstituteMenu.whyKey(m.why())));
        }
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                updateSend();
            }
        });
        group.add(b);
        into.add(b);
        return b;
    }

    private void updateSend() {
        int slot = chosen(offButtons, state.off());
        int place = chosen(benchButtons, state.bench());
        Refusal r = slot < 0 || place < 0 ? null : state.check(slot, place);
        sendButton.setDisabled(slot < 0 || place < 0 || r != null);
        String line = r != null ? LanguageModLoader.getValue(SubstituteMenu.whyKey(r)) : "";
        if (!line.equals(String.valueOf(pairWhy.getText()))) {
            pairWhy.setText(line);
            pairWhy.invalidateHierarchy();
        }
    }

    private static int chosen(List<VisTextButton> buttons, List<SubstituteMenu.Man> men) {
        for (int i = 0; i < buttons.size() && i < men.size(); i++) {
            if (buttons.get(i).isChecked()) {
                return men.get(i).index();
            }
        }
        return -1;
    }
}
