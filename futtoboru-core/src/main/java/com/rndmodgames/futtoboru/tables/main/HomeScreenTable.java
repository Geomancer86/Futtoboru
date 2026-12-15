package com.rndmodgames.futtoboru.tables.main;

import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.ui.WrapLabel;

import java.math.BigDecimal;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Home Screen - Main Game (U-04c)
 *
 * A dashboard of what needs attention: next fixture, unread messages, league position, balance and the last result
 * (a job seeker sees job applications instead of the club cards). Each card has a button to the screen with the
 * details. The data comes from {@link HomeDashboard}; this class only lays it out. Two equal columns that share the
 * content panel's width (U-20 polish), so they fit at the 1280x720 minimum (D18) and grow with the window.
 *
 * @author Geomancer86
 */
public class HomeScreenTable extends VisTable {

    private final Game game;
    private MainMenuManager menuManager;
    /** U-20 polish: the theme the cards are drawn in (null: plain VisUI) */
    private com.rndmodgames.futtoboru.ui.shell.ShellSkin skin;

    /**
     *
     * @param parent
     */
    public HomeScreenTable(Game parent) {
        super(true);
        this.game = parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    /** U-20 polish: the cards on the theme's card panels */
    public void setSkin(com.rndmodgames.futtoboru.ui.shell.ShellSkin skin) {
        this.skin = skin;
    }

    /** Reads the current game again and rebuilds the cards (called each time Home is shown). */
    public void updateDynamicComponents() {

        clearChildren();
        HomeDashboard dashboard = HomeDashboard.of(((Futtoboru) game).getSession().getGame());

        // header: manager, club, date
        // NAT-14a: a man with only a national post is its manager, not out of work
        String side = com.rndmodgames.futtoboru.engine.internationals.NationalJob.country(
                ((Futtoboru) game).getSession().getGame());
        VisLabel title = new WrapLabel(dashboard.hasClub() ? dashboard.getClubName()
                : side != null ? LanguageModLoader.format("dashboard_national",
                        com.rndmodgames.futtoboru.engine.internationals.CallUps.countryName(side))
                        : LanguageModLoader.getValue("dashboard_unemployed"));
        title.setFontScale(UiTheme.fontScale("title"));
        add(title).left().colspan(2).padBottom(UiTheme.space("xxs"));
        row();
        // QOL2-U7: the date is in the top bar already; the subheader is the manager's name only
        if (dashboard.getManagerName() != null) {
            VisLabel subtitleLabel = new WrapLabel(dashboard.getManagerName());
            subtitleLabel.setColor(UiTheme.color("text.secondary"));
            add(subtitleLabel).left().colspan(2).padBottom(UiTheme.space("sm"));
            row();
        }

        // U-20 polish: cards in a two-column grid that fills the panel's width (two equal columns, the cards of a row
        // as tall as each other), so it never overflows into a sideways scroll bar
        VisTable cards = new VisTable();
        cards.defaults().uniformX().growX().fillY().top().pad(UiTheme.space("xs"));
        if (dashboard.hasClub()) {
            // QOL2-U7: three columns and two rows under the desk card, so every widget shows above the fold at 1280x720
            cards.add(primaryCard(dashboard)).colspan(3); // UXP-09: the one thing to do first, with its why
            cards.row();
            cards.add(todayStrip(dashboard)).colspan(3);
            cards.row();
            cards.add(businessCard(dashboard)).colspan(3); // QOL-01: what needs you, across the columns
            cards.row();
            VisTable week = managerWeekCard(dashboard); // GP-06 / REV65-10: the manager rung only; 1888 keeps its layout
            if (week != null) {
                cards.add(week).colspan(3);
                cards.row();
            }
            VisTable verdict = seasonVerdictCard(); // WK-04: the season's verdict, until the next season's first match
            if (verdict != null) {
                cards.add(verdict).colspan(3);
                cards.row();
            }
            cards.add(fixtureCard(dashboard));
            cards.add(leagueCard(dashboard));
            cards.add(lastResultCard(dashboard));
            cards.row();
            cards.add(messagesCard(dashboard));
            cards.add(balanceCard(dashboard));
            cards.add(latelyCard(dashboard));
        } else {
            cards.add(messagesCard(dashboard)).colspan(2);
            cards.add(jobsCard(dashboard));
        }
        add(cards).growX().top().colspan(2);
        row();
        add().colspan(2).grow();
        top().left();
    }

    // ------------------------------------------------------------------ cards

    /** UXP-09: widget names (the layout tests find them) */
    static final String PRIMARY = "uxp09.primary";
    static final String WHY = "uxp09.why";
    static final String TODAY = "uxp09.today";
    static final String NEEDS = "uxp09.needs";
    static final String LATELY = "uxp09.lately";

    private java.util.List<DeskData.Item> deskItems(HomeDashboard dashboard) {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        java.time.LocalDate today = dashboard.getDate() != null ? dashboard.getDate().toLocalDate() : null;
        return DeskData.of(save, today, retainedCloses(save), DeskData.dayOf(dashboard.getNextFixture()));
    }

    /** UXP-09: the one thing to do first, chosen by priority, with a line on why (the top item of the desk, else the next day) */
    private VisTable primaryCard(HomeDashboard dashboard) {
        VisTable card = card("uxp09_first");
        java.time.LocalDate today = dashboard.getDate() != null ? dashboard.getDate().toLocalDate() : null;
        HomePrimary.Primary primary = HomePrimary.of(deskItems(dashboard));
        String label;
        String why;
        boolean matchDay = false;
        DeskData.Item item = primary.item();
        switch (primary.action()) {
        case LETTER:
            label = format("uxp09_go_letter", item.subject() != null ? item.subject() : "");
            break;
        case SQUAD:
            label = text("uxp09_go_sheet");
            break;
        case RETAINED_LIST:
            label = text("uxp09_go_retained");
            break;
        case SHORTLIST:
            label = text("uxp09_go_offer");
            break;
        default:
            // FH-LITE-ENG-a: the club's match is today: the button opens its hub, Continue would play it unseen
            matchDay = menuManager != null && menuManager.getTopMenu() != null && menuManager.getTopMenu().isMatchDayNow();
            label = matchDay ? text("fhlite_go_match")
                    : format("uxp09_go_continue", GameFormat.weekdayDate(HomePrimary.nextDay(today)));
            break;
        }
        if (item != null) {
            why = format("uxp09_why_item", deskLine(item), dueText(item.due(), today));
        } else if (dashboard.getLastResult() == null && dashboard.getUnreadMessages() > 0) {
            why = format("uxp09_why_first", dashboard.getClubName());
        } else {
            HomeDashboard.Fixture next = dashboard.getNextFixture();
            String when = next == null ? text("uxp09_why_nofixture")
                    : format("uxp09_why_next", next.opponent() != null ? next.opponent() : text("dashboard_opponent_tbd"),
                            next.daysUntil() <= 0 ? text("dashboard_today")
                                    : next.daysUntil() == 1 ? text("dashboard_tomorrow")
                                    : format("dashboard_in_days", next.daysUntil()));
            why = format("uxp09_why_clear", when);
        }
        VisTextButton go = new VisTextButton(label, UiTheme.style("button.primary"));
        go.setName(PRIMARY);
        final boolean opensMatch = matchDay;
        go.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (opensMatch) {
                    menuManager.getTopMenu().matchPreview();
                } else if (primary.action() == HomePrimary.Action.CONTINUE) {
                    if (menuManager != null && menuManager.getTopMenu() != null) {
                        menuManager.getTopMenu().continueOneDay();
                    }
                } else {
                    openItem(item);
                }
            }
        });
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(go, primary.action() == HomePrimary.Action.CONTINUE
                ? "tip_uxp09_continue" : "tip_uxp09_go");
        card.add(go).left().padBottom(UiTheme.space("xs"));
        card.row();
        VisLabel reason = new WrapLabel(why);
        reason.setName(WHY);
        reason.setWrap(true);
        reason.setColor(UiTheme.color(primary.action() == HomePrimary.Action.CONTINUE ? "text.secondary" : "state.warning"));
        card.add(reason).left().growX();
        card.row();
        return card;
    }

    /** UXP-09: the day's four facts in a row: the date, the next match, the place with a word, the money with a trend word */
    private VisTable todayStrip(HomeDashboard dashboard) {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save.getCurrentClub();
        VisTable strip = new VisTable();
        strip.setName(TODAY);
        strip.defaults().uniformX().growX().fillY().top().pad(UiTheme.space("xs"));

        VisTable date = card("uxp09_t_date");
        line(date, dashboard.getDate() != null ? GameFormat.weekdayDate(dashboard.getDate()) : "", "text.primary");
        strip.add(date);

        VisTable next = card("uxp09_t_next");
        HomeDashboard.Fixture fixture = dashboard.getNextFixture();
        com.rndmodgames.futtoboru.data.Match match = HomeDashboard.nextMatch(club, dashboard.getDate());
        if (fixture == null || match == null) {
            line(next, text("dashboard_no_fixture"), "text.muted");
        } else {
            boolean home = fixture.home();
            com.rndmodgames.futtoboru.data.Club rival = save.getClubById(home ? match.getAwayClubId() : match.getHomeClubId());
            String name = fixture.opponent() != null ? fixture.opponent() : text("dashboard_opponent_tbd");
            VisLabel who = rival != null && menuManager != null
                    ? com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, rival, name) : new WrapLabel(name);
            next.add(who).left().growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xxs"));
            next.row();
            line(next, text(home ? "dashboard_home" : "dashboard_away") + ", "
                    + GameFormat.weekdayDate(fixture.date()), "text.secondary");
            if (menuManager != null && !match.isTestMatch()) {
                next.add(com.rndmodgames.futtoboru.tables.schedule.FixturesPanel.competitionLink(save, match, menuManager))
                        .left().growX().minWidth(UiTheme.space("none"));
            } else {
                line(next, fixture.competition() != null ? fixture.competition() : matchType(fixture.matchType()),
                        "text.secondary");
            }
            next.row();
        }
        strip.add(next);

        VisTable place = card("uxp09_t_place");
        HomeDashboard.LeaguePosition league = dashboard.getLeaguePosition();
        HomeDashboard.LeagueSlice slice = dashboard.getLeagueSlice();
        if (league == null || slice == null) {
            line(place, text("dashboard_no_league"), "text.muted");
        } else {
            boolean started = false;
            for (HomeDashboard.TableRow r : slice.rows()) {
                started |= r.played() > 0;
            }
            com.rndmodgames.futtoboru.data.League own = HomeDashboard.ownLeague(save, club);
            VisLabel name = own != null && menuManager != null
                    ? com.rndmodgames.futtoboru.tables.widgets.EntityLink.toLeague(menuManager, own, league.league())
                    : new WrapLabel(league.league());
            place.add(name).left().growX().minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xxs"));
            place.row();
            if (!started) {
                line(place, text("dashboard_season_not_started"), "text.muted");
            } else {
                line(place, text(HomePrimary.placeKey(league.position(), league.clubs())) + ", "
                        + format("dashboard_position", league.position(), league.clubs()),
                        league.position() == 1 ? "state.winner" : "text.primary");
            }
        }
        strip.add(place);

        VisTable money = card("uxp09_t_money");
        BigDecimal balance = dashboard.getBalance();
        line(money, com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(balance),
                balance != null && balance.signum() < 0 ? "state.negative" : "text.primary");
        HomeDashboard.BalanceCue cue = dashboard.getBalanceCue();
        if (cue != null) {
            line(money, text(cue.trendKey()), cue.trendSign() > 0 ? "state.positive"
                    : cue.trendSign() < 0 ? "state.negative" : "text.secondary");
        } else {
            line(money, text("uxp09_money_no_book"), "text.muted");
        }
        strip.add(money);
        return strip;
    }

    /** UXP-09: the last three results (the other side a link) and the newest letters */
    private VisTable latelyCard(HomeDashboard dashboard) {
        VisTable card = card("uxp09_lately");
        card.setName(LATELY);
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        java.util.List<HomeNews.Played> results = HomeNews.recentResults(save, save.getCurrentClub(), 3);
        for (HomeNews.Played p : results) {
            String outcome = text(p.goalsFor() > p.goalsAgainst() ? "dashboard_won"
                    : p.goalsFor() < p.goalsAgainst() ? "dashboard_lost" : "dashboard_drawn");
            VisTable row = new VisTable();
            VisLabel score = new WrapLabel(format("uxp09_late_result", outcome, p.goalsFor(), p.goalsAgainst()));
            score.setColor(UiTheme.color(p.goalsFor() > p.goalsAgainst() ? "state.positive"
                    : p.goalsFor() < p.goalsAgainst() ? "state.negative" : "text.primary"));
            row.add(score).left().padRight(UiTheme.space("xs"));
            String name = p.opponent() != null ? p.opponent().getName() : "?";
            row.add(p.opponent() != null && menuManager != null
                    ? com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, p.opponent(), name)
                    : new WrapLabel(name)).left().growX().minWidth(UiTheme.space("none"));
            card.add(row).left().growX().padBottom(UiTheme.space("xxs"));
            card.row();
        }
        if (results.isEmpty()) {
            line(card, text("uxp09_late_none"), "text.muted");
        }
        for (com.rndmodgames.futtoboru.data.Message letter : HomeNews.newestLetters(save, dashboard.getDate(), 2)) {
            line(card, format("uxp09_late_letter", letter.getTitle()), "text.secondary");
        }
        link(card, "inbox", GameScreenId.INBOX);
        return card;
    }

    /** QOL-01: "Today's business": what awaits a decision, the item due first on top, one button each. */
    private VisTable businessCard(HomeDashboard dashboard) {
        VisTable card = card("uxp09_needs");
        card.setName(NEEDS);
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        java.time.LocalDate today = dashboard.getDate() != null ? dashboard.getDate().toLocalDate() : null;
        java.util.List<DeskData.Item> items = DeskData.of(save, today, retainedCloses(save),
                DeskData.dayOf(dashboard.getNextFixture()));
        if (items.isEmpty()) {
            line(card, text("desk_nothing_now"), "text.muted");
            return card;
        }
        int height = com.badlogic.gdx.Gdx.graphics != null ? com.badlogic.gdx.Gdx.graphics.getHeight() : 720;
        DeskData.Plan plan = DeskData.plan(items, today, DeskData.maxLinesFor(height));
        VisTable rows = new VisTable();
        rows.defaults().left().padBottom(UiTheme.space("xxs"));
        for (DeskData.Line line : plan.lines()) {
            String color = line.urgency() == DeskData.Urgency.RED ? "state.negative"
                    : line.urgency() == DeskData.Urgency.AMBER ? "state.warning" : "text.primary";
            VisLabel what = new WrapLabel(line.isGroup() ? groupLine(line) : deskLine(line.item()));
            what.setWrap(true);
            what.setColor(UiTheme.color(color));
            rows.add(what).growX().left();
            VisLabel due = new WrapLabel(dueText(line.due(), today));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(due, "tip_ux_desk_due");
            due.setColor(UiTheme.color(line.urgency() == DeskData.Urgency.NORMAL ? "text.secondary" : color));
            rows.add(due).right().padLeft(UiTheme.space("md"));
            VisTextButton open = new VisTextButton(openLabel(line));
            open.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (line.isGroup()) {
                        if (menuManager != null) {
                            menuManager.openMenuEntry(GameScreenId.INBOX);
                        }
                    } else {
                        openItem(line.item());
                    }
                }
            });
            rows.add(com.rndmodgames.futtoboru.ui.UiTooltips.tip(open, "tip_ux_desk_open")).right().padLeft(UiTheme.space("sm"));
            rows.row();
        }
        if (plan.hidden() > 0) {
            VisLabel more = new WrapLabel(format("desk_more", plan.hidden()));
            more.setColor(UiTheme.color("text.muted"));
            rows.add(more).left().colspan(3);
            rows.row();
        }
        card.add(rows).growX().left();
        card.row();
        return card;
    }

    /** WK-04: the season-end verdict card for a club on the manager's rung, or null (none judged, or another rung) */
    private VisTable seasonVerdictCard() {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save.getCurrentClub();
        if (club == null || !com.rndmodgames.futtoboru.engine.club.ClubRoles
                .isManager(com.rndmodgames.futtoboru.engine.club.TopPost.rungToday(save, club))) {
            return null;
        }
        com.rndmodgames.futtoboru.data.SeasonVerdict v = SeasonVerdictCard.shown(club, club.getCommittee());
        return v == null ? null : new SeasonVerdictCard(club, v);
    }

    /** GP-06: "This week" for a club on the manager's rung (by the rung, no era literal, D80); null on any other */
    private VisTable managerWeekCard(HomeDashboard dashboard) {
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.Club club = save.getCurrentClub();
        if (club == null || dashboard.getDate() == null || !com.rndmodgames.futtoboru.engine.club.ClubRoles
                .isManager(com.rndmodgames.futtoboru.engine.club.TopPost.rungToday(save, club))) {
            return null;
        }
        HomeDashboard.Fixture next = dashboard.getNextFixture();
        java.util.function.Consumer<GameScreenId> open = screen -> {
            if (menuManager != null) {
                menuManager.openMenuEntry(screen);
            }
        };
        return new ManagerWeekCard(ManagerWeek.of(save, club, dashboard.getDate().toLocalDate(),
                next != null ? next.opponent() : null, next != null ? next.daysUntil() : 0),
                com.rndmodgames.futtoboru.engine.inbox.WhoRuns.lines(save, club),
                com.rndmodgames.futtoboru.engine.inbox.WhoRuns.askPending(save), open, line -> {
                    open.accept(com.rndmodgames.futtoboru.engine.inbox.WhoRuns.takeBack(save, club, line));
                }, trainer -> {
                    com.rndmodgames.futtoboru.engine.inbox.WhoRuns.answer(save, club, trainer, dashboard.getDate());
                    open.accept(GameScreenId.HOME);
                });
    }

    private static String openLabel(DeskData.Line line) {
        if (line.isGroup()) {
            return text("desk_open_inbox");
        }
        return text("desk_open");
    }

    private static String kindLabel(String kind) {
        switch (kind) {
        case "trial":
            return text("desk_kind_trial");
        case "release":
            return text("desk_kind_release");
        case "approach":
            return text("desk_kind_approach");
        case "offer":
            return text("desk_kind_offer");
        case "candidates":
            return text("desk_kind_candidates");
        case "invitation":
            return text("desk_kind_invitation");
        case "discipline":
            return text("desk_kind_discipline");
        case "injury":
            return text("desk_kind_injury");
        case "committee":
            return text("desk_kind_committee");
        case "club":
            return text("desk_kind_club");
        default:
            return text("desk_kind_other");
        }
    }

    /** QOL2-U7: "6 letters to answer (trial day 2, offers 1)" */
    private static String groupLine(DeskData.Line line) {
        StringBuilder kinds = new StringBuilder();
        line.kinds().forEach((kind, n) -> {
            kinds.append(kinds.length() > 0 ? ", " : "").append(kindLabel(kind)).append(' ').append(n);
        });
        return format(line.count() == 1 ? "desk_group_one" : "desk_group_many", line.count(), kinds);
    }

    /** the last day of the retained list while it is open, else null */
    private java.time.LocalDate retainedCloses(com.rndmodgames.futtoboru.system.SaveGame save) {
        com.rndmodgames.futtoboru.engine.FuttoboruGameEngine engine = ((Futtoboru) game).getGameEngine();
        com.rndmodgames.futtoboru.engine.contracts.ContractManager contracts = engine != null ? engine.getContractManager() : null;
        if (save == null || contracts == null || !contracts.isRetainedListOpen()) {
            return null;
        }
        return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(
                save.getCurrentClub(), contracts.runningSeason(save, save.getCurrentClub())).toLocalDate();
    }

    static String deskLine(DeskData.Item item) {
        switch (item.kind()) {
        case LETTER:
            return format("desk_letter", item.subject() != null ? item.subject() : "");
        case SHEET_UNAVAILABLE:
            return format("desk_sheet_unavailable", item.subject(), text(item.reason()));
        case SHEET_EMPTY:
            return format("desk_sheet_empty", item.subject());
        case RETAINED_LIST:
            return "0".equals(item.subject()) ? text("desk_retained_list_done")
                    : format("desk_retained_list_count", item.subject());
        default:
            return item.subject() != null ? format("desk_offer", item.subject()) : text("desk_offer_unknown");
        }
    }

    static String dueText(java.time.LocalDate due, java.time.LocalDate today) {
        if (due == null) {
            return text("desk_no_date");
        }
        if (due.equals(today)) {
            return text("desk_due_today");
        }
        return format("desk_due", GameFormat.mediumDate(due));
    }

    /** the screen of an item: the letter in the Inbox, the Squad's sheet, the retained list, the Shortlist */
    private void openItem(DeskData.Item item) {
        if (menuManager == null) {
            return;
        }
        switch (item.kind()) {
        case LETTER:
            menuManager.openMenuEntry(GameScreenId.INBOX);
            com.badlogic.gdx.utils.Timer.schedule(new com.badlogic.gdx.utils.Timer.Task() { // once the inbox shows
                @Override
                public void run() {
                    com.rndmodgames.futtoboru.tables.inbox.InboxScreenTable inbox = menuManager.getInboxScreenTable();
                    if (inbox != null) {
                        inbox.selectMessage(item.letter());
                    }
                }
            }, 0.1f);
            break;
        case SHEET_UNAVAILABLE:
        case SHEET_EMPTY:
            menuManager.openMenuEntry(GameScreenId.MAIN_SQUAD);
            break;
        case RETAINED_LIST:
            menuManager.setActiveMainScreen(GameScreenId.RETAINED_LIST);
            break;
        default:
            menuManager.setActiveMainScreen(GameScreenId.SHORTLIST);
            break;
        }
    }

    private VisTable fixtureCard(HomeDashboard dashboard) {
        VisTable card = card("dashboard_next_fixture");
        HomeDashboard.Fixture fixture = dashboard.getNextFixture();
        if (fixture == null) {
            line(card, text("dashboard_no_fixture"), "text.muted");
        } else {
            String opponent = fixture.opponent() != null ? fixture.opponent() : text("dashboard_opponent_tbd");
            line(card, format("dashboard_fixture_line", opponent, text(fixture.home() ? "dashboard_home" : "dashboard_away")),
                    "text.primary");
            // SCHED-TAGS: the big-match marks (Derby, Cup) under the fixture line, so the player spots it at a glance
            if (fixture.tags() != null && !fixture.tags().isEmpty()) {
                card.add(com.rndmodgames.futtoboru.ui.FixtureTagBadge.badges(fixture.tags(), fixture.rivalry())).left().growX()
                        .minWidth(UiTheme.space("none")).padBottom(UiTheme.space("xxs"));
                card.row();
            }
            String competition = fixture.competition() != null ? fixture.competition() : matchType(fixture.matchType());
            line(card, competition + ", " + GameFormat.weekdayDate(fixture.date()), "text.secondary");
            String when = fixture.daysUntil() <= 0 ? text("dashboard_today")
                    : fixture.daysUntil() == 1 ? text("dashboard_tomorrow")
                    : format("dashboard_in_days", fixture.daysUntil());
            line(card, when, fixture.daysUntil() <= 1 ? "state.warning" : "text.secondary");
            // HOME-WIDGETS: our club's view of the opponent, in words and stars (STARS-02, as the Match Preview)
            Futtoboru app = (Futtoboru) game;
            com.rndmodgames.futtoboru.system.SaveGame save = app.getSession().getGame();
            HomeDashboard.OpponentView view = HomeDashboard.opponentView(save, Futtoboru.randomOf(app),
                    save.getCurrentClub(), dashboard.getDate());
            if (view != null) {
                VisLabel lead = new WrapLabel(text("dashboard_opponent_label"));
                lead.setColor(UiTheme.color("text.secondary"));
                lead.setWrap(true); // FIX-FITPANE: one line pinned the card (and the three columns) 250 wide
                card.add(lead).left().growX().padBottom(UiTheme.space("xxs"));
                card.row();
                card.add(PerceptionCard.verdict(text(view.wordKey()), view.rating(), null, false)).left()
                        .padBottom(UiTheme.space("xxs"));
                card.row();
            }
        }
        link(card, "fixtures_menu", GameScreenId.SCHEDULE);
        return card;
    }

    private VisTable leagueCard(HomeDashboard dashboard) {
        VisTable card = card("dashboard_league_position");
        HomeDashboard.LeaguePosition league = dashboard.getLeaguePosition();
        HomeDashboard.LeagueSlice slice = dashboard.getLeagueSlice();
        if (league == null || slice == null) {
            line(card, text("dashboard_no_league"), "text.muted");
        } else {
            line(card, league.league(), "text.primary");
            boolean started = false;
            for (HomeDashboard.TableRow r : slice.rows()) {
                started |= r.played() > 0;
            }
            if (!started) {
                line(card, text("dashboard_season_not_started"), "text.muted"); // QOL2-U7: no "9 of 12" before a match
            } else {
                line(card, format("dashboard_position", league.position(), league.clubs()),
                        league.position() == 1 ? "state.winner" : "text.primary");
            }
            // HOME-WIDGETS: a slice of the table a few rows either side of us, our own row picked out
            VisTable rows = new VisTable();
            rows.defaults().left().padBottom(UiTheme.space("xxs"));
            for (HomeDashboard.TableRow row : slice.rows()) {
                VisLabel rank = new WrapLabel(format("dashboard_table_rank", row.position(), row.club()));
                rank.setColor(UiTheme.color(row.mine() ? (row.position() == 1 ? "state.winner" : "text.primary")
                        : "text.secondary"));
                rank.setEllipsis(true); // FIX-FITPANE: a long club name gives way, the card narrows with the panel
                rows.add(rank).growX().left().minWidth(UiTheme.size("col.long"));
                VisLabel pts = new WrapLabel(format("dashboard_table_pts", row.points()));
                pts.setColor(UiTheme.color(row.mine() ? "text.primary" : "text.secondary"));
                rows.add(pts).right().padLeft(UiTheme.space("md"));
                rows.row();
            }
            card.add(rows).growX().left().padBottom(UiTheme.space("xxs"));
            card.row();
            if (slice.truncated()) {
                line(card, format("dashboard_table_more", slice.totalClubs()), "text.muted");
            }
        }
        // the expand control: the table of the league the widget shows (FIX-HOME-TABLE), not the list of divisions
        com.rndmodgames.futtoboru.system.SaveGame save = ((Futtoboru) game).getSession().getGame();
        com.rndmodgames.futtoboru.data.League own = HomeDashboard.ownLeague(save, save.getCurrentClub());
        if (own == null) {
            link(card, "dashboard_view_table", GameScreenId.COMPETITIONS);
        } else {
            link(card, "dashboard_view_table", () -> openLeagueTable(menuManager, own));
        }
        return card;
    }

    private VisTable messagesCard(HomeDashboard dashboard) {
        VisTable card = card("dashboard_messages");
        // FIX-ARGREV-19: the headline is what waits for an answer (as the Inbox entry counts it), the unread total second
        int toAnswer = dashboard.getToAnswer();
        if (toAnswer > 0) {
            line(card, format("dashboard_to_answer", toAnswer), "state.warning");
        } else {
            line(card, text("dashboard_unread_none_answer"), "text.muted");
        }
        if (dashboard.getUnreadMessages() > 0) {
            line(card, format("dashboard_unread", dashboard.getUnreadMessages()), "text.secondary");
        }
        if (dashboard.getUnreadNeedingAction() > 0) {
            line(card, format("dashboard_action_needed", dashboard.getUnreadNeedingAction()), "state.warning");
        }
        link(card, "inbox", GameScreenId.INBOX);
        return card;
    }

    private VisTable balanceCard(HomeDashboard dashboard) {
        VisTable card = card("dashboard_balance");
        BigDecimal balance = dashboard.getBalance();
        line(card, com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(balance), balance != null && balance.signum() < 0 ? "state.negative" : "text.primary");
        // HOME-WIDGETS: two reading cues - the week's direction and wages against income (figures only on the dial)
        HomeDashboard.BalanceCue cue = dashboard.getBalanceCue();
        if (cue != null) {
            String trend = cue.trendSign() != 0 && GameOptions.showFigures() && cue.periodNet() != null
                    ? format("stars_word_figure", text(cue.trendKey()), com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(cue.periodNet()))
                    : text(cue.trendKey());
            line(card, trend, cue.trendSign() > 0 ? "state.positive"
                    : cue.trendSign() < 0 ? "state.negative" : "text.secondary");
            if (cue.wageBill() != null && cue.wageBill().signum() > 0 && GameOptions.showFigures()) {
                line(card, format("dashboard_wage_bill", com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(cue.wageBill())), "text.secondary");
            }
            if (cue.wageKey() != null) {
                line(card, text(cue.wageKey()),
                        "dashboard_wages_over".equals(cue.wageKey()) ? "state.warning" : "text.secondary");
            }
        }
        link(card, "finances", GameScreenId.FINANCES);
        return card;
    }

    private VisTable lastResultCard(HomeDashboard dashboard) {
        VisTable card = card("dashboard_last_result");
        HomeDashboard.Result result = dashboard.getLastResult();
        if (result == null) {
            line(card, text("dashboard_no_result"), "text.muted");
        } else {
            String outcome;
            String color;
            if (result.goalsFor() > result.goalsAgainst()) {
                outcome = text("dashboard_won");
                color = "state.positive";
            } else if (result.goalsFor() < result.goalsAgainst()) {
                outcome = text("dashboard_lost");
                color = "state.negative";
            } else {
                outcome = text("dashboard_drawn");
                color = "text.primary";
            }
            String opponent = result.opponent() != null ? result.opponent() : "?";
            line(card, format("dashboard_result_line", outcome, result.goalsFor(), result.goalsAgainst(), opponent), color);
            // HOME-WIDGETS: scoreline context - competition, home/away and the date
            String competition = result.competition() != null ? result.competition() : matchType(result.matchType());
            line(card, competition + ", " + text(result.home() ? "dashboard_home" : "dashboard_away") + ", "
                    + GameFormat.weekdayDate(result.date()), "text.secondary");
            if (result.scorers() != null) {
                line(card, format("dashboard_scorers", result.scorers()), "text.secondary");
            }
            if (result.attendance() > 0) {
                line(card, format("dashboard_attendance", com.rndmodgames.localization.GameFormat.integer(result.attendance())), "text.secondary");
            }
        }
        link(card, "match_history", GameScreenId.MATCH_HISTORY);
        return card;
    }

    private VisTable jobsCard(HomeDashboard dashboard) {
        VisTable card = card("dashboard_job_search");
        line(card, format("dashboard_applications", dashboard.getPendingApplications()), "text.primary");
        line(card, format("dashboard_offers", dashboard.getPendingOffers()),
                dashboard.getPendingOffers() > 0 ? "state.positive" : "text.secondary");
        link(card, "my_applications", GameScreenId.MY_APPLICATIONS);
        return card;
    }

    // ------------------------------------------------------------------ helpers

    /** a card: the theme's card panel, the heading and a hairline under it, then the value lines and the button */
    private VisTable card(String titleKey) {
        VisTable card = new VisTable();
        if (skin != null && !skin.isStock()) {
            card.setBackground(skin.card);
        }
        card.pad(UiTheme.space("md"));
        card.top().left();
        card.defaults().left();
        VisLabel title = new WrapLabel(text(titleKey));
        title.setFontScale(UiTheme.fontScale("heading"));
        title.setColor(UiTheme.color("text.heading"));
        card.add(title).left().growX();
        card.row();
        if (skin != null && !skin.isStock()) {
            card.add(skin.divider()).growX().height(skin.hairline).padTop(UiTheme.space("xs"))
                    .padBottom(UiTheme.space("sm"));
            card.row();
        } else {
            card.addSeparator();
        }
        return card;
    }

    private static void line(VisTable card, String text, String colorToken) {
        VisLabel label = new WrapLabel(text);
        label.setColor(UiTheme.color(colorToken));
        label.setWrap(true);
        label.setAlignment(Align.left);
        card.add(label).left().growX().padBottom(UiTheme.space("xxs"));
        card.row();
    }

    /** FIX-HOME-TABLE: "Full Table" opens this league's own detail screen (Back returns to Home). */
    static void openLeagueTable(MainMenuManager menu, com.rndmodgames.futtoboru.data.League league) {
        com.rndmodgames.futtoboru.tables.widgets.EntityLink.openLeague(menu, league);
    }

    /** A button to the screen with the details; it opens that menu entry (so its button lights up). */
    private void link(VisTable card, String labelKey, final GameScreenId screen) {
        link(card, labelKey, () -> {
            if (menuManager != null) {
                menuManager.openMenuEntry(screen);
            }
        });
    }

    private void link(VisTable card, String labelKey, final Runnable action) {
        VisTextButton button = new VisTextButton(text(labelKey));
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
            }
        });
        // the button at the bottom left, under a spacer, so the buttons of a row of cards line up
        card.add().expandY();
        card.row();
        card.add(button).left().bottom().padTop(UiTheme.space("sm"));
        card.row();
    }

    private static String matchType(int type) {
        switch (type) {
        case Match.LEAGUE_MATCH:
            return text("match_type_league");
        case Match.CUP_MATCH:
            return text("match_type_cup");
        default:
            return text("match_type_friendly");
        }
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** The label with {0}, {1}... replaced by {@code args} (the bundles hold plain patterns). */
    static String format(String key, Object... args) {
        return fill(text(key), args);
    }

    static String fill(String pattern, Object... args) {
        String result = pattern;
        for (int i = 0; i < args.length; i++) {
            result = result.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return result;
    }
}
