package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DelegationPolicy;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.inbox.InboxDelegate;
import com.rndmodgames.futtoboru.engine.inbox.WhyLine;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.messages.ReplyMarks;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Observers.Observer;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * DELEG-01 (docs/design/INBOX_DELEGATION.md §3, §7): the delegation controls under a letter in the inbox. On a letter
 * still awaiting an answer that has a registered chooser, the <b>"Hand to…"</b> picker: a row per eligible man with his
 * role and the stars he gives the leading option (a pick-by-stars list like the Candidates list), and a <b>"handle all
 * of these from now on"</b> check that sets a standing policy. On an answered delegated letter, the <b>stamp line</b>:
 * who chose, and which option. Everything in words + stars (D46).
 */
public final class InboxDelegationActions {

    public static final String TABLE_NAME = "inbox-delegation";
    public static final String HAND_TO_NAME = "deleg-hand-to";
    public static final String HANDLE_ALL_NAME = "deleg-handle-all";
    public static final String STAMP_NAME = "deleg-stamp";
    /** DEL-01a: the delegate's one-line reason under the stamp */
    public static final String WHY_NAME = "deleg-why";
    /** a delegate button is named this + the observer's key */
    public static final String DELEGATE_NAME = "deleg-to-";

    private InboxDelegationActions() {
    }

    /** @return the delegation controls for this letter, or null when there is nothing to show */
    public static VisTable of(SaveGame game, Message letter, RandomSource root, Runnable refresh) {
        return of(game, letter, root, null, refresh);
    }

    /**
     * DEL-01a: as {@link #of(SaveGame, Message, RandomSource, Runnable)}, with the game's {@link MessageManager} so a
     * delegated answer's follow-up letter (a discipline or petition reply) arrives like a hand answer's.
     */
    public static VisTable of(SaveGame game, Message letter, RandomSource root, MessageManager messages,
            Runnable refresh) {
        Club club = game != null ? game.getCurrentClub() : null;
        if (club == null || letter == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        t.left();
        boolean any = false;

        // the answered-thread stamp (§7): who chose, and which option, whether auto or hand-delegated
        if (letter.wasDelegated()) {
            t.add(stampLine(game, letter)).left().growX().row();
            // DEL-01a: his one-line reason, in words + stars
            String why = WhyLine.text(letter.getHandledWhy());
            if (!why.isEmpty()) {
                VisLabel whyLabel = new VisLabel(why);
                whyLabel.setName(WHY_NAME);
                whyLabel.setColor(UiTheme.color("text.secondary"));
                whyLabel.setWrap(true);
                t.add(whyLabel).left().growX().row();
            }
            any = true;
        }

        // the picker, while the letter is still awaiting an answer and can be delegated
        java.time.LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        if (today != null && ReplyMarks.awaiting(game, letter, today) && InboxDelegate.canDelegate(game, letter)) {
            List<Observer> eligible = InboxDelegate.eligibleDelegates(game, club, letter, root);
            if (!eligible.isEmpty()) {
                VisLabel handTo = new VisLabel(LanguageModLoader.getValue("inbox_deleg_hand_to"));
                handTo.setName(HAND_TO_NAME);
                t.add(handTo).left().padTop(UiTheme.space("xs")).row();

                VisCheckBox handleAll = new VisCheckBox(LanguageModLoader.getValue("inbox_deleg_handle_all"));
                handleAll.setName(HANDLE_ALL_NAME);

                for (Observer o : eligible) {
                    t.add(delegateRow(game, club, letter, o, handleAll, root, messages, refresh)).left().row();
                }
                t.add(handleAll).left().padTop(UiTheme.space("xxs")).row();
                any = true;
            }
        }
        return any ? t : null;
    }

    private static VisTable delegateRow(SaveGame game, Club club, Message letter, Observer o, VisCheckBox handleAll,
            RandomSource root, MessageManager messages, Runnable refresh) {
        VisTable row = new VisTable(true);
        row.left();
        String roleWord = roleWord(InboxDelegate.roleOf(o));
        VisTextButton button = new VisTextButton(o.name()); // the man's name; his role and stars sit beside it
        button.setName(DELEGATE_NAME + o.key());
        row.add(button).left().padRight(UiTheme.space("xs"));
        if (!roleWord.isEmpty()) {
            row.add(new VisLabel(roleWord)).left().padRight(UiTheme.space("xs"));
        }
        InboxDelegate.Choice preview = InboxDelegate.choose(game, club, o, letter, root);
        if (preview != null && preview.score() != null && preview.score().seen()) {
            row.add(new StarRating(preview.score())).left();
        }
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                InboxDelegate.handleNow(game, club, o, letter, root, messages);
                if (handleAll.isChecked()) {
                    InboxDelegate.setPolicy(game, club, letter, o, game.getGameDate());
                }
                if (refresh != null) {
                    refresh.run();
                }
            }
        });
        return row;
    }

    /** the stamped line of an answered delegated letter: "Answered by Tom Watson, your trainer — Added to the list" */
    private static VisLabel stampLine(SaveGame game, Message letter) {
        String option = letter.getHandledChoiceKey() != null
                ? LanguageModLoader.getValue(letter.getHandledChoiceKey()) : "";
        String name = personName(game, letter.getHandledByPersonId());
        String roleWord = roleWord(letter.getHandledByRole());
        String text;
        if (name != null && !name.isEmpty()) {
            text = LanguageModLoader.format("inbox_deleg_answered_by", name, roleWord, option);
        } else {
            text = LanguageModLoader.format("inbox_deleg_answered_by_role",
                    roleWord.isEmpty() ? LanguageModLoader.getValue("inbox_deleg_role_deputy") : roleWord, option);
        }
        VisLabel label = new VisLabel(text);
        label.setName(STAMP_NAME);
        label.setColor(UiTheme.color("text.secondary"));
        label.setWrap(true);
        return label;
    }

    static String roleWord(String role) {
        if (DelegationPolicy.ROLE_TRAINER.equals(role)) {
            return LanguageModLoader.getValue("inbox_deleg_role_trainer");
        }
        if (DelegationPolicy.ROLE_COMMITTEE.equals(role)) {
            return LanguageModLoader.getValue("inbox_deleg_role_committee");
        }
        return "";
    }

    private static String personName(SaveGame game, Long personId) {
        if (personId == null || game.getAllPersons() == null) {
            return null;
        }
        for (Person p : game.getAllPersons()) {
            if (p != null && personId.equals(p.getId())) {
                return ((p.getName() == null ? "" : p.getName()) + " "
                        + (p.getLastname() == null ? "" : p.getLastname())).trim();
            }
        }
        return null;
    }
}
