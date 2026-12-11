package com.rndmodgames.futtoboru.tables.club;

import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.jobs.StaffHire;
import com.rndmodgames.futtoboru.engine.jobs.StaffOverview;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-12: the action card at the top of the Staff page: one primary button and the line on why it is the one. A vacant
 * post with a short list opens the list in place; a vacant post filled elsewhere (the trainer: the Training page; the top
 * post: the men who run the club) goes there; with every post filled the primary is what the committee (or board, or
 * comision directiva, by era and country) expects of you.
 */
public final class StaffActions {

    /** the actor name of the primary button */
    public static final String PRIMARY = "staff-primary";
    /** the actor name of the quiet button beside it */
    public static final String SECONDARY = "staff-secondary";
    /** the actor name of the why line */
    public static final String WHY = "staff-primary-why";

    private StaffActions() {
    }

    private static VisTextButton button(String text, String name, boolean primary, String tip, Runnable go) {
        VisTextButton b = primary ? new VisTextButton(text, UiTheme.style("button.primary")) : new VisTextButton(text);
        b.setName(name);
        UiTooltips.tip(b, tip);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                go.run();
            }
        });
        return b;
    }

    /** the first vacant row (the ones with a short list first), or null */
    public static StaffOverview.Row firstVacant(SaveGame game, Club club) {
        List<StaffOverview.Row> rows = StaffOverview.rows(game, club);
        List<String> listed = StaffHire.emptyPosts(game, club);
        for (StaffOverview.Row r : rows) {
            if (r.vacant() && listed.contains(r.post())) {
                return r;
            }
        }
        return ClubActions.vacancy(game, club);
    }

    /** what the empty post costs the club: its own line where there is one, else what the post does */
    static String cost(StaffOverview.Row row) {
        String key = StaffPostsCard.whyKey(row.post());
        return LanguageModLoader.hasValue(key) ? LanguageModLoader.getValue(key) : row.effect();
    }

    /**
     * @param openList opens the short list of a post in the page (called with the post id)
     */
    public static VisTable card(SaveGame game, Club club, MainMenuManager menu, java.util.function.Consumer<String> openList) {
        StaffOverview.Row vacant = firstVacant(game, club);
        String body = ClubActions.bodyWord(game, club);
        VisTable buttons = new VisTable(true);
        String why;
        if (vacant != null) {
            boolean listed = StaffHire.emptyPosts(game, club).contains(vacant.post());
            if (listed) {
                buttons.add(button(LanguageModLoader.format("uxp_staff_hire_post", vacant.label()), PRIMARY, true,
                        "tip_uxp_staff_hire_post", () -> openList.accept(vacant.post())));
            } else if (vacant.hireScreen() != null) {
                buttons.add(button(LanguageModLoader.format("uxp_staff_fill_post", vacant.label()), PRIMARY, true,
                        "tip_uxp_staff_fill_post", () -> menu.setActiveMainScreen(vacant.hireScreen())));
            } else {
                buttons.add(button(LanguageModLoader.format("uxp_staff_fill_top", body, vacant.label()), PRIMARY, true,
                        "tip_uxp_staff_fill_top", () -> menu.setActiveMainScreen(GameScreenId.COMMITTEE)));
            }
            why = LanguageModLoader.format("uxp_staff_why_vacant", vacant.label(), cost(vacant));
            buttons.add(button(LanguageModLoader.getValue("uxp_staff_training"), SECONDARY, false,
                    "tip_uxp_staff_training", () -> menu.setActiveMainScreen(GameScreenId.TRAINING)));
        } else {
            buttons.add(button(LanguageModLoader.format("uxp_club_board_open", body), PRIMARY, true,
                    "tip_uxp_club_board_open", () -> menu.setActiveMainScreen(GameScreenId.COMMITTEE)));
            buttons.add(button(LanguageModLoader.getValue("uxp_staff_training"), SECONDARY, false,
                    "tip_uxp_staff_training", () -> menu.setActiveMainScreen(GameScreenId.TRAINING)));
            why = LanguageModLoader.format("uxp_staff_why_full", body);
        }
        VisTable card = Cards.card();
        card.setName("staff-actions");
        card.add(buttons).left().row();
        com.kotcrab.vis.ui.widget.VisLabel line = Cards.prose(why, "text.secondary");
        line.setName(WHY);
        card.add(line).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        return card;
    }
}
