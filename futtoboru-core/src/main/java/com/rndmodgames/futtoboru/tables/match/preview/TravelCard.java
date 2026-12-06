package com.rndmodgames.futtoboru.tables.match.preview;

import java.util.List;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.function.Consumer;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.training.Fatigue;
import com.rndmodgames.futtoboru.engine.travel.Travel;
import com.rndmodgames.futtoboru.engine.travel.TravelPlan;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.ui.UiTheme;

/**
 * TRAVEL-01 (D60 P5): the "Travel" choice on the match hub before an away match. A one-line strip with the plan in
 * force (cost, hours, how fresh the men should arrive: a word and stars, D46) and, opened, the plans open on the
 * journey with the same two facts for each, so the secretary weighs cost against freshness. Widgets only; the numbers
 * come from {@link Travel}.
 */
final class TravelCard {

    static final String STRIP_NAME = "hub-travel-strip";
    static final String BUTTON_NAME = "hub-travel";
    static final String LINE_NAME = "hub-travel-line";
    static final String CARD_NAME = "hub-travel-card";
    static final String CHOICE_NAME = "hub-travel-";
    static final String STANDING_NAME = "hub-travel-standing";

    private TravelCard() {
    }

    /** the word of the fatigue the men arrive with, from the squad's present fatigue and the journey's addition */
    static String arriveWord(double base, double add) {
        return LanguageModLoader.getValue(Fatigue.wordKey(base + add));
    }

    /** the strip under the hub's steps: the Travel button and one line on the plan in force */
    static VisTable strip(Travel.Option o, boolean standing, double base, Runnable toggle) {
        VisTable strip = new VisTable();
        strip.setName(STRIP_NAME);
        strip.setBackground(CompetitionUi.card());
        strip.pad(UiTheme.space("sm"));
        VisTextButton open = new VisTextButton(LanguageModLoader.getValue("hub_travel_title"));
        open.setName(BUTTON_NAME);
        open.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                toggle.run();
            }
        });
        strip.add(open).left().padRight(UiTheme.space("sm"));
        String name = LanguageModLoader.getValue(o.plan().nameKey())
                + (standing ? " " + LanguageModLoader.getValue("hub_travel_standing") : "");
        VisLabel line = new WrapLabel(LanguageModLoader.format("hub_travel_line", name, hours(o),
                Money.format(Shortlists.pounds(o.costPence())), arriveWord(base, o.fatigueAdd()))
                + (o.sea() != null ? " " + seaLine(o.sea()) : ""));
        line.setName(LINE_NAME);
        line.setWrap(true);
        strip.add(line).left().growX().padRight(UiTheme.space("sm"));
        strip.add(PerceptionCard.starsWithWord(arriveWord(base, o.fatigueAdd()),
                Fatigue.freshStars(base + o.fatigueAdd()))).left();
        return strip;
    }

    /**
     * The card with every open plan: a button, its cost, hours and freshness (word and stars), a warning where the
     * run may be late; a button to make the plan in force the club's usual way.
     */
    static VisTable choices(String town, List<Travel.Option> options, TravelPlan inForce, TravelPlan usual, double base,
            Consumer<TravelPlan> choose, Runnable makeUsual) {
        VisTable card = new VisTable();
        card.setName(CARD_NAME);
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("sm"));
        VisLabel title = new WrapLabel(LanguageModLoader.format("travel_card_title", town));
        title.setColor(UiTheme.color("text.heading"));
        card.add(title).colspan(3).left().row();
        VisLabel honest = new WrapLabel(LanguageModLoader.getValue("travel_card_honest"));
        honest.setWrap(true);
        honest.setColor(UiTheme.color("text.secondary"));
        card.add(honest).colspan(3).left().growX().padBottom(UiTheme.space("xs")).row();
        for (Travel.Option o : options) {
            String label = LanguageModLoader.getValue(o.plan().nameKey());
            if (o.plan().equals(inForce)) {
                label += " " + LanguageModLoader.getValue("travel_option_chosen");
            }
            if (o.plan().equals(usual)) {
                label += " " + LanguageModLoader.getValue("travel_option_standing");
            }
            VisTextButton b = new VisTextButton(label);
            b.setName(CHOICE_NAME + o.plan().encode());
            b.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    choose.accept(o.plan());
                }
            });
            card.add(b).left().growX().padRight(UiTheme.space("sm")).padTop(UiTheme.space("xs"));
            String word = arriveWord(base, o.fatigueAdd());
            String text = LanguageModLoader.format("travel_option_line", hours(o),
                    Money.format(Shortlists.pounds(o.costPence())), word);
            if (o.sea() != null) {
                text += " " + seaLine(o.sea());
            }
            if (o.lateChance() > 0) {
                text += " " + LanguageModLoader.getValue("travel_option_late");
            }
            VisLabel line = new WrapLabel(text);
            line.setWrap(true);
            card.add(line).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padRight(UiTheme.space("sm"))
                    .padTop(UiTheme.space("xs"));
            card.add(PerceptionCard.starsWithWord(word, Fatigue.freshStars(base + o.fatigueAdd()))).left()
                    .padTop(UiTheme.space("xs")).row();
        }
        VisTextButton keep = new VisTextButton(LanguageModLoader.getValue("travel_make_standing"));
        keep.setName(STANDING_NAME);
        keep.setDisabled(inForce.equals(usual));
        keep.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (!keep.isDisabled()) {
                    makeUsual.run();
                }
            }
        });
        card.add(keep).colspan(3).left().padTop(UiTheme.space("sm"));
        return card;
    }

    /** SEA-LEG-01: the water on the journey, in words ("12 days at sea each way", "a ferry crossing of about 8 hours") */
    static String seaLine(Travel.SeaLeg sea) {
        return sea.ocean() ? LanguageModLoader.format("travel_sea_ocean", sea.days())
                : LanguageModLoader.format("travel_sea_ferry", String.format(java.util.Locale.ROOT, "%.0f", sea.hours()));
    }

    /** hours as one decimal, "3.5" */
    static String hours(Travel.Option o) {
        return String.format(java.util.Locale.ROOT, "%.1f", o.hours());
    }
}
