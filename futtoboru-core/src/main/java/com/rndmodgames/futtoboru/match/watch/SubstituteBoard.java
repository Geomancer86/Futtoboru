package com.rndmodgames.futtoboru.match.watch;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.tables.tactics.TacticBoardModel;
import com.rndmodgames.futtoboru.ui.TacticBoardPanel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TB-10b (D90): the shared tactics board in the watch screen's substitution pop-out. It shows the eleven the match
 * began with (the frozen sheet) and the bench. The one move it offers is the dialog's own: drop a bench man on a place
 * and the order "bench man on for that place" goes through {@link SubstituteMenu.State#check} (the referee's rule) and
 * the dialog's send path. Every other move (swap, take off, undo) is refused with a line, so the board has no edit
 * path of its own into the live match.
 */
public final class SubstituteBoard implements TacticBoardPanel.Controller {

    /** the dialog's send path: original slot off, bench place on */
    public interface Sender {
        void send(int slot, int benchPlace);
    }

    /** the pop-out's ground: the board's own surface, which its light inks ("board.ink*") are made for (FIX-SUBBOARD) */
    public static final String GROUND = "board.surface";

    private final Club club;
    private final TeamSheet sheet;
    private final LocalDate day;
    private final Supplier<SubstituteMenu.State> state;
    private final Sender sender;
    private String lastDone = "";

    public SubstituteBoard(Club club, TeamSheet sheet, LocalDate day, Supplier<SubstituteMenu.State> state,
            Sender sender) {
        this.club = club;
        this.sheet = sheet;
        this.day = day;
        this.state = state;
        this.sender = sender;
    }

    /** the pop-out: the board in a scroll pane over a Close button; {@code panel} is the board panel made on this controller */
    public static VisTable pop(VisTable pop, TacticBoardPanel panel, Runnable onClose) {
        pop.clear();
        pop.pad(UiTheme.space("sm"));
        VisScrollPane pane = new VisScrollPane(panel);
        pane.setFadeScrollBars(false);
        VisTextButton close = new VisTextButton(LanguageModLoader.getValue("watch_orders_close"));
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onClose.run();
            }
        });
        pop.add(pane).grow().row();
        pop.add(close).growX().padTop(UiTheme.space("xs"));
        return pop;
    }

    /** the pop-out fills the window inside a margin */
    public static void layout(VisTable pop, float worldW, float worldH) {
        float m = UiTheme.space("md");
        pop.setBounds(m, m, Math.max(1f, worldW - 2 * m), Math.max(1f, worldH - 2 * m));
        pop.invalidateHierarchy();
        pop.validate();
        pop.toFront();
    }

    @Override
    public TacticBoardPanel.Content content() {
        Map<Long, Player> squad = TeamSheets.squadById(club);
        List<Player> men = new ArrayList<>(squad.values());
        men.sort(Comparator.comparing((Player p) -> !sheet.isSelected(p.getId()))
                .thenComparing((Player p) -> !sheet.getBench().contains(p.getId())).thenComparing(TeamSheets::nameOf)
                .thenComparing(Player::getId));
        List<TacticBoardPanel.Man> rows = new ArrayList<>();
        for (Player p : men) {
            boolean in = sheet.isSelected(p.getId());
            boolean bench = sheet.getBench().contains(p.getId());
            String label = TeamSheets.nameOf(p)
                    + (bench ? " - " + LanguageModLoader.getValue("watch_board_on_bench") : "");
            rows.add(new TacticBoardPanel.Man(p.getId(), label, in, null));
        }
        SubstituteMenu.State st = state.get();
        boolean open = st != null && st.open();
        return new TacticBoardPanel.Content(TacticBoardModel.of(sheet.getTactic(), sheet, club, day), rows, open,
                open ? null : LanguageModLoader.getValue("watch_board_readonly"));
    }

    @Override
    public String place(long man, int slot) {
        int place = sheet.getBench().indexOf(man);
        if (place < 0) {
            return LanguageModLoader.getValue("watch_board_not_bench");
        }
        SubstituteMenu.State st = state.get();
        if (st == null || !st.open()) {
            return LanguageModLoader.getValue("watch_board_readonly");
        }
        var why = st.check(slot, place);
        if (why != null) {
            return LanguageModLoader.getValue(SubstituteMenu.whyKey(why));
        }
        sender.send(slot, place);
        lastDone = LanguageModLoader.getValue("watch_board_ordered");
        return null;
    }

    @Override
    public String swap(int a, int b) {
        return LanguageModLoader.getValue("watch_board_no_swap");
    }

    @Override
    public String remove(int slot) {
        return LanguageModLoader.getValue("watch_board_no_swap");
    }

    @Override
    public boolean canUndo() {
        return false;
    }

    @Override
    public String undo() {
        return "";
    }

    @Override
    public String lastDone() {
        return lastDone;
    }
}
