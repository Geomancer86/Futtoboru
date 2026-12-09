package com.rndmodgames.futtoboru.tables.person;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Family;
import com.rndmodgames.futtoboru.data.Kin;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.career.FamilyEvents;
import com.rndmodgames.futtoboru.engine.career.FamilyLife;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.NameSex;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-13 (D83 Q-5): the family screen of the player's man, reached from Personal details: his wife (name, age, wedding
 * day), his children (name, age, sex, schooling: "-" until SUCC-06/14), his brothers and sisters, and the dated list of
 * events. A bachelor sees when the next marriage letter is due, in words. Nothing here is judged, so no stars (D46).
 */
public final class FamilyPage {

    public static final String PAGE_NAME = "family-page";
    public static final String BACK_NAME = "family-back";
    public static final String OPEN_NAME = "family-open";
    public static final String EMPTY_NAME = "family-bachelor";

    private FamilyPage() {
    }

    /** @return {@code n} (0-99) in words, as the letters write an age: "twenty-six" */
    public static String inWords(int n) {
        if (n < 0 || n > 99) {
            return Integer.toString(n);
        }
        String[] ones = LanguageModLoader.getValue("family_words_ones").split(",");
        if (n < 20) {
            return ones[n].trim();
        }
        String[] tens = LanguageModLoader.getValue("family_words_tens").split(",");
        String ten = tens[n / 10 - 2].trim();
        return n % 10 == 0 ? ten : ten + "-" + ones[n % 10].trim();
    }

    /** @return the page for {@code man}; {@code back} returns to Personal details */
    public static VisTable of(SaveGame save, Person man, Runnable back) {
        VisTable page = new VisTable(true);
        page.setName(PAGE_NAME);
        page.top().left();
        float gap = UiTheme.space("sm");
        Family family = man.getFamily();
        LocalDate today = save.getGameDate().toLocalDate();

        VisTable head = Cards.card("family_title");
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue("family_back"));
        button.setName(BACK_NAME);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                back.run();
            }
        });
        head.add(button).left();
        page.add(head).left().top().growX().padBottom(gap).row();

        page.add(spouseCard(save, man, family, today)).left().top().growX().padBottom(gap).row();
        page.add(kinCard("family_children", family == null ? List.of() : family.getChildren(), true, today)).left().top()
                .growX().padBottom(gap).row();
        page.add(kinCard("family_siblings", family == null ? List.of() : family.getSiblings(), false, today)).left().top()
                .growX().padBottom(gap).row();
        page.add(eventsCard(family)).left().top().growX().padBottom(gap).row();
        page.add().grow();
        return page;
    }

    private static VisTable spouseCard(SaveGame save, Person man, Family family, LocalDate today) {
        VisTable card = Cards.card("family_spouse");
        if (family != null && family.isMarried()) {
            Kin wife = family.getSpouse();
            Cards.pair(card, LanguageModLoader.getValue("family_name"), new WrapLabel(wife.fullName()));
            Cards.pair(card, LanguageModLoader.getValue("family_age"), new WrapLabel(Integer.toString(wife.ageOn(today))));
            Cards.pair(card, LanguageModLoader.getValue("family_wedding"), new WrapLabel(family.getMarriedOn() == null
                    ? "-" : GameFormat.mediumDate(family.getMarriedOn())));
            return card;
        }
        String line;
        if (family != null && FamilyLife.PENDING.equals(family.getMarriageAnswer())) {
            line = LanguageModLoader.getValue("family_bachelor_pending");
        } else if (man.getBirthDate() == null) {
            line = LanguageModLoader.getValue("family_bachelor_none");
        } else {
            int age = Period.between(man.getBirthDate().toLocalDate(), today).getYears();
            int next = FamilyEvents.nextLetterAge(family, age, today.getYear(), FamilyLife.countryOf(save),
                    FamilyLife.marryAgeOf(man, FamilyLife.countryOf(save), today.getYear()));
            line = next < 0 ? LanguageModLoader.getValue("family_bachelor_none")
                    : LanguageModLoader.format("family_bachelor_next", inWords(next));
        }
        WrapLabel label = new WrapLabel(LanguageModLoader.getValue("family_bachelor") + " " + line);
        label.setName(EMPTY_NAME);
        card.add(label).left().growX();
        return card;
    }

    private static VisTable kinCard(String titleKey, List<Kin> kin, boolean children, LocalDate today) {
        VisTable card = Cards.card(titleKey);
        if (kin.isEmpty()) {
            card.add(Cards.dim(LanguageModLoader.getValue(children ? "family_no_children" : "family_no_siblings")))
                    .left().growX();
            return card;
        }
        float age = UiTheme.size("col.short");
        float sex = UiTheme.size("col.long");
        float school = UiTheme.size("col.long");
        VisTable grid = new VisTable(true);
        grid.add(Cards.dim(LanguageModLoader.getValue("family_name"))).left().growX();
        grid.add(Cards.dim(LanguageModLoader.getValue("family_age"))).left().width(age);
        grid.add(Cards.dim(LanguageModLoader.getValue("family_sex"))).left().width(sex);
        if (children) {
            grid.add(Cards.dim(LanguageModLoader.getValue("family_schooling"))).left().width(school);
        }
        grid.row();
        for (Kin k : kin) {
            grid.add(new WrapLabel(k.fullName() + (k.isAlive() ? "" : " " + LanguageModLoader.getValue("family_dead"))))
                    .left().growX();
            grid.add(new WrapLabel(Integer.toString(k.ageOn(today)))).left().width(age);
            grid.add(new WrapLabel(LanguageModLoader.getValue(
                    k.getSex() == NameSex.FEMALE ? "family_daughter" : "family_son"))).left().width(sex);
            if (children) {
                grid.add(new WrapLabel(schooling(k))).left().width(school);
            }
            grid.row();
        }
        card.add(grid).left().growX();
        return card;
    }

    /** @return "-" while at the first school years, then his or her path in a word */
    static String schooling(Kin k) {
        return com.rndmodgames.futtoboru.engine.career.FamilyKids.pathWord(k.getPath());
    }

    private static VisTable eventsCard(Family family) {
        VisTable card = Cards.card("family_events");
        List<FamilyEvents.Event> events = FamilyEvents.of(family);
        if (events.isEmpty()) {
            card.add(Cards.dim(LanguageModLoader.getValue("family_no_events"))).left().growX();
            return card;
        }
        for (FamilyEvents.Event e : events) {
            String key = switch (e.kind()) {
            case FamilyEvents.MARRIAGE -> "family_event_marriage";
            case FamilyEvents.LEFT_SCHOOL -> "family_event_left_school";
            case FamilyEvents.FIRST_MATCH -> "family_event_first_match";
            case FamilyEvents.CHILD_MARRIAGE -> "family_event_child_marriage";
            default -> "family_event_birth";
            };
            card.add(new WrapLabel(LanguageModLoader.format(key, GameFormat.mediumDate(e.date()), e.who().fullName(),
                    e.who().getPath() == null ? "" : com.rndmodgames.futtoboru.engine.career.FamilyKids.pathWord(e.who().getPath()))))
                    .left().growX().row();
        }
        return card;
    }
}
