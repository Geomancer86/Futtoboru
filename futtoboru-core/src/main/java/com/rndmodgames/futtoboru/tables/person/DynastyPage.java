package com.rndmodgames.futtoboru.tables.person;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.engine.career.Dynasty;
import com.rndmodgames.futtoboru.engine.jobs.Succession;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.player.Cards;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUCC-09 (D83 Q-7): "Your line", the dynasty page of one save: a card for every man of it in order (years, clubs,
 * honours, his fame in words and 1-5 stars, how he left, whose heir or protege he was); the last man's card carries his
 * record. The cross-save Hall of the game is SUCC-16.
 */
public final class DynastyPage {

    public static final String PAGE_NAME = "dynasty-page";
    public static final String BACK_NAME = "dynasty-back";
    public static final String OPEN_NAME = "dynasty-open";
    public static final String MAN_NAME = "dynasty-man-";

    private DynastyPage() {
    }

    /** @return the page; {@code back} (labelled by the bundle key {@code backKey}) leaves it */
    public static VisTable of(SaveGame save, String backKey, Runnable back) {
        VisTable page = new VisTable(true);
        page.setName(PAGE_NAME);
        page.top().left();
        float gap = UiTheme.space("sm");
        VisTable head = Cards.card("dynasty_title");
        head.add(WrapLabel.wrapped(LanguageModLoader.getValue("dynasty_intro"))).left().growX().row();
        VisTextButton button = new VisTextButton(LanguageModLoader.getValue(backKey));
        button.setName(BACK_NAME);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                back.run();
            }
        });
        head.add(button).left();
        page.add(head).left().top().growX().padBottom(gap).row();
        List<Dynasty.Man> line = Dynasty.line(save);
        for (int i = 0; i < line.size(); i++) {
            VisTable card = manCard(line.get(i));
            card.setName(MAN_NAME + i);
            page.add(card).left().top().growX().padBottom(gap).row();
        }
        page.add().grow();
        return page;
    }

    /** @return "Heir of X" (by the kind of the man's coming), or null for the first man */
    public static String linkLine(Dynasty.Man m) {
        if (m.followed() == null) {
            return null;
        }
        String key = m.kind() == null ? "dynasty_link_committee" : "dynasty_link_" + m.kind();
        return LanguageModLoader.format(key, m.followed());
    }

    private static VisTable manCard(Dynasty.Man m) {
        VisTable card = Cards.card();
        String years = m.toYear() == 0 ? LanguageModLoader.format("dynasty_years_now", m.fromYear())
                : LanguageModLoader.format("dynasty_years", m.fromYear(), m.toYear());
        card.add(Cards.titleLabel(m.name())).left().growX().row();
        card.add(WrapLabel.wrapped(years)).left().growX().row();
        String link = linkLine(m);
        if (link != null) {
            card.add(WrapLabel.wrapped(link)).left().growX().row();
        }
        card.add(WrapLabel.wrapped(m.clubs().isEmpty() ? LanguageModLoader.getValue("dynasty_no_club")
                : LanguageModLoader.format("dynasty_clubs", String.join(", ", m.clubs())))).left().growX().row();
        card.add(WrapLabel.wrapped(LanguageModLoader.format("dynasty_honours", m.honours()))).left().growX().row();
        double spread = m.last() ? ManagerDetailsData.SELF_SPREAD : ManagerDetailsData.OTHER_SPREAD;
        card.add(PerceptionCard.verdict(LanguageModLoader.getValue(ManagerDetailsData.reputationKey(m.fame())),
                ManagerDetailsData.reputationStars(m.fame(), spread), GameFormat.integer(m.fame()), m.last())).left()
                .row();
        card.add(WrapLabel.wrapped(LanguageModLoader.format("dynasty_record", m.seasons(), m.cups(), m.menSigned(),
                m.dismissals()))).left().growX().row();
        String how = m.how() == null ? LanguageModLoader.getValue("dynasty_still_here")
                : LanguageModLoader.format("dynasty_left",
                        LanguageModLoader.getValue(Succession.reasonKey("reason", m.how())));
        card.add(Cards.dim(how)).left().growX().row();
        return card;
    }
}
