package com.rndmodgames.futtoboru.tables.recruitment;

import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisSelectBox;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.recruitment.Advert;
import com.rndmodgames.futtoboru.data.recruitment.Candidate;
import com.rndmodgames.futtoboru.data.recruitment.Newspaper;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.data.recruitment.ShortlistEntry;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateListData;
import com.rndmodgames.futtoboru.engine.recruitment.CandidatePools;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Observers;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.engine.recruitment.WatchTrips;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiDialogs;
import com.rndmodgames.futtoboru.engine.recruitment.BidTalks;
import com.rndmodgames.futtoboru.tables.widgets.PlayerLink;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.futtoboru.ui.UiTooltips;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * R-05: the club's shortlist (from the Candidates screen): each man, how he reached the club and who suggested him,
 * the club's view (a click opens his card), Remove. Below, the adverts: a paper (by region, its cost), the line
 * wanted, the period wording, Place; and the club's adverts with their replies so far. R-07: Offer opens the terms form
 * ({@link SigningForm}) for a man; each man's last offer shows its status; then the approaches to the club's men and
 * the registrations still pending.
 */
public class ShortlistScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club currentClub;
    /** the man whose card is open (by player id), or null */
    private Long selected;
    /** PT-C04b: the man shown beside ours, or null */
    private Long comparing;
    private String paperId;
    private String wanted = Advert.ANY;
    /** R-07: the terms being drafted (null = no form open) and the last send's result */
    private Long signing;
    /** PT-C04s: the list's sort and filter; opens in the order the men were listed */
    private final ListControls<CandidateListData.Column> controls = ListControls.forCandidates(null);

    public ShortlistScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.currentClub = club;
    }

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        if (currentClub == null || save == null) {
            this.add(new WrapLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        LocalDateTime today = save.getGameDate() != null ? save.getGameDate() : LocalDateTime.now();
        List<ShortlistEntry> list = Shortlists.listed(save, currentClub);

        VisLabel title = new WrapLabel(LanguageModLoader.format("shortlist_title", currentClub.getName()));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        VisLabel hint = new WrapLabel(text("shortlist_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        // UXP-24: the action, the notes and the controls are three cards that sit side by side where the window is wide
        com.rndmodgames.futtoboru.ui.CardFlow head = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"))
                .columnCap(720f);
        VisTable notes = com.rndmodgames.futtoboru.tables.club.Cards.card();
        notes.add(hint).left().growX().minWidth(WrapLabel.narrowest()).row();
        // REC-READ: the order of the steps, once, above the list
        VisLabel steps = new WrapLabel(text("rec_read_steps_order"));
        steps.setWrap(true);
        steps.setName("rec-read-steps");
        steps.setColor(UiTheme.color("text.secondary"));
        VisTable stepsCard = com.rndmodgames.futtoboru.tables.club.Cards.card();
        stepsCard.add(steps).left().growX().minWidth(WrapLabel.narrowest()).row();

        // UXP-24: the one thing to do first, with why
        head.with(ShortlistActions.card(ShortlistActions.pick(save, currentClub, list, today),
                () -> {
                    if (menuManager != null) {
                        menuManager.setActiveMainScreen(GameScreenId.CANDIDATES);
                    }
                }, man -> {
                    selected = man.getId();
                    updateDynamicComponents();
                }, man -> {
                    signing = man.getId();
                    updateDynamicComponents();
                }));
        head.with(notes);
        head.with(stepsCard);

        VisTable top = new VisTable(true);
        VisTextButton back = new VisTextButton(text("shortlist_back"));
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(back, "tip_ux_shortlist_back");
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (menuManager != null) {
                    menuManager.setActiveMainScreen(GameScreenId.CANDIDATES);
                }
            }
        });
        top.add(back).left();
        VisLabel count = new WrapLabel(GameFormat.plural("shortlist_count", list.size()));
        count.setColor(UiTheme.color("text.secondary"));
        top.add(count).left();
        top.add(PerceptionCard.toggle(game.getSession(), this::updateDynamicComponents)).left()
                .padLeft(UiTheme.space("lg"));
        this.add(head).growX().left().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();
        this.add(top).left().row();
        this.add(controls.filterBar(this::updateDynamicComponents, today.toLocalDate(), // POS-c
                com.rndmodgames.futtoboru.engine.country.CountryContext.of(currentClub))).left().row();

        VisTable content = new VisTable(true);
        for (ShortlistEntry e : list) {
            Player p = Shortlists.manOrClub(save, e.getPlayer());
            if (p != null && p.getPerson() != null && e.getPlayer().equals(selected)) {
                VisTable report = PerceptionCard.card(game.getSession(), CandidateSourcesText.name(p.getPerson()), p,
                        Perception.report(save, p, game.random()), this::updateDynamicComponents);
                report.setName(REPORT_NAME);
                content.add(report).left().padBottom(UiTheme.space("lg")).row();
            }
        }
        for (ShortlistEntry e : list) {
            Player p = Shortlists.manOrClub(save, e.getPlayer());
            if (p != null && e.getPlayer().equals(comparing)) {
                VisTable cmp = CompareCard.card(game, save, currentClub, p, () -> {
                    comparing = null;
                    updateDynamicComponents();
                });
                if (cmp != null) {
                    content.add(cmp).left().padBottom(UiTheme.space("lg")).row();
                }
            }
        }
        if (signing != null) { // SIGN-UX-01: the Signing view for the man whose Offer was pressed (every route)
            Player man = Shortlists.manOrClub(save, signing);
            VisTable view = man != null ? SigningView.view(save, currentClub, man, today, game.random(),
                    this::updateDynamicComponents, menuManager) : null;
            if (view == null) {
                signing = null;
            } else {
                view.setName(SIGNING_NAME);
                content.add(view).left().padBottom(UiTheme.space("lg")).row();
            }
        }
        content.add(com.rndmodgames.futtoboru.ui.UiFit.fit(rows(save, list, today))).left().top().row();
        // UXP-24: the approaches and the adverts are cards that sit side by side where the window is wide
        com.rndmodgames.futtoboru.ui.CardFlow flow = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"))
                .columnCap(780f);
        VisTable approaches = com.rndmodgames.futtoboru.tables.club.Cards.card();
        approaches.add(SigningForm.approaches(save, currentClub, today, this::updateDynamicComponents)).left().top();
        flow.with(approaches);
        VisTable adverts = com.rndmodgames.futtoboru.tables.club.Cards.card();
        adverts.add(adverts(save, today)).left().top();
        flow.with(adverts);
        content.add(flow).growX().left().top().padTop(UiTheme.space("lg")).row();
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        this.add(scroll).grow().row();
        this.align(Align.top);
    }

    /** the actor names of the open report and signing view (the headless tests find them) */
    public static final String REPORT_NAME = "sl-report-card";
    public static final String SIGNING_NAME = "sl-signing-view";

    /** ROLL-FLOW: the heading index of the source column, and how many headings stack in it (source, suggested, since) */
    static final int SOURCE_COL = 4;
    static final int SOURCE_STACK = 3;

    private VisTable rows(SaveGame save, List<ShortlistEntry> list, LocalDateTime today) {
        VisTable rows = new VisTable(true);
        String[] headers = { "candidates_col_name", "candidates_col_age", "candidates_col_position",
                "candidates_col_plays_for", "shortlist_col_source", "shortlist_col_suggested", "shortlist_col_since",
                "candidates_col_view", "signing_col_offer", "shortlist_col_action" };
        CandidateListData.Column[] sorts = { CandidateListData.Column.NAME, CandidateListData.Column.AGE,
                CandidateListData.Column.POSITION, CandidateListData.Column.CLUB, null, CandidateListData.Column.TIP,
                CandidateListData.Column.SINCE, CandidateListData.Column.TRAINER, null, null };
        // ROLL-FLOW: the source, who suggested him and since when share one column, stacked (ten columns side by side
        // ran a long shortlist ~80 px past both edges of the 1280-wide game screen); each heading still sorts
        VisTable sourceHead = null;
        for (int h = 0; h < headers.length; h++) {
            // U-20: the in-game dress styles the header row (small, dim) and right-aligns the age over its numbers
            // PT-C04s: a click on a heading sorts by it, a second click reverses
            Actor heading = controls.heading(headers[h], sorts[h], this::updateDynamicComponents);
            if (h >= SOURCE_COL && h < SOURCE_COL + SOURCE_STACK) {
                if (sourceHead == null) {
                    sourceHead = new VisTable();
                    rows.add(sourceHead).left().top();
                }
                sourceHead.add(heading).left().row();
                continue;
            }
            rows.add(heading).left();
        }
        rows.row();
        int columns = headers.length - SOURCE_STACK + 1;
        if (list.isEmpty()) {
            rows.add(new WrapLabel(text("shortlist_empty"))).colspan(columns).left();
            return rows;
        }
        List<ShortlistEntry> shown = sorted(save, list, today);
        if (shown.isEmpty()) {
            rows.add(new WrapLabel(text("candidates_filter_none"))).colspan(columns).left();
            return rows;
        }
        for (ShortlistEntry e : shown) {
            Player p = Shortlists.manOrClub(save, e.getPlayer());
            Person person = p != null ? p.getPerson() : null;
            if (person == null) {
                continue;
            }
            Candidate c = Perception.candidateOf(save, p);
            // QOL-PLAYERLINK: the name opens his detail page; a small "Report" button opens the inline report
            VisLabel name = PlayerLink.to(menuManager, p, CandidateSourcesText.name(person));
            if (e.getPlayer().equals(selected)) {
                name.setColor(UiTheme.color("accent"));
            }
            VisTextButton report = new VisTextButton(text("candidates_report"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(report, "tip_ux_candidates_report");
            report.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    selected = e.getPlayer().equals(selected) ? null : e.getPlayer();
                    updateDynamicComponents();
                }
            });
            VisTable nameLine = new VisTable();
            nameLine.add(name).left().padRight(UiTheme.space("sm"));
            nameLine.add(report).left();
            // REC-READ: why he is listed and the next step, on a dim line under his name
            VisTable nameCell = new VisTable();
            nameCell.add(nameLine).left().row();
            RecruitmentSteps.Next next = RecruitmentSteps.next(RecruitmentSteps.state(save, currentClub, p, true, today));
            VisLabel step = new WrapLabel(RecruitmentSteps.line(RecruitmentSteps.whyListedKey(e.getSource()), next));
            step.setWrap(true);
            step.setName("rec-read-step");
            step.setColor(UiTheme.color("text.secondary"));
            nameCell.add(step).left().width(UiTheme.size("col.label"));
            rows.add(nameCell).left().top().minWidth(UiTheme.size("col.label"));
            rows.add(new WrapLabel(person.getBirthDate() != null ? String.valueOf(CandidatePools.age(person, today))
                    : "-")).left();
            rows.add(new WrapLabel(com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p)))
                    .left();
            String playsFor = c != null && c.getPlaysFor() != null ? c.getPlaysFor() : text("candidates_no_club");
            // ROLL-FLOW: the free-text columns wrap in a narrow column; the source, who suggested him and since
            // when are stacked in one (see the headings)
            Club playsForClub = person.getCurrentClubId() == null ? null : save.getClubById(person.getCurrentClubId());
            rows.add(playsForClub != null && playsFor.equals(playsForClub.getName()) // UXP-24: his club is a link
                    ? com.rndmodgames.futtoboru.tables.widgets.EntityLink.toClub(menuManager, playsForClub, playsFor)
                    : WrapLabel.wrapped(playsFor)).left().width(UiTheme.size("col.number"));
            VisTable source = new VisTable();
            source.add(WrapLabel.wrapped(CandidateSourcesText.source(e))).left().width(UiTheme.size("col.long")).row();
            VisLabel by = WrapLabel.wrapped(CandidateSourcesText.suggestedBy(e));
            by.setColor(UiTheme.color("text.secondary"));
            source.add(by).left().width(UiTheme.size("col.long")).row();
            source.add(new WrapLabel(e.getSince() != null ? GameFormat.mediumDate(e.getSince().toLocalDate()) : "-"))
                    .left();
            rows.add(source).left().top();
            // STARS-02 (D46): the club view per area in words and stars (as sure as the club is), the figures behind
            // the numbers toggle
            java.util.Map<Perception.Attr, Perception.Range> consensus = Perception.report(save, p, game.random())
                    .consensus();
            if (game.getSession().isPerceptionNumbers()) {
                VisLabel view = new WrapLabel(PerceptionCard.summary(consensus, p, true));
                view.setColor(UiTheme.color("text.secondary"));
                view.setWrap(true); // U-20: wrapped, so the offer and the buttons stay on screen
                rows.add(view).left().width(UiTheme.size("col.wide"));
            } else {
                VisTable view = PerceptionCard.areas(consensus, p.getPosition() == Position.GOALKEEPER, false);
                UiTooltips.tipText(view, PerceptionCard.summary(consensus, p, false));
                rows.add(view).left();
            }
            Offer last = Signings.lastOffer(save, currentClub.getId(), e.getPlayer());
            VisTable offerCell = new VisTable(true);
            if (last != null) {
                VisLabel st = new WrapLabel(Signings.status(last));
                st.setColor(UiTheme.color("text.secondary"));
                // HL-B3a: the status sat in one line beside Withdraw and ran the row 150 px past a 1280x720 window:
                // it wraps in a narrow column and the buttons go under it
                st.setWrap(true);
                offerCell.add(st).left().width(UiTheme.size("col.long")).row();
            }
            String pending = BidTalks.pendingLine(save, currentClub, p); // SIGN-FIX-03
            if (pending != null) {
                VisLabel pl = new WrapLabel(pending);
                pl.setWrap(true);
                pl.setName("pending-answer");
                pl.setColor(UiTheme.color("accent"));
                offerCell.add(pl).left().width(UiTheme.size("col.long")).row();
            }
            if (last == null || !last.isOpen()) {
                VisTextButton offer = new VisTextButton(text("signing_offer"));
                // WHYNOT (2026-12-03 playtest): when the offer would fail, the plain reason beside the button
                String whyOffer = Signings.whyNot(save, currentClub, p, today.toLocalDate());
                if (whyOffer != null) {
                    UiTooltips.tipText(offer, text(whyOffer));
                }
                offer.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        signing = p.getId();
                        updateDynamicComponents();
                    }
                });
                // SIGN-UX-01: Offer opens the Signing view for every route; it shows the gates and why Begin is greyed
                boolean bidRoute = Signings.bidRoute(whyOffer);
                offerCell.add(offer).left();
                if (!bidRoute && whyOffer != null) {
                    offerCell.row();
                    VisLabel whyLabel = new WrapLabel(text(whyOffer));
                    whyLabel.setWrap(true);
                    whyLabel.setName("whynot-offer");
                    whyLabel.setColor(UiTheme.color("state.negative"));
                    offerCell.add(whyLabel).left().width(UiTheme.size("col.long"));
                }
            }
            if (last != null && last.isOpen()) {
                VisTextButton withdraw = new VisTextButton(text("offer_withdraw"));
                com.rndmodgames.futtoboru.ui.UiTooltips.tip(withdraw, "tip_ux_offer_withdraw");
                withdraw.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        SpendConfirm.withdraw(withdraw.getStage(), CandidateSourcesText.name(p.getPerson()), () -> {
                            Signings.withdraw(save, currentClub, e.getPlayer());
                            updateDynamicComponents();
                        });
                    }
                });
                offerCell.add(withdraw).left();
            }
            rows.add(offerCell).left();
            VisTextButton remove = new VisTextButton(text("shortlist_remove"));
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(remove, "tip_ux_shortlist_remove");
            remove.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    Shortlists.remove(save, currentClub, e.getPlayer());
                    updateDynamicComponents();
                }
            });
            VisTable end = new VisTable(true);
            // HL-B3a: the four actions stacked (side by side they made the row 300 px wide, and 1101 px with an open offer)
            end.add(remove).left().row(); // ROLL-FLOW: stacked, one a row (side by side the row ran past the edge)
            end.add(CompareCard.button(() -> {
                comparing = e.getPlayer().equals(comparing) ? null : e.getPlayer();
                updateDynamicComponents();
            })).left().row();
            end.add(watchControl(p, today)).left().row();
            VisTable scoutControl = ScoutManControl.build(save, currentClub, p, game.random(),
                    this::updateDynamicComponents); // GP-03a
            if (scoutControl != null) {
                end.add(scoutControl).left().row();
            }
            end.add(TrialControl.build(game, save, currentClub, p, today, this::updateDynamicComponents)).left();
            rows.add(end).left();
            rows.row();
        }
        return rows;
    }

    /** SCT-01: "Send a man to watch him" (who goes, the fare), or where the man on his way is. Read-only until yes. */
    private VisTable watchControl(Player p, LocalDateTime today) {
        VisTable cell = new VisTable(true);
        com.rndmodgames.futtoboru.data.recruitment.WatchTrip trip = WatchTrips.pending(game.getSession().getGame(),
                currentClub.getId(), p.getId());
        if (trip != null) {
            VisLabel on = new WrapLabel(LanguageModLoader.format("watch_trip_on_way",
                    text(PerceptionCard.roleKey(trip.getRole())), trip.getName(),
                    GameFormat.mediumDate(trip.getDue().toLocalDate())));
            on.setColor(UiTheme.color("text.secondary"));
            cell.add(on).left();
            return cell;
        }
        SaveGame save = game.getSession().getGame();
        int fare = WatchTrips.farePence(save, currentClub, p);
        List<Observers.Observer> who = WatchTrips.watchers(save, currentClub, game.random());
        VisTextButton send = new VisTextButton(text("watch_trip_button"));
        String why = SpendConfirm.whyNot(currentClub, fare);
        send.setDisabled(why != null || who.isEmpty());
        // REC-READ: the reason on the greyed button
        if (why != null) {
            UiTooltips.tipText(send, why);
        } else if (who.isEmpty()) {
            UiTooltips.tip(send, "rec_read_why_no_watcher");
        } else {
            UiTooltips.tip(send, "watch_trip_button_tip"); // HELP-CTX-03
        }
        send.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if (send.isDisabled()) {
                    return;
                }
                String[] names = new String[who.size() + 1];
                Integer[] picks = new Integer[who.size() + 1];
                for (int i = 0; i < who.size(); i++) {
                    Observers.Observer o = who.get(i);
                    names[i] = LanguageModLoader.format("watch_trip_choice", text(PerceptionCard.roleKey(o.role())),
                            o.name(), Money.format(Shortlists.pounds(fare)));
                    picks[i] = i + 1;
                }
                names[who.size()] = text("cancel");
                picks[who.size()] = 0;
                UiDialogs.confirm(send.getStage(),
                        LanguageModLoader.format("watch_trip_choose_title",
                                CandidateSourcesText.name(p.getPerson())),
                        text("watch_trip_choose_text"), names, picks, 0, result -> {
                            if (result != null && result > 0 && result <= who.size()) {
                                Observers.Observer o = who.get(result - 1);
                                SpendConfirm.spend(send.getStage(), currentClub, fare, () -> {
                                    WatchTrips.send(save, currentClub, p, o.key(), today, game.random());
                                    updateDynamicComponents();
                                });
                            }
                        });
            }
        });
        cell.add(send).left();
        if (why != null) {
            VisLabel whyLabel = new WrapLabel(why);
            whyLabel.setColor(UiTheme.color("state.negative"));
            cell.add(whyLabel).left();
        }
        return cell;
    }

    /** PT-C04s: the listed men after the sort and filter; "the committee favours" is judged among the listed men. */
    private List<ShortlistEntry> sorted(SaveGame save, List<ShortlistEntry> list, LocalDateTime today) {
        List<Candidate> cands = new ArrayList<>();
        for (ShortlistEntry e : list) {
            Player p = Shortlists.manOrClub(save, e.getPlayer());
            Candidate c = p != null && p.getPerson() != null ? Perception.candidateOf(save, p) : null;
            if (c != null && c.getPlayer() != null && c.getPlayer().getPerson() != null) {
                cands.add(c);
            }
        }
        Map<Long, CandidatesScreenTable.Row> verdicts = new HashMap<>();
        if (!cands.isEmpty()) {
            for (CandidatesScreenTable.Row r : CandidatesScreenTable.verdicts(game, currentClub, save, cands, today)) {
                verdicts.put(r.c().getPlayer().getId(), r);
            }
        }
        List<CandidateListData.Item<ShortlistEntry>> items = new ArrayList<>();
        for (ShortlistEntry e : list) {
            Player p = Shortlists.manOrClub(save, e.getPlayer());
            Person person = p != null ? p.getPerson() : null;
            if (person == null) {
                continue;
            }
            CandidatesScreenTable.Row r = verdicts.get(p.getId());
            Candidate c = r != null ? r.c() : Perception.candidateOf(save, p);
            items.add(new CandidateListData.Item<>(e, CandidateSourcesText.name(person),
                    person.getBirthDate() != null ? CandidatePools.age(person, today) : 0, p.getPosition(),
                    r != null ? r.v().trainer().level() : 0, r != null ? r.v().score() : 0,
                    r != null ? r.v().committee().wage().ordinal() : 1, e.getSuggestedBy() != null,
                    c != null ? c.getPlaysFor() : null,
                    e.getSince() != null ? e.getSince().toLocalDate().toEpochDay() : 0,
                    r != null && r.favoured(), CandidatesScreenTable.placeId(p, currentClub, today.toLocalDate()))); // POS-c
        }
        List<ShortlistEntry> out = new ArrayList<>();
        for (CandidateListData.Item<ShortlistEntry> i : CandidateListData.apply(items, controls.column(),
                controls.descending(), controls.filter())) {
            out.add(i.ref());
        }
        return out;
    }

    /** the advert form and the club's adverts */
    private VisTable adverts(SaveGame save, LocalDateTime today) {
        VisTable t = new VisTable(true);
        VisLabel heading = new WrapLabel(text("shortlist_advert_heading"));
        heading.setColor(UiTheme.color("text.heading"));
        t.add(heading).left().colspan(2).row();
        List<Newspaper> papers = CandidateSources.newspapers(today);
        if (papers.isEmpty()) {
            t.add(new WrapLabel(text("shortlist_advert_none"))).left().colspan(2).row();
            return t;
        }
        Newspaper paper = papers.get(0);
        for (Newspaper n : papers) {
            if (n.dataId().equals(paperId)) {
                paper = n;
            }
        }
        paperId = paper.dataId();

        t.add(new WrapLabel(text("shortlist_advert_paper"))).left();
        VisSelectBox<String> paperBox = new VisSelectBox<>();
        Array<String> names = new Array<>();
        for (Newspaper n : papers) {
            names.add(CandidateSourcesText.paper(n));
        }
        paperBox.setItems(names);
        paperBox.setSelectedIndex(papers.indexOf(paper));
        paperBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = paperBox.getSelectedIndex();
                if (i >= 0 && i < papers.size()) {
                    paperId = papers.get(i).dataId();
                    updateDynamicComponents();
                }
            }
        });
        t.add(paperBox).left().row();

        List<String> lines = CandidateSources.wantedLines();
        t.add(new WrapLabel(text("shortlist_advert_wanted"))).left();
        VisSelectBox<String> lineBox = new VisSelectBox<>();
        Array<String> lineNames = new Array<>();
        for (String l : lines) {
            lineNames.add(text(CandidateSources.wantedKey(l)));
        }
        lineBox.setItems(lineNames);
        lineBox.setSelectedIndex(Math.max(0, lines.indexOf(wanted)));
        lineBox.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int i = lineBox.getSelectedIndex();
                if (i >= 0 && i < lines.size()) {
                    wanted = lines.get(i);
                    updateDynamicComponents();
                }
            }
        });
        t.add(lineBox).left().row();

        VisLabel wording = new WrapLabel(CandidateSources.advertWording(currentClub, wanted));
        wording.setWrap(true);
        wording.setColor(UiTheme.color("text.secondary"));
        t.add(wording).left().colspan(2).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();

        Advert running = CandidateSources.running(save, currentClub, paper.dataId(), today);
        if (running != null) {
            t.add(new WrapLabel(text("shortlist_advert_running"))).left().colspan(2).row();
        } else {
            VisTextButton place = new VisTextButton(LanguageModLoader.format("shortlist_advert_place",
                    Money.format(Shortlists.pounds(paper.costPence()))));
            final String chosen = paper.dataId();
            final int cost = paper.costPence();
            String why = SpendConfirm.whyNot(currentClub, cost);
            place.setDisabled(why != null);
            UiTooltips.tipText(place, why != null ? why : text("shortlist_advert_place_tip")); // REC-READ: the reason on the greyed button
            place.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (place.isDisabled()) {
                        return;
                    }
                    SpendConfirm.spend(place.getStage(), currentClub, cost, () -> {
                        CandidateSources.placeAdvert(save, currentClub, chosen, wanted, today, game.random());
                        updateDynamicComponents();
                    });
                }
            });
            t.add(place).left().colspan(2).row();
            if (why != null) {
                VisLabel whyLabel = new WrapLabel(why);
                whyLabel.setWrap(true);
                whyLabel.setColor(UiTheme.color("state.negative"));
                t.add(whyLabel).left().colspan(2).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
            }
        }

        for (Advert a : CandidateSources.advertsOf(save, currentClub)) {
            Newspaper n = CandidateSources.newspapers(today).stream().filter(x -> x.dataId().equals(a.getNewspaper()))
                    .findFirst().orElse(null);
            VisLabel l = new WrapLabel(LanguageModLoader.format("shortlist_advert_placed",
                    n != null ? n.name() : a.getNewspaper(), GameFormat.mediumDate(a.getPlaced().toLocalDate()),
                    text(CandidateSources.wantedKey(a.getWanted())), CandidateSources.repliesIn(save, a)));
            l.setColor(UiTheme.color("text.secondary"));
            t.add(l).left().colspan(2).row();
        }
        return t;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
