package com.rndmodgames.futtoboru.tables.season;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ButtonGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Line;
import com.rndmodgames.futtoboru.data.AnnualMeetingRecord.Question;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.season.AnnualMeeting;
import com.rndmodgames.futtoboru.engine.season.AnnualMeetingPage;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * AGM-01b: the annual meeting at the end of the season, on one page: the year's accounts, the three members'
 * questions, the League's vote, the place against the target, next season's expectations and the secretary's
 * re-engagement. The player picks an answer to each question, then accepts the committee's terms or looks elsewhere
 * ({@link AnnualMeeting#settle}). A settled meeting shows what he answered. The page itself is
 * {@link AnnualMeetingPage}; this table only draws it.
 */
public class AnnualMeetingScreenTable extends VisTable {

    /** LG-1892b: the second ballot's line (tests find it by name). */
    public static final String SECOND_BALLOT_NAME = "agm-second-ballot";
    public static final String COMPANY_MOTION_NAME = "agm-company-motion";

    private final Futtoboru game;
    private MainMenuManager menuManager;
    /** The club the meeting belongs to, kept after the player leaves it (he has no club then). */
    private Club club;
    private final List<ButtonGroup<VisTextButton>> pickers = new ArrayList<>();
    private final VisLabel statusLabel = new WrapLabel();

    public AnnualMeetingScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.club = club;
    }

    public void updateDynamicComponents() {
        this.clear();
        pickers.clear();
        SaveGame save = game.getSession().getGame();
        AnnualMeetingPage page = save != null && club != null ? AnnualMeetingPage.of(save, club) : null;
        if (page == null) {
            this.add(new WrapLabel(text("agm_screen_none"))).pad(UiTheme.space("lg"));
            return;
        }

        VisLabel title = new WrapLabel(LanguageModLoader.format("agm_heading", Season.shown(page.seasonYear)));
        title.setFontScale(UiTheme.fontScale("heading"));
        com.rndmodgames.futtoboru.ui.UiTooltips.term(title, "agm_heading"); // QOL-06
        this.add(title).left().row();
        if (page.leagueName != null) { // ALL-01c: whose meeting (the Football League or the Alliance)
            VisLabel league = new WrapLabel(LanguageModLoader.format("agm_screen_league", page.leagueName));
            league.setColor(UiTheme.color("text.secondary"));
            this.add(league).left().row();
        }
        this.addSeparator();
        this.row();

        VisTable body = new VisTable(true);
        body.defaults().left();
        body.align(Align.topLeft);
        VisTable accounts = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable result = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable questions = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable next = com.rndmodgames.futtoboru.tables.club.Cards.card();
        VisTable tickets = com.rndmodgames.futtoboru.tables.club.Cards.card();
        addAccounts(accounts, page);
        addResult(result, page);
        addQuestions(questions, page);
        addNext(next, page);
        addTickets(tickets, page);
        // UXP-28: cards in a flow (never more columns than cards), the motion that concerns the club first
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("sm")).columnCap(640f);
        flow.with(motionCard(page)).with(questions).with(result).with(accounts).with(next);
        if (tickets.getChildren().size > 0) {
            flow.with(tickets);
        }
        body.add(flow).growX().left().row();
        VisScrollPane scroll = UiScroll.vertical(body);
        scroll.setFadeScrollBars(false);
        this.scroll = scroll;
        this.body = body;
        this.add(scroll).grow().row();
        addButtons(page);
        this.align(Align.top);
    }

    private void heading(VisTable into, String key) {
        VisLabel h = new WrapLabel(text(key));
        h.setFontScale(UiTheme.fontScale("subheading"));
        h.setColor(UiTheme.color("text.heading"));
        into.add(h).left().padTop(UiTheme.space("sm")).row();
    }

    private void addAccounts(VisTable body, AnnualMeetingPage page) {
        heading(body, "agm_screen_accounts");
        VisTable columns = new VisTable(true);
        columns.defaults().top();
        columns.add(side("agm_screen_income", page.income)).left().padRight(UiTheme.space("xl"));
        columns.add(side("agm_screen_spending", page.spending)).left();
        body.add(columns).left().row();
        if (page.balanceStart != null && page.balanceEnd != null) {
            body.add(new WrapLabel(LanguageModLoader.format("agm_screen_balance", com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(page.balanceStart),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(page.balanceEnd)))).left().row();
        }
    }

    private VisTable side(String titleKey, List<Line> lines) {
        VisTable t = new VisTable(true);
        VisLabel head = new WrapLabel(text(titleKey));
        head.setColor(UiTheme.color("text.secondary"));
        t.add(head).left().colspan(2).row();
        for (Line l : lines) {
            t.add(new WrapLabel(text(AnnualMeetingPage.lineKey(l)))).left().width(UiTheme.size("col.label"));
            t.add(new WrapLabel(com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(l.getAmount()))).right().width(UiTheme.size("col.number")).row();
        }
        return t;
    }

    private void addResult(VisTable body, AnnualMeetingPage page) {
        heading(body, "agm_screen_result");
        if (page.place != null) {
            String line = page.targetPosition != null
                    ? LanguageModLoader.format("agm_screen_place_target", page.place, page.leagueSize != null ? page.leagueSize : page.place,
                            page.targetPosition)
                    : LanguageModLoader.format("agm_screen_place", page.place, page.leagueSize != null ? page.leagueSize : page.place);
            boolean met = page.targetPosition != null && page.place <= page.targetPosition;
            VisLabel l = new WrapLabel(line);
            l.setColor(UiTheme.color(page.targetPosition == null ? "text.primary" : met ? "state.positive" : "state.negative"));
            body.add(l).left().row();
        }
        VisLabel vote = new WrapLabel(page.voteLine()
                + (page.votesFor != null && !AnnualMeetingRecord.VOTE_NONE.equals(page.vote)
                        ? " " + LanguageModLoader.format("agm_screen_votes", page.votesFor) : ""));
        vote.setWrap(true);
        vote.setColor(UiTheme.color(AnnualMeetingRecord.VOTE_OUT.equals(page.vote) ? "state.negative" : "text.primary"));
        body.add(vote).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        if (page.leagueGrowsTo != null && page.extraPlaces != null) { // LG-14: the meeting grew the League
            VisLabel grows = new WrapLabel(LanguageModLoader.format("agm_screen_league_grows", page.leagueGrowsTo,
                    page.extraPlaces));
            grows.setWrap(true);
            body.add(grows).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
        }
        String second = page.secondBallotLine();
        if (second != null) { // LG-1892b: the second ballot, for the Second Division
            VisLabel ballot = new WrapLabel(second);
            ballot.setName(SECOND_BALLOT_NAME);
            ballot.setWrap(true);
            ballot.setColor(UiTheme.color(AnnualMeetingRecord.VOTE_ELECTED.equals(page.secondBallot) ? "state.positive"
                    : page.secondBallot != null ? "state.negative" : "text.primary"));
            body.add(ballot).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
        }
        String company = page.companyLine();
        if (company != null) { // GRD-03c: the limited-company motion, in the minutes
            VisLabel motion = new WrapLabel(company);
            motion.setName(COMPANY_MOTION_NAME);
            motion.setWrap(true);
            motion.setColor(UiTheme.color(AnnualMeetingRecord.MOTION_CARRIED.equals(page.companyMotion) ? "state.positive" : "state.negative"));
            body.add(motion).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
        }
        if (page.supporters != null) { // FAN-01: the supporters are heard
            VisLabel heard = new WrapLabel(LanguageModLoader.format("agm_screen_supporters", page.supporters));
            heard.setWrap(true);
            body.add(heard).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
        }
    }

    private void addQuestions(VisTable body, AnnualMeetingPage page) {
        heading(body, "agm_screen_questions");
        if (!page.settled) {
            VisLabel hint = new WrapLabel(text("agm_screen_hint"));
            hint.setColor(UiTheme.color("text.muted"));
            hint.setWrap(true);
            body.add(hint).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        }
        for (int q = 0; q < page.questions.size(); q++) {
            Question question = page.questions.get(q);
            VisLabel ask = new WrapLabel(LanguageModLoader.format(AnnualMeetingPage.questionKey(question),
                    question.getMember().isEmpty() ? text("agm_screen_a_member") : question.getMember(),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(question.getAmount())));
            com.rndmodgames.futtoboru.data.CommitteeMember who = memberOf(question.getMember());
            if (who != null && menuManager != null) { // UXP-28: the member who asks is a person
                body.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menuManager,
                        com.rndmodgames.futtoboru.engine.committee.CommitteeFolk.personOf(club, who), who.getFullName()))
                        .left().padTop(UiTheme.space("xs")).row();
            }
            ask.setWrap(true);
            if (q == 0) {
                firstQuestion = ask;
            }
            body.add(ask).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
            VisTable options = new VisTable(true);
            ButtonGroup<VisTextButton> group = new ButtonGroup<>();
            group.setMinCheckCount(0);
            group.setMaxCheckCount(1);
            for (int a = 0; a < AnnualMeeting.ANSWERS; a++) {
                VisTextButton b = new VisTextButton(text(AnnualMeetingPage.answerKey(a)), UiTheme.style("button.toggle"));
                group.add(b);
                if (page.settled) {
                    b.setDisabled(true);
                    // ROLL-FLOW: a settled meeting's answers say why they no longer press (PT1-10)
                    com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, "tip_agm_answered");
                    b.setChecked(q < page.answers.size() && page.answers.get(q) == a);
                } else {
                    b.addListener(new ChangeListener() {
                        @Override
                        public void changed(ChangeEvent event, Actor actor) {
                            updateButtons();
                        }
                    });
                }
                options.add(b).left();
            }
            pickers.add(group);
            body.add(options).left().row();
        }
    }

    private void addNext(VisTable body, AnnualMeetingPage page) {
        heading(body, "agm_screen_next");
        VisLabel next = new WrapLabel(page.nextTarget != null
                ? LanguageModLoader.format("agm_screen_next_target", page.nextTarget) : text("agm_screen_next_none"));
        next.setWrap(true);
        body.add(next).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        VisLabel terms = new WrapLabel(text(page.termsKey()));
        terms.setWrap(true);
        terms.setColor(UiTheme.color(page.termsOffered ? "state.positive" : "state.negative"));
        body.add(terms).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
    }

    /** GATE-02: the season-ticket line (tests find it by name). */
    public static final String TICKETS_NAME = "agm-tickets";

    /**
     * GATE-02: next season's season tickets: the committee's price and why, how many would buy and the money booked on
     * 1 May. Before the player answers he may move the price a step; the line is redrawn in place (the answers stay).
     */
    private void addTickets(VisTable body, AnnualMeetingPage page) {
        String line = page.ticketLine();
        if (line == null) {
            return;
        }
        heading(body, "agm_tickets_heading");
        VisTable row = new VisTable(true);
        VisLabel text = new WrapLabel(line);
        text.setName(TICKETS_NAME);
        text.setWrap(true);
        if (!page.settled && page.ticketBand == null) { // an older save: the GATE-02 steps
            row.add(ticketButton("gate_price_less", -1, text)).left();
            row.add(ticketButton("gate_price_more", 1, text)).left();
        }
        row.add(text).left().growX().minWidth(UiTheme.space("none"));
        body.add(row).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        // DEPTH-TICKETS: the committee's view, then the bands and the perks to choose before answering
        String committee = page.committeeLine();
        if (committee != null) {
            VisLabel view = new WrapLabel(committee);
            view.setName(TICKETS_COMMITTEE_NAME);
            view.setWrap(true);
            view.setColor(UiTheme.color("text.secondary"));
            body.add(view).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        }
        if (!page.settled && page.ticketBand != null) {
            VisTable choices = new VisTable(true);
            for (String band : com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BANDS) {
                choices.add(bandButton(band, text, page.ticketBand)).left();
            }
            choices.add(perkButton(true, page.ticketStand, text)).left().padLeft(UiTheme.space("sm"));
            choices.add(perkButton(false, page.ticketCharity, text)).left();
            body.add(choices).left().row();
        }
    }

    /** DEPTH-TICKETS: the band and perk buttons (tests find them by name). */
    public static final String TICKETS_COMMITTEE_NAME = "agm-tickets-committee";
    public static final String BAND_NAME = "agm-tickets-band-";
    public static final String PERK_STAND_NAME = "agm-tickets-stand";
    public static final String PERK_CHARITY_NAME = "agm-tickets-charity";

    private VisTextButton bandButton(String band, VisLabel line, String chosen) {
        String key = com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BAND_CHEAP.equals(band)
                ? "ticket_band_button_cheap"
                : com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BAND_DEAR.equals(band)
                        ? "ticket_band_button_dear" : "ticket_band_button_fair";
        String tip = com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BAND_CHEAP.equals(band)
                ? "tip_ticket_band_cheap"
                : com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BAND_DEAR.equals(band)
                        ? "tip_ticket_band_dear" : "tip_ticket_band_fair";
        VisTextButton b = new VisTextButton(text(key), UiTheme.style("button.toggle"));
        b.setName(BAND_NAME + band);
        b.setChecked(band.equals(chosen));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, tip);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SaveGame save = game.getSession().getGame();
                AnnualMeetingRecord r = AnnualMeeting.latestOf(save, club);
                String committeeWhy = r != null && save.getGameDate() != null
                        ? com.rndmodgames.futtoboru.engine.finances.SeasonTickets.propose(club,
                                com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(save, club,
                                        save.getGameDate().toLocalDate()), r.getPlace(), r.getLeagueSize()).why()
                        : null;
                com.rndmodgames.futtoboru.engine.finances.SeasonTickets.choose(r,
                        com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(save, club,
                                save.getGameDate().toLocalDate()), band, committeeWhy);
                redrawTickets(line);
            }
        });
        return b;
    }

    private VisTextButton perkButton(boolean stand, boolean on, VisLabel line) {
        String key = stand ? "ticket_perk_stand_button" : "ticket_perk_charity_button";
        VisTextButton b = new VisTextButton(text(key), UiTheme.style("button.toggle"));
        b.setName(stand ? PERK_STAND_NAME : PERK_CHARITY_NAME);
        b.setChecked(on);
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, stand ? "tip_ticket_perk_stand" : "tip_ticket_perk_charity");
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SaveGame save = game.getSession().getGame();
                com.rndmodgames.futtoboru.engine.finances.SeasonTickets.perk(AnnualMeeting.latestOf(save, club), stand,
                        b.isChecked());
                redrawTickets(line);
            }
        });
        return b;
    }

    /** Redraws the ticket line and the band buttons' checks in place (the answers stay). */
    private void redrawTickets(VisLabel line) {
        SaveGame save = game.getSession().getGame();
        AnnualMeetingPage now = AnnualMeetingPage.of(save, club);
        if (now == null || now.ticketLine() == null) {
            return;
        }
        line.setText(now.ticketLine());
        for (String band : com.rndmodgames.futtoboru.engine.finances.SeasonTickets.BANDS) {
            com.badlogic.gdx.scenes.scene2d.Actor a = findActor(BAND_NAME + band);
            if (a instanceof VisTextButton) {
                ((VisTextButton) a).setProgrammaticChangeEvents(false);
                ((VisTextButton) a).setChecked(band.equals(now.ticketBand));
                ((VisTextButton) a).setProgrammaticChangeEvents(true);
            }
        }
    }

    private VisTextButton ticketButton(String key, int direction, VisLabel line) {
        VisTextButton b = new VisTextButton(text(key));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(b, direction < 0 ? "tip_ux_ticket_less" : "tip_ux_ticket_more");
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                SaveGame save = game.getSession().getGame();
                if (com.rndmodgames.futtoboru.engine.finances.SeasonTickets.step(AnnualMeeting.latestOf(save, club),
                        direction)) {
                    AnnualMeetingPage now = AnnualMeetingPage.of(save, club);
                    if (now != null && now.ticketLine() != null) {
                        line.setText(now.ticketLine());
                    }
                }
            }
        });
        return b;
    }

    private VisTextButton accept;
    private VisTextButton leave;

    private void addButtons(AnnualMeetingPage page) {
        VisTable bottom = new VisTable(true);
        if (page.settled) {
            bottom.add(new WrapLabel(text(page.settledKey()))).left();
            if (menuManager != null) { // AN-01: the season page, at the end of the meeting
                VisTextButton pageButton = new VisTextButton(text("season_page_open"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(pageButton, "tip_ux_season_page_open");
                pageButton.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        menuManager.openSeasonPage(page.seasonYear);
                    }
                });
                bottom.add(pageButton).left();
            }
            this.add(bottom).left().row();
            return;
        }
        accept = new VisTextButton(text("agm_screen_accept"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(accept, "tip_ux_agm_accept");
        accept.setDisabled(true);
        accept.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                answer(true);
            }
        });
        leave = new VisTextButton(text(page.leaveKey()));
        leave.setDisabled(true);
        leave.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                answer(false);
            }
        });
        if (page.termsOffered) {
            bottom.add(accept).left();
        }
        bottom.add(leave).left();
        bottom.add(statusLabel).left();
        this.add(bottom).left().row();
    }

    private List<Integer> picked() {
        List<Integer> out = new ArrayList<>();
        for (ButtonGroup<VisTextButton> g : pickers) {
            int at = g.getChecked() == null ? -1 : g.getButtons().indexOf(g.getChecked(), true);
            if (at < 0) {
                return null;
            }
            out.add(at);
        }
        return out;
    }

    private void updateButtons() {
        boolean ready = picked() != null;
        refreshPrimary(ready);
        if (accept != null) {
            accept.setDisabled(!ready);
        }
        if (leave != null) {
            leave.setDisabled(!ready);
        }
    }

    private void answer(boolean accepted) {
        SaveGame save = game.getSession().getGame();
        List<Integer> answers = picked();
        AnnualMeetingRecord record = AnnualMeeting.latestOf(save, club);
        if (answers == null || record == null || !AnnualMeeting.settle(game, record, answers, accepted)) {
            statusLabel.setColor(UiTheme.color("state.negative"));
            statusLabel.setText(text("agm_screen_not_settled"));
            return;
        }
        updateDynamicComponents();
        if (menuManager != null) {
            menuManager.updateDynamicComponents();
        }
    }

    // ------------------------------------------------------------------------------------------------ UXP-28

    /** UXP-28: actor names (tests) */
    public static final String PRIMARY_NAME = "agm-primary";
    public static final String WHY_NAME = "agm-primary-why";
    public static final String MOTION_NAME = "agm-motion";
    public static final String VOTES_NAME = "agm-votes";

    private VisScrollPane scroll;
    private VisTable body;
    private Actor firstQuestion;
    private VisTextButton primary;
    private AnnualMeetingPage shown;

    private com.rndmodgames.futtoboru.data.CommitteeMember memberOf(String fullName) {
        if (club == null || club.getCommittee() == null || fullName == null || fullName.isEmpty()) {
            return null;
        }
        for (com.rndmodgames.futtoboru.data.CommitteeMember m : club.getCommittee().getMembers()) {
            if (fullName.equals(m.getFullName())) {
                return m;
            }
        }
        return null;
    }

    /** The motion that concerns the club most: its seat lost, a ballot, the company motion, its seat, its engagement. */
    private static String motionKind(AnnualMeetingPage page) {
        if (AnnualMeetingRecord.VOTE_OUT.equals(page.vote)) {
            return "out";
        }
        // FIX-1890: a second ballot only at a meeting that formed a second division by the data's rule (LG-1892b)
        if (page.secondDivisionClubs != null && (AnnualMeetingRecord.VOTE_OUT.equals(page.secondBallot)
                || AnnualMeetingRecord.VOTE_ELECTED.equals(page.secondBallot))) {
            return "second";
        }
        if (page.companyLine() != null) {
            return "company";
        }
        // FIX-1890: the vote in the era's words: a retiring member stands for re-election, an applicant for election
        if (AnnualMeetingRecord.VOTE_REELECTED.equals(page.vote)) {
            return "reelection";
        }
        if (AnnualMeetingRecord.VOTE_ELECTED.equals(page.vote)) {
            return "election";
        }
        if (page.vote != null && !AnnualMeetingRecord.VOTE_NONE.equals(page.vote)) {
            return "seat";
        }
        return "terms";
    }

    private static String motionKey(String kind) {
        switch (kind) {
        case "out": return "uxp28_agm_motion_out";
        case "second": return "fix1890_agm_motion_second_ballot"; // FIX-1890: names no division
        case "company": return "uxp28_agm_motion_company";
        case "reelection": return "fix1890_agm_motion_reelection";
        case "election": return "fix1890_agm_motion_election";
        case "seat": return "uxp28_agm_motion_seat";
        default: return "uxp28_agm_motion_terms";
        }
    }

    private static String stakeKey(String kind) {
        switch (kind) {
        case "out": return "uxp28_agm_stake_out";
        case "second": return "uxp28_agm_stake_second";
        case "company": return "uxp28_agm_stake_company";
        case "reelection":
        case "election":
        case "seat": return "uxp28_agm_stake_seat";
        default: return "uxp28_agm_stake_terms";
        }
    }

    /** UXP-28: the motion or vote that concerns the club, its stake, its why, its links and the one primary. */
    private VisTable motionCard(AnnualMeetingPage page) {
        this.shown = page;
        VisTable card = com.rndmodgames.futtoboru.tables.club.Cards.card();
        String kind = motionKind(page);
        VisLabel head = com.rndmodgames.futtoboru.tables.club.Cards.heading(text(motionKey(kind)), "subheading");
        head.setName(MOTION_NAME);
        card.add(head).left().row();
        VisTable who = new VisTable(true);
        if (menuManager != null && club != null) {
            who.add(com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, club, club.getName())).left();
        } else {
            who.add(new WrapLabel(page.clubName)).left();
        }
        card.add(who).left().row();
        card.add(com.rndmodgames.futtoboru.tables.club.Cards.prose(text(stakeKey(kind)), "text.primary")).left()
                .prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
        if (page.votesFor != null && !AnnualMeetingRecord.VOTE_NONE.equals(page.vote)) {
            VisLabel votes = com.rndmodgames.futtoboru.tables.club.Cards.prose(
                    LanguageModLoader.format("uxp28_agm_votes", page.votesFor, page.leagueName != null ? page.leagueName
                            : text("uxp28_agm_the_league")), "text.secondary");
            votes.setName(VOTES_NAME);
            card.add(votes).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().row();
        }
        primary = new VisTextButton("", UiTheme.style("button.primary"));
        primary.setName(PRIMARY_NAME);
        primary.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                pressPrimary();
            }
        });
        refreshPrimary(page.settled || picked() != null);
        card.add(primary).left().padTop(UiTheme.space("sm")).row();
        VisLabel why = com.rndmodgames.futtoboru.tables.club.Cards.prose(whyLine(page), "text.secondary");
        why.setName(WHY_NAME);
        card.add(why).left().prefWidth(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).growX().padTop(UiTheme.space("xs")).row();
        return card;
    }

    private String whyLine(AnnualMeetingPage page) {
        if (page.place == null) {
            return text("uxp28_agm_why_none");
        }
        int size = page.leagueSize != null ? page.leagueSize : page.place;
        return page.targetPosition != null
                ? LanguageModLoader.format("agm_screen_place_target", page.place, size, page.targetPosition)
                : LanguageModLoader.format("agm_screen_place", page.place, size);
    }

    /** The primary says the next step: read the page after the meeting, answer the questions, then the terms. */
    private void refreshPrimary(boolean answered) {
        if (primary == null || shown == null) {
            return;
        }
        String key = shown.settled ? "uxp28_agm_primary_season" : !answered
                ? "uxp28_agm_primary_answer" : shown.termsOffered ? "agm_screen_accept" : shown.leaveKey();
        primary.setText(shown.settled || answered ? text(key)
                : LanguageModLoader.format(key, shown.questions.size()));
        primary.setDisabled(shown.settled && menuManager == null);
    }

    private void pressPrimary() {
        if (shown == null) {
            return;
        }
        if (shown.settled) {
            if (menuManager != null) {
                menuManager.openSeasonPage(shown.seasonYear);
            }
        } else if (picked() == null) {
            if (scroll != null && firstQuestion != null) { // the page takes him to the questions
                com.badlogic.gdx.math.Vector2 at = firstQuestion.localToAscendantCoordinates(body, new com.badlogic.gdx.math.Vector2(0, 0));
                scroll.scrollTo(0, at.y, 0, firstQuestion.getHeight());
            }
        } else {
            answer(shown.termsOffered);
        }
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
