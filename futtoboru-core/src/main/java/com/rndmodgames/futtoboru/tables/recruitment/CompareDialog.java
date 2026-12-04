package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisDialog;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CMP-UI-01: "compare these two" from anywhere a man is shown (a squad row, a player mention, his page). Opens on a
 * picker for the second man (the last man viewed, our men, the shortlist) unless one is given, then draws both men
 * side by side in the judges' words and stars ({@link PlayerComparison}); what only a man's own club knows reads "not
 * known to us" for another club's man. Esc closes (one modal, {@link UiDialogs}); "Choose another" returns to the picker.
 */
public final class CompareDialog extends VisDialog {

    /** actor names the tests find the parts by */
    public static final String PICK_PREFIX = "compare_pick_";
    public static final String CHOOSE_ANOTHER = "compare_choose_another";

    private final Futtoboru game;
    private final SaveGame save;
    private final Player first;
    private final Player lastViewed;
    private final Stage host;

    private CompareDialog(Stage host, Futtoboru game, SaveGame save, Player first, Player lastViewed) {
        super(LanguageModLoader.getValue("compare_general_title"));
        this.host = host;
        this.game = game;
        this.save = save;
        this.first = first;
        this.lastViewed = lastViewed;
        setModal(true);
        setMovable(false);
    }

    /**
     * Opens the dialog on {@code stage}.
     *
     * @param lastViewed the man the secretary looked at last (offered first in the picker); may be null
     * @return the dialog, or null when the game or the man is missing
     */
    public static CompareDialog open(Stage stage, Futtoboru game, Player first, Player lastViewed) {
        return open(stage, game, first, lastViewed, null);
    }

    /** as {@link #open(Stage, Futtoboru, Player, Player)}, straight to the comparison when {@code second} is given */
    public static CompareDialog open(Stage stage, Futtoboru game, Player first, Player lastViewed, Player second) {
        SaveGame save = game == null || game.getSession() == null ? null : game.getSession().getGame();
        if (stage == null || save == null || first == null || first.getPerson() == null) {
            return null;
        }
        CompareDialog dialog = new CompareDialog(stage, game, save, first, lastViewed);
        if (second != null) {
            dialog.showComparison(second);
        } else {
            dialog.showPicker();
        }
        UiDialogs.show(stage, dialog);
        return dialog;
    }

    /** the men the picker offers, in order: the last man viewed, our men, the shortlist; never {@code first}, no repeats */
    public static List<Player> candidates(SaveGame save, Player first, Player lastViewed) {
        Set<Player> out = new LinkedHashSet<>();
        if (lastViewed != null) {
            out.add(lastViewed);
        }
        Club mine = save.getCurrentClub();
        if (mine != null) {
            for (Player p : mine.getPlayers()) {
                out.add(p);
            }
        }
        for (ShortlistEntry e : Shortlists.listed(save, mine)) {
            out.add(Shortlists.man(save, e.getPlayer()));
        }
        List<Player> list = new ArrayList<>();
        for (Player p : out) {
            if (p != null && p.getPerson() != null && !sameMan(p, first)) {
                list.add(p);
            }
        }
        return list;
    }

    private static boolean sameMan(Player a, Player b) {
        return a == b || (a != null && b != null && a.getId() != null && a.getId().equals(b.getId()));
    }

    // ------------------------------------------------------------------------------------------------- the picker

    private void showPicker() {
        getContentTable().clearChildren();
        com.badlogic.gdx.scenes.scene2d.ui.Table body = getContentTable();
        body.add(new WrapLabel(LanguageModLoader.format("compare_pick_title",
                CandidateSourcesText.name(first.getPerson())))).left().row();
        VisTable list = new VisTable(true);
        List<Player> men = candidates(save, first, lastViewed);
        if (men.isEmpty()) {
            list.add(new WrapLabel(LanguageModLoader.getValue("compare_pick_none"))).left().row();
        }
        for (Player p : men) {
            String label = CandidateSourcesText.name(p.getPerson());
            if (sameMan(p, lastViewed)) {
                label = LanguageModLoader.format("compare_pick_last", label);
            }
            VisTextButton b = new VisTextButton(label);
            b.setName(PICK_PREFIX + p.getId());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    showComparison(p);
                }
            });
            list.add(b).left().growX().row();
        }
        float high = Math.min(UiTheme.size("col.wide") * 3f, 0.5f * stageHeight());
        VisScrollPane pane = new VisScrollPane(list);
        pane.setScrollingDisabled(true, false);
        body.add(pane).left().width(UiTheme.size("col.wide") * 2f + UiTheme.size("col.score")).height(high).row();
        getButtonsTable().clearChildren();
        addClose();
        repack();
    }

    // --------------------------------------------------------------------------------------------- the comparison

    private void showComparison(Player second) {
        com.badlogic.gdx.scenes.scene2d.ui.Table body = getContentTable();
        body.clearChildren();
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        PlayerComparison.Side a = PlayerComparison.side(save, game.random(), first, today);
        PlayerComparison.Side b = PlayerComparison.side(save, game.random(), second, today);
        VisLabel title = new WrapLabel(LanguageModLoader.format("compare_general_heading", a.name(), b.name()));
        title.setColor(UiTheme.color("text.heading"));
        body.add(title).left().colspan(3).padBottom(UiTheme.space("sm")).row();
        body.add(new WrapLabel("")).left();
        body.add(head(a)).left().width(UiTheme.size("col.wide"));
        body.add(head(b)).left().width(UiTheme.size("col.wide")).row();
        row(body, "candidates_col_age", a.age(), b.age());
        row(body, "candidates_col_position", a.position(), b.position());
        row(body, "squad_col_wage", a.wage(), b.wage());
        row(body, "squad_col_contract", a.contract(), b.contract());
        row(body, "squad_col_condition", a.condition(), b.condition());
        row(body, "squad_col_spirits", a.spirits(), b.spirits());
        // the judged row: the judges' words (the why) and their stars
        VisLabel label = new WrapLabel(LanguageModLoader.getValue("candidates_col_trainer"));
        label.setColor(UiTheme.color("text.secondary"));
        body.add(label).left().top();
        body.add(judged(a)).left().top().width(UiTheme.size("col.wide"));
        body.add(judged(b)).left().top().width(UiTheme.size("col.wide")).row();
        getButtonsTable().clearChildren();
        VisTextButton another = new VisTextButton(LanguageModLoader.getValue("compare_choose_another"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(another, "tip_ux_compare_another");
        another.setName(CHOOSE_ANOTHER);
        another.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                showPicker();
            }
        });
        getButtonsTable().add(another);
        addClose();
        repack();
    }

    private static VisLabel head(PlayerComparison.Side s) {
        VisLabel l = new WrapLabel(s.name());
        l.setColor(UiTheme.color("text.heading"));
        l.setWrap(true);
        return l;
    }

    private static VisTable judged(PlayerComparison.Side s) {
        VisLabel words = new WrapLabel(s.words());
        words.setWrap(true);
        VisTable cell = new VisTable();
        cell.add(words).left().width(UiTheme.size("col.wide")).row();
        cell.add(PerceptionCard.stars(s.stars())).left();
        return cell;
    }

    /** a null value is a thing the club does not know (another club's wage): said so, never guessed */
    private static void row(com.badlogic.gdx.scenes.scene2d.ui.Table body, String labelKey, String left, String right) {
        VisLabel label = new WrapLabel(LanguageModLoader.getValue(labelKey));
        label.setColor(UiTheme.color("text.secondary"));
        body.add(label).left().top();
        for (String s : new String[] { left, right }) {
            VisLabel v = new WrapLabel(s != null ? s : LanguageModLoader.getValue("compare_unknown"));
            v.setWrap(true);
            if (s == null) {
                v.setColor(UiTheme.color("text.muted"));
            }
            body.add(v).left().top().width(UiTheme.size("col.wide"));
        }
        body.row();
    }

    private void addClose() {
        VisTextButton close = new VisTextButton(LanguageModLoader.getValue("compare_close"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(close, "tip_ux_compare_close");
        close.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                UiDialogs.closeOpen();
            }
        });
        getButtonsTable().add(close).padLeft(UiTheme.space("lg"));
    }

    private float stageHeight() {
        return host.getHeight();
    }

    private void repack() {
        pack();
        if (getStage() != null) {
            centerWindow();
        }
    }
}
