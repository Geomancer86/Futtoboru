package com.rndmodgames.futtoboru.tables.person;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.career.Hall;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-16 (D83 Q-7): the Hall of the game, the page of the main menu's Hall screen: every ended career of this
 * profile, newest first, each a card with a Details button that opens the full record; Back leaves the detail, then
 * the page.
 */
public final class HallPage extends VisTable {

    public static final String PAGE_NAME = "hall-page";
    public static final String BACK_NAME = "hall-back";
    public static final String EMPTY_NAME = "hall-empty";
    public static final String ENTRY_NAME = "hall-entry-";
    public static final String OPEN_NAME = "hall-open-";
    public static final String DETAIL_NAME = "hall-detail";
    public static final String DETAIL_BACK_NAME = "hall-detail-back";

    private final List<Hall.Entry> entries;
    private final Runnable back;

    /** @param entries the records, newest first ({@link Hall#read()}); {@code back} leaves the page */
    public HallPage(List<Hall.Entry> entries, Runnable back) {
        super(true);
        this.entries = entries;
        this.back = back;
        setName(PAGE_NAME);
        top().left();
        showList();
    }

    private void showList() {
        clearChildren();
        float gap = UiTheme.space("sm");
        VisTable head = Cards.card("hall_title");
        head.add(WrapLabel.wrapped(LanguageModLoader.getValue("hall_intro"))).left().growX().row();
        head.add(button("hall_back", BACK_NAME, back)).left();
        add(head).left().top().growX().padBottom(gap).row();
        if (entries.isEmpty()) {
            VisTable empty = Cards.card();
            empty.setName(EMPTY_NAME);
            empty.add(WrapLabel.wrapped(LanguageModLoader.getValue("hall_empty"))).left().growX().row();
            add(empty).left().top().growX().row();
        }
        for (int i = 0; i < entries.size(); i++) {
            final Hall.Entry e = entries.get(i);
            VisTable card = Cards.card();
            card.setName(ENTRY_NAME + i);
            card.add(Cards.titleLabel(e.name)).left().growX().row();
            card.add(WrapLabel.wrapped(years(e))).left().growX().row();
            card.add(fame(e)).left().row();
            card.add(button("hall_details", OPEN_NAME + i, () -> showDetail(e))).left();
            add(card).left().top().growX().padBottom(gap).row();
        }
        add().grow();
    }

    private void showDetail(Hall.Entry e) {
        clearChildren();
        float gap = UiTheme.space("sm");
        VisTable card = Cards.card();
        card.setName(DETAIL_NAME);
        card.add(Cards.titleLabel(e.name)).left().growX().row();
        card.add(WrapLabel.wrapped(years(e))).left().growX().row();
        card.add(WrapLabel.wrapped(e.clubs.isEmpty() ? LanguageModLoader.getValue("dynasty_no_club")
                : LanguageModLoader.format("dynasty_clubs", String.join(", ", e.clubs)))).left().growX().row();
        card.add(WrapLabel.wrapped(LanguageModLoader.format("dynasty_honours", e.honours))).left().growX().row();
        card.add(fame(e)).left().row();
        card.add(WrapLabel.wrapped(LanguageModLoader.format("hall_record", e.seasons, e.cups))).left().growX().row();
        card.add(WrapLabel.wrapped(LanguageModLoader.format("hall_dynasty", e.dynastyMen, e.dynastyYears())))
                .left().growX().row();
        if (!e.reason.isEmpty()) {
            card.add(Cards.dim(LanguageModLoader.format("dynasty_left",
                    LanguageModLoader.getValue(Succession.reasonKey("reason", e.reason))))).left().growX().row();
        }
        card.add(WrapLabel.wrapped(LanguageModLoader.format("hall_world", e.startYear,
                LanguageModLoader.getValue(WorldMode.parse(e.mode).labelKey())))).left().growX().row();
        card.add(button("hall_back_list", DETAIL_BACK_NAME, this::showList)).left();
        add(card).left().top().growX().padBottom(gap).row();
        add().grow();
    }

    private static String years(Hall.Entry e) {
        return LanguageModLoader.format("hall_years", e.dynastyFrom, e.endedYear);
    }

    private static Actor fame(Hall.Entry e) {
        return PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(e.fame)),
                ManagerDetailsData.reputationStars(e.fame, ManagerDetailsData.SELF_SPREAD),
                GameFormat.integer(e.fame), true);
    }

    private static VisTextButton button(String key, String name, Runnable action) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(key));
        b.setName(name);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        return b;
    }
}
