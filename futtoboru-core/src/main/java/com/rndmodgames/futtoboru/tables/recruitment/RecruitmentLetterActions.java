package com.rndmodgames.futtoboru.tables.recruitment;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-05: the buttons under a recruitment letter in the inbox. Per man in it: Add to shortlist / Ignore (or what was
 * done); an agent's letter: Pay the fee / Ignore for all his men at once; R-07 a rival's approach to one of our men:
 * Counter-offer / Let him go.
 */
public final class RecruitmentLetterActions {

    /** the agent's fee button and his "ignore all"; per man: this + his player id */
    public static final String PAY_NAME = "recruit-pay";
    public static final String IGNORE_NAME = "recruit-ignore";
    public static final String ADD_NAME = "recruit-add-";

    private RecruitmentLetterActions() {
    }

    /** @return the actions of this letter, or null when it brought no men */
    public static VisTable of(SaveGame game, Message letter, RandomSource root, Runnable refresh) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || letter == null || letter.getId() == null) {
            return null;
        }
        // R-07: a rival's approach to one of our men (Counter-offer / Let him go)
        com.rndmodgames.futtoboru.data.recruitment.Approach approach =
                com.rndmodgames.futtoboru.engine.recruitment.Poaching.ofLetter(game, letter.getId());
        if (approach != null) {
            return SigningForm.approachActions(game, approach, game.getGameDate(), refresh);
        }
        // SCOT-PRO: an English club after one of our Scots (Find him a job / Let it ride)
        com.rndmodgames.futtoboru.data.recruitment.ScotchApproach scot =
                com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors.ofLetter(game, letter.getId());
        if (scot != null) {
            return ScotchProfessorsCard.letterActions(game, scot, game.getGameDate(), refresh);
        }
        // ARG-PLAY-3: a rival slipping one of our men money or a job (Money / A clerkship / Let it ride)
        com.rndmodgames.futtoboru.data.recruitment.UnderTheTable lure =
                com.rndmodgames.futtoboru.engine.recruitment.AmateurismoMarron.ofLetter(game, letter.getId());
        if (lure != null) {
            return MarronCard.letterActions(game, lure, game.getGameDate(), root, refresh);
        }
        List<ShortlistEntry> entries = Shortlists.ofLetter(game, letter.getId());
        if (entries.isEmpty()) {
            return null;
        }
        LocalDateTime today = game.getGameDate();
        VisTable t = new VisTable(true);
        int unpaid = 0;
        for (ShortlistEntry e : entries) {
            if (ShortlistEntry.UNPAID.equals(e.getStatus())) {
                unpaid += e.getFeePence();
            }
        }
        if (unpaid > 0) {
            VisTextButton pay = new VisTextButton(LanguageModLoader.format("recruit_pay",
                    Money.format(Shortlists.pounds(unpaid))));
            final int fee = unpaid;
            String why = SpendConfirm.whyNot(club, fee);
            pay.setDisabled(why != null);
            com.rndmodgames.futtoboru.ui.UiTooltips.tipText(pay, why); // REC-READ: the reason on the greyed button
            pay.addListener(new ChangeListener() { // BUG-06: asks first
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (pay.isDisabled()) {
                        return;
                    }
                    SpendConfirm.spend(pay.getStage(), club, fee, () -> {
                        CandidateSources.payAgent(game, club, letter.getId(), today, root);
                        refresh.run();
                    });
                }
            });
            VisTextButton ignore = new VisTextButton(LanguageModLoader.getValue("recruit_ignore"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(ignore, "tip_ux_recruit_ignore");
            ignore.addListener(changed(() -> entries.forEach(Shortlists::ignore), refresh));
            pay.setName(PAY_NAME);
            ignore.setName(IGNORE_NAME);
            float half = UiTheme.size("text.wrap") / 2f; // UXP-15b: what each does, under it
            t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(pay, LanguageModLoader.format("uxp15b_recruit_pay",
                    Money.format(Shortlists.pounds(unpaid))), half)).left().top();
            t.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(ignore, LanguageModLoader.getValue("uxp15b_recruit_ignore_all"), half)).left()
                    .top().row();
            if (why != null) {
                VisLabel whyLabel = new WrapLabel(why);
                whyLabel.setColor(UiTheme.color("state.negative"));
                t.add(whyLabel).left().colspan(2).row();
            }
            return t;
        }
        for (ShortlistEntry e : entries) {
            Player p = Shortlists.man(game, e.getPlayer());
            if (p == null || p.getPerson() == null) {
                continue;
            }
            t.add(new WrapLabel(CandidateSourcesText.name(p.getPerson()))).left().width(UiTheme.size("col.label"));
            if (ShortlistEntry.OFFERED.equals(e.getStatus())) {
                VisTextButton add = new VisTextButton(LanguageModLoader.getValue("recruit_add"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(add, "tip_ux_recruit_add");
                add.addListener(changed(() -> Shortlists.accept(e, today), refresh));
                VisTextButton ignore = new VisTextButton(LanguageModLoader.getValue("recruit_ignore"));
                ignore.addListener(changed(() -> Shortlists.ignore(e), refresh));
                add.setName(ADD_NAME + p.getId());
                ignore.setName(IGNORE_NAME + p.getId());
                VisTable pair = new VisTable(true);
                float half = UiTheme.size("text.wrap") / 3f;
                pair.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(add, LanguageModLoader.getValue("uxp15b_recruit_add"), half)).left().top();
                pair.add(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.choice(ignore, LanguageModLoader.getValue("uxp15b_recruit_ignore"), half)).left()
                        .top();
                t.add(pair).left();
            } else {
                String done = LanguageModLoader.getValue("recruit_ignored");
                if (e.isListed()) {
                    done = LanguageModLoader.getValue("recruit_listed");
                }
                VisLabel doneLabel = new WrapLabel(done);
                doneLabel.setColor(UiTheme.color("text.secondary"));
                t.add(doneLabel).left().colspan(2);
            }
            t.row();
        }
        return t;
    }

    private static ChangeListener changed(Runnable action, Runnable refresh) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                refresh.run();
            }
        };
    }
}
