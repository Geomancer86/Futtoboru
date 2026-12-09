package com.rndmodgames.futtoboru.tables.national;

import java.time.LocalDate;

import com.badlogic.gdx.Game;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.internationals.AiWindows;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalDesk;
import com.rndmodgames.futtoboru.engine.internationals.NationalRecord;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * NAT-14a (D88, Q-NAT-11 A): the national desk, the player's side on one page, from {@link NationalDesk}: the post and
 * whether he also runs a club, his standing with the body in words and stars (D46), the coming fixtures, the squad
 * called up for the next one with a why line, and the side's last results. With no club it is his whole job (the club
 * menus are gone); with a club it sits beside them.
 */
public class NationalDeskScreenTable extends VisTable {

    /** the names of the pieces, for the headless tests */
    public static final String POST_NAME = "nat-desk-post";
    public static final String STANDING_NAME = "nat-desk-standing";
    public static final String FIXTURES_NAME = "nat-desk-fixtures";
    public static final String SQUAD_NAME = "nat-desk-squad";
    public static final String RESULTS_NAME = "nat-desk-results";
    public static final String NONE_NAME = "nat-desk-none";
    public static final String POOL_BUTTON_NAME = "nat-desk-pool";
    public static final String HISTORY_NAME = "nat-desk-history";
    /** NAT-23: the name of a side's history link is this plus the country id */
    public static final String HISTORY_LINK_PREFIX = "nat-desk-history-";

    /** the words of the standing bands 1..5 (D46: a word with its stars) */
    private static final String[] CONFIDENCE_KEYS = { "nat_conf_1", "nat_conf_2", "nat_conf_3", "nat_conf_4",
            "nat_conf_5" };

    private final Game game;
    private final VisTable content = new VisTable(false);
    private com.rndmodgames.futtoboru.menu.MainMenuManager menuManager;

    /** NAT-15: the manager the squad button goes through */
    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public NationalDeskScreenTable(Game parent) {
        super(true);
        this.game = parent;
        top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        add(scroll).grow().fill();
    }

    /** rebuilds the page from the game's day */
    public void updateDynamicComponents() {
        SaveGame save = game instanceof Futtoboru ? ((Futtoboru) game).getSession().getGame() : null;
        content.clear();
        content.top().left();
        content.defaults().left();
        float pad = UiTheme.space("sm");
        LocalDate day = save == null || save.getGameDate() == null ? null : save.getGameDate().toLocalDate();
        NationalDesk desk = save == null ? null : NationalDesk.of(save, day);
        if (desk == null) {
            content.add(CompetitionUi.title(LanguageModLoader.getValue("national_desk"))).padLeft(pad).padTop(pad).row();
            VisLabel none = prose(LanguageModLoader.getValue("nat_desk_none"), "text.secondary");
            none.setName(NONE_NAME);
            content.add(none).padLeft(pad).width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
            return;
        }
        String side = CallUps.countryName(desk.country());
        content.add(CompetitionUi.title(LanguageModLoader.format("nat_desk_title", side))).padLeft(pad).padTop(pad).row();

        VisTable post = card(POST_NAME, LanguageModLoader.getValue("nat_desk_post"));
        line(post, LanguageModLoader.format("nat_desk_since", side,
                desk.since() == null ? "" : GameFormat.mediumDate(desk.since())), "text.primary");
        Club club = save.getCurrentClub();
        line(post, club != null ? LanguageModLoader.format("nat_desk_club_too", club.getName())
                : LanguageModLoader.getValue("nat_desk_no_club"), "text.secondary");
        content.add(post).padLeft(pad).padTop(UiTheme.space("md")).left().row();

        VisTable standing = card(STANDING_NAME, LanguageModLoader.getValue("nat_desk_standing"));
        String word = LanguageModLoader.getValue(CONFIDENCE_KEYS[desk.confidenceBand() - 1]);
        line(standing, PerceptionStars.withText(word, PerceptionStars.whole(desk.confidenceBand())), "text.primary");
        line(standing, LanguageModLoader.format("nat_desk_played", desk.played()), "text.secondary");
        content.add(standing).padLeft(pad).padTop(UiTheme.space("md")).left().row();

        VisTable fixtures = card(FIXTURES_NAME, LanguageModLoader.getValue("nat_desk_fixtures"));
        if (desk.fixtures().isEmpty()) {
            line(fixtures, LanguageModLoader.getValue("nat_desk_no_fixtures"), "text.secondary");
        }
        for (CallUps.Fixture f : desk.fixtures()) {
            line(fixtures, LanguageModLoader.format("nat_desk_fixture", GameFormat.mediumDate(f.date()),
                    CallUps.countryName(f.home()), CallUps.countryName(f.away()), competition(f.competition())),
                    "text.primary");
        }
        content.add(fixtures).padLeft(pad).padTop(UiTheme.space("md")).left().row();

        if (desk.next() != null) {
            CallUps.Fixture next = desk.next();
            VisTable squad = card(SQUAD_NAME, LanguageModLoader.format("nat_desk_squad",
                    CallUps.countryName(next.home()), CallUps.countryName(next.away())));
            if (desk.squad().isEmpty()) {
                line(squad, LanguageModLoader.getValue("nat_desk_squad_none"), "text.secondary");
            } else {
                line(squad, LanguageModLoader.format("nat_desk_squad_why", side), "text.secondary");
            }
            for (NationalDesk.Man m : desk.squad()) {
                line(squad, LanguageModLoader.format("nat_desk_man", name(m), m.club() == null ? "" : m.club().getName()),
                        "text.primary");
            }
            com.kotcrab.vis.ui.widget.VisTextButton name = new com.kotcrab.vis.ui.widget.VisTextButton(
                    LanguageModLoader.getValue("nat_desk_name_squad"));
            name.setName(POOL_BUTTON_NAME);
            name.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
                @Override
                public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                    if (menuManager != null) {
                        menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.NATIONAL_POOL);
                    }
                }
            });
            squad.add(name).left().padLeft(UiTheme.space("md")).row();
            content.add(squad).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        }

        VisTable results = card(RESULTS_NAME, LanguageModLoader.getValue("nat_desk_results"));
        if (desk.results().isEmpty()) {
            line(results, LanguageModLoader.getValue("nat_desk_no_results"), "text.secondary");
        }
        for (NationalRecord.Entry e : desk.results()) {
            line(results, LanguageModLoader.format("nat_desk_result", GameFormat.mediumDate(e.day()),
                    CallUps.countryName(e.home()), e.homeGoals(), e.awayGoals(), CallUps.countryName(e.away()),
                    competition(e.competition())), "text.primary");
        }
        content.add(results).padLeft(pad).padTop(UiTheme.space("md")).left().row();

        // NAT-23: the history page of the side and of each side it meets or met
        VisTable history = card(HISTORY_NAME, LanguageModLoader.getValue("nat23_histories"));
        java.util.Set<String> sides = new java.util.LinkedHashSet<>();
        sides.add(desk.country());
        for (CallUps.Fixture f : desk.fixtures()) {
            sides.add(f.home());
            sides.add(f.away());
        }
        for (NationalRecord.Entry e : desk.results()) {
            sides.add(e.home());
            sides.add(e.away());
        }
        for (String s : sides) {
            com.kotcrab.vis.ui.widget.LinkLabel link = new com.kotcrab.vis.ui.widget.LinkLabel(
                    LanguageModLoader.format("nat23_link", CallUps.countryName(s)));
            link.setName(HISTORY_LINK_PREFIX + s);
            link.setListener(url -> {
                if (menuManager != null) {
                    menuManager.setSelectedNationalSide(s);
                    menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.NATIONAL_HISTORY);
                }
            });
            history.add(link).left().padLeft(UiTheme.space("md")).row();
        }
        content.add(history).padLeft(pad).padTop(UiTheme.space("md")).left().row();
        content.add().height(UiTheme.space("lg")).row();
    }

    private static String competition(String c) {
        return c == null || c.isBlank() ? LanguageModLoader.getValue("nat_desk_friendly")
                : AiWindows.KIND_FRIENDLY.equals(c) ? LanguageModLoader.getValue("nat_desk_friendly")
                        : AiWindows.KIND_TOUR.equals(c) ? LanguageModLoader.getValue("nat_desk_tour") : c;
    }

    private static String name(NationalDesk.Man m) {
        if (m.player().getPerson() == null) {
            return String.valueOf(m.player().getId());
        }
        String first = m.player().getPerson().getName() == null ? "" : m.player().getPerson().getName();
        String last = m.player().getPerson().getLastname() == null ? "" : m.player().getPerson().getLastname();
        return (first + " " + last).trim();
    }

    private static VisTable card(String name, String heading) {
        VisTable card = new VisTable(true);
        card.setName(name);
        card.top().left();
        card.add(CompetitionUi.heading(heading)).growX().left().row();
        return card;
    }

    private static void line(VisTable card, String text, String color) {
        card.add(prose(text, color)).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                .padLeft(UiTheme.space("md")).row();
    }

    private static VisLabel prose(String text, String color) {
        VisLabel label = new WrapLabel(text);
        label.setWrap(true);
        label.setColor(UiTheme.color(color));
        return label;
    }
}
