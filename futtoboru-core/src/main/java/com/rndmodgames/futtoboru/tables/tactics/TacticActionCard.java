package com.rndmodgames.futtoboru.tables.tactics;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.schedule.CalendarData;
import com.rndmodgames.futtoboru.ui.TacticBoard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-10: the one obvious action of the Tactics screen, with its why line. A changed board first: "Save this as your
 * usual shape". Otherwise the next match: "Pick the side for Sat 4 Sep v X" (the team sheet), and the why line names
 * the men to fear when the scouts have filed a report, else says what the board is for. With no match fixed it points
 * to the fixtures. No rule lives here: it reads the dates and the sheet's state and hands the click to the screen.
 */
final class TacticActionCard {

    static final String CARD = "uxp10.card", PRIMARY = "uxp10.primary", WHY = "uxp10.why", SECOND = "uxp10.second",
            FLANK = "uxp18.flank";

    private static final String[] DAYS = { "schedule_mon", "schedule_tue", "schedule_wed", "schedule_thu", "schedule_fri",
            "schedule_sat", "schedule_sun" };

    private TacticActionCard() {
    }

    /** "Sat 4 Sep" in the language's pattern */
    static String day(LocalDate date) {
        return LanguageModLoader.getValue(DAYS[date.getDayOfWeek().getValue() - 1]) + " "
                + GameFormat.formatter("schedule_day_pattern", "d MMM").format(date);
    }

    /** the men the scouts flagged on the filed report, by name (empty without one) */
    static List<String> menToFear(TacticBoard.Opposition opposition) {
        List<String> out = new ArrayList<>();
        if (opposition != null && opposition.available()) {
            for (TacticBoard.Foe f : opposition.men()) {
                if (f.danger()) {
                    out.add(f.name());
                }
            }
        }
        return out;
    }

    static VisTable of(SaveGame save, Club club, MainMenuManager menu, boolean dirty, Runnable saveAction,
            TacticBoard.Opposition opposition) {
        VisTable card = new VisTable(true);
        card.setName(CARD);
        card.top().left();
        card.setBackground(CompetitionUi.card());
        card.pad(UiTheme.space("xs"));
        List<CalendarData.Dated> next = CalendarData.upcomingForGame(save, 1);
        boolean managed = TeamSheets.isManaged(club, save);
        String opponent = null;
        String when = null;
        if (!next.isEmpty()) {
            CalendarData.Dated d = next.get(0);
            opponent = d.entry().opponent() != null ? d.entry().opponent()
                    : LanguageModLoader.getValue("schedule_opponent_tbd");
            when = day(d.date());
        }
        VisTextButton primary;
        String why;
        String tip;
        Runnable click;
        boolean second = false;
        if (dirty && managed) {
            primary = new VisTextButton(LanguageModLoader.getValue("uxp10_save"));
            why = LanguageModLoader.getValue("uxp10_why_dirty");
            tip = "tip_uxp10_save";
            click = saveAction;
            second = opponent != null;
        } else if (opponent != null) {
            primary = new VisTextButton(managed ? LanguageModLoader.format("uxp10_pick", when, opponent)
                    : LanguageModLoader.format("uxp10_see", when, opponent));
            List<String> fear = menToFear(opposition);
            why = !managed ? LanguageModLoader.getValue("tac_board_readonly_committee")
                    : fear.isEmpty() ? LanguageModLoader.getValue("uxp10_why_pick")
                            : LanguageModLoader.format("uxp10_why_fear", String.join(", ", fear));
            tip = "tip_uxp10_pick";
            click = () -> {
                if (menu != null) {
                    menu.openTeamSheet();
                }
            };
        } else {
            primary = new VisTextButton(LanguageModLoader.getValue("uxp10_fixtures"));
            why = LanguageModLoader.getValue("uxp10_why_nomatch");
            tip = "tip_uxp10_fixtures";
            click = () -> {
                if (menu != null) {
                    menu.setActiveMainScreen(GameScreenId.SCHEDULE);
                }
            };
        }
        primary.setName(PRIMARY);
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                click.run();
            }
        });
        UiTooltips.tip(primary, tip);
        card.add(primary).left();
        if (second) {
            VisTextButton pick = new VisTextButton(LanguageModLoader.format("uxp10_pick", when, opponent));
            pick.setName(SECOND);
            pick.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (menu != null) {
                        menu.openTeamSheet();
                    }
                }
            });
            UiTooltips.tip(pick, "tip_uxp10_pick");
            card.add(pick).left();
        }
        card.row();
        VisLabel line = new WrapLabel(why);
        line.setName(WHY);
        line.setWrap(true);
        line.setColor(UiTheme.color("text.secondary"));
        card.add(line).left().growX().colspan(2).minWidth(WrapLabel.narrowest()).prefWidth(WrapLabel.narrowest());
        card.row();
        // UXP-18: the flank read through the club's own scouts, or plainly that the club does not know
        FlankRead.Read read = FlankRead.of(opponent != null, opposition);
        VisLabel flank = new WrapLabel(LanguageModLoader.getValue(read.key()));
        flank.setName(FLANK);
        flank.setWrap(true);
        flank.setColor(UiTheme.color(read.unknown() ? "text.muted" : "text.secondary"));
        card.add(flank).left().growX().colspan(2).minWidth(WrapLabel.narrowest()).prefWidth(WrapLabel.narrowest());
        return card;
    }

    /** the empty state: no club to set a side for (a fresh game before a club is taken) */
    static VisTable empty() {
        VisTable card = new VisTable(true);
        card.setName(CARD);
        card.top().left();
        VisLabel why = new WrapLabel(LanguageModLoader.getValue("uxp10_empty"));
        why.setName(WHY);
        why.setWrap(true);
        why.setColor(UiTheme.color("text.muted"));
        card.add(why).left().growX().minWidth(WrapLabel.narrowest()).prefWidth(WrapLabel.narrowest());
        return card;
    }
}
