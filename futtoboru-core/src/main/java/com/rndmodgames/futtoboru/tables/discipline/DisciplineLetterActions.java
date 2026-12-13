package com.rndmodgames.futtoboru.tables.discipline;

import java.time.LocalDateTime;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.DisciplineCase;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.discipline.DrinkHabits;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.tables.inbox.LetterNotes;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/** DIS-01: the three buttons under a discipline letter in the inbox (Accept his apology / Fine him / Leave him out). */
public final class DisciplineLetterActions {

    /** Actor name of a drink choice's button: this + the choice's name. */
    public static final String DRINK_BUTTON = "drink-";
    /** Actor name of the settled drink case's line. */
    public static final String DRINK_DONE = "drink-done";

    /** Actor name of a plain case's button: this + the answer's name. */
    public static final String BUTTON = "discipline-";

    private DisciplineLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a discipline case */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        DisciplineCase c = DisciplineCases.MSG_CASE.equals(letter.getMessageType())
                ? DisciplineCases.ofLetter(game, letter) : null;
        if (c == null) {
            return null;
        }
        VisTable t = new VisTable(true);
        if (!c.isOpen()) {
            t.add(new WrapLabel(LanguageModLoader.getValue(switch (c.getAnswer()) {
                case "FINE" -> "discipline_done_fine";
                case "LEAVE_OUT" -> "discipline_done_leave_out";
                case "PLEDGE" -> "discipline_done_pledge";
                case "RETREAT" -> "discipline_done_retreat";
                case "RELEASE" -> "discipline_done_release";
                default -> "discipline_done_accept";
            })))
                    .left();
            t.getCells().peek().getActor().setName(DRINK_DONE);
            return t;
        }
        if (c.isDrinkChoice()) {
            return drinkChoices(game, c, letter, messages, refresh);
        }
        // UXP-15b: three answers stack, each with what it does to the man, the purse and his place
        t.add(LetterNotes.choice(button(LanguageModLoader.getValue("discipline_accept"), DisciplineCases.Answer.ACCEPT,
                game, c, letter, messages, refresh), LanguageModLoader.getValue("uxp15b_disc_accept"))).left().row();
        t.add(LetterNotes.choice(button(LanguageModLoader.format("discipline_fine", Money.format(c.getFine())),
                DisciplineCases.Answer.FINE, game, c, letter, messages, refresh),
                LanguageModLoader.format("uxp15b_disc_fine", Money.format(c.getFine())))).left().row();
        t.add(LetterNotes.choice(button(LanguageModLoader.getValue("discipline_leave_out"),
                DisciplineCases.Answer.LEAVE_OUT, game, c, letter, messages, refresh),
                LanguageModLoader.getValue("uxp15b_disc_leave_out"))).left().row();
        return t;
    }

    /** VH-5a: pledge / fine / retreat / release, each with its price, weeks out, relapse risk (words + stars) and why. */
    private static VisTable drinkChoices(SaveGame game, DisciplineCase c, Message letter, MessageManager messages,
            Runnable refresh) {
        VisTable box = new VisTable(true);
        Club club = game.getClubById(c.getClubId());
        Player p = DisciplineCases.playerOf(game, c);
        if (club == null || p == null) {
            return box;
        }
        for (DrinkHabits.Choice choice : DrinkHabits.Choice.values()) {
            DrinkHabits.Offer o = DrinkHabits.offer(club, p, c, choice);
            DisciplineCases.Answer answer = DisciplineCases.Answer.valueOf(choice.name());
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(
                    DrinkHabits.choiceKey(choice.name())));
            b.setName(DRINK_BUTTON + choice.name());
            b.setDisabled(!o.possible());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (b.isDisabled()) {
                        return;
                    }
                    DisciplineCases.answer(game, c, answer, game.getGameDate(), messages);
                    letter.setIsRead(true);
                    refresh.run();
                }
            });
            box.add(b).left().fillX();
            box.add(new WrapLabel(o.cost().signum() > 0 ? LanguageModLoader.format("drink_cost", Money.format(o.cost()))
                    : LanguageModLoader.getValue("drink_cost_free"))).left();
            box.add(new WrapLabel(o.weeksOut() > 0 ? LanguageModLoader.format("drink_out_weeks", o.weeksOut())
                    : LanguageModLoader.getValue("drink_out_none"))).left();
            if (choice == DrinkHabits.Choice.PLEDGE || choice == DrinkHabits.Choice.RETREAT) {
                box.add(new WrapLabel(LanguageModLoader.getValue(DrinkHabits.riskKey(o.relapseSeason())))).left();
                box.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(DrinkHabits.riskStars(o.relapseSeason()))).left();
            } else {
                box.add(new WrapLabel("")).left();
                box.add(new WrapLabel("")).left();
            }
            box.row();
            VisLabel why = new WrapLabel(o.possible() ? LanguageModLoader.getValue(DrinkHabits.whyKey(choice))
                    : LanguageModLoader.getValue(o.whyNot()));
            why.setColor(UiTheme.color("text.secondary"));
            why.setName(LetterNotes.NOTE_PREFIX + b.getName()); // UXP-15b: this is the button's consequence line
            box.add(why).left().colspan(5).padBottom(UiTheme.space("xs")).row();
        }
        DisciplineCases.Answer advice = DrinkHabits.advise(club, p);
        VisLabel committee = new WrapLabel(LanguageModLoader.format("drink_committee_line",
                LanguageModLoader.getValue(DrinkHabits.choiceKey(advice.name()))));
        committee.setColor(UiTheme.color("text.muted"));
        box.add(committee).left().colspan(5).row();
        return box;
    }

    private static VisTextButton button(String text, DisciplineCases.Answer answer, SaveGame game, DisciplineCase c,
            Message letter, MessageManager messages, Runnable refresh) {
        VisTextButton b = new VisTextButton(text);
        b.setName(BUTTON + answer.name());
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                LocalDateTime today = game.getGameDate();
                DisciplineCases.answer(game, c, answer, today, messages);
                letter.setIsRead(true);
                refresh.run();
            }
        });
        return b;
    }
}
