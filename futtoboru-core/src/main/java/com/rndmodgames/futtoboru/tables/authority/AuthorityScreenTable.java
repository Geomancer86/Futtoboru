package com.rndmodgames.futtoboru.tables.authority;

import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import java.time.LocalDate;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.ArrayList;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.data.recruitment.Registration;
import com.rndmodgames.futtoboru.data.recruitment.RegistrationRule;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.era.Committee;
import com.rndmodgames.futtoboru.engine.era.Council;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.history.HistoryProvider;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.futtoboru.tables.competitions.CompetitionUi;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Authorities screen (PT-D01): the bodies that rule football in 1888-89 (the Football League, the FA, the IFAB), the
 * club's dealings with them (registrations waiting for the FA, the League's annual meeting, their letters), the
 * circulars they sent, the registration rules in force, and the league and its clubs. The data is
 * {@link AuthorityOverview}; the buttons open the inbox, competitions, candidates and committee screens.
 *
 * @author Geomancer86
 */
public class AuthorityScreenTable extends VisTable {

    /** bundle key prefixes (the key is the prefix + the body, rule kind or audience id) */
    static final String BODY_KEY = "authority_body_";
    static final String ROLE_KEY = "authority_role_";
    private static final String ROLE_OPEN = "_open";
    private static final String RULE_KEY = "authority_rule_";
    private static final String APPLIES_KEY = "authority_applies_";
    /** W-06: the name of the Meeting card (headless tests find it). */
    public static final String MEETING_CARD_NAME = "authority-meeting-card";
    /** GB-2: the offices card */
    public static final String OFFICES_CARD_NAME = "authority-offices-card";
    /** ASM-13: the president's desk (the vision's five indicators) of a body he chairs */
    public static final String DESK_NAME = "authority-desk-";
    public static final String REVIEW_NAME = "authority-format-review-";
    /** FIX-ARG-WORLD: the prefix of a body's row (its data id follows), for the headless tests */
    public static final String BODY_ROW_PREFIX = "authority-body-";
    /** W-11: the name of the Sandbox rule book (headless tests find it). */
    public static final String RULE_BOOK_NAME = "authority-rule-book";
    /** the suffixes of an era event's message keys */
    private static final String TITLE = ".title";
    private static final String BODY = ".body";

    //
    Game game;
    SaveGame currentGame;
    private MainMenuManager menuManager;

    private final VisTable content = new VisTable(false);

    public AuthorityScreenTable(Game parent) {
        super(true);
        this.game = parent;
        this.currentGame = ((Futtoboru) game).getSession().getGame();
        this.top().left();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().fill();
        updateDynamicComponents();
    }

    /** the menu the buttons open screens through (set by the menu manager) */
    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }

    /** FIX-FH-ENG: a key that may be absent (the open-era text, a body with no own words): the key itself when it is */
    private static String probe(String key) {
        return LanguageModLoader.hasValue(key) ? LanguageModLoader.getValue(key) : key;
    }

    private static float pad() {
        return UiTheme.space("sm");
    }

    /** Reads the game again (the day moved on) and rebuilds the page. */
    public void updateDynamicComponents() {
        this.currentGame = ((Futtoboru) game).getSession().getGame();
        content.clear();
        content.top().left();
        content.defaults().left();
        LocalDate today = currentGame.getGameDate() != null ? currentGame.getGameDate().toLocalDate() : null;
        Club club = currentGame.getCurrentClub();
        EraProfile era = EraRules.profile();

        content.add(CompetitionUi.title(text("authority"))).padLeft(pad()).padTop(pad()).row();
        VisTable facts = new VisTable();
        facts.add(CompetitionUi.dim(text("authority_season"))).width(UiTheme.size("col.label")).left();
        facts.add(new WrapLabel(seasonLabel(currentGame))).left().row();
        content.add(facts).padLeft(pad()).padTop(UiTheme.space("xs")).row();
        nextMeeting = com.rndmodgames.futtoboru.engine.era.MeetingCard.of(currentGame);
        if (today != null) { // UXP-23: the one rule that matters next, with its why
            content.add(com.rndmodgames.futtoboru.tables.laws.NextRule.widget(
                    com.rndmodgames.futtoboru.tables.laws.NextRule.of(currentGame, today), GameScreenId.LAWS,
                    club != null ? GameScreenId.COMMITTEE : GameScreenId.LAWS, menuManager))
                .left().padLeft(pad()).padTop(UiTheme.space("sm")).row();
        }
        content.add(AuthorityActions.card(currentGame, club, menuManager, actions(club))).padLeft(pad()) // UXP-24
                .padTop(UiTheme.space("sm")).left().row();

        flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md")).columnCap(780f);
        content.add(flow).growX().padLeft(pad()).padRight(pad()).padBottom(UiTheme.space("lg")).row();
        section(text("authority_bodies"));
        // FIX-ARG-WORLD: the bodies of the player's own country (the AAFL for an Argentine club)
        com.rndmodgames.futtoboru.system.data.LivingHistoryData bodies = com.rndmodgames.futtoboru.engine.era.Meetings.data();
        String country = clubCountry(currentGame);
        for (String body : AuthorityOverview.bodiesFor(bodies, country, today)) {
            put(bodyRow(body, today, AuthorityOverview.circularCount(era, currentGame, today, body)));
        }

        section(text("authority_your_club"));
        put(clubDealings(club));

        com.rndmodgames.futtoboru.engine.era.MeetingCard card = com.rndmodgames.futtoboru.engine.era.MeetingCard.of(currentGame);
        if (card != null) { // W-06: the next meeting, its motions in words + stars, the last result (none in Sandbox)
            section(text("authority_meeting_card"));
            VisTable cardTable = meetingCard(card);
            cardTable.setName(MEETING_CARD_NAME);
            put(cardTable);
        }

        // GB-2: the offices he holds; FIX-ARG-WORLD: only in the country of the League committee and the FA council
        if (!com.rndmodgames.futtoboru.engine.era.SandboxRules.sandbox(currentGame)
                && AuthorityOverview.officesInCountry(bodies, country, Council.BODY, today)) {
            section(text("gb_offices"));
            VisTable offices = officesCard(today);
            offices.setName(OFFICES_CARD_NAME);
            put(offices);
        }

        for (com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body chaired : bodies.bodies()) { // ASM-13
            if (com.rndmodgames.futtoboru.engine.era.Presidency.holds(currentGame, chaired)) {
                section(LanguageModLoader.format("asm13_desk_title", bodyText(BODY_KEY, chaired.id(), today)));
                VisTable desk = presidentDesk(chaired);
                desk.setName(DESK_NAME + chaired.id());
                put(desk);
            }
        }

        // ASM-15: the advisors of each body whose chair the player holds
        for (com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body b : bodies.bodies()) {
            if (com.rndmodgames.futtoboru.engine.era.Presidency.holds(currentGame, b)) {
                section(com.rndmodgames.localization.LanguageModLoader.format("asm15_section", com.rndmodgames.futtoboru.engine.era.Bodies.nameOf(bodies, b, today)));
                put(new AdvisorsPanel(currentGame, bodies, b, today,
                        Futtoboru.randomOf((Futtoboru) game), this::updateDynamicComponents));
            }
        }

        if (com.rndmodgames.futtoboru.engine.era.SandboxRules.sandbox(currentGame)) { // W-11: the rule book
            section(text("sandbox_book"));
            VisTable book = new VisTable(false);
            book.setName(RULE_BOOK_NAME);
            book.top().left();
            String tag = com.rndmodgames.futtoboru.engine.era.SandboxRules.tag(currentGame);
            book.add(new WrapLabel(tag)).left().padBottom(UiTheme.space("xs")).row();
            for (String line : com.rndmodgames.futtoboru.engine.era.SandboxRules.labels(currentGame)) {
                book.add(new WrapLabel(line)).left().row();
            }
            book.add(new RuleBookPanel(com.rndmodgames.futtoboru.engine.era.SandboxRules.picks(currentGame),
                    currentGame, null)).left().padTop(UiTheme.space("sm")).row();
            put(book);
        }

        section(text("rules_title")); // W-12: every rule, when and how (all settings)
        put(new RulesOfGamePanel(currentGame));

        section(text("authority_circulars"));
        put(circulars(era, today));

        section(text("authority_rules"));
        put(rules(today));

        section(text("leagues"));
        VisTable leagues = new VisTable(true);
        listActiveLeagues(leagues);
        put(leagues);

        section(text("teams"));
        VisTable teams = new VisTable(true);
        listActiveTeams(teams);
        put(teams);
    }

    /** RES-03b: starts the next card, headed {@code title}; {@link #put} fills it. Cards flow side by side when wide. */
    private void section(String title) {
        cur = Cards.card();
        cur.add(CompetitionUi.heading(title)).growX().padBottom(UiTheme.space("xs")).row();
        flow.with(cur);
    }

    private void put(Actor actor) {
        cur.add(actor).growX().left().row();
    }

    private VisTable cur;
    /** UXP-23: the next meeting card of the day (null: none), for the body rows' meeting dates */
    private com.rndmodgames.futtoboru.engine.era.MeetingCard nextMeeting;
    /** UXP-23: the name of a body row's next-meeting line */
    public static final String BODY_MEETING_PREFIX = "authority-body-meeting-";
    private com.rndmodgames.futtoboru.ui.CardFlow flow;

    private VisTable actions(Club club) {
        VisTable row = new VisTable(true);
        row.add(button(text("authority_btn_inbox"), GameScreenId.INBOX)).left();
        row.add(button(text("authority_btn_competitions"), GameScreenId.COMPETITIONS)).left();
        row.add(button(text("authority_btn_bodies"), GameScreenId.AUTHORITIES)).left(); // MC-05
        if (club != null) {
            row.add(button(text("authority_btn_candidates"), GameScreenId.CANDIDATES)).left();
            row.add(button(text("authority_btn_committee"), GameScreenId.COMMITTEE)).left();
        }
        return row;
    }

    private VisTextButton button(String label, final GameScreenId screen) {
        VisTextButton b = new VisTextButton(label);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menuManager != null) {
                    menuManager.openMenuEntry(screen);
                }
            }
        });
        return b;
    }

    /** one body: its name, what it does, how many circulars it has sent. */
    private VisTable bodyRow(String body, LocalDate today, int circulars) {
        VisTable t = new VisTable();
        t.setName(BODY_ROW_PREFIX + body);
        VisLabel name = wrapped(new WrapLabel(bodyText(BODY_KEY, body, today)));
        name.setColor(UiTheme.color("text.heading"));
        name.setAlignment(com.badlogic.gdx.utils.Align.topLeft); // ARG-PLAYTEST: a long name (the AAFL) wraps flush left
        t.add(name).width(UiTheme.size("col.wide")).left().top().padRight(UiTheme.space("md"));
        VisLabel role = new WrapLabel(bodyText(ROLE_KEY, body, today));
        role.setWrap(true);
        t.add(role).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().top();
        t.add(CompetitionUi.dim(LanguageModLoader.format("authority_circulars_count", circulars))).left().top()
            .padLeft(UiTheme.space("lg"));
        if (nextMeeting != null && body.equals(nextMeeting.bodyId()) && nextMeeting.next() != null) { // UXP-23
            VisLabel meets = CompetitionUi.dim(LanguageModLoader.format("uxp23_body_meets",
                    GameFormat.weekdayDate(nextMeeting.next())));
            meets.setName(BODY_MEETING_PREFIX + body);
            t.row();
            t.add(meets).left().colspan(3).padTop(UiTheme.space("xxs"));
        }
        return t;
    }

    /**
     * FIX-ARG-WORLD: a body's name or role from the bundle, else from {@code era/bodies.json} (its name; "Founded
     * on ..." for its role), so a body with no text of its own still reads
     */
    static String bodyText(String prefix, String body, LocalDate today) {
        com.rndmodgames.futtoboru.system.data.LivingHistoryData data = com.rndmodgames.futtoboru.engine.era.Meetings
                .data();
        com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body dated = data.body(body);
        if (dated != null && today != null) {
            if (BODY_KEY.equals(prefix) && !dated.name().equals(data.nameOn(body, today))) {
                return data.nameOn(body, today); // FIX-ARGREV-02: the name of the day (the AAFL is the AFA from 1934)
            }
            // once its authority's amateur rule has lapsed, the body's open-era role text (when it has one)
            String open = probe(prefix + body + ROLE_OPEN);
            if (ROLE_KEY.equals(prefix) && dated.authority() != null && !open.equals(prefix + body + ROLE_OPEN)
                    && !com.rndmodgames.futtoboru.engine.era.Amateurism.strictBody(dated.authority(), today)) {
                return open;
            }
        }
        String value = probe(prefix + body);
        if (!value.equals(prefix + body)) {
            return value;
        }
        com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body b = com.rndmodgames.futtoboru.engine.era.Meetings
                .data().body(body);
        if (b == null) {
            return body;
        }
        return BODY_KEY.equals(prefix) ? b.name()
                : LanguageModLoader.format("authority_role_founded", GameFormat.mediumDate(b.from()));
    }

    private static VisLabel sub(String text) {
        VisLabel l = new WrapLabel(text);
        l.setColor(UiTheme.color("text.secondary"));
        return l;
    }

    /** the club's registrations at the FA, the League's meeting and the bodies' letters */
    private VisTable clubDealings(Club club) {
        VisTable t = new VisTable();
        t.defaults().left();
        if (club == null) {
            t.add(CompetitionUi.dim(text("authority_no_club"))).row();
            return t;
        }
        List<Registration> pending = AuthorityOverview.pendingRegistrations(currentGame, club);
        t.add(sub(text("signing_pending_heading"))).row();
        int shown = 0;
        for (Registration r : pending) {
            Player p = null;
            for (Player x : club.getPlayers()) {
                if (x != null && x.getId() != null && x.getId().equals(r.getPlayer())) {
                    p = x;
                }
            }
            if (p == null || p.getPerson() == null) {
                continue;
            }
            String name = ((p.getPerson().getName() == null ? "" : p.getPerson().getName()) + " "
                    + (p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname())).trim();
            t.add(new WrapLabel(LanguageModLoader.format("signing_pending_line", name,
                    GameFormat.mediumDate(r.getApproval().toLocalDate())))).row();
            shown++;
        }
        if (shown == 0) {
            t.add(CompetitionUi.dim(text("authority_pending_none"))).row();
        }

        t.add(sub(text("authority_meeting_heading"))).padTop(UiTheme.space("xs")).row();
        AuthorityOverview.Meeting meeting = AuthorityOverview.meeting(CommitteeManager.leagueOf(currentGame, club), club);
        if (meeting == null) {
            t.add(CompetitionUi.dim(text("authority_meeting_none"))).row();
        } else {
            t.add(new WrapLabel(LanguageModLoader.format("authority_meeting_line", GameFormat.mediumDate(meeting.when()),
                    meeting.places(), meeting.retiring()))).row();
            if (meeting.ourClubRetiring()) {
                VisLabel ours = new WrapLabel(text("authority_meeting_ours"));
                ours.setColor(UiTheme.color("state.warning"));
                t.add(ours).row();
            }
        }

        List<Message> letters = AuthorityOverview.letters(currentGame);
        t.add(sub(text("authority_letters_heading"))).padTop(UiTheme.space("xs")).row();
        if (letters.isEmpty()) {
            t.add(CompetitionUi.dim(text("authority_no_letters"))).row();
        } else {
            t.add(CompetitionUi.dim(LanguageModLoader.format("authority_letters_count", letters.size(),
                AuthorityOverview.unread(letters)))).row();
            for (int i = 0; i < Math.min(3, letters.size()); i++) {
                Message m = letters.get(i);
                String when = m.getMessageTime() != null ? GameFormat.mediumDate(m.getMessageTime().toLocalDate()) + "  " : "";
                t.add(new WrapLabel(when + (m.getTitle() != null ? m.getTitle() : ""))).row();
            }
        }
        return t;
    }

    /** ENGREV-04: the name without its article, for texts that already say "the {0}" */
    public static String bare(String name) {
        return name != null && name.regionMatches(true, 0, "The ", 0, 4) ? name.substring(4) : name;
    }

    private static String bodyName(String id) {
        com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body b = com.rndmodgames.futtoboru.engine.era.Meetings
                .data().body(id);
        return b == null ? id : b.name();
    }

    /**
     * GB-2: the seat on the League management committee (or what it takes to be asked), the five judged values in words
     * + stars (D46) and the clubs on the committee.
     */
    private VisTable officesCard(LocalDate today) {
        VisTable t = new VisTable();
        t.defaults().left();
        Integer since = Committee.since(currentGame, Committee.BODY, Committee.OFFICE);
        if (since != null) {
            t.add(WrapLabel.wrapped(LanguageModLoader.format("gb_committee_seat", bodyName(Committee.BODY), since))).row();
        } else {
            t.add(WrapLabel.wrapped(LanguageModLoader.format("gb_committee_none", bodyName(Committee.BODY),
                    Committee.threshold()))).row();
        }
        // GB-3: the FA council (the Association route) and the county FA rung below it (ceremonial, D64-8)
        Integer council = Council.FA.since(currentGame);
        if (council != null) {
            t.add(WrapLabel.wrapped(LanguageModLoader.format("gb_council_seat", bare(bodyName(Council.BODY)), council))).row();
        } else {
            t.add(WrapLabel.wrapped(LanguageModLoader.format("gb_council_none", bare(bodyName(Council.BODY)),
                    Council.FA.bar(currentGame)))).row();
        }
        Integer county = Council.countySince(currentGame);
        if (county != null) {
            t.add(CompetitionUi.dim(LanguageModLoader.format("gb_county_seat", county))).row();
        }
        t.add(CompetitionUi.dim(LanguageModLoader.format("gb_offices_count", Committee.offices(currentGame).size(),
                Committee.MAX_OFFICES))).row();
        for (Committee.Index i : Committee.Index.values()) {
            Committee.Reading r = Committee.reading(currentGame, i);
            VisTable row = new VisTable();
            row.add(CompetitionUi.dim(text(i.key()))).width(UiTheme.size("col.label")).left();
            row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(text(r.wordKey()), r.rating(),
                    null, false)).left();
            t.add(row).left().row();
        }
        int year = today == null ? 0 : Committee.lastElection(currentGame, today.getYear());
        if (year > 0) {
            VisLabel line = wrapped(new WrapLabel(LanguageModLoader.format("gb_committee_members", year, "")));
            t.add(line).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().padTop(UiTheme.space("xs")).row();
            t.add(clubLinks(Committee.members(currentGame, year))).left().row(); // UXP-24: every club a link
        }
        int councilYear = today == null || council == null ? 0
                : Council.FA.lastElection(currentGame, today.getYear());
        if (councilYear > 0) { // GB-3: the club men on the council, while he sits there
            VisLabel line = wrapped(new WrapLabel(LanguageModLoader.format("gb_council_members", councilYear, "")));
            t.add(line).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().padTop(UiTheme.space("xs")).row();
            t.add(clubLinks(Council.FA.members(currentGame, councilYear))).left().row();
        }
        return t;
    }

    /** UXP-24: clubs by id as links to their pages, three to a row (a club not in the game stays plain text) */
    private VisTable clubLinks(java.util.Collection<Long> ids) {
        VisTable grid = new VisTable();
        grid.defaults().left().padRight(UiTheme.space("md"));
        int n = 0;
        for (Long id : ids) {
            Club c = currentGame.getClubById(id);
            grid.add(EntityLink.toClub(menuManager, c, c == null ? String.valueOf(id) : c.getName())).left();
            if (++n % 3 == 0) {
                grid.row();
            }
        }
        return grid;
    }

    /** ASM-13: the five vision axes as the world reads them: words + stars, the trend and the why; his stated ones marked */
    private VisTable presidentDesk(com.rndmodgames.futtoboru.system.data.LivingHistoryData.Body body) {
        VisTable t = new VisTable();
        t.defaults().left();
        java.util.List<String> stated = com.rndmodgames.futtoboru.engine.era.VisionQuiz.stated(currentGame, body.id());
        t.add(new WrapLabel(stated.isEmpty() ? text("asm13_desk_no_vision")
                : LanguageModLoader.format("vision_done", com.rndmodgames.futtoboru.engine.era.VisionQuiz.words(stated))))
            .width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().padBottom(UiTheme.space("xs")).row();
        // ASM-14: the mandate, in words + stars, with the latest decision that moved it
        int mandateStars = com.rndmodgames.futtoboru.engine.era.Mandate.stars(currentGame, body.id(),
                com.rndmodgames.futtoboru.engine.era.Presidency.CAST_PLAYER);
        VisTable mandate = new VisTable();
        mandate.add(wrapped(new WrapLabel(text("mandate_desk_label")))).width(UiTheme.size("col.wide")).left().top().padRight(pad());
        mandate.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(text(com.rndmodgames.futtoboru.engine.era.Mandate.levelKey(mandateStars)),
                com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(mandateStars), null, false)).left().top();
        t.add(mandate).left().row();
        com.rndmodgames.futtoboru.engine.era.Mandate.Judgement lastDecision = com.rndmodgames.futtoboru.engine.era.Mandate
                .last(currentGame, body.id(), com.rndmodgames.futtoboru.engine.era.Presidency.CAST_PLAYER);
        VisLabel mandateWhy = wrapped(new WrapLabel(lastDecision == null ? text("mandate_desk_none") : lastDecision.why()));
        mandateWhy.setColor(UiTheme.color("text.secondary"));
        t.add(mandateWhy).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().padBottom(UiTheme.space("xs")).row();
        for (com.rndmodgames.futtoboru.engine.era.VisionIndicators.Reading r
                : com.rndmodgames.futtoboru.engine.era.VisionIndicators.all(currentGame)) {
            VisTable row = new VisTable();
            String axis = text(r.axisKey());
            VisLabel name = wrapped(new WrapLabel(stated.contains(r.axis()) ? LanguageModLoader.format("asm13_desk_stated", axis) : axis));
            row.add(name).width(UiTheme.size("col.wide")).left().top().padRight(pad());
            row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(text(r.levelKey()), r.rating(),
                    null, false)).left().top().padRight(pad());
            row.add(CompetitionUi.dim(text(r.trendKey()))).left().top();
            t.add(row).left().row();
            VisLabel why = wrapped(new WrapLabel(r.why()));
            why.setColor(UiTheme.color("text.secondary"));
            t.add(why).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().padBottom(UiTheme.space("xs")).row();
        }
        // ASM-18: the formats a season has been played on, the forecast against what came out
        java.util.List<com.rndmodgames.futtoboru.engine.era.FormatForecast.Review> reviews = com.rndmodgames.futtoboru.engine.era.FormatForecast
                .reviews(currentGame, body.id(), currentGame.getGameDate().toLocalDate());
        if (!reviews.isEmpty()) {
            t.add(CompetitionUi.dim(text("fc_desk_title"))).left().padTop(UiTheme.space("xs")).row();
            for (com.rndmodgames.futtoboru.engine.era.FormatForecast.Review r : reviews) {
                VisLabel line = wrapped(new WrapLabel(r.line()));
                line.setName(REVIEW_NAME + body.id());
                t.add(line).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().row();
            }
        }
        return t;
    }

    /** W-06: the Meeting card: next meeting, the motions before it (words + stars, D46), the last result. */
    private VisTable meetingCard(com.rndmodgames.futtoboru.engine.era.MeetingCard card) {
        VisTable t = new VisTable();
        t.defaults().left();
        if (card.next() == null) {
            t.add(CompetitionUi.dim(text("authority_meeting_none_next"))).row();
        } else {
            t.add(new WrapLabel(LanguageModLoader.format("authority_meeting_next", card.bodyName(),
                    GameFormat.mediumDate(card.next())))).row();
            t.add(sub(text("authority_meeting_motions"))).padTop(UiTheme.space("xs")).row();
            if (card.motions().isEmpty()) {
                t.add(CompetitionUi.dim(text("authority_meeting_no_motions"))).row();
            }
            for (com.rndmodgames.futtoboru.engine.era.Delegate.Item it : card.motions()) {
                VisTable row = new VisTable();
                VisLabel title = wrapped(new WrapLabel(it.title()));
                row.add(title).width(UiTheme.size("col.wide")).left().padRight(pad());
                row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                        text(it.reading().levelKey()), it.reading().rating(), null, it.urgent())).left();
                t.add(row).left().row();
            }
            if (card.ceremonial()) {
                t.add(CompetitionUi.dim(text("authority_meeting_ceremonial"))).row();
            }
        }
        t.add(sub(card.lastDate() == null ? text("authority_meeting_no_last")
                : LanguageModLoader.format("authority_meeting_last", bodyName(card.lastBody()),
                        GameFormat.mediumDate(card.lastDate())))).padTop(UiTheme.space("xs")).row();
        for (com.rndmodgames.futtoboru.engine.era.Minutes.Entry e : card.lastResult()) {
            VisLabel line = wrapped(new WrapLabel(LanguageModLoader.format("authority_meeting_last_line",
                    com.rndmodgames.futtoboru.engine.era.Delegate.titleOf(e.eventId()),
                    com.rndmodgames.futtoboru.engine.era.Minutes.outcomeText(e))));
            t.add(line).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().row();
        }
        return t;
    }

    /** the latest circulars of the three bodies, each with its body, date, status and text */
    private VisTable circulars(EraProfile era, LocalDate today) {
        VisTable t = new VisTable();
        t.defaults().left();
        List<AuthorityOverview.Circular> list = AuthorityOverview.circulars(era, currentGame, today,
                AuthorityOverview.MAX_CIRCULARS);
        if (list.isEmpty()) {
            t.add(CompetitionUi.dim(text("authority_no_circulars"))).row();
            return t;
        }
        for (AuthorityOverview.Circular c : list) {
            EraProfile.Event e = c.event();
            Object[] args = e.messageArgs().toArray();
            VisLabel title = new WrapLabel(LanguageModLoader.format(e.messageKey() + TITLE, args));
            title.setColor(UiTheme.color("text.heading"));
            com.rndmodgames.futtoboru.ui.FillerMark.source(title, e.confidence(), e.sources()); // FILLER-MARK
            t.add(title).left().row();
            if (com.rndmodgames.futtoboru.ui.RecordMarks.notConfirmed(e.confidence(),
                    com.rndmodgames.futtoboru.ui.RecordMarks.enabled())) { // QM-01
                t.add(com.rndmodgames.futtoboru.ui.RecordMarks.notConfirmedLabel()).left().row();
            }
            String status = c.inForce() ? text("authority_in_force")
                    : LanguageModLoader.format("authority_takes_effect", GameFormat.mediumDate(e.effective()));
            t.add(CompetitionUi.dim(text(BODY_KEY + e.authority()) + "  |  "
                    + GameFormat.mediumDate(e.announced()) + "  |  " + status)).left().row();
            VisLabel body = new WrapLabel(LanguageModLoader.format(e.messageKey() + BODY, args));
            body.setWrap(true);
            t.add(body).width(CompetitionUi.PARAGRAPH_WIDTH).minWidth(WrapLabel.narrowest()).left().padBottom(UiTheme.space("sm")).row();
        }
        return t;
    }

    /** the registration rules in force today: body, rule, who it applies to, the figure */
    private VisTable rules(LocalDate today) {
        VisTable t = new VisTable(true);
        t.defaults().left();
        List<RegistrationRule> rules = AuthorityOverview.rules( // FIX-1211a: the club's own country's rules
                ((Futtoboru) game).getSession().database().getRecruitmentData(), today,
                com.rndmodgames.futtoboru.engine.recruitment.Registrations.countryOf(currentGame.getCurrentClub()));
        int shown = 0;
        for (RegistrationRule r : rules) {
            if (r.getKind() == null) {
                continue;
            }
            // TEST-01: wrapped columns (five fixed ones ran 150 px past a 1280x720 window)
            t.add(wrapped(CompetitionUi.dim(bodyText(BODY_KEY, r.getBody(), today)))).width(UiTheme.size("col.wide")).left().top();
            t.add(wrapped(new WrapLabel(text(RULE_KEY + r.getKind().dataId())))).width(UiTheme.size("col.club")).left().top();
            t.add(wrapped(CompetitionUi.dim(text(APPLIES_KEY + (r.getAppliesTo() == null ? "all" : r.getAppliesTo())))))
                .width(UiTheme.size("col.long")).left().top();
            VisLabel figure = com.rndmodgames.futtoboru.ui.FillerMark.source(wrapped(new WrapLabel(ruleFigure(r))), // FILLER-MARK
                    r.getConfidence(), r.getSources());
            if (com.rndmodgames.futtoboru.ui.RecordMarks.notConfirmed(r.getConfidence(),
                    com.rndmodgames.futtoboru.ui.RecordMarks.enabled())) { // QM-01: a quiet line under the figure
                VisTable cell = new VisTable();
                cell.add(figure).left().growX().row();
                cell.add(com.rndmodgames.futtoboru.ui.RecordMarks.notConfirmedLabel()).left();
                t.add(cell).width(UiTheme.size("col.long")).left().top();
            } else {
                t.add(figure).width(UiTheme.size("col.long")).left().top();
            }
            t.add(CompetitionUi.dim(LanguageModLoader.format("authority_rule_since", GameFormat.mediumDate(r.getFrom())))).left().top();
            t.row();
            shown++;
        }
        if (shown == 0) {
            t.add(CompetitionUi.dim(text("authority_no_rules"))).row();
        }
        // FIX-FITPANE: the four wrapped columns (~810 px) were cut off by the content panel at 960x540; they shrink
        return com.rndmodgames.futtoboru.ui.UiFit.fit(t);
    }

    private static VisLabel wrapped(VisLabel label) {
        label.setWrap(true);
        return label;
    }

    /** the number a rule carries (days, miles, years, money), or "" */
    /** UXP-22: the words of a rule's body and of its kind, as the Authorities screen shows them */
    public static String bodyWord(String body) {
        return text(BODY_KEY + body);
    }

    /** FIX-1211a: a rule's body by its name of the day (the aafl reads the AFA from 1934; era/bodies.json) */
    public static String bodyWord(String body, LocalDate day) {
        return bodyText(BODY_KEY, body, day);
    }

    public static String ruleWord(RegistrationRule r) {
        return text(RULE_KEY + r.getKind().dataId());
    }

    public static String ruleFigure(RegistrationRule r) {
        if (r.getDays() != null) {
            return LanguageModLoader.format("authority_rule_days", r.getDays());
        }
        if (r.getMiles() != null) {
            return LanguageModLoader.format("authority_rule_miles", r.getMiles());
        }
        if (r.getYears() != null) {
            return LanguageModLoader.format("authority_rule_years", r.getYears());
        }
        if (r.getPence() != null) {
            return LanguageModLoader.format("authority_rule_pence", r.getPence() / 12, r.getPence() % 12);
        }
        return "";
    }

    /** Prefix of the names of the league rows' name labels (the row's index follows), for the headless test. */
    public static final String LEAGUE_ROW_NAME = "authority-league-";

    /** the authority's leagues (ALL-01a: every one): a label/value row each, the Football League first */
    private void listActiveLeagues(VisTable leaguesListTable) {
        leaguesListTable.defaults().left();
        List<League> leagues = leaguesInOrder(currentGame);
        if (leagues.isEmpty()) {
            leaguesListTable.add(CompetitionUi.dim(text("authority_no_leagues")));
            return;
        }
        League top = topLeague(currentGame);
        for (int i = 0; i < leagues.size(); i++) {
            League league = leagues.get(i);
            leaguesListTable.add(CompetitionUi.dim(text(league == top ? "top_level_league" : "authority_other_league")))
                    .width(UiTheme.size("col.label"));
            VisLabel name = EntityLink.toLeague(menuManager, league, league.getName()); // LINK-ALL-02
            name.setName(LEAGUE_ROW_NAME + i);
            leaguesListTable.add(name).row();
        }
    }

    /** ALL-01a: the main authority's leagues, the Football League first, the others in the authority's order. */
    static List<League> leaguesInOrder(SaveGame game) {
        List<League> out = new java.util.ArrayList<>(Leagues.all(game));
        League top = topLeague(game);
        if (top != null && out.remove(top)) {
            out.add(0, top);
        }
        return out;
    }

    /** The clubs of the current season ({@link #seasonClubs}), each with its year and source link. */
    private void listActiveTeams(VisTable teamsListTable) {
        List<Club> clubs = seasonClubs(currentGame, () -> ((Futtoboru) game).getSession().database().getSeasons());
        float gap = UiTheme.space("xxs");
        for (Club club : clubs) {
            teamsListTable.add(EntityLink.toClub(menuManager, currentGame.getClubById(club.getId()), club.getFullName())).width(UiTheme.size("col.xwide")).left().padTop(gap); // POL-23: a long full name wraps
            teamsListTable.add(new WrapLabel(club.getYear() != null ? club.getYear().toString() : "-", com.badlogic.gdx.utils.Align.right))
                .width(UiTheme.size("col.mid")).right().padTop(gap);
            if (club.getUrlSource() != null) {
                teamsListTable.add(new LinkLabel(text("authority_wikipedia"), club.getUrlSource())).left()
                    .padLeft(UiTheme.space("lg")).padTop(gap);
            }
            teamsListTable.row();
        }
    }

    /**
     * @return the authority's top league (ALL-01a: the Football League by id, else the first), or null before it is
     *         founded (April 1888)
     */
    static League topLeague(SaveGame game) {
        // FIX-ARG-WORLD: the top league of the player's own country (an Argentine club reads the AAFL's season)
        String country = clubCountry(game);
        League fl = Leagues.topOf(game, Leagues.legacyPyramid());
        if (fl != null && (country == null || fl.getCountryDataId() == null || country.equals(fl.getCountryDataId()))) {
            return fl;
        }
        List<League> all = Leagues.all(game);
        if (country != null) {
            for (League league : all) {
                if (league != null && country.equals(league.getCountryDataId())) {
                    return league;
                }
            }
            return null; // his country has no league yet: the season of the date, not a league abroad
        }
        return all.isEmpty() ? null : all.get(0);
    }

    /** FIX-ARG-WORLD: the data id of the player's club's country, or null without a club or a country */
    static String clubCountry(SaveGame game) {
        Club club = game == null ? null : game.getCurrentClub();
        return club == null || club.getCountry() == null ? null : club.getCountry().getDataId();
    }

    /**
     * The top league's current season (U-12): the first edition without a final table, so the season being played
     * (or about to start) until its rollover, then the next one (1889-90 is generated early, while 1888-89 is still
     * played). The last edition when every one is finished; null without a league or editions.
     */
    static CompetitionEdition currentEdition(League league) {
        if (league == null || league.getEditions() == null || league.getEditions().isEmpty()) {
            return null;
        }
        for (CompetitionEdition edition : league.getEditions()) {
            if (edition != null && edition.getFinalStandings().isEmpty()) {
                return edition;
            }
        }
        return league.getEditions().get(league.getEditions().size() - 1);
    }

    /** "1888-89": the current league season, or the season of the game date before there is a league. */
    public static String seasonLabel(SaveGame game) {
        CompetitionEdition edition = currentEdition(topLeague(game));
        if (edition != null) {
            return HistoryProvider.season(edition);
        }
        if (game == null || game.getGameDate() == null) {
            return "-";
        }
        String country = clubCountry(game);
        if (country != null && com.rndmodgames.futtoboru.engine.temporal.CalendarRules.hasOwn(country)) {
            // FIX-ARG-WORLD: a country with its own calendar names its season its way ("1893", a calendar year)
            return SeasonCalendar.forDate(game.getGameDate().toLocalDate(), country).label();
        }
        int year = SeasonCalendar.forDate(game.getGameDate()).getStartYear();
        return Season.shown(year);
    }

    /**
     * The clubs of the current season, as the game holds them: the current edition's entrants, else the league's
     * clubs, else (before the league is founded) the starting season's clubs ({@code dataSeasons}: the database's
     * seasons, asked for only then).
     */
    static List<Club> seasonClubs(SaveGame game, java.util.function.Supplier<List<Season>> dataSeasons) {
        List<Club> clubs = new ArrayList<>();
        League league = topLeague(game);
        CompetitionEdition edition = currentEdition(league);
        if (edition != null && edition.getParticipantClubsIds() != null) {
            for (Long id : edition.getParticipantClubsIds()) {
                Club club = game.getClubById(id);
                if (club != null && !clubs.contains(club)) {
                    clubs.add(club);
                }
            }
        }
        if (clubs.isEmpty() && league != null && league.getLeagueClubs() != null) {
            for (Club club : league.getLeagueClubs()) {
                if (club != null && !clubs.contains(club)) {
                    clubs.add(club);
                }
            }
        }
        Season starting = clubs.isEmpty() ? startingSeason(game, dataSeasons.get()) : null;
        if (starting != null && starting.getClubs() != null) {
            for (Club club : starting.getClubs()) {
                Club inGame = game != null ? game.getClubById(club.getId()) : null;
                clubs.add(inGame != null ? inGame : club);
            }
        }
        return clubs;
    }

    /** The season the game started in (by its start date), else the first one in the data. */
    private static Season startingSeason(SaveGame game, List<Season> seasons) {
        if (seasons == null || seasons.isEmpty()) {
            return null;
        }
        for (Season season : seasons) {
            if (game != null && season.getStartDate() != null && season.getStartDate().equals(game.getGameStartDate())) {
                return season;
            }
        }
        return seasons.get(0);
    }
}
