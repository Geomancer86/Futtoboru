package com.rndmodgames.futtoboru.tables.recruitment;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.SigningBrief;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.BriefDesk;
import com.rndmodgames.futtoboru.engine.recruitment.SigningBriefs;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * BRIEF-01 (decision 4): the "Briefs" panel of the Transfers screen: the club's open signing briefs in words (what he
 * asked for, the caps, the deadline, who holds it), a Withdraw button on each, and "File a brief" which opens the
 * {@link BriefForm}. Nothing is worked here: the desk's search and shortlist are BRIEF-02.
 */
public final class BriefsPanel {

    public static final String NAME = "briefs-panel";
    public static final String NEW = "briefs-new";
    public static final String ROW_PREFIX = "briefs-row-";
    public static final String WITHDRAW_PREFIX = "briefs-withdraw-";
    /** BRIEF-02: {@code briefs-approve-<brief>-<man>}, one click on a shortlisted man */
    public static final String APPROVE_PREFIX = "briefs-approve-";
    /** SIGN-UX-01: {@code briefs-talk-<brief>-<man>}, opens the Signing view on his page */
    public static final String TALK_PREFIX = "briefs-talk-";
    public static final String MAN_PREFIX = "briefs-man-";

    private BriefsPanel() {
    }

    /** @return the panel for the club; {@code refresh} redraws the screen after a brief is filed or withdrawn */
    public static VisTable panel(SaveGame save, Club club, Runnable refresh) {
        return panel(save, club, com.rndmodgames.futtoboru.system.DatabaseLoader.getRandom(), refresh);
    }

    /** @return the panel for the club; the shortlist's Approve buttons work through {@code root} (BRIEF-02) */
    public static VisTable panel(SaveGame save, Club club, RandomSource root, Runnable refresh) {
        return panel(save, club, root, null, refresh);
    }

    /** SIGN-UX-01: with the menu, each shortlisted man also has "Talk it through": the Signing view on his page */
    public static VisTable panel(SaveGame save, Club club, RandomSource root,
            com.rndmodgames.futtoboru.menu.MainMenuManager menu, Runnable refresh) {
        VisTable t = new VisTable(true);
        t.setName(NAME);
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("brief_panel_title"));
        title.setColor(UiTheme.color("text.heading"));
        t.add(title).left().colspan(2).growX().row();
        List<SigningBrief> open = SigningBriefs.open(save, club);
        if (open.isEmpty()) {
            VisLabel none = new WrapLabel(LanguageModLoader.getValue("brief_panel_none"));
            none.setWrap(true);
            none.setColor(UiTheme.color("text.secondary"));
            t.add(none).left().colspan(2).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        for (SigningBrief b : open) {
            VisLabel line = new WrapLabel(SigningBriefs.summary(save, club, b));
            line.setName(ROW_PREFIX + b.getId());
            line.setWrap(true);
            t.add(line).left().width(UiTheme.size("col.xwide") + UiTheme.size("col.wide"))
                    .minWidth(WrapLabel.narrowest());
            VisTextButton withdraw = new VisTextButton(LanguageModLoader.getValue("brief_panel_withdraw"));
            withdraw.setName(WITHDRAW_PREFIX + b.getId());
            withdraw.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    SigningBriefs.withdraw(save, b.getId());
                    refresh.run();
                }
            });
            t.add(withdraw).right().row();
            shortlist(t, save, b, root, menu, refresh);
        }
        VisTextButton file = new VisTextButton(LanguageModLoader.getValue("brief_panel_new"));
        file.setName(NEW);
        file.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                BriefForm.open(file.getStage(), save, club, refresh);
            }
        });
        t.add(file).left().colspan(2).row();
        return t;
    }

    /** the desk's shortlist under a brief: each man with his stars and why, and one Approve click */
    private static void shortlist(VisTable t, SaveGame save, SigningBrief b, RandomSource root,
            com.rndmodgames.futtoboru.menu.MainMenuManager menu, Runnable refresh) {
        List<Long> men = b.shortlistIds();
        if (men.isEmpty()) {
            return;
        }
        VisLabel head = new WrapLabel(LanguageModLoader.getValue(b.isAutoSign() ? "brief_panel_auto" : "brief_panel_pick"));
        head.setColor(UiTheme.color("text.secondary"));
        t.add(head).left().colspan(2).growX().row();
        for (int i = 0; i < men.size(); i++) {
            long man = men.get(i);
            String why = i < b.getShortlistWhy().size() ? LetterTokens.strip(b.getShortlistWhy().get(i)) : "" + man;
            VisLabel line = new WrapLabel(why);
            line.setName(MAN_PREFIX + b.getId() + "-" + man);
            line.setWrap(true);
            t.add(line).left().width(UiTheme.size("col.xwide") + UiTheme.size("col.wide")).minWidth(WrapLabel.narrowest());
            VisTextButton approve = new VisTextButton(LanguageModLoader.getValue("brief_panel_approve"));
            approve.setName(APPROVE_PREFIX + b.getId() + "-" + man);
            approve.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    BriefDesk.approve(save, b, man, save.getGameDate(), root);
                    refresh.run();
                }
            });
            VisTable acts = new VisTable(true);
            if (menu != null) {
                VisTextButton talk = new VisTextButton(LanguageModLoader.getValue("signux01_talk"));
                talk.setName(TALK_PREFIX + b.getId() + "-" + man);
                talk.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        Player p = Shortlists.manOrClub(save, man);
                        Club mine = save.getCurrentClub();
                        if (p != null && mine != null) {
                            com.rndmodgames.futtoboru.tables.widgets.EntityLink.openPlayer(menu, p);
                        }
                    }
                });
                acts.add(talk);
            }
            acts.add(approve);
            t.add(acts).right().row();
        }
    }
}
