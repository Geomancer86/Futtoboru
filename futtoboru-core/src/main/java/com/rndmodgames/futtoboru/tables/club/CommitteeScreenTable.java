package com.rndmodgames.futtoboru.tables.club;

import java.util.ArrayList;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.tables.widgets.EntityLink;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.CommitteeMotion;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.engine.grounds.GroundLeases;
import com.rndmodgames.futtoboru.engine.grounds.GroundMoves;
import com.rndmodgames.futtoboru.engine.grounds.LimitedCompanies;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Season;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.committee.CommitteeBodies;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.committee.Motions;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.main.HomeDashboard;
import com.rndmodgames.futtoboru.tables.jobs.StatusChip;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-05: the Committee screen of the player's club (club menu): the season's expectations, the confidence in the
 * secretary in words, warnings given, and the members (name, role, occupation, year of birth). No numbers for the
 * confidence: the committee speaks in words.
 *
 * <p>U-20 lane D: the standing of the secretary (confidence and warnings as chips) and the season's expectations on
 * cards, the members as a table of their own (header, row bands from the in-game walker).
 */
public class CommitteeScreenTable extends VisTable {

    private final Futtoboru game;
    /** ASM-08b: kept across rebuilds so the chosen platform stays */
    private ClubElectionCard electionCard;

    public CommitteeScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void updateDynamicComponents() {
        clear();
        top().left();
        SaveGame currentGame = game.getSession().getGame();
        Club club = currentGame != null ? currentGame.getCurrentClub() : null;
        if (club == null) {
            add(new WrapLabel(LanguageModLoader.getValue("club_none_selected"))).left().pad(UiTheme.space("lg"));
            return;
        }
        ClubCommittee c = club.getCommittee();
        float gap = UiTheme.space("sm");
        // MGR-04: a members' committee, a board of directors or a comision directiva: its own words
        String kind = CommitteeBodies.kindOf(currentGame, club);

        add(com.rndmodgames.futtoboru.ui.UiTooltips.term(Cards.heading(LanguageModLoader.format(CommitteeBodies.titleKey(kind), club.getName()), "title"), "committee_title")).colspan(2).left()
                .pad(gap).row();

        if (c == null || c.getSeasonYear() == null) {
            // UXP-12: the empty state: the action, who decides each power meanwhile, and that the body has not met
            com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(gap).columnCap(520f);
            if (game.getGameEngine() != null && game.getGameEngine().getMainMenuManager() != null) {
                flow.with(CommitteeActions.waiting(game.getGameEngine().getMainMenuManager()));
            }
            VisTable unmet = Cards.card();
            unmet.add(Cards.prose(LanguageModLoader.getValue("committee_no_season"), "text.primary")).left()
                    .width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            flow.with(unmet);
            flow.with(WhoDecidesPanel.card(currentGame, club));
            VisTable crowd = Cards.card();
            Cards.sectionKey(crowd, "supporters_heading", 1);
            com.rndmodgames.futtoboru.data.SupportersMood sm = club.getSupporters() != null ? club.getSupporters()
                    : new com.rndmodgames.futtoboru.data.SupportersMood();
            crowd.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.fans.Supporters.bandKey(sm.getMood())),
                    com.rndmodgames.futtoboru.engine.fans.Supporters.stars(sm.getMood()), String.valueOf(sm.getMood()),
                    false)).left().row();
            crowd.add(Cards.prose(com.rndmodgames.futtoboru.engine.fans.Supporters.causeLine(sm, 3), "text.primary"))
                    .left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            flow.with(crowd);
            add(flow).colspan(2).growX().left().pad(gap).row();
            if (c != null && !c.getMembers().isEmpty()) {
                membersBlock(club, c, kind, gap);
            }
            return;
        }

        // UXP-12: one primary action with its why line
        add(CommitteeActions.card(currentGame, club)).colspan(2).left().pad(gap).row();

        // the secretary's standing: who, the confidence in words, warnings
        VisTable standing = Cards.card();
        Person secretary = c.getSecretaryId() != null ? personById(currentGame, c.getSecretaryId()) : null;
        if (secretary != null) {
            // UI-LINKS-A (LINK-02): the secretary's name opens his person page
            com.rndmodgames.futtoboru.menu.MainMenuManager menu = game.getGameEngine() == null ? null
                    : game.getGameEngine().getMainMenuManager();
            Cards.fact(standing, com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(currentGame, club),
                    com.rndmodgames.futtoboru.tables.widgets.EntityLink.toPerson(menu, secretary,
                            (secretary.getName() + " " + secretary.getLastname()).trim()));
        } else {
            Cards.fact(standing, com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(currentGame, club),
                    LanguageModLoader.getValue("committee_secretary_none"));
        }
        // STARS-02 (D46): the confidence word as a chip and its stars (they tell him in so many words: exact)
        VisLabel confidenceLabel = new WrapLabel(LanguageModLoader.getValue(CommitteeBodies.confidenceLabelKey(kind)));
        confidenceLabel.setColor(UiTheme.color("text.secondary"));
        confidenceLabel.setWrap(true); // POL-23b: a long confidence line wraps in a squeezed column
        standing.add(confidenceLabel).left().minWidth(UiTheme.size("col.label")).padRight(UiTheme.space("sm"));
        VisTable confidence = new VisTable();
        confidence.add(new StatusChip(LanguageModLoader.getValue(CommitteeBodies.confidenceKey(kind, c.getConfidence())),
                confidenceColour(c.getConfidence()))).left().padRight(UiTheme.space("xs"));
        confidence.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(
                com.rndmodgames.futtoboru.tables.person.ManagerDetailsData.confidenceStars(c.getConfidence()))).left();
        standing.add(confidence).left().expandX();
        standing.row();
        String warnings = c.getWarnings() >= 2 ? "committee_warnings_final"
                : c.getWarnings() == 1 ? "committee_warnings_one" : "committee_warnings_none";
        chipRow(standing, LanguageModLoader.getValue("committee_warnings"), LanguageModLoader.getValue(warnings),
                c.getWarnings() >= 2 ? "state.negative" : c.getWarnings() == 1 ? "state.warning" : "text.secondary");

        // the season's expectations (and the wage band that needs a vote)
        VisTable expectations = Cards.card();
        Cards.section(expectations, LanguageModLoader.format("committee_expectations", Season.shown(c.getSeasonYear())), 1);
        for (String line : CommitteeManager.expectationLines(currentGame, c, club, balanceOf(club))) {
            expectations.add(Cards.prose("- " + line, "text.primary")).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest())
                    .row();
        }

        add(standing).top().left().growX().fillY().pad(gap);
        add(expectations).top().left().growX().fillY().pad(gap);
        row();

        // WHY-01b: why they feel as they do (their last causes, the place against the target, the next warning)
        VisTable why = Cards.card();
        Cards.sectionKey(why, "committee_why_heading", 1);
        for (String line : whyLines(currentGame, club, c)) {
            why.add(Cards.prose(line, "text.primary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        why.setName(CommitteeActions.REASONS);
        add(why).colspan(2).top().left().growX().pad(gap).row();

        // MGR-05: who decides each power at the club today, in words, with a why line
        add(WhoDecidesPanel.card(currentGame, club)).colspan(2).top().left().growX().pad(gap).row();

        // FAN-01: the supporters' mood in words, with its causes (read only)
        VisTable supporters = Cards.card();
        Cards.sectionKey(supporters, "supporters_heading", 1);
        // D46: their mood as word + stars (exact: the crowd is heard at the gate); the figure only with "Show figures"
        int mood = club.getSupporters() != null ? club.getSupporters().getMood()
                : com.rndmodgames.futtoboru.data.SupportersMood.EVEN;
        supporters.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.fans.Supporters.bandKey(mood)),
                com.rndmodgames.futtoboru.engine.fans.Supporters.stars(mood), String.valueOf(mood), false)).left().row();
        // the cause line states the why only; the mood word is not repeated
        supporters.add(Cards.prose(com.rndmodgames.futtoboru.engine.fans.Supporters.causeLine(
                club.getSupporters() != null ? club.getSupporters() : new com.rndmodgames.futtoboru.data.SupportersMood(),
                3), "text.primary")).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        add(supporters).colspan(2).top().left().growX().pad(gap).row();

        // ASM-08b: the club's election (stand for the board / presidency, how the blocs lean)
        if (ClubElectionCard.shown(currentGame, club)) {
            if (electionCard == null || !electionCard.isFor(currentGame, club)) {
                electionCard = new ClubElectionCard(currentGame, club, Futtoboru.randomOf(game),
                        this::updateDynamicComponents);
            }
            add(electionCard.build()).colspan(2).top().left().growX().pad(gap).row();
        }

        // AN-02: the secretary's career record
        add(ClubRecordsPanel.career(currentGame)).colspan(2).top().left().growX().pad(gap).row();

        // COM-01: a motion to the committee, one a month; the minute book keeps each vote by name
        VisTable motions = motionsCard(currentGame, club, c);
        motions.setName(CommitteeActions.MOTIONS);
        add(motions).colspan(2).top().left().growX().pad(gap).row();
        // PRESS-01: what the secretary tells the papers (a statement a week) and how each paper stands to the club
        add(pressCard(currentGame, club)).colspan(2).top().left().growX().pad(gap).row();
        // DIS-03: the club's rule book (scale of fines, how the men take it, the two rule motions)
        add(rulesCard(currentGame, club)).colspan(2).top().left().growX().pad(gap).row();
        // GRD-03a: who owns the ground (landlord, rent, renewal, the choices)
        VisTable leaseCard = leaseCard(currentGame, club);
        if (leaseCard != null) {
            add(leaseCard).colspan(2).top().left().growX().pad(gap).row();
        }

        // GRD-03b: the limited company (the annual meeting's proposal, the shares, the directors)
        add(companyCard(currentGame, club)).colspan(2).top().left().growX().pad(gap).row();

        membersBlock(club, c, kind, gap);
    }

    /** the members' heading and table (UXP-19: each name opens his page); also shown before the body has met */
    private void membersBlock(Club club, ClubCommittee c, String kind, float gap) {
        // members: a table of their own (header, bands)
        add(Cards.heading(LanguageModLoader.getValue(CommitteeBodies.membersKey(kind)), "subheading")).colspan(2).left()
                .padLeft(gap).padTop(gap).row();
        VisTable members = new VisTable(true);
        members.setName(CommitteeActions.MEMBERS);
        for (String key : new String[] { "committee_col_name", "committee_col_role", "committee_col_occupation",
                "committee_col_born" }) {
            members.add(Cards.header(LanguageModLoader.getValue(key))).left().minWidth(UiTheme.size("col.label"));
        }
        members.row();
        for (CommitteeMember m : c.getMembers()) {
            members.add(EntityLink.toPerson(game.getGameEngine() == null ? null : game.getGameEngine().getMainMenuManager(),
                    com.rndmodgames.futtoboru.engine.committee.CommitteeFolk.personOf(club, m), m.getFullName())).left()
                    .padRight(UiTheme.space("sm")); // UXP-19: a click opens his page
            members.add(new WrapLabel(LanguageModLoader.getValue(CommitteeBodies.roleKey(kind, m.getRole())))).left();
            members.add(new WrapLabel(LanguageModLoader.getValue(Committee.occupationKey(m.getOccupation())))).left();
            members.add(new WrapLabel(m.getBirthYear() != null ? String.valueOf(m.getBirthYear()) : "")).left();
            members.row();
        }
        add(members).colspan(2).top().left().growX().pad(gap).row();
    }

    /**
     * DIS-03: the club's rule book: the posted scale and its fines, how the men take it in words + stars with the why
     * line, and the two motions (a stricter or a softer scale) put through the same committee vote.
     */
    private VisTable rulesCard(SaveGame currentGame, Club club) {
        VisTable card = Cards.card();
        Cards.sectionKey(card, "rules_heading", 2);
        java.time.LocalDateTime now = currentGame.getGameDate();
        String scale = com.rndmodgames.futtoboru.engine.discipline.RuleBook.scaleOf(club);
        card.add(Cards.prose(LanguageModLoader.format("rules_posted",
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.discipline.RuleBook.scaleKey(scale))),
                "text.primary")).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        for (String kind : com.rndmodgames.futtoboru.engine.discipline.DisciplineCases.KINDS) {
            card.add(Cards.prose(LanguageModLoader.format("rules_fine_line",
                    LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.discipline.RuleBook.kindKey(kind)),
                    Money.format(com.rndmodgames.futtoboru.engine.discipline.RuleBook.fineFor(club, kind))),
                    "text.secondary")).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        card.add(Cards.prose(LanguageModLoader.format("rules_third",
                GameFormat.integer(com.rndmodgames.futtoboru.engine.discipline.RuleBook.HEARD_AT)), "text.secondary"))
                .colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        card.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.discipline.RuleBook.moodKey(club, now)),
                com.rndmodgames.futtoboru.engine.discipline.RuleBook.moodStars(club, now), null, false))
                .colspan(2).left().row();
        card.add(Cards.prose(LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.discipline.RuleBook.whyKey(club, now)),
                "text.primary")).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        motionRow(card, currentGame, club, CommitteeMotion.RULES_STRICTER, now);
        motionRow(card, currentGame, club, CommitteeMotion.RULES_SOFTER, now);
        return card;
    }

    /** PRESS-01: the paper the secretary is writing to (its id), null = the paper of the club's own place */
    private String pressPaperId;

    /**
     * PRESS-01: the press card: the paper chosen (the club's own by default), how it stands to the club in words + stars
     * with its stance, and the five statements, each with what it will do (off with its why once a week is used).
     */
    private VisTable pressCard(SaveGame currentGame, Club club) {
        float indent = UiTheme.space("lg");
        float wide = UiTheme.size("text.wrap.narrow");
        java.time.LocalDateTime now = currentGame.getGameDate();
        com.rndmodgames.futtoboru.engine.messages.PressRules rules = com.rndmodgames.futtoboru.engine.messages.PressRules.current();
        com.rndmodgames.futtoboru.engine.messages.Press press = com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getPress();
        com.rndmodgames.futtoboru.engine.messages.Press.Paper own = com.rndmodgames.futtoboru.engine.messages.WeeklyPaper
                .paperOf(currentGame, press);
        com.rndmodgames.futtoboru.engine.messages.Press.Paper chosen = pressPaperId != null && press.byId(pressPaperId) != null
                ? press.byId(pressPaperId) : own;
        VisTable card = Cards.card();
        Cards.sectionKey(card, "press_heading", 2);
        card.add(Cards.prose(LanguageModLoader.getValue("press_intro"), "text.secondary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        List<com.rndmodgames.futtoboru.engine.messages.Press.Paper> papers = com.rndmodgames.futtoboru.engine.messages.WeeklyPaper.pressOf(club, press).all(); // ARG-PLAY-5
        if (papers.size() > 1) {
            com.kotcrab.vis.ui.widget.VisSelectBox<String> box = new com.kotcrab.vis.ui.widget.VisSelectBox<>();
            String[] names = new String[papers.size()];
            int selected = 0;
            for (int i = 0; i < names.length; i++) {
                names[i] = papers.get(i).name();
                selected = papers.get(i).id().equals(chosen.id()) ? i : selected;
            }
            box.setItems(names);
            box.setSelectedIndex(selected);
            box.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    pressPaperId = papers.get(box.getSelectedIndex()).id();
                    updateDynamicComponents();
                }
            });
            VisTable pick = new VisTable();
            pick.add(new WrapLabel(LanguageModLoader.getValue("press_paper_label"))).left().padRight(UiTheme.space("xs"));
            pick.add(box).left();
            card.add(pick).colspan(2).left().row();
        }
        int relation = com.rndmodgames.futtoboru.engine.messages.PressRelations.relation(club, chosen.id());
        card.add(Cards.prose(chosen.name() + " - " + chosen.tagline(), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        card.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.messages.PressRelations.relationKey(relation)),
                com.rndmodgames.futtoboru.engine.messages.PressRelations.relationStars(relation),
                String.valueOf(relation), false)).colspan(2).left().padLeft(indent).row();
        card.add(Cards.prose(LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.messages.PressRelations
                .stanceKey(com.rndmodgames.futtoboru.engine.messages.PressRelations.stance(club, chosen.id(), rules))),
                "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).padLeft(indent).row();
        card.add(Cards.prose(LanguageModLoader.getValue("press_relation_why"), "text.secondary")).colspan(2).left()
                .width(wide).minWidth(WrapLabel.narrowest()).padLeft(indent).row();
        String weekWhy = com.rndmodgames.futtoboru.engine.messages.PressRelations.whyNot(club, now, rules);
        for (String statement : com.rndmodgames.futtoboru.engine.messages.PressRelations.STATEMENTS) {
            // DEPTH-PRESS: the week's rule for every statement; a letter to the editor also needs a recent defeat
            String ownWhy = com.rndmodgames.futtoboru.engine.messages.PressRelations.whyNot(club, statement, now, rules);
            String why = weekWhy != null ? weekWhy : ownWhy;
            VisTextButton give = new VisTextButton(LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.engine.messages.PressRelations.statementKey(statement)));
            give.setDisabled(why != null);
            give.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (give.isDisabled()) {
                        return;
                    }
                    if (com.rndmodgames.futtoboru.engine.messages.PressRelations.give(currentGame, club, chosen, statement,
                            currentGame.getGameDate(), rules) && chosen != null) {
                        // CAREER-04a: a statement chosen among several teaches press handling
                        com.rndmodgames.futtoboru.engine.career.CraftLearning.statement(currentGame, chosen.id(),
                                currentGame.getGameDate().toLocalDate());
                    }
                    updateDynamicComponents();
                }
            });
            card.add(give).colspan(2).left().row();
            String whyLine = weekWhy != null ? LanguageModLoader.getValue(weekWhy)
                    : LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.messages.PressRelations
                            .statementWhyKey(statement)) + (ownWhy != null ? " " + LanguageModLoader.getValue(ownWhy) : "");
            card.add(Cards.prose(whyLine, why != null ? "text.secondary" : "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).padLeft(indent)
                    .padBottom(UiTheme.space("sm")).row();
        }
        com.rndmodgames.futtoboru.data.PressBook book = club.getCommittee() != null ? club.getCommittee().getPress() : null;
        if (book != null && book.getLastOn() != null && book.getLastStatement() != null) {
            com.rndmodgames.futtoboru.engine.messages.Press.Paper last = press.byId(book.getLastPaperId());
            card.add(Cards.prose(LanguageModLoader.format("press_last_line", GameFormat.mediumDate(book.getLastOn().toLocalDate()),
                    last != null ? last.name() : "", LanguageModLoader.getValue(
                            com.rndmodgames.futtoboru.engine.messages.PressRelations.statementKey(book.getLastStatement()))),
                    "text.secondary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }

    /** COM-01: the three motions the secretary may put (how the committee leans, or why not), then the minute book. */
    private VisTable motionsCard(SaveGame currentGame, Club club, ClubCommittee c) {
        VisTable card = Cards.card();
        Cards.sectionKey(card, "motion_heading", 2);
        java.time.LocalDateTime now = currentGame.getGameDate();
        for (String kind : Motions.KINDS) {
            motionRow(card, currentGame, club, kind, now);
        }
        // MEANS-01: ask the committee for more for wages (once a month, on the overdraft facility), with the means now
        motionRow(card, currentGame, club, CommitteeMotion.WAGE_MEANS, now);
        String meansLine = meansLine(currentGame, club, now);
        if (meansLine != null) {
            card.add(Cards.prose(meansLine, "text.secondary")).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest())
                    .padLeft(UiTheme.space("lg")).padBottom(UiTheme.space("sm")).row();
            if (com.rndmodgames.futtoboru.ui.RecordMarks.enabled()
                    && com.rndmodgames.futtoboru.engine.finances.FinanceEstimates.boardWages(currentGame, club)) { // SEEN-M1
                card.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated("record_estimated_board_wages_tip")).colspan(2)
                        .left().padLeft(UiTheme.space("lg")).padBottom(UiTheme.space("sm")).row();
            }
        }
        // GRD-01a: close-season ground works, each a motion of its own (the same vote, the same minute book)
        Cards.sectionKey(card, "ground_works_heading", 2);
        GroundWork building = GroundWorks.underWay(club);
        if (building != null) {
            card.add(Cards.prose(LanguageModLoader.format("ground_work_under_way",
                    LanguageModLoader.getValue(Motions.kindKey(building.getKind())),
                    GameFormat.mediumDate(building.getReadyOn().toLocalDate())), "text.primary")).colspan(2).left()
                    .width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        // GRD-01b: the loan still owed, and what has been built
        com.rndmodgames.futtoboru.data.GroundLoan loan = GroundWorks.loanOf(club);
        if (loan != null) {
            card.add(Cards.prose(LanguageModLoader.format("ground_loan_owed", Money.format(loan.getOwed()),
                    LanguageModLoader.getValue(Motions.kindKey(loan.getKind())),
                    GameFormat.integer((int) Math.round(GroundWorks.LOAN_GATE_SHARE * 100))), "text.primary"))
                    .colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        String builtLine = GroundWorks.builtLine(club);
        if (builtLine != null) {
            card.add(Cards.prose(LanguageModLoader.format("ground_works_built", builtLine), "text.secondary"))
                    .colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        for (String kind : GroundWorks.KINDS) {
            motionRow(card, currentGame, club, kind, now);
        }
        if (c.getMotions().isEmpty()) { // UXP-12: the empty minute book says what will come
            Cards.sectionKey(card, "motion_minutes", 2);
            card.add(Cards.prose(LanguageModLoader.getValue("uxp_com_no_minutes"), "text.secondary")).colspan(2).left()
                    .width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
        }
        int shown = 0;
        for (CommitteeMotion m : c.getMotions()) {
            if (shown++ == 0) {
                Cards.sectionKey(card, "motion_minutes", 2);
            }
            if (shown > 3) {
                break;
            }
            int yes = 0;
            for (CommitteeMotion.MemberVote v : m.getVotes()) {
                yes += v.isYes() ? 1 : 0;
            }
            card.add(Cards.prose(LanguageModLoader.format(m.isPassed() ? "motion_minute_carried" : "motion_minute_lost",
                    GameFormat.mediumDate(m.getPutOn().toLocalDate()),
                    LanguageModLoader.getValue(Motions.kindKey(m.getKind())), GameFormat.integer(yes),
                    GameFormat.integer(m.getVotes().size() - yes)), "text.primary")).colspan(2).left().row();
            for (CommitteeMotion.MemberVote v : m.getVotes()) {
                card.add(Cards.prose(LanguageModLoader.format(v.isYes() ? "motion_vote_yes" : "motion_vote_no",
                        v.getName(), LanguageModLoader.getValue(CommitteeBodies.roleKey(
                                CommitteeBodies.kindOf(currentGame, club), v.getRole())),
                        LanguageModLoader.getValue(v.getReason())), "text.secondary")).colspan(2).left()
                        .padLeft(UiTheme.space("lg")).row();
            }
        }
        return card;
    }

    /** GRD-03a: who owns the ground: the landlord, the rent and its renewal, and the secretary's choices with a why on each. */
    VisTable leaseCard(SaveGame currentGame, Club club) {
        java.time.LocalDateTime now = currentGame.getGameDate();
        com.rndmodgames.futtoboru.data.GroundLease lease = GroundLeases.ensure(club, now);
        if (lease == null) {
            return null;
        }
        float indent = UiTheme.space("lg");
        float wide = UiTheme.size("text.wrap.narrow");
        VisTable card = Cards.card();
        Cards.sectionKey(card, "ground_lease_heading", 2);
        String who = GroundLeases.landlordText(lease);
        if (GroundLeases.owned(club)) {
            card.add(Cards.prose(LanguageModLoader.getValue("ground_lease_owned"), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        } else {
            card.add(Cards.prose(LanguageModLoader.format("ground_lease_terms", who, Money.format(GroundLeases.rent(club)),
                    lease.getRenewalOn() != null ? GameFormat.mediumDate(lease.getRenewalOn().toLocalDate()) : "-",
                    GameFormat.integer(lease.getNoticeDays())), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            if (com.rndmodgames.futtoboru.data.GroundLease.PUBLICAN.equals(lease.getLandlordKind())) {
                card.add(Cards.prose(LanguageModLoader.getValue("ground_lease_publican"), "text.secondary")).colspan(2)
                        .left().width(wide).minWidth(WrapLabel.narrowest()).row();
            }
        }
        if (lease.getLastOutcome() != null && lease.getLastOn() != null) {
            card.add(Cards.prose(LanguageModLoader.format("ground_lease_last", GameFormat.mediumDate(lease.getLastOn().toLocalDate()),
                    LanguageModLoader.getValue(lease.getLastOutcome()), Money.format(lease.getLastRent())), "text.secondary"))
                    .colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        if (lease.patronOwing()) {
            card.add(Cards.prose(LanguageModLoader.format("ground_patron_owed_line", lease.getPatronName(),
                    Money.format(lease.getPatronOwed()), GameFormat.integer((int) Math.round(GroundLeases.PATRON_GATE_SHARE * 100)),
                    LanguageModLoader.getValue(tieKey(lease.getPatronTie()))), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        if (lease.getSearchOn() != null) {
            card.add(Cards.prose(LanguageModLoader.format("ground_search_open_line",
                    GameFormat.mediumDate(lease.getSearchOn().plusDays(GroundLeases.SEARCH_DAYS).toLocalDate())), "text.primary"))
                    .colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        if (GroundMoves.underWay(club)) {
            card.add(Cards.prose(GroundMoves.underWayLine(club), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        String crowdLine = GroundMoves.crowdLine(club, now);
        if (crowdLine != null) {
            card.add(Cards.prose(crowdLine, "text.secondary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            VisTable welcome = new VisTable();
            welcome.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                    LanguageModLoader.getValue("ground_move_welcome"), GroundMoves.welcome(club, now), null, false)).left();
            card.add(welcome).colspan(2).left().padLeft(indent).row();
        }
        if (GroundLeases.owned(club)) {
            return card;
        }
        // the notice, if one is out: what is asked, why, and how the landlord leans
        boolean notice = lease.getPendingRent() != null;
        if (notice) {
            card.add(Cards.prose(LanguageModLoader.format("ground_rent_ask", Money.format(lease.getPendingRent()),
                    Money.format(GroundLeases.rent(club)), LanguageModLoader.getValue(lease.getPendingWhy()),
                    GameFormat.mediumDate(lease.getAnswerBy().toLocalDate())), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            double lean = GroundLeases.leaning(club, lease);
            VisTable leanRow = new VisTable();
            leanRow.add(new WrapLabel(LanguageModLoader.getValue("ground_rent_lean_label"))).left().padRight(UiTheme.space("xs"));
            leanRow.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                    LanguageModLoader.getValue(GroundLeases.leaningKey(lean)), GroundLeases.leaningStars(lean), null, false)).left();
            card.add(leanRow).colspan(2).left().padLeft(indent).row();
        }
        leaseRow(card, "ground_rent_pay", notice ? null : "ground_rent_no_notice", wide, indent,
                () -> GroundLeases.pay(club, currentGame.getGameDate()), null);
        leaseRow(card, "ground_rent_negotiate", notice ? null : "ground_rent_no_notice", wide, indent,
                () -> GroundLeases.negotiate(club, currentGame.getGameDate()), null);
        java.math.BigDecimal price = GroundLeases.freeholdPrice(club);
        String buyWhy = GroundLeases.buyWhyNot(club);
        leaseRow(card, "ground_buy", buyWhy, wide, indent, () -> GroundLeases.buy(club, currentGame.getGameDate()),
                price.signum() > 0 ? () -> {
                    com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.spend(getStage(), club,
                            price.multiply(java.math.BigDecimal.valueOf(240)).intValue(),
                            () -> {
                                GroundLeases.buy(club, currentGame.getGameDate());
                                updateDynamicComponents();
                            });
                } : null, LanguageModLoader.format("ground_buy_price", Money.format(price),
                        GameFormat.integer(GroundLeases.FREEHOLD_YEARS)));
        java.math.BigDecimal lend = GroundLeases.patronLoan(club);
        String patronWhy = GroundLeases.patronWhyNot(club);
        for (String tie : new String[] { GroundLeases.TIE_SEAT, GroundLeases.TIE_SAY }) {
            leaseRow(card, GroundLeases.TIE_SEAT.equals(tie) ? "ground_buy_patron_seat" : "ground_buy_patron_say", patronWhy, wide, indent,
                    () -> GroundLeases.buyWithPatron(club, tie, currentGame.getGameDate()), null,
                    lend != null ? LanguageModLoader.format("ground_patron_offer", Money.format(lend),
                            LanguageModLoader.getValue(tieKey(tie))) : null);
        }
        leaseRow(card, "ground_seek", GroundLeases.seekWhyNot(club, now), wide, indent,
                () -> GroundLeases.seek(club, currentGame.getGameDate()), null,
                LanguageModLoader.format("ground_seek_line", Money.format(Shortlists.pounds(GroundLeases.SEARCH_PENCE)),
                        GameFormat.integer(GroundLeases.SEARCH_DAYS), GameFormat.integer(
                                (int) Math.round(GroundLeases.searchChance(club) * 100))));
        // GRD-03b: a ground found may be leased, or a new one built
        if (lease.isSearchFound() && !GroundMoves.underWay(club)) {
            card.add(Cards.prose(LanguageModLoader.getValue("ground_move_found"), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        for (String path : new String[] { com.rndmodgames.futtoboru.data.GroundMove.LEASE,
                com.rndmodgames.futtoboru.data.GroundMove.BUILD }) {
            leaseRow(card, "ground_move_" + path, GroundMoves.whyNot(club, path, now), wide, indent, null,
                    () -> {
                        com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm.spend(getStage(), club,
                                GroundMoves.costPence(club, path), () -> {
                                    GroundMoves.start(club, path, currentGame.getGameDate());
                                    updateDynamicComponents();
                                });
                    }, GroundMoves.offerLine(club, path));
        }
        return card;
    }

    /** GRD-03b: the limited company: what the members think of it (words + stars), the shares, the directors. */
    VisTable companyCard(SaveGame currentGame, Club club) {
        java.time.LocalDateTime now = currentGame.getGameDate();
        float indent = UiTheme.space("lg");
        float wide = UiTheme.size("text.wrap.narrow");
        VisTable card = Cards.card();
        Cards.sectionKey(card, "company_heading", 2);
        com.rndmodgames.futtoboru.data.LimitedCompany co = LimitedCompanies.of(club);
        if (co != null) {
            card.add(Cards.prose(LanguageModLoader.format("company_is", GameFormat.mediumDate(co.getIncorporatedOn().toLocalDate())),
                    "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            card.add(Cards.prose(LimitedCompanies.line(co), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            card.add(Cards.prose(LanguageModLoader.getValue("company_liability"), "text.secondary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            if (co.getLastElection() != null) {
                card.add(Cards.prose(LanguageModLoader.format("company_last_election", GameFormat.integer(co.getLastElectionYear()),
                        LanguageModLoader.format(co.getLastElection(), "")), "text.secondary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
            }
            return card;
        }
        card.add(Cards.prose(LanguageModLoader.getValue("company_members_club"), "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        double support = LimitedCompanies.support(club, now);
        VisTable row = new VisTable();
        row.add(new WrapLabel(LanguageModLoader.getValue("company_support_label"))).left().padRight(UiTheme.space("xs"));
        row.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.getValue(LimitedCompanies.supportKey(support)), LimitedCompanies.supportStars(support), null, false)).left();
        card.add(row).colspan(2).left().padLeft(indent).row();
        if (LimitedCompanies.standing(club)) { // GRD-03c: on the agenda until the meeting
            card.add(Cards.prose(LanguageModLoader.format("company_standing_line",
                    GameFormat.mediumDate(LimitedCompanies.motionMeeting(club).toLocalDate())), "text.primary"))
                    .colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).padLeft(indent).row();
            leaseRow(card, "company_withdraw", null, wide, indent, () -> LimitedCompanies.withdraw(club),
                    LanguageModLoader.getValue("company_withdraw_info"));
        } else {
            java.time.LocalDateTime meeting = LimitedCompanies.meetingDate(currentGame, club);
            leaseRow(card, "company_propose", LimitedCompanies.tableWhyNot(club, now, meeting), wide, indent,
                    () -> LimitedCompanies.table(club, currentGame.getGameDate(), LimitedCompanies.meetingDate(currentGame, club)),
                    LanguageModLoader.format("company_offer", GameFormat.integer(LimitedCompanies.SHARES_ISSUED),
                            Money.format(Shortlists.pounds(LimitedCompanies.SHARE_PENCE)),
                            GameFormat.integer(LimitedCompanies.expectedShares(club, now))));
        }
        com.rndmodgames.futtoboru.data.LimitedCompany tried = club.getCommittee().getCompany();
        if (tried != null && tried.getRefusedOn() != null) {
            card.add(Cards.prose(LanguageModLoader.format("company_refused", GameFormat.mediumDate(tried.getRefusedOn().toLocalDate())),
                    "text.secondary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }

    private static String tieKey(String tie) {
        return GroundLeases.TIE_SEAT.equals(tie) ? "ground_tie_seat" : "ground_tie_say";
    }

    /** One lease choice: a button (off with its why), and a line under it. */
    private void leaseRow(VisTable card, String labelKey, String whyNot, float wide, float indent, Runnable act,
            Runnable confirmed, String info) {
        VisTextButton b = new VisTextButton(LanguageModLoader.getValue(labelKey));
        b.setDisabled(whyNot != null);
        b.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (b.isDisabled()) {
                    return;
                }
                if (confirmed != null) {
                    confirmed.run();
                    return;
                }
                act.run();
                updateDynamicComponents();
            }
        });
        com.rndmodgames.futtoboru.ui.UiTooltips.tipText(b, whyNot != null ? LanguageModLoader.getValue(whyNot) : LanguageModLoader.getValue("tip_ux_committee_lease"));
        card.add(b).colspan(2).left().row();
        String line = whyNot != null ? LanguageModLoader.getValue(whyNot) : info;
        if (line != null) {
            card.add(Cards.prose(line, whyNot != null ? "text.secondary" : "text.primary")).colspan(2).left().width(wide).minWidth(WrapLabel.narrowest())
                    .padLeft(indent).padBottom(UiTheme.space("sm")).row();
        }
    }

    private void leaseRow(VisTable card, String labelKey, String whyNot, float wide, float indent, Runnable act,
            String info) {
        leaseRow(card, labelKey, whyNot, wide, indent, act, null, info);
    }


    /**
     * MEANS-01: "Wages: 21 pounds a week of means, 19 paid." and, once granted, the share the committee added this
     * season; null for a club whose wages have no limit.
     */
    static String meansLine(SaveGame game, Club club, java.time.LocalDateTime now) {
        if (game == null || club == null || now == null) {
            return null;
        }
        // FIX-REV3-MONEY (REV3-01): the season the chairman's letter and Finances read (the one being prepared)
        int season = com.rndmodgames.futtoboru.engine.finances.WageBudget.budgetSeason(club, now.toLocalDate());
        java.math.BigDecimal means = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.engagingMeans(game, club,
                season, now.toLocalDate());
        if (means == null) {
            return null;
        }
        // ECO-11: the means and the bill are in the club's own money
        String line = LanguageModLoader.format("means_wages_line",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, means),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club,
                        com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false)));
        com.rndmodgames.futtoboru.engine.contracts.StartingTerms.MeansBasis basis = // FIX-REV3-MONEY (REV3-01)
                com.rndmodgames.futtoboru.engine.contracts.StartingTerms.meansBasis(game, club, season, now.toLocalDate());
        if (basis != null) {
            line = line + " " + LanguageModLoader.getValue(basis.key());
        }
        com.rndmodgames.futtoboru.engine.finances.WageBudget pair = // FIX-REV88-09b: the same pair, in words and stars
                com.rndmodgames.futtoboru.engine.finances.WageBudget.of(game, club);
        if (pair != null && pair.over()) {
            line = line + " " + pair.keepingLine(club);
        }
        int pct = com.rndmodgames.futtoboru.engine.contracts.WageRelief.grantPercent(club, season);
        return pct <= 0 ? line : line + " " + LanguageModLoader.format("means_grant_line", GameFormat.integer(pct));
    }

    /** One motion: what it asks (and costs), the button, then how the committee leans or why it cannot be put. */
    private void motionRow(VisTable card, SaveGame currentGame, Club club, String kind, java.time.LocalDateTime now) {
        boolean ground = GroundWorks.isKind(kind);
        String why = Motions.whyNot(currentGame, club, kind, now);
        int pence = Motions.costOf(currentGame, club, kind, now);
        String what = LanguageModLoader.getValue(Motions.kindKey(kind));
        if (pence > 0) {
            what = what + " (" + Money.format(Shortlists.pounds(pence)) + ")";
        }
        // TEST-01 sweep: motion and button on one line, the leaning under it (three columns ran past 1280)
        card.add(Cards.prose(what, "text.primary")).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest());
        String leaning = why != null ? LanguageModLoader.getValue(why)
                : LanguageModLoader.getValue(Motions.forecast(currentGame, club, kind, now));
        VisTextButton put = new VisTextButton(ground ? LanguageModLoader.getValue("ground_work_put")
                : LanguageModLoader.getValue("motion_put"));
        put.setDisabled(why != null);
        put.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (put.isDisabled()) {
                    return;
                }
                SpendConfirm.motion(put.getStage(), kind, pence, () -> {
                    Motions.put(currentGame, club, kind, currentGame.getGameDate(), game.random());
                    updateDynamicComponents();
                });
            }
        });
        com.rndmodgames.futtoboru.ui.UiTooltips.tipText(put, why != null ? LanguageModLoader.getValue(why) : LanguageModLoader.getValue(ground ? "tip_ux_committee_work_put" : "tip_ux_committee_motion_put"));
        card.add(put).left().top();
        card.row();
        if (ground) {
            GroundWorks.Work w = GroundWorks.of(kind);
            if (w.places() > 0) { // GRD-02: turnstiles add no room
                card.add(Cards.prose(LanguageModLoader.format("ground_work_effect", GameFormat.integer(w.places()),
                        GameFormat.integer(w.weeks()), LanguageModLoader.getValue(GroundWorks.wordAfter(club, kind))),
                        "text.secondary")).colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest())
                        .padLeft(UiTheme.space("lg")).row();
            }
            if (GroundWorks.STAND.equals(kind) || GroundWorks.FENCING.equals(kind) || GroundWorks.PRESS.equals(kind)
                    || GroundWorks.TURNSTILES.equals(kind) || GroundWorks.DRAINAGE.equals(kind)
                    || GroundWorks.FLOODLIGHTS.equals(kind)) {
                card.add(Cards.prose(LanguageModLoader.getValue(GroundWorks.effectKey(kind)), "text.secondary"))
                        .colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("lg")).row();
            }
            if (GroundWorks.FLOODLIGHTS.equals(kind)) { // ECO-14: what lights are worth to this ground, word and stars
                floodlitRow(card, club);
            }
            int lend = why == null ? GroundWorks.loanFor(club, kind) : 0;
            if (lend > 0) {
                card.add(Cards.prose(LanguageModLoader.format("ground_loan_offer", Money.format(Shortlists.pounds(lend)),
                        GameFormat.integer((int) Math.round(GroundWorks.LOAN_GATE_SHARE * 100))), "text.primary"))
                        .colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("lg")).row();
            }
        }
        card.add(Cards.prose(leaning, why != null ? "text.secondary" : "text.primary")).colspan(2).left()
                .width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("lg")).padBottom(UiTheme.space("sm"))
                .row();
    }

    /**
     * ECO-14: the lights' worth to this ground (its capacity) as a word and stars, and once they are up what the
     * floodlit nights have brought this season.
     */
    private void floodlitRow(VisTable card, Club club) {
        Integer cap = club.getStadium() != null ? club.getStadium().getCapacity() : null;
        VisTable verdict = com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.verdict(
                LanguageModLoader.format("floodlit_value_line",
                        LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.grounds.Floodlights.valueKey(club))),
                cap == null ? com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.NONE
                        : com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(cap,
                                com.rndmodgames.futtoboru.engine.grounds.Floodlights.VALUE_CUTS),
                cap == null ? null : GameFormat.integer(cap), false);
        card.add(verdict).colspan(2).left().padLeft(UiTheme.space("lg")).row();
        if (com.rndmodgames.futtoboru.engine.grounds.Floodlights.lit(club)) {
            java.math.BigDecimal nights = com.rndmodgames.futtoboru.engine.grounds.Floodlights.nightsSince(club,
                    game.getCurrentGame() != null && game.getCurrentGame().getGameDate() != null
                            ? game.getCurrentGame().getGameDate().minusYears(1) : null);
            card.add(Cards.prose(LanguageModLoader.format("floodlit_nights_line", Money.format(
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(club, nights))), "text.secondary"))
                    .colspan(2).left().width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("lg")).row();
        }
    }

    /** WHY-01b: the mood and its last causes, the place against the target, how far the next warning is. */
    static List<String> whyLines(SaveGame game, Club club, ClubCommittee c) {
        List<String> lines = new ArrayList<>();
        String mood = LanguageModLoader.getValue(
                CommitteeBodies.confidenceKey(CommitteeBodies.kindOf(game, club), c.getConfidence()));
        java.util.Set<String> causes = new java.util.LinkedHashSet<>(); // REV88-11: one line per cause
        for (CommitteeMover m : CommitteeReadout.lately(c)) {
            if (m.isRetainedList()) {
                continue; // named on its own line below
            }
            causes.add(LanguageModLoader.format(CommitteeReadout.moverKey(m), m.args(matchText(game, club, m))));
        }
        lines.add(causes.isEmpty() ? LanguageModLoader.format("committee_why_nothing", mood)
                : LanguageModLoader.format("committee_why_lately", mood, String.join(", ", causes)));
        // RET-02g: a retained-list decision it disliked, named for a season
        CommitteeMover regret = CommitteeReadout.retainedRegret(c, game.getGameDate());
        if (regret != null) {
            lines.add(LanguageModLoader.format("committee_why_retained",
                    LanguageModLoader.format(CommitteeReadout.moverKey(regret), regret.args(""))));
        }
        HomeDashboard.LeaguePosition place = HomeDashboard.leaguePosition(game, club);
        if (place != null && c.getTargetPosition() != null && place.played() == 0) {
            lines.add(LanguageModLoader.getValue("league_season_not_started")); // QOL2-U3
        } else if (place != null && c.getTargetPosition() != null && c.getTargetPosition() >= place.clubs()) {
            lines.add(LanguageModLoader.format("committee_why_place_any", GameFormat.integer(place.position()),
                    GameFormat.integer(place.clubs()))); // QOL2-U3: a target that cannot fail is no target
        } else if (place != null && c.getTargetPosition() != null) {
            lines.add(LanguageModLoader.format("committee_why_place", GameFormat.integer(place.position()),
                    GameFormat.integer(place.clubs()), GameFormat.integer(c.getTargetPosition())));
        }
        boolean mine = com.rndmodgames.futtoboru.engine.committee.CommitteeManager.ours(game, club);
        Integer weeks = mine ? CommitteeReadout.weeksToNext(c,
                com.rndmodgames.futtoboru.engine.committee.CommitteeManager.dismissBelow(game))
                : CommitteeReadout.weeksToNext(c);
        String step = LanguageModLoader.getValue(CommitteeReadout.nextStepKey(c.getWarnings()));
        lines.add(weeks == null ? LanguageModLoader.getValue("committee_why_safe")
                : weeks == 0 ? LanguageModLoader.format("committee_why_now", step)
                        : LanguageModLoader.format("committee_why_soon", step, GameFormat.integer(weeks)));
        if (GameOptions.showFigures()) {
            lines.add(LanguageModLoader.format("committee_why_figure", GameFormat.integer(c.getConfidence()),
                    GameFormat.decimal(CommitteeReadout.weeklyRate(c.getMovers()), 1)));
        }
        if (mine) { // DIFF-02: when the level changes how long the committee bears poor standing, the page says so
            String why = com.rndmodgames.futtoboru.system.newgame.DifficultyDial.why(game,
                    com.rndmodgames.futtoboru.system.newgame.DifficultyDial.PATIENCE);
            if (!why.isEmpty()) {
                lines.add(why);
            }
        }
        return lines;
    }

    /** "0-4 at Bolton Wanderers" for a result (the club's score first), "" otherwise */
    private static String matchText(SaveGame game, Club club, CommitteeMover mover) {
        if (mover.getMatchId() == null) {
            return "";
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && mover.getMatchId().equals(m.getId()) && m.getHomeGoals() != null
                    && m.getAwayGoals() != null) {
                boolean home = club.getId().equals(m.getHomeClubId());
                Club opponent = game.getClubById(home ? m.getAwayClubId() : m.getHomeClubId());
                String name = opponent != null ? opponent.getName() : "";
                return LanguageModLoader.format(home ? "committee_why_against" : "committee_why_at",
                        GameFormat.integer(home ? m.getHomeGoals() : m.getAwayGoals()),
                        GameFormat.integer(home ? m.getAwayGoals() : m.getHomeGoals()), name);
            }
        }
        return LanguageModLoader.getValue("committee_why_a_match");
    }

    /** a fact row whose value is a chip in a state colour */
    private static void chipRow(VisTable table, String label, String value, String colourToken) {
        VisLabel k = new WrapLabel(label);
        k.setColor(UiTheme.color("text.secondary"));
        table.add(k).left().minWidth(UiTheme.size("col.label")).padRight(UiTheme.space("sm"));
        table.add(new StatusChip(value, colourToken)).left().expandX();
        table.row();
    }

    private static String confidenceColour(int confidence) {
        return confidence >= 65 ? "state.positive" : confidence >= 35 ? "text.secondary"
                : confidence >= 20 ? "state.warning" : "state.negative";
    }

    /** QOL2-U3: the club's live balance (zero for none) */
    public static java.math.BigDecimal balanceOf(Club club) {
        return club == null || club.getClubBalance() == null ? java.math.BigDecimal.ZERO : club.getClubBalance();
    }

    private static Person personById(SaveGame game, Long id) {
        for (Person p : game.getAllPersons()) {
            if (p != null && id.equals(p.getId())) {
                return p;
            }
        }
        return null;
    }
}
