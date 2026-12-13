package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.era.Delegate;
import com.rndmodgames.futtoboru.engine.era.PenaltyVote;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * VOTE-91: under the spring 1891 penalty-kick letter, the choice: the "why" line (how the League's clubs lean and
 * what the secretary's word weighs), For / Against buttons (the chosen one greyed) and the delegate's Standing. Once
 * the vote is decided it shows the position taken and the outcome; under the result letter, its "why" line.
 */
public final class PenaltyVoteActions {

    public static final String TABLE_NAME = "penalty-vote-actions";
    /** a choice button is named this + {@code FOR} or {@code AGAINST} */
    public static final String CHOICE_NAME = "penalty-vote-";
    public static final String WHY_NAME = "penalty-vote-why";
    public static final String OUTCOME_NAME = "penalty-vote-outcome";

    private PenaltyVoteActions() {
    }

    /** @return the actions of this letter, or null when it is not a penalty-vote letter */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || !(PenaltyVote.MSG_LETTER.equals(letter.getMessageType())
                || PenaltyVote.MSG_RESULT.equals(letter.getMessageType()))) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        float w = UiTheme.size("col.wide") * 2;
        PenaltyVote.Outcome outcome = PenaltyVote.outcome(game);
        if (PenaltyVote.MSG_RESULT.equals(letter.getMessageType())) {
            wrapped(t, PenaltyVote.resultWhy(game), w, WHY_NAME);
            standing(t, game);
            return t;
        }
        wrapped(t, PenaltyVote.whyLine(game), w, WHY_NAME);
        Delegate.Choice chosen = PenaltyVote.choice(game);
        if (outcome != null) {
            VisLabel done = Cards.dim(LanguageModLoader.getValue(switch (chosen) {
                case FOR -> "penalty_vote_spoke_for";
                case AGAINST -> "penalty_vote_spoke_against";
                default -> "penalty_vote_spoke_none";
            }) + " " + LanguageModLoader.getValue(switch (outcome) {
                case PASSED_EARLY -> "penalty_vote_outcome_passed_early";
                case PASSED -> "penalty_vote_outcome_passed";
                case FAILED -> "penalty_vote_outcome_failed";
                default -> "penalty_vote_outcome_history";
            }));
            done.setName(OUTCOME_NAME);
            t.add(done).left().row();
        } else {
            VisTable buttons = new VisTable(true);
            for (Delegate.Choice c : new Delegate.Choice[] { Delegate.Choice.FOR, Delegate.Choice.AGAINST }) {
                VisTextButton b = new VisTextButton(LanguageModLoader.getValue(
                        c == Delegate.Choice.FOR ? "penalty_vote_for" : "penalty_vote_against"));
                b.setName(CHOICE_NAME + c.name());
                b.setDisabled(c == chosen);
                b.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        PenaltyVote.choose(game, c);
                        letter.setIsRead(true);
                        if (refresh != null) {
                            refresh.run();
                        }
                    }
                });
                buttons.add(LetterNotes.choice(b, LanguageModLoader.getValue(
                        c == Delegate.Choice.FOR ? "uxp15b_penalty_for" : "uxp15b_penalty_against"),
                        UiTheme.size("text.wrap") / 2f)).left().top();
            }
            t.add(buttons).left().row();
        }
        standing(t, game);
        return t;
    }

    private static void standing(VisTable t, SaveGame game) {
        Delegate.Standing s = Delegate.standing(game);
        VisTable row = new VisTable();
        row.add(Cards.dim(LanguageModLoader.getValue("delegate_standing"))).left().padRight(UiTheme.space("sm"));
        row.add(PerceptionCard.verdict(LanguageModLoader.getValue(s.wordKey()), s.rating(), null, false)).left();
        t.add(row).left().row();
    }

    private static void wrapped(VisTable t, String text, float width, String name) {
        VisLabel l = new WrapLabel(text);
        l.setWrap(true);
        l.setName(name);
        t.add(l).left().width(width).row();
    }
}
