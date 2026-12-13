package com.rndmodgames.futtoboru.tables.inbox;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.travel.AirTravel;
import com.rndmodgames.futtoboru.engine.travel.TravelRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CONT-13: under the travel-choice letter before a continental away leg, the two departures (fly the day before / two
 * days before), each with its cost, days away and how fresh the men should arrive (a word and stars, D46), the chosen
 * one greyed, and the why line (rest against cost). Once the party has flown, one line says so. Widgets only; the
 * numbers come from {@link AirTravel}.
 */
public final class AirTravelLetterActions {

    public static final String TABLE_NAME = "cont-travel-actions";
    /** a button is named this + the departure's days (1 or 2) */
    public static final String BUTTON_NAME = "cont-travel-";
    public static final String WHY_NAME = "cont-travel-why";
    public static final String DEFAULT_NAME = "cont-travel-default";
    public static final String DONE_NAME = "cont-travel-done";

    private AirTravelLetterActions() {
    }

    /** @return the actions of this letter, or null when it is not a travel letter of the manager's club */
    public static VisTable of(SaveGame game, Message letter, Runnable refresh) {
        if (game == null || letter == null || !AirTravel.MSG_LETTER.equals(letter.getMessageType())) {
            return null;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        return of(game, letter, TravelRules.of(db != null ? db.getGameData() : null), refresh);
    }

    /** {@link #of(SaveGame, Message, Runnable)} with given rules. */
    public static VisTable of(SaveGame game, Message letter, TravelRules rules, Runnable refresh) {
        Match m = AirTravel.matchOf(game, letter);
        if (m == null) {
            return null;
        }
        Club mine = game.getCurrentClub();
        Club home = game.getClubById(m.getHomeClubId());
        VisTable t = new VisTable(true);
        t.setName(TABLE_NAME);
        if (!AirTravel.canChoose(m)) {
            AirTravel.Departure d = AirTravel.Departure.decode(m.getAwayTravel());
            VisLabel done = new WrapLabel(LanguageModLoader.format("cont_travel_done",
                    d != null ? LanguageModLoader.getValue(d.nameKey()) : "-"));
            done.setName(DONE_NAME);
            done.setWrap(true);
            done.setColor(UiTheme.color("text.secondary"));
            t.add(done).left().growX().colspan(3);
            return t;
        }
        AirTravel.Departure chosen = AirTravel.Departure.decode(m.getAwayTravel());
        AirTravel.Departure inForce = AirTravel.planFor(rules, m, mine);
        double base = Fatigue.mean(mine);
        for (AirTravel.Departure d : AirTravel.Departure.values()) {
            AirTravel.Trip trip = AirTravel.trip(rules, home, mine, d);
            String label = LanguageModLoader.getValue(d.nameKey());
            if (d == chosen) {
                label += " " + LanguageModLoader.getValue("travel_option_chosen");
            }
            VisTextButton b = new VisTextButton(label);
            b.setName(BUTTON_NAME + d.days());
            b.setDisabled(d == chosen);
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (AirTravel.choose(m, d)) {
                        letter.setIsRead(true);
                    }
                    if (refresh != null) {
                        refresh.run();
                    }
                }
            });
            t.add(b).left().growX();
            String word = LanguageModLoader.getValue(Fatigue.wordKey(base + trip.fatigueAdd()));
            VisLabel line = new WrapLabel(LanguageModLoader.format("cont_travel_option_line", AirTravel.hours(trip.leg()),
                    Money.format(Shortlists.pounds(trip.costPence())), trip.daysAway(), word));
            line.setWrap(true);
            line.setName(LetterNotes.NOTE_PREFIX + b.getName()); // UXP-15b: this is the button's consequence line
            t.add(line).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
            t.add(PerceptionCard.starsWithWord(word, Fatigue.freshStars(base + trip.fatigueAdd()))).left().row();
        }
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("cont_travel_why"));
        why.setName(WHY_NAME);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        t.add(why).left().growX().colspan(3).row();
        if (chosen == null) {
            VisLabel def = new WrapLabel(LanguageModLoader.format("cont_travel_default",
                    LanguageModLoader.getValue(inForce.nameKey())));
            def.setName(DEFAULT_NAME);
            def.setWrap(true);
            def.setColor(UiTheme.color("text.secondary"));
            t.add(def).left().growX().colspan(3).row();
        }
        return t;
    }
}
