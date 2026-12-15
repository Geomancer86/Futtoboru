package com.rndmodgames.futtoboru.tables.national;

import java.time.LocalDate;

import com.badlogic.gdx.Game;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.internationals.AiWindows;
import com.rndmodgames.futtoboru.engine.internationals.CallUps;
import com.rndmodgames.futtoboru.engine.internationals.NationalAims;
import com.rndmodgames.futtoboru.engine.internationals.NationalManagers;
import com.rndmodgames.futtoboru.engine.internationals.NationalDesk;
import com.rndmodgames.futtoboru.engine.internationals.NationalFriendlies;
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
    /** UXP-27: the action card, its primary and why line, and the card of his club's men called up */
    public static final String CARD_NAME = "nat-desk-actions";
    public static final String PRIMARY_NAME = "nat-desk-primary";
    public static final String WHY_NAME = "nat-desk-primary-why";
    public static final String MINE_NAME = "nat-desk-mine";
    public static final String POOL_BUTTON_NAME = "nat-desk-pool";
    public static final String HISTORY_NAME = "nat-desk-history";
    /** NAT-23: the name of a side's history link is this plus the country id */
    public static final String HISTORY_LINK_PREFIX = "nat-desk-history-";
    /** NAT-17: the Association's money card and its pieces */
    public static final String BUDGET_NAME = NationalBudgetCard.CARD_NAME;
    public static final String BUDGET_LEFT_NAME = NationalBudgetCard.LEFT_NAME;
    public static final String BUDGET_LEDGER_NAME = NationalBudgetCard.LEDGER_NAME;
    public static final String BUDGET_ROW_PREFIX = NationalBudgetCard.ROW_NAME;
    public static final String ARRANGE_NAME = "nat-desk-arrange";
    public static final String ARRANGE_REPLY_NAME = "nat-desk-arrange-reply";
    /** the last answer to an offer, kept across the rebuild */
    private String reply;
    /** NAT-16: the staff card and its pieces (a post's card, its short list button, a man, his Hire button) */
    public static final String STAFF_NAME = NationalStaffCard.CARD_NAME;
    public static final String STAFF_NONE_NAME = NationalStaffCard.NONE_NAME;
    public static final String STAFF_SLOT_NAME = NationalStaffCard.SLOT_NAME;
    public static final String STAFF_SHOW_NAME = NationalStaffCard.SHOW_NAME;
    public static final String STAFF_MAN_NAME = NationalStaffCard.CANDIDATE_NAME;
    public static final String STAFF_HIRE_NAME = NationalStaffCard.HIRE_NAME;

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
    private final NationalStaffCard staffCard = new NationalStaffCard();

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

        content.add(primaryCard(save, desk, side)).padLeft(pad).padTop(UiTheme.space("sm")).left().row(); // UXP-27
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"))
                .columnCap(780f); // UXP-27: the cards side by side where the window is wide
        content.add(flow).growX().padLeft(pad).padRight(pad).padTop(UiTheme.space("md")).row();
        VisTable calledUp = minesCard(save, desk);
        if (calledUp != null) {
            flow.with(calledUp);
        }

        VisTable post = card(POST_NAME, LanguageModLoader.getValue("nat_desk_post"));
        line(post, LanguageModLoader.format("nat_desk_since", side,
                desk.since() == null ? "" : GameFormat.mediumDate(desk.since())), "text.primary");
        Club club = save.getCurrentClub();
        line(post, club != null ? LanguageModLoader.format("nat_desk_club_too", club.getName())
                : LanguageModLoader.getValue("nat_desk_no_club"), "text.secondary");
        flow.with(post);

        VisTable staff = staffCard.build(save, desk.country(), Futtoboru.randomOf((Futtoboru) game),
                this::updateDynamicComponents); // NAT-16
        flow.with(staff);

        flow.with(NationalBudgetCard.build(save, desk.country(), day, this::updateDynamicComponents)); // NAT-17

        VisTable standing = card(STANDING_NAME, LanguageModLoader.getValue("nat_desk_standing"));
        String word = LanguageModLoader.getValue(CONFIDENCE_KEYS[desk.confidenceBand() - 1]);
        line(standing, PerceptionStars.withText(word, PerceptionStars.whole(desk.confidenceBand())), "text.primary");
        line(standing, LanguageModLoader.format("nat_desk_played", desk.played()), "text.secondary");
        NationalManagers.Post mine = NationalManagers.post(save, desk.country());
        if (mine != null && mine.aimLevel() > 0) { // NAT-20: the Association's aim, in words and stars (D46)
            String aimWord = LanguageModLoader.getValue(NationalAims.levelKey(mine.aimLevel()));
            line(standing, LanguageModLoader.format("nat_desk_aim_line",
                    NationalAims.editionName(save, mine, save.getGameDate().toLocalDate()),
                    PerceptionStars.withText(aimWord, PerceptionStars.whole(NationalAims.stars(mine.aimLevel())))),
                    "text.primary");
        }
        flow.with(standing);

        VisTable fixtures = card(FIXTURES_NAME, LanguageModLoader.getValue("nat_desk_fixtures"));
        if (desk.fixtures().isEmpty()) {
            line(fixtures, LanguageModLoader.getValue("nat_desk_no_fixtures"), "text.secondary");
        }
        for (CallUps.Fixture f : desk.fixtures()) {
            line(fixtures, LanguageModLoader.format("nat_desk_fixture", GameFormat.mediumDate(f.date()),
                    CallUps.countryName(f.home()), CallUps.countryName(f.away()), listed(competition(f.competition(), f.date()))),
                    "text.primary");
        }
        LocalDate window = desk.windowBeforeFixtures(save, day); // NAT66C-06: the next open window, not only fixed matches
        if (window != null) {
            line(fixtures, NationalDesk.windowLine(window, day), "text.secondary");
        }
        flow.with(fixtures);

        if (desk.next() != null) {
            CallUps.Fixture next = desk.next();
            VisTable squad = card(SQUAD_NAME, LanguageModLoader.format("nat_desk_squad",
                    CallUps.countryName(next.home()), CallUps.countryName(next.away())));
            if (desk.squad().isEmpty()) {
                line(squad, LanguageModLoader.getValue("nat_desk_squad_none"), "text.secondary");
            } else if (desk.provisional()) { // FIX-NATARG-A: the selectors' men before the letters go
                line(squad, LanguageModLoader.getValue("nat_desk_squad_provisional"), "text.secondary");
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
            flow.with(squad);
        }

        flow.with(arrangeCard(save, day, side));

        VisTable results = card(RESULTS_NAME, LanguageModLoader.getValue("nat_desk_results"));
        if (desk.results().isEmpty()) {
            line(results, LanguageModLoader.getValue("nat_desk_no_results"), "text.secondary");
        }
        for (NationalRecord.Entry e : desk.results()) {
            line(results, LanguageModLoader.format("nat_desk_result", GameFormat.mediumDate(e.day()),
                    CallUps.countryName(e.home()), e.homeGoals(), e.awayGoals(), CallUps.countryName(e.away()),
                    listed(competition(e.competition(), e.day()))), "text.primary");
        }
        flow.with(results);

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
        flow.with(history);
        content.add().height(UiTheme.space("lg")).row();
    }

    /** UXP-27: the primary: name the men for the next international, else the side's history */
    private VisTable primaryCard(SaveGame save, NationalDesk desk, String side) {
        CallUps.Fixture next = desk.next();
        LocalDate day = save.getGameDate().toLocalDate();
        LocalDate window = desk.windowBeforeFixtures(save, day); // NAT66C-06: the same next window as the fixtures card
        String windowWhy = window == null ? null : NationalDesk.windowLine(window, day);
        if (next == null) {
            return com.rndmodgames.futtoboru.tables.jobs.JobsActions.card(CARD_NAME, PRIMARY_NAME, WHY_NAME,
                    LanguageModLoader.format("uxp27_nd_history", side), "tip_uxp27_nd_history",
                    windowWhy != null ? windowWhy : LanguageModLoader.format("uxp27_nd_why_none", side), () -> {
                        if (menuManager != null) {
                            menuManager.setSelectedNationalSide(desk.country());
                            menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.NATIONAL_HISTORY);
                        }
                    });
        }
        String date = GameFormat.mediumDate(next.date());
        Club own = save.getCurrentClub();
        long ofMine = own == null ? 0 : desk.squad().stream().filter(m -> m.club() == own).count();
        return com.rndmodgames.futtoboru.tables.jobs.JobsActions.card(CARD_NAME, PRIMARY_NAME, WHY_NAME,
                LanguageModLoader.format("uxp27_nd_name", CallUps.countryName(next.home()),
                        CallUps.countryName(next.away()), date),
                "tip_uxp27_nd_name",
                windowWhy != null ? windowWhy
                        : LanguageModLoader.format(desk.provisional() ? "uxp27_nd_why_provisional" : "uxp27_nd_why_next",
                                competition(next.competition(), next.date()), date, desk.squad().size(), ofMine),
                () -> {
                            if (menuManager != null) {
                                menuManager.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.NATIONAL_POOL);
                            }
                        });
    }

    /** UXP-27: the men of his own club called up for the next international, with the date; null with no club or none */
    private VisTable minesCard(SaveGame save, NationalDesk desk) {
        Club own = save.getCurrentClub();
        if (own == null || desk.next() == null) {
            return null;
        }
        VisTable card = card(MINE_NAME, LanguageModLoader.format("uxp27_nd_mine", own.getName()));
        String date = GameFormat.mediumDate(desk.next().date());
        boolean any = false;
        for (NationalDesk.Man m : desk.squad()) {
            if (m.club() == own) {
                any = true;
                line(card, LanguageModLoader.format(desk.provisional() ? "uxp27_nd_man_provisional" : "uxp27_nd_man",
                        name(m), date), "text.primary");
            }
        }
        if (!any) {
            line(card, LanguageModLoader.format("uxp27_nd_mine_none", date), "text.secondary");
        }
        return card;
    }

    /** NAT-18: offer a friendly inside a window of the body, to a side whose body has one open; the answer shows below. */
    private VisTable arrangeCard(SaveGame save, LocalDate today, String side) {
        VisTable card = card(ARRANGE_NAME, LanguageModLoader.getValue("nat18_title"));
        List<LocalDate> days = NationalFriendlies.days(save, today);
        if (days.isEmpty()) {
            line(card, LanguageModLoader.getValue("nat18_none"), "text.secondary");
        } else {
            line(card, LanguageModLoader.getValue("nat18_hint"), "text.secondary");
            VisSelectBox<String> date = new VisSelectBox<>();
            date.setName("nat-arrange-date");
            String[] dayLabels = new String[days.size()];
            for (int i = 0; i < dayLabels.length; i++) {
                dayLabels[i] = GameFormat.mediumDate(days.get(i));
            }
            date.setItems(dayLabels);
            VisSelectBox<String> opponent = new VisSelectBox<>();
            opponent.setName("nat-arrange-opponent");
            List<String> sides = new ArrayList<>();
            ChangeListener refill = new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    fillOpponents(save, days.get(Math.max(0, date.getSelectedIndex())), opponent, sides);
                }
            };
            date.addListener(refill);
            fillOpponents(save, days.get(0), opponent, sides);
            VisSelectBox<String> venue = new VisSelectBox<>();
            venue.setName("nat-arrange-venue");
            venue.setItems(LanguageModLoader.getValue("nat18_home"), LanguageModLoader.getValue("nat18_away"));
            VisTextButton offer = new VisTextButton(LanguageModLoader.getValue("nat18_offer"));
            offer.setName("nat-arrange-offer");
            offer.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (sides.isEmpty()) {
                        return;
                    }
                    LocalDate d = days.get(Math.max(0, date.getSelectedIndex()));
                    String other = sides.get(Math.max(0, opponent.getSelectedIndex()));
                    NationalFriendlies.Reply r = NationalFriendlies.offer(save, today, d, other,
                            venue.getSelectedIndex() == 0);
                    reply = LanguageModLoader.format(r.accepted() ? "nat18_accepted" : "nat18_declined",
                            CallUps.countryName(other), GameFormat.mediumDate(d),
                            LanguageModLoader.getValue(reasonKey(r.reason())));
                    updateDynamicComponents();
                }
            });
            VisTable row = new VisTable(true);
            row.add(date).left();
            row.add(opponent).left();
            row.add(venue).left();
            row.add(offer).left();
            card.add(row).left().padLeft(UiTheme.space("md")).row();
        }
        if (reply != null) {
            VisLabel answer = prose(reply, "text.primary");
            answer.setName(ARRANGE_REPLY_NAME);
            card.add(answer).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("md")).row();
        }
        return card;
    }

    private static String reasonKey(String reason) {
        switch (reason) {
        case NationalFriendlies.R_ACCEPTED:
            return "nat18_reason_accepted";
        case NationalFriendlies.R_NO_POST:
            return "nat18_reason_no_post";
        case NationalFriendlies.R_BODY_ARRANGES:
            return "nat18_reason_body_arranges";
        case NationalFriendlies.R_NO_WINDOW:
            return "nat18_reason_no_window";
        case NationalFriendlies.R_NOTICE:
            return "nat18_reason_notice";
        case NationalFriendlies.R_NO_SIDE:
            return "nat18_reason_no_side";
        case NationalFriendlies.R_THEIR_WINDOW:
            return "nat18_reason_their_window";
        case NationalFriendlies.R_BUSY:
            return "nat18_reason_busy";
        case NationalFriendlies.R_LIMIT:
            return "nat18_reason_limit";
        case NationalFriendlies.R_BUDGET:
            return "nat18_reason_budget";
        case NationalFriendlies.R_REGION:
            return "nat18_reason_region";
        case NationalFriendlies.R_TOURNAMENT:
            return "nat18_reason_tournament";
        case NationalFriendlies.R_TRAVEL:
            return "nat18_reason_travel";
        default:
            return "nat18_reason_declined";
        }
    }

    private static void fillOpponents(SaveGame save, LocalDate day, VisSelectBox<String> box, List<String> sides) {
        sides.clear();
        sides.addAll(NationalFriendlies.opponents(save, day));
        String[] names = new String[sides.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = CallUps.countryName(sides.get(i));
        }
        box.setItems(names);
    }

    private static String competition(String c, java.time.LocalDate day) {
        return c == null || c.isBlank() ? LanguageModLoader.getValue("nat_desk_friendly")
                : AiWindows.KIND_FRIENDLY.equals(c) ? LanguageModLoader.getValue("nat_desk_friendly")
                        : AiWindows.KIND_TOUR.equals(c) ? LanguageModLoader.getValue("nat_desk_tour") : NationalUx.competitionName(c, day);
    }

    /** NATARG-12: a competition in a list reads capitalised, as the sourced names do ("Friendly", not "friendly") */
    public static String listed(String name) {
        return name == null || name.isEmpty() ? name : Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static String name(NationalDesk.Man m) {
        if (m.player().getPerson() == null) {
            return String.valueOf(m.player().getId());
        }
        String first = m.player().getPerson().getName() == null ? "" : m.player().getPerson().getName();
        String last = m.player().getPerson().getLastname() == null ? "" : m.player().getPerson().getLastname();
        return (first + " " + last).trim();
    }

    /** UXP-30's shared card, line and prose (NationalUx), so the desk looks like the other national screens */
    private static VisTable card(String name, String heading) {
        return NationalUx.card(name, heading);
    }

    private static void line(VisTable card, String text, String color) {
        NationalUx.line(card, text, color);
    }

    private static VisLabel prose(String text, String color) {
        return NationalUx.prose(text, color);
    }
}
