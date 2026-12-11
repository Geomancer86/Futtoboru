package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * W-13: under the delegate's letter in the inbox, each motion with its words + stars pressure and its For / Against /
 * Abstain buttons (the chosen one is greyed), and in Living History the choice of one pending law to table. Once the
 * meeting is held the letter shows the delegate's answers and the Standing.
 */
public final class DelegateLetterActions {

    public static final String TABLE_NAME = "delegate-actions";
    /** a vote button is named this + the event id + "-" + the choice ({@code FOR}, {@code AGAINST}, {@code ABSTAIN}) */
    public static final String VOTE_NAME = "delegate-vote-";
    /** a table button is named this + the event id */
    public static final String TABLE_BUTTON_NAME = "delegate-table-";
    public static final String STANDING_NAME = "delegate-standing";

    private DelegateLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a delegate's letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        return of(game, letter, Delegate.ofLetter(game, letter), refresh);
    }

    /** @return the actions of {@code letter} for the brief it carries, or null when there is none */
    public static VisTable of(SaveGame game, Message letter, Delegate.Brief b, Runnable refresh) {
        if (b == null) {
            return null;
        }
        boolean closed = Delegate.closed(game, b);
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        float w = UiTheme.size("col.wide") * 2;
        for (Delegate.Item it : b.motions()) {
            VisTable row = new VisTable(true);
            VisTable head = new VisTable();
            head.add(new WrapLabel(it.title())).left().padRight(UiTheme.space("sm"));
            head.add(PerceptionCard.verdict(LanguageModLoader.getValue(it.reading().levelKey()), it.reading().rating(),
                    null, false)).left();
            row.add(head).left().row();
            if (!it.why().isEmpty()) {
                VisLabel why = Cards.dim(it.why());
                why.setWrap(true);
                row.add(why).left().width(w).row();
            }
            Delegate.Choice chosen = Delegate.choice(game, b.bodyId(), b.year(), it.eventId());
            boolean answered = Delegate.answered(game, b.bodyId(), b.year(), it.eventId());
            if (closed) {
                row.add(Cards.dim(LanguageModLoader.getValue(switch (chosen) {
                    case FOR -> "delegate_voted_for";
                    case AGAINST -> "delegate_voted_against";
                    default -> "delegate_voted_abstain";
                }))).left()
                        .row();
            } else {
                VisTable buttons = new VisTable(true);
                for (Delegate.Choice c : Delegate.Choice.values()) { // UXP-15b: three votes stack, each with its note
                    VisTextButton button = new VisTextButton(
                            LanguageModLoader.getValue(switch (c) {
                                case FOR -> "delegate_for";
                                case AGAINST -> "delegate_against";
                                default -> "delegate_abstain";
                            }));
                    button.setName(VOTE_NAME + it.eventId() + "-" + c.name());
                    button.setDisabled(answered && c == chosen);
                    button.addListener(new ChangeListener() {
                        @Override
                        public void changed(ChangeEvent event, Actor actor) {
                            Delegate.vote(game, b.bodyId(), b.year(), it.eventId(), c);
                            letter.setIsRead(true);
                            if (refresh != null) {
                                refresh.run();
                            }
                        }
                    });
                    buttons.add(LetterNotes.choice(button, LanguageModLoader.getValue(switch (c) {
                        case FOR -> "uxp15b_delegate_for";
                        case AGAINST -> "uxp15b_delegate_against";
                        default -> "uxp15b_delegate_abstain";
                    }), w)).left().row();
                }
                row.add(buttons).left().row();
            }
            t.add(row).left().padBottom(UiTheme.space("xs")).row();
        }
        if (b.ceremonial()) {
            addWrapped(t, LanguageModLoader.getValue("delegate_ceremonial_note"), w);
        } else {
            tableSection(game, letter, b, closed, t, w, refresh);
        }
        Delegate.Standing s = Delegate.standing(game);
        VisTable standing = new VisTable();
        standing.setName(STANDING_NAME);
        standing.add(Cards.dim(LanguageModLoader.getValue("delegate_standing"))).left().padRight(UiTheme.space("sm"));
        standing.add(PerceptionCard.verdict(LanguageModLoader.getValue(s.wordKey()), s.rating(), null, false)).left();
        t.add(standing).left().row();
        return t;
    }

    private static void tableSection(SaveGame game, Message letter, Delegate.Brief b, boolean closed, VisTable t,
            float w, Runnable refresh) {
        if (b.tabled() != null) {
            String state = Delegate.tabledState(game, b.year());
            addWrapped(t, LanguageModLoader.format("delegate_tabled", Delegate.titleOf(b.tabled()),
                    state == null ? LanguageModLoader.getValue("delegate_tabled_pending") : state), w);
            return;
        }
        if (closed || b.tableable().isEmpty()) {
            return;
        }
        addWrapped(t, LanguageModLoader.getValue("delegate_table_ask"), w);
        for (Delegate.Item it : b.tableable()) {
            VisTable row = new VisTable(true);
            VisTextButton button = new VisTextButton(LanguageModLoader.getValue("delegate_table"));
            button.setName(TABLE_BUTTON_NAME + it.eventId());
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Delegate.table(game, b.bodyId(), b.year(), it.eventId());
                    letter.setIsRead(true);
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            row.add(new WrapLabel(it.title())).left();
            row.add(PerceptionCard.verdict(LanguageModLoader.getValue(it.reading().levelKey()), it.reading().rating(),
                    null, false)).left().row();
            row.add(LetterNotes.choice(button, LanguageModLoader.getValue("uxp15b_delegate_table"), w)).left()
                    .colspan(2).row();
            t.add(row).left().row();
        }
    }

    private static void addWrapped(VisTable t, String text, float width) {
        VisLabel l = new WrapLabel(text);
        l.setWrap(true);
        t.add(l).left().width(width).row();
    }
}
