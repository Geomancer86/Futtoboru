package com.rndmodgames.futtoboru.tables.injuries;

import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Treatment;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.injuries.InjuryManager;
import com.rndmodgames.futtoboru.engine.injuries.Treatments;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.tables.recruitment.StarRating;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MED-01: under the injury letter, each hurt man's treatment: the trainer's sponge and rest, a bone-setter, or playing
 * him through it. Each option shows its fee, his days out and its risk in words and 1-5 stars of safety (D46), with a
 * "why" line; the committee's choice (taken if the secretary does not answer in time) is named with its reason. The
 * buttons call the same {@link Treatments#choose} the committee and the AI clubs use.
 */
public final class TreatmentLetterActions {

    /** Actor name of an option's button: this + treatment id + ":" + option name. */
    public static final String BUTTON_NAME = "treat-";
    /** Actor name of a settled treatment's line: this + treatment id. */
    public static final String DONE_NAME = "treat-done-";

    private TreatmentLetterActions() {
    }

    /** @return the treatments of this injury letter, or null when it is not one or asks about nobody */
    public static VisTable of(SaveGame game, Message letter, MessageManager messages, Runnable refresh) {
        if (game == null || letter == null || !InjuryManager.MSG_INJURY.equals(letter.getMessageType())) {
            return null;
        }
        List<Treatment> treatments = Treatments.ofLetter(game, letter);
        if (treatments.isEmpty()) {
            return null;
        }
        VisTable t = new VisTable(true);
        LocalDate today = game.getGameDate() != null ? game.getGameDate().toLocalDate() : null;
        for (Treatment tr : treatments) {
            if (!tr.isOpen()) {
                VisLabel done = WrapLabel.wrapped(Treatments.doneText(game, tr));
                done.setName(DONE_NAME + tr.getId());
                t.add(done).left().padBottom(UiTheme.space("xs")).row();
                continue;
            }
            t.add(man(game, tr, letter, messages, refresh, today)).left().padBottom(UiTheme.space("sm")).row();
        }
        return t;
    }

    private static VisTable man(SaveGame game, Treatment tr, Message letter, MessageManager messages, Runnable refresh,
            LocalDate today) {
        VisTable box = new VisTable(true);
        Player p = Treatments.playerOf(game, tr);
        String name = p != null ? com.rndmodgames.futtoboru.engine.team.TeamSheets.nameOf(p) : "";
        String kind = tr.getKindEnum() != null ? LanguageModLoader.getValue(tr.getKindEnum().labelKey()) : "";
        VisLabel head = WrapLabel.wrapped(LanguageModLoader.format("treat_head", name, kind,
                Treatments.daysText(Treatments.daysLeft(tr, Treatments.Option.REST, today))));
        head.setFontScale(UiTheme.fontScale("heading"));
        box.add(head).left().colspan(5).row();
        for (Treatments.Option o : Treatments.options(tr)) {
            Treatments.Effect e = Treatments.effect(tr, o);
            VisTextButton b = new VisTextButton(LanguageModLoader.getValue(Treatments.nameKey(tr, o)));
            b.setName(BUTTON_NAME + tr.getId() + ":" + o.name());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Treatments.choose(game, tr, o, game.getGameDate(), false, messages);
                    if (Treatments.answered(game, letter)) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            box.add(b).left().fillX();
            box.add(new WrapLabel(e.cost().signum() > 0 ? LanguageModLoader.format("treat_cost", Money.format(e.cost()))
                    : LanguageModLoader.getValue("treat_cost_free"))).left();
            box.add(new WrapLabel(LanguageModLoader.format("treat_out",
                    Treatments.daysText(Treatments.daysLeft(tr, o, today))))).left();
            box.add(new WrapLabel(LanguageModLoader.getValue(Treatments.riskKey(e.risk())))).left();
            box.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(PerceptionStars.whole(Treatments.safetyStars(e.risk())))).left();
            box.row();
            VisLabel why = WrapLabel.wrapped(Treatments.whyLine(tr, o));
            why.setColor(UiTheme.color("text.secondary"));
            why.setName(com.rndmodgames.futtoboru.tables.inbox.LetterNotes.NOTE_PREFIX + b.getName()); // UXP-15b
            box.add(why).left().colspan(5).padBottom(UiTheme.space("xs")).row();
        }
        Treatments.Advice advice = Treatments.advise(game, tr, today);
        // ROLL-FLOW: the long lines wrap (the committee's line ran past the inbox's right edge at 1280 wide)
        VisLabel committee = WrapLabel.wrapped(LanguageModLoader.format("treat_committee_line",
                tr.getDecideBy() != null ? GameFormat.mediumDate(tr.getDecideBy().toLocalDate()) : "",
                LanguageModLoader.getValue(Treatments.nameKey(tr, advice.option())),
                LanguageModLoader.getValue(advice.whyKey())));
        committee.setColor(UiTheme.color("text.muted"));
        box.add(committee).left().colspan(5).row();
        return box;
    }
}
