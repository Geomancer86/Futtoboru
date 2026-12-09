package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;
import java.util.function.Supplier;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.ExpansionCampaign;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ELECT-92: under the 1892 expansion letters. The canvass letter: the votes the club is likely to have, then one row per
 * act (circular letters, visits, a dinner, promises of fixtures) with its button (money after the SpendConfirm question;
 * off once taken or when the club cannot pay) and its "why" line. The ballot letter: one row per candidate with its
 * likely votes and why, and a Back / Withdraw button (at most {@link ExpansionCampaign#MAX_BACKED}). Both show the
 * delegate's Standing. Once the meeting has judged the campaign the buttons go.
 */
public final class ExpansionCampaignActions {

    public static final String TABLE_NAME = "elect92-actions";
    /** an act button is named this + the act id */
    public static final String ACT_NAME = "elect92-act-";
    /** a back button is named this + the candidate's club id */
    public static final String BACK_NAME = "elect92-back-";
    public static final String OUTLOOK_NAME = "elect92-outlook";

    private ExpansionCampaignActions() {
    }

    /** @return the actions of this letter, or null when it is not a campaign letter */
    public static VisTable of(SaveGame game, Message letter, Supplier<ExpansionCampaign.Field> field, Runnable refresh) {
        if (game == null || letter == null || !(ExpansionCampaign.MSG_CANVASS.equals(letter.getMessageType())
                || ExpansionCampaign.MSG_BALLOT.equals(letter.getMessageType()))) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        float w = UiTheme.size("col.wide") * 2;
        if (ExpansionCampaign.MSG_CANVASS.equals(letter.getMessageType())) {
            canvass(t, game, letter, field, refresh, w);
        } else {
            ballot(t, game, letter, refresh, w);
        }
        standing(t, game);
        return t;
    }

    private static void canvass(VisTable t, SaveGame game, Message letter, Supplier<ExpansionCampaign.Field> field,
            Runnable refresh, float w) {
        Club own = game.getCurrentClub();
        ExpansionCampaign.Field f = field != null ? field.get() : null;
        if (f != null && own != null) {
            VisLabel outlook = new WrapLabel(ExpansionCampaign.outlookLine(game, f, own));
            outlook.setWrap(true);
            outlook.setName(OUTLOOK_NAME);
            t.add(outlook).left().width(w).colspan(2).row();
        }
        List<String> taken = own != null ? ExpansionCampaign.actsOf(game, own.getId()) : List.of();
        boolean open = !ExpansionCampaign.closed(game);
        for (String act : ExpansionCampaign.acts()) {
            int pence = ExpansionCampaign.costPence(act);
            String label = taken.contains(act) ? LanguageModLoader.getValue(ExpansionCampaign.actKey(act, "done"))
                    : LanguageModLoader.format(ExpansionCampaign.actKey(act, ""), Money.format(Shortlists.pounds(pence)));
            VisTextButton b = new VisTextButton(label);
            b.setName(ACT_NAME + act);
            b.setDisabled(!open || !ExpansionCampaign.canTake(game, act));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    Runnable go = () -> {
                        ExpansionCampaign.take(game, act, game.getGameDate());
                        letter.setIsRead(true);
                        if (refresh != null) {
                            refresh.run();
                        }
                    };
                    if (pence > 0 && b.getStage() != null) {
                        SpendConfirm.spend(b.getStage(), own, pence, go);
                    } else {
                        go.run();
                    }
                }
            });
            t.add(b).left().top();
            VisLabel why = new WrapLabel(ExpansionCampaign.whyOf(act));
            why.setWrap(true);
            why.setColor(UiTheme.color("text.secondary"));
            t.add(why).left().width(w * 0.75f).row();
        }
    }

    private static void ballot(VisTable t, SaveGame game, Message letter, Runnable refresh, float w) {
        List<Long> backed = ExpansionCampaign.backed(game);
        boolean open = !ExpansionCampaign.closed(game);
        int voters = ExpansionCampaign.storedField(game)[0];
        for (ExpansionCampaign.Candidate c : ExpansionCampaign.candidatesOf(game, letter)) {
            boolean mine = backed.contains(c.clubId());
            String word = mine ? LanguageModLoader.getValue("elect92_withdraw") : LanguageModLoader.getValue("elect92_back");
            VisTextButton b = new VisTextButton(word);
            b.setName(BACK_NAME + c.clubId());
            b.setDisabled(!open || (!mine && backed.size() >= ExpansionCampaign.MAX_BACKED));
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    ExpansionCampaign.back(game, c.clubId());
                    letter.setIsRead(true);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(b).left().top();
            VisLabel line = new WrapLabel(LanguageModLoader.format("elect92_ballot_line", c.name(), c.votes(), voters,
                    c.why()));
            line.setWrap(true);
            t.add(line).left().width(w * 0.75f).row();
        }
    }

    private static void standing(VisTable t, SaveGame game) {
        Delegate.Standing s = Delegate.standing(game);
        VisTable row = new VisTable();
        row.add(Cards.dim(LanguageModLoader.getValue("delegate_standing"))).left().padRight(UiTheme.space("sm"));
        row.add(PerceptionCard.verdict(LanguageModLoader.getValue(s.wordKey()), s.rating(), null, false)).left();
        t.add(row).left().colspan(2).row();
    }
}
