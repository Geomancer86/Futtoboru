package com.rndmodgames.futtoboru.tables.inbox;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;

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
import com.rndmodgames.futtoboru.engine.inbox.DelegateUndo;
import com.rndmodgames.futtoboru.engine.inbox.DelegationCatalog;
import com.rndmodgames.futtoboru.engine.inbox.DeskRows;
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
    /** DEL-01d: a delegate's eye-for-the-kind stars in the picker are named this + the observer's key */
    public static final String EYE_NAME = "deleg-eye-";
    /** DEL-01c: "Answer it myself instead" (the undo), the reason it cannot be undone, the taken-back note */
    public static final String UNDO_NAME = "deleg-undo";
    public static final String CANNOT_UNDO_NAME = "deleg-cannot-undo";
    public static final String TAKEN_BACK_NAME = "deleg-taken-back";
    /** DEL-01c: the "Why he chose" expander's toggle, its list, and each option row (+ its index) */
    public static final String WHY_TOGGLE_NAME = "deleg-why-toggle";
    public static final String WEIGHED_LIST_NAME = "deleg-weighed";
    public static final String WEIGHED_ROW_NAME = "deleg-weighed-";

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
                VisLabel whyLabel = new WrapLabel(why);
                whyLabel.setName(WHY_NAME);
                whyLabel.setColor(UiTheme.color("text.secondary"));
                whyLabel.setWrap(true);
                t.add(whyLabel).left().growX().row();
            }
            // DEL-01c: the options he weighed, words + stars, behind "Why he chose"
            VisTable expander = whyExpander(letter);
            if (expander != null) {
                t.add(expander).left().growX().row();
            }
            // DEL-01c: take it back while the window is open and the engine can undo it; else say why not
            t.add(undoControl(game, letter, refresh)).left().growX().row();
            any = true;
        } else if (Boolean.TRUE.equals(letter.getDelegationTakenBack())) {
            VisLabel back = new WrapLabel(LanguageModLoader.getValue("inbox_deleg_taken_back"));
            back.setName(TAKEN_BACK_NAME);
            back.setColor(UiTheme.color("text.secondary"));
            back.setWrap(true);
            t.add(back).left().growX().row();
            any = true;
        }

        // the picker, while the letter is still awaiting an answer and can be delegated
        java.time.LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        if (today != null && ReplyMarks.awaiting(game, letter, today) && InboxDelegate.canDelegate(game, letter)) {
            List<Observer> eligible = InboxDelegate.eligibleDelegates(game, club, letter, root);
            if (!eligible.isEmpty()) {
                VisLabel handTo = new WrapLabel(LanguageModLoader.getValue("inbox_deleg_hand_to"));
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
        InboxDelegate.Choice preview = InboxDelegate.choose(game, club, o, letter, root);
        // UXP-20: what he would do, from the same choice his button applies
        String what = preview != null && preview.whyKey() != null ? LanguageModLoader.getValue(preview.whyKey()) : "";
        row.add(LetterNotes.choice(button, what.isEmpty() ? LanguageModLoader.format("uxp20_deleg_pick_open", o.name())
                : LanguageModLoader.format("uxp20_deleg_pick", o.name(), what), UiTheme.size("text.wrap") / 2f))
                .left().top().padRight(UiTheme.space("xs"));
        if (!roleWord.isEmpty()) {
            row.add(new WrapLabel(roleWord)).left().padRight(UiTheme.space("xs"));
        }
        if (preview != null && preview.score() != null && preview.score().seen()) {
            row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(preview.score())).left();
        }
        // DEL-01d: his eye for this kind as the secretary sees it, after how his past picks turned out
        com.rndmodgames.futtoboru.system.data.DataRecord rule = DelegationCatalog.ruleFor(letter);
        com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating eye = rule == null
                ? com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.NONE
                : DeskRows.judging(game, club != null ? club.getId() : null, o, DelegationCatalog.idOf(rule));
        if (eye.seen()) {
            VisLabel eyeWord = new WrapLabel(LanguageModLoader.getValue("desk_trust_eye"));
            eyeWord.setColor(UiTheme.color("text.secondary"));
            row.add(eyeWord).left().padLeft(UiTheme.space("xs"));
            StarRating eyeStars = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(eye);
            eyeStars.setName(EYE_NAME + o.key());
            row.add(eyeStars).left();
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

    /**
     * DEL-01c: "Why he chose": a toggle that opens the options the delegate weighed, each in words + stars from his
     * view, his pick marked. Null when the letter stored none (answered before DEL-01c).
     */
    static VisTable whyExpander(Message letter) {
        List<InboxDelegate.Weighed> weighed = InboxDelegate.weighedOf(letter);
        if (weighed.isEmpty()) {
            return null;
        }
        VisTable box = new VisTable(true);
        box.left();
        VisTextButton toggle = new VisTextButton(LanguageModLoader.getValue("inbox_deleg_why_show"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(toggle, "tip_ux_inbox_deleg_why");
        toggle.setName(WHY_TOGGLE_NAME);
        VisTable list = new VisTable(true);
        list.setName(WEIGHED_LIST_NAME);
        list.left();
        box.add(toggle).left().row();
        com.badlogic.gdx.scenes.scene2d.ui.Cell<VisTable> listCell = box.add((VisTable) null).left().growX();
        toggle.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                boolean open = listCell.getActor() == null;
                if (open) {
                    fillWeighed(list, weighed);
                    listCell.setActor(list);
                } else {
                    listCell.clearActor();
                }
                String label = LanguageModLoader.getValue(open ? "inbox_deleg_why_hide" : "inbox_deleg_why_show");
                toggle.setText(label);
                box.invalidateHierarchy();
            }
        });
        return box;
    }

    /** DEL-01c: one row per option he weighed: its words, its stars (when it has any), "his choice" on his pick */
    static void fillWeighed(VisTable list, List<InboxDelegate.Weighed> weighed) {
        list.clear();
        int i = 0;
        for (InboxDelegate.Weighed w : weighed) {
            VisTable row = new VisTable(true);
            row.setName(WEIGHED_ROW_NAME + i++);
            row.left();
            VisLabel words = new WrapLabel(w.text());
            words.setWrap(true);
            words.setColor(UiTheme.color(w.chosen() ? "text.primary" : "text.secondary"));
            row.add(words).left().growX().minWidth(UiTheme.space("none"));
            if (w.rating() != null && w.rating().seen()) {
                row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(w.rating())).left().padLeft(UiTheme.space("xs"));
            }
            if (w.chosen()) {
                VisLabel pick = new WrapLabel(LanguageModLoader.getValue("inbox_deleg_why_his_pick"));
                pick.setColor(UiTheme.color("selection"));
                row.add(pick).left().padLeft(UiTheme.space("xs"));
            }
            list.add(row).left().growX().padLeft(UiTheme.space("sm")).row();
        }
    }

    /** DEL-01c: "Answer it myself instead" inside the window where the engine can undo, else the reason it cannot */
    static com.badlogic.gdx.scenes.scene2d.Actor undoControl(SaveGame game, Message letter, Runnable refresh) {
        java.time.LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        String why = DelegateUndo.whyNot(game, letter, today);
        if (why == null) {
            VisTextButton undo = new VisTextButton(LanguageModLoader.getValue("inbox_deleg_answer_myself"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(undo, "tip_ux_inbox_deleg_myself");
            undo.setName(UNDO_NAME);
            undo.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (DelegateUndo.undo(game, letter, today) && refresh != null) {
                        refresh.run();
                    }
                }
            });
            VisTable wrap = new VisTable();
            wrap.left();
            wrap.add(LetterNotes.choice(undo, LanguageModLoader.getValue("uxp20_deleg_myself_note"))).left();
            return wrap;
        }
        VisLabel label = new WrapLabel(LanguageModLoader.format("inbox_deleg_cannot_undo",
                LanguageModLoader.getValue(why)));
        label.setName(CANNOT_UNDO_NAME);
        label.setColor(UiTheme.color("text.muted"));
        label.setWrap(true);
        return label;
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
        VisLabel label = new WrapLabel(text);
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
