package com.rndmodgames.futtoboru.tables.club;

import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview.Row;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POL-10 (D46): "Staff", the club's posts on the game's date ({@link StaffOverview}): each post, who holds it, what it
 * does in words, the man's skill in words and stars, and for a vacancy a line on how to fill it with a button to the
 * Training page, where the advert and the applicants are (MGR-09). Read only otherwise.
 */
public class StaffScreenTable extends VisTable {

    /** the names of the pieces, for the headless tests */
    public static final String CARD_NAME = "staff-card-";
    public static final String VACANCY_NAME = "staff-vacancy-";
    public static final String HIRE_NAME = "staff-hire-";

    private final Game game;
    private final VisTable content = new VisTable(false);

    public StaffScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    /** rebuilds the page from the game's date and the club the player works for */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        Club club = save != null ? save.getCurrentClub() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        content.add(Cards.heading(LanguageModLoader.getValue("staff_overview_title"), "title")).padLeft(pad).padTop(pad)
                .row();
        if (club == null) {
            content.add(Cards.prose(LanguageModLoader.getValue("staff_overview_none"), "text.secondary")).padLeft(pad)
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return;
        }
        content.add(Cards.prose(LanguageModLoader.format("staff_overview_intro", club.getName()), "text.secondary"))
                .padLeft(pad).padBottom(pad).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        List<Row> rows = StaffOverview.rows(save, club);
        for (int i = 0; i < rows.size(); i++) {
            VisTable card = card(rows.get(i), i);
            card.setName(CARD_NAME + i);
            content.add(card).left().padLeft(pad).padBottom(pad).row();
        }
        content.add().height(UiTheme.space("lg")).row();
    }

    private VisTable card(Row row, int index) {
        VisTable card = Cards.card();
        float wide = UiTheme.size("text.wrap");
        card.add(Cards.heading(row.label(), "subheading")).left().colspan(2).row();
        VisTable who = new VisTable(true);
        who.add(Cards.prose(row.holder() != null ? row.holder() : LanguageModLoader.getValue("staff_overview_vacant"),
                row.vacant() ? "state.warning" : "text.primary")).left();
        if (row.skillWords() != null) {
            who.add(PerceptionCard.verdict(row.skillWords(), row.stars(), null, false)).left();
        }
        card.add(who).left().colspan(2).row();
        card.add(Cards.prose(row.effect(), "text.secondary")).left().colspan(2).width(wide)
                .minWidth(WrapLabel.narrowest()).row();
        if (row.vacancy() != null) {
            com.kotcrab.vis.ui.widget.VisLabel line = Cards.prose(row.vacancy(), "text.primary");
            line.setName(VACANCY_NAME + index);
            card.add(line).left().colspan(2).width(wide).minWidth(WrapLabel.narrowest()).row();
            if (row.hireScreen() != null) {
                VisTextButton hire = new VisTextButton(LanguageModLoader.getValue("staff_overview_hire"));
                hire.setName(HIRE_NAME + index);
                hire.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        MainMenuManager menu = game instanceof Futtoboru && ((Futtoboru) game).getGameEngine() != null
                                ? ((Futtoboru) game).getGameEngine().getMainMenuManager() : null;
                        if (menu != null) {
                            menu.openMenuEntry(row.hireScreen());
                        }
                    }
                });
                card.add(hire).left().colspan(2);
                card.row();
            }
        }
        return card;
    }
}
