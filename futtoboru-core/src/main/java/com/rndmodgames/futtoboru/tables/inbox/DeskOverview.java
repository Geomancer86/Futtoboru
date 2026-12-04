package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.inbox.DeskRows;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DEL-01c (docs/design/INBOX_DELEGATION.md §7 "Secretary's-desk overview"): the whole correspondence load on one page
 * of the Inbox, beside Filed. One card per delegable kind of letter: who answers it (name and office, or "you"), his
 * judging stars for that kind as the secretary sees them, the standing order, and this month's letters answered by him
 * and by you; under it the same actions as the letter's picker and the Responsibilities card: hand it to any man the
 * data allows (each with his stars), or answer them yourself. Rows come from {@link DeskRows}; words + stars (D46).
 * DEL-01d: the stars follow how his past picks turned out (trust drift), with the one-line why under them.
 */
public final class DeskOverview extends VisTable {

    public static final String NAME = "desk-overview";
    /** a category's card is named this + the rule id */
    public static final String ROW_NAME = "desk-row-";
    /** a "hand to" button is named this + the rule id + "-" + the observer's key */
    public static final String HAND_NAME = "desk-hand-";
    /** the "answer them myself" button is named this + the rule id */
    public static final String MYSELF_NAME = "desk-myself-";
    /** DEL-01d: the one-line "why" of the delegate's stars is named this + the rule id */
    public static final String TRUST_NAME = "desk-trust-";
    /** delegates per line of buttons (the card stays inside 1280 wide) */
    static final int PER_LINE = 3;

    private final SaveGame game;
    private final RandomSource root;

    public DeskOverview(SaveGame game, RandomSource root) {
        this.game = game;
        this.root = root;
        setName(NAME);
        top().left();
        rebuild();
    }

    /** builds the page again from the policies (after a change of hands) */
    public void rebuild() {
        clear();
        defaults().left();
        VisLabel title = new WrapLabel(LanguageModLoader.getValue("desk_overview_title"));
        title.setFontScale(UiTheme.fontScale("heading"));
        add(title).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xs")).row();
        VisLabel rest = new WrapLabel(LanguageModLoader.getValue("desk_overview_you_rest"));
        rest.setColor(UiTheme.color("text.secondary"));
        rest.setWrap(true);
        add(rest).growX().minWidth(none()).prefWidth(none()).row();
        VisLabel ai = new WrapLabel(LanguageModLoader.getValue("desk_overview_ai_note"));
        ai.setColor(UiTheme.color("text.muted"));
        ai.setWrap(true);
        add(ai).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("sm")).row();

        Club club = game != null ? game.getCurrentClub() : null;
        List<DeskRows.Row> rows = DeskRows.of(game, club, root);
        for (DeskRows.Row row : rows) {
            add(card(club, row)).growX().minWidth(none()).prefWidth(none()).padBottom(UiTheme.space("xs")).row();
        }
    }

    private VisTable card(Club club, DeskRows.Row row) {
        VisTable card = Cards.card();
        card.setName(ROW_NAME + row.ruleId());
        card.defaults().left();

        // the kind of letter, and this month's count
        VisTable head = new VisTable(true);
        head.add(Cards.titleLabel(LanguageModLoader.getValue(row.categoryKey()))).left().growX()
                .minWidth(none());
        VisLabel counts = new WrapLabel(LanguageModLoader.format("desk_overview_counts", row.byHim(), row.byYou()));
        counts.setColor(UiTheme.color("text.secondary"));
        head.add(counts).right();
        card.add(head).growX().minWidth(none()).row();

        // who answers, his stars for it, the standing order
        VisTable who = new VisTable(true);
        who.left();
        String name = row.delegate() != null ? row.delegate().name() + ", "
                + InboxDelegationActions.roleWord(InboxDelegate.roleOf(row.delegate()))
                : LanguageModLoader.getValue("desk_overview_you");
        who.add(new WrapLabel(LanguageModLoader.getValue("desk_overview_handled_by"))).left();
        who.add(new WrapLabel(name)).left();
        if (row.judging() != null && row.judging().seen()) {
            who.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(row.judging())).left().padLeft(UiTheme.space("xs"));
        }
        card.add(who).left().row();
        if (row.trustWhy() != null) {
            VisLabel why = new WrapLabel(WhyLine.text(row.trustWhy()));
            why.setName(TRUST_NAME + row.ruleId());
            why.setColor(UiTheme.color("text.secondary"));
            why.setWrap(true);
            card.add(why).growX().minWidth(none()).row();
        }
        String policyKey = row.lapsed() ? "desk_overview_policy_lapsed"
                : row.policy() != null ? "desk_overview_policy_all" : "desk_overview_policy_none";
        VisLabel policy = new WrapLabel(LanguageModLoader.getValue(policyKey));
        policy.setColor(UiTheme.color(row.lapsed() ? "text.muted" : "text.secondary"));
        policy.setWrap(true);
        card.add(policy).growX().minWidth(none()).row();

        // the same actions as elsewhere: hand it to a man (with his stars for it), or answer them yourself
        VisTable actions = new VisTable(true);
        actions.left();
        actions.add(new WrapLabel(LanguageModLoader.getValue("desk_overview_change"))).left().top();
        VisTable men = new VisTable(true);
        men.left();
        int n = 0;
        for (Observer o : row.eligible()) {
            boolean his = row.delegate() != null && o.key().equals(row.delegate().key());
            VisTextButton hand = new VisTextButton(o.name());
            hand.setName(HAND_NAME + row.ruleId() + "-" + o.key());
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(hand, his ? "tip_ux_desk_hand_his" : "tip_ux_desk_hand");
            hand.setDisabled(his);
            hand.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!hand.isDisabled()) {
                        InboxDelegate.setPolicy(game, club, row.scope(), row.key(), o, game.getGameDate());
                        rebuild();
                    }
                }
            });
            VisTable man = new VisTable(true);
            man.add(hand).left();
            com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating stars = DeskRows.judging(game,
                    club != null ? club.getId() : null, o, row.ruleId());
            if (stars.seen()) {
                man.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(stars)).left();
            }
            men.add(man).left().padRight(UiTheme.space("xs"));
            if (++n % PER_LINE == 0) {
                men.row();
            }
        }
        actions.add(men).left();
        card.add(actions).left().row();
        VisTextButton myself = new VisTextButton(LanguageModLoader.getValue("desk_overview_answer_myself"));
        myself.setName(MYSELF_NAME + row.ruleId());
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(myself, "tip_ux_desk_myself");
        myself.setDisabled(row.policy() == null);
        myself.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!myself.isDisabled()) {
                    InboxDelegate.clearPolicy(game, club, row.scope(), row.key());
                    rebuild();
                }
            }
        });
        card.add(myself).left().row();
        return card;
    }

    private static float none() {
        return UiTheme.space("none");
    }
}
