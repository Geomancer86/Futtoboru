package com.rndmodgames.futtoboru.tables.contracts;

import com.rndmodgames.futtoboru.ui.UiFit;
import com.rndmodgames.futtoboru.ui.UiScroll;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.menu.GameScreenId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.LinkLabel;
import com.kotcrab.vis.ui.widget.VisCheckBox;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.kotcrab.vis.ui.widget.VisScrollPane;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.ContractType;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.AdviceWords;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.FollowAdvice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedListState;
import com.rndmodgames.futtoboru.engine.contracts.RetainedTerms;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.ClubJudges;
import com.rndmodgames.futtoboru.engine.recruitment.Perception;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.MainMenuManager;
import com.rndmodgames.futtoboru.tables.recruitment.SpendConfirm;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * G-04: the club's retained list (from the Squad screen or the April letter). Each man whose engagement ends this
 * season: retained, with the weekly wage and summer pay offered for next season, or not retained. "Send the terms"
 * sends them; each man answers by letter the next day, and a man who declined can be offered more until 30 April.
 * Undecided men are decided by the committee at the 1 May rollover ({@link ContractManager}). Outside 16-30 April
 * (RET-02a, {@link RetainedListState}) the screen is "The men on our books": a banner and a read-only register.
 * RET-02c: under each man, what the trainer and the committee advise and why ({@link RetainedAdvice}, in words by
 * {@link AdviceWords}), marked where they disagree; the trainer's word on his quality in words and stars (D46); and
 * the two bulk presses "Follow the trainer" / "Follow the committee" ({@link FollowAdvice}). The closed register shows
 * the trainer's word only.
 * RET-02d: on the open list every press visibly does something. Each row offers only the presses of its state
 * ({@link RetainedTerms}: Offer what he asks, Offer other terms, Change terms, Withdraw, Meet his terms, Let him go,
 * Keep him after all) and says its state in a sentence; the terms panel shows the selected man's ask on the band bar,
 * the year's cost, the change to the wage bill and his likely answer in a word; the header counts and the status strip
 * name every change; Send carries its count.
 */
public class RetainedListScreenTable extends VisTable {

    private final Futtoboru game;
    private MainMenuManager menuManager;
    private Club currentClub;
    private final VisTable rows = new VisTable(true);
    private final VisLabel statusLabel = new WrapLabel();
    /** RET-02c: the advice on each man of the list, by contract, for the build under way */
    private final Map<PlayerContract, RetainedAdvice.Advice> advice = new IdentityHashMap<>();
    private ClubJudges judges;
    /** RET-02d: the man the terms panel shows */
    private PlayerContract selected;
    /** the advice reasons a voice shows (the design: one or two) */
    static final int REASONS_SHOWN = 2;

    public RetainedListScreenTable(Game parent) {
        super(true);
        this.game = (Futtoboru) parent;
    }

    public void setMenuManager(MainMenuManager menuManager) {
        this.menuManager = menuManager;
    }

    public void setCurrentClub(Club club) {
        this.currentClub = club;
    }

    private ContractManager contracts() {
        return game.getGameEngine() != null ? game.getGameEngine().getContractManager() : null;
    }

    public void updateDynamicComponents() {
        this.clear();
        SaveGame save = game.getSession().getGame();
        ContractManager manager = contracts();
        if (currentClub == null || save == null || manager == null) {
            this.add(new WrapLabel(text("finances_no_club"))).pad(UiTheme.space("lg"));
            return;
        }
        int season = manager.runningSeason(save, currentClub);
        RetainedListState listState = manager.retainedListState();
        readAdvice(save, season);
        if (!listState.offersActions()) {
            buildRegister(manager, save, season, listState); // RET-02a: no control that cannot press
            return;
        }
        List<PlayerContract> ending = manager.endingContracts(currentClub);
        selected = pickSelected(ending);

        VisLabel title = new WrapLabel(LanguageModLoader.format("contracts_retained_list_title",
                ContractCalendar.seasonName(currentClub, season + 1)));
        title.setFontScale(UiTheme.fontScale("heading"));
        com.rndmodgames.futtoboru.ui.UiTooltips.term(title, "contracts_retained_list_title"); // QOL-06
        this.add(title).left().row();
        this.addSeparator(); // U-20: a hairline under the title, as the other screens
        this.row();

        // RET-02d header: the deadline, the counts and the money line, all moved by every press
        LocalDate today = save.getGameDate().toLocalDate();
        LocalDate end = ContractCalendar.seasonEnd(currentClub, season).toLocalDate();
        VisLabel stateLabel = new WrapLabel(LanguageModLoader.format("retained_open_deadline",
                ContractManager.formatDate(end), Math.max(0, java.time.temporal.ChronoUnit.DAYS.between(today, end))));
        stateLabel.setColor(UiTheme.color("state.positive"));
        // UXP-24: the header facts, the action and the bulk presses are cards that sit side by side where it is wide
        com.rndmodgames.futtoboru.ui.CardFlow head = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"))
                .columnCap(720f);
        VisTable facts = Cards.card();
        facts.pad(UiTheme.space("sm")); // slim: the open list is tight at 1280x720
        facts.add(stateLabel).left().row();

        RetainedTerms.Counts counts = RetainedTerms.counts(ending);
        VisLabel countsLabel = new WrapLabel(LanguageModLoader.format("retained_open_counts", counts.toDecide(),
                counts.ready(), counts.sent(), counts.settled()));
        countsLabel.setName("header-counts");
        facts.add(countsLabel).left().row();

        VisLabel bill = new WrapLabel(LanguageModLoader.format("retained_open_bill",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(ContractTerms.wageBill(currentClub, false)), ContractCalendar.seasonName(currentClub, season + 1),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(RetainedTerms.billAsListStands(currentClub, season))));
        bill.setName("bill-line");
        facts.add(bill).left().row();

        // RULE-WAGE: the League's maximum wage for next season, when one binds the club
        java.math.BigDecimal cap = com.rndmodgames.futtoboru.engine.contracts.WageCap.forClub(save, currentClub,
                season + 1);
        if (cap != null) {
            VisLabel capLine = new WrapLabel(com.rndmodgames.futtoboru.engine.contracts.WageCap.line(cap));
            capLine.setName("wage-cap");
            capLine.setColor(UiTheme.color("text.secondary"));
            facts.add(capLine).left().row();
        }
        // RULE-FEE: from 1893-94 a League club holds the men it retains (retain and transfer)
        if (com.rndmodgames.futtoboru.engine.contracts.ContractManager.retainsAtRollover(save, currentClub, season)) {
            VisLabel retain = new WrapLabel(text("fee_retain_line"));
            retain.setName("retain-rule");
            retain.setWrap(true);
            retain.setColor(UiTheme.color("text.secondary"));
            facts.add(retain).left().growX().minWidth(WrapLabel.narrowest()).row();
        }

        VisLabel hint = new WrapLabel(text("retained_open_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.muted"));
        facts.add(hint).left().growX().minWidth(WrapLabel.narrowest()).row();

        RetainedActions.Kind first = RetainedActions.pick(counts); // UXP-24: the one thing to do first
        head.with(RetainedActions.card(first, RetainedActions.count(first, counts), () -> {
            if (first == RetainedActions.Kind.DECIDE) {
                FollowAdvice.Result result = manager.followAdvice(currentClub, true);
                updateDynamicComponents();
                statusLabel.setColor(UiTheme.color(result.changed() > 0 ? "state.positive" : "text.secondary"));
                statusLabel.setText(followText(true, result));
            } else if (first == RetainedActions.Kind.SEND) {
                int sent = manager.sendTerms(currentClub);
                updateDynamicComponents();
                status(sent > 0, sent > 0 ? LanguageModLoader.format("contracts_terms_sent", sent)
                        : text("contracts_nothing_to_send"));
            } else if (menuManager != null) {
                menuManager.openMenuEntry(com.rndmodgames.futtoboru.menu.GameScreenId.MAIN_SQUAD);
            }
        }));
        head.with(facts);
        VisTable bulk = Cards.card();
        bulk.pad(UiTheme.space("sm"));
        bulk.add(bulkBar(manager)).left().row();
        head.with(bulk);
        this.add(head).growX().left().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();

        buildRows(manager, ending);
        UiFit.fit(rows);
        VisScrollPane scroll = UiScroll.vertical(rows);
        scroll.setFadeScrollBars(false);
        UiFit.open(scroll);
        this.add(scroll).grow().row();

        this.add(termsPanel(manager, season)).left().row();

        int ready = counts.ready();
        String sendText = ready > 0 ? GameFormat.plural("retained_send_count", ready) : text("retained_send_none");
        VisTextButton send = new VisTextButton(sendText, UiTheme.style("button.primary"));
        send.setName("send");
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(send, "tip_ux_retained_send");
        send.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                int sent = manager.sendTerms(currentClub);
                updateDynamicComponents();
                status(sent > 0, sent > 0 ? LanguageModLoader.format("contracts_terms_sent", sent)
                        : text("contracts_nothing_to_send"));
            }
        });
        VisTable bottom = new VisTable(true);
        bottom.add(send).left();
        statusLabel.setName("status");
        statusLabel.setWrap(true);
        if (statusLabel.getText().length() == 0) {
            statusLabel.setColor(UiTheme.color("text.muted"));
            statusLabel.setText(text("retained_status_idle"));
        }
        bottom.add(statusLabel).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        this.add(bottom).left().row();
        this.align(Align.top);
    }

    /**
     * RET-02a: the closed (1 May to 15 April) and settled states, "The men on our books": a banner saying when the
     * list opens and what happens then, and a read-only register. No Retain, Release, stepper or Send.
     */
    private void buildRegister(ContractManager manager, SaveGame save, int season, RetainedListState listState) {
        LocalDate today = save.getGameDate().toLocalDate();
        VisLabel title = new WrapLabel(LanguageModLoader.format("retained_books_title",
                ContractCalendar.seasonName(currentClub, season)));
        title.setFontScale(UiTheme.fontScale("heading"));
        this.add(title).left().row();
        this.addSeparator();
        this.row();

        String end = ContractManager.formatDate(ContractCalendar.seasonEnd(currentClub, season).toLocalDate());
        String banner;
        if (listState == RetainedListState.SETTLED) {
            banner = LanguageModLoader.format("retained_books_settled", end, ContractCalendar.seasonName(currentClub, season + 1));
        } else {
            banner = LanguageModLoader.format("retained_books_banner", end,
                    ContractManager.formatDate(ContractCalendar.retainedListOpens(currentClub, season)),
                    RetainedListState.daysUntilOpen(currentClub, season, today), ContractCalendar.seasonName(currentClub, season + 1));
        }
        VisTable card = Cards.card(); // a banner card, not a grey line (RETAINED_LIST.md 3.1)
        VisLabel bannerLabel = new WrapLabel(banner);
        bannerLabel.setWrap(true);
        card.add(bannerLabel).left().growX().minWidth(WrapLabel.narrowest());
        // UXP-24: the action, the banner and the wage bill are cards that sit side by side where it is wide
        com.rndmodgames.futtoboru.ui.CardFlow head = new com.rndmodgames.futtoboru.ui.CardFlow(UiTheme.space("md"))
                .columnCap(720f);
        head.with(RetainedActions.card(RetainedActions.Kind.CLOSED, 0, null));
        head.with(card);
        VisTable billCard = Cards.card();
        VisLabel billLine = new WrapLabel(LanguageModLoader.format("contracts_wage_bill",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(ContractTerms.wageBill(currentClub, false)),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(ContractTerms.wageBill(currentClub, true))));
        billLine.setWrap(true);
        billCard.add(billLine).left().growX().minWidth(WrapLabel.narrowest()).row();
        head.with(billCard);
        this.add(head).growX().left().padTop(UiTheme.space("xs")).padBottom(UiTheme.space("xs")).row();

        rows.clear();
        // RET-02e: from 1 May until the next list, the settled summary heads the register (inside the scroll)
        com.rndmodgames.futtoboru.data.RetainedSettlement settled = manager.settledSummary(currentClub);
        VisTable content = new VisTable(true);
        if (settled != null) {
            content.add(settledCard(manager, settled, season, listState)).left().row();
        }
        String[] headers = { "contracts_col_name", "contracts_col_position", "contracts_col_age", "contracts_col_type",
                "contracts_col_now", "retained_col_year_cost", "retained_col_until", "retained_col_trainer" };
        for (String h : headers) {
            rows.add(new WrapLabel(text(h))).left();
        }
        rows.row();
        List<PlayerContract> ending = manager.endingContracts(currentClub);
        if (ending.isEmpty()) {
            rows.add(new WrapLabel(text("retained_books_empty"))).colspan(headers.length).left();
        }
        for (PlayerContract c : ending) {
            Player p = ContractManager.playerOf(currentClub, c);
            if (p == null) {
                continue;
            }
            // POL-23: wrapping cells, so a long term or money text narrows the column instead of widening the page
            rows.add(nameLink(p)).left().width(UiTheme.size("col.label"));
            rows.add(WrapLabel.wrapped(p.getPosition() != null ? com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p)
                    : text("position_unknown"))).left();
            rows.add(WrapLabel.wrapped(String.valueOf(ContractTerms.age(p, today)))).left();
            rows.add(WrapLabel.wrapped(text(ContractType.labelKey(c.getContractType())))).left();
            rows.add(WrapLabel.wrapped(ContractManager.terms(c))).left();
            rows.add(WrapLabel.wrapped(com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(RetainedListState.yearCost(c)))).left();
            rows.add(WrapLabel.wrapped(c.getEndDate() != null ? ContractManager.formatDate(c.getEndDate().toLocalDate())
                    : end)).left();
            rows.add(trainerWord(p, advice.get(c))).left(); // RET-02c: the trainer's word only
            rows.row();
        }
        content.add(rows).left().top().row();
        VisLabel runningOn = runningOnLine(season);
        if (runningOn != null) {
            content.add(runningOn).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
        UiFit.fit(content); // QOL2-U2: the columns shrink to the viewport, never outside it
        VisScrollPane scroll = UiScroll.vertical(content);
        scroll.setFadeScrollBars(false);
        UiFit.open(scroll);
        this.add(scroll).grow().row();
        this.align(Align.top);
    }

    /**
     * TRF-04: the men engaged beyond this season, each with the seasons left ("Engaged beyond this season: Smith (3
     * seasons left), ..."); null when there are none (always before the multi-season era).
     */
    private VisLabel runningOnLine(int season) {
        List<String> men = new ArrayList<>();
        List<PlayerContract> all = new ArrayList<>(currentClub.getPlayerContracts());
        all.sort(java.util.Comparator.comparing(PlayerContract::getPlayerId,
                java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())));
        for (PlayerContract c : all) {
            if (!com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.runsOn(c, season)) {
                continue;
            }
            Player p = ContractManager.playerOf(currentClub, c);
            if (p != null) {
                men.add(LanguageModLoader.format("trf04_man_left", lastName(p),
                        com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.leftLine(c, season)));
            }
        }
        if (men.isEmpty()) {
            return null;
        }
        VisLabel line = new WrapLabel(LanguageModLoader.format("trf04_running_on", String.join(", ", men)));
        line.setWrap(true);
        line.setName("books-running-on");
        return line;
    }

    /**
     * RET-02e: the settled summary (RETAINED_LIST.md 3.3): who stays and on what, who left and why (each line the
     * close-season letter's, {@link ContractManager#settledLine}), the men the committee still settles before a late
     * rollover, and the wage bill for the season the engagements run.
     */
    private VisTable settledCard(ContractManager manager, com.rndmodgames.futtoboru.data.RetainedSettlement settled,
            int season, RetainedListState listState) {
        VisTable card = Cards.card();
        card.setName("settled-summary");
        String next = ContractCalendar.seasonName(currentClub, settled.getSeason());
        card.add(PerceptionCard.strong(LanguageModLoader.format("retained_settled_title", next))).left().row();
        settledPart(card, "retained_settled_stayed", settled.getStayed(), "settled-stayed", "state.positive");
        settledPart(card, "retained_settled_left", settled.getLeft(), "settled-left", "state.negative");
        if (!settled.getPending().isEmpty()) {
            settledPart(card, "retained_settled_waiting", settled.getPending(), "settled-pending", "text.secondary");
        }
        BigDecimal bill = listState == RetainedListState.SETTLED ? RetainedTerms.billAsListStands(currentClub, season)
                : ContractTerms.wageBill(currentClub, false);
        VisLabel billLine = new WrapLabel(LanguageModLoader.format("retained_settled_bill", next, com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(bill)));
        billLine.setName("settled-bill");
        card.add(billLine).left().padTop(UiTheme.space("xs")).row();
        return card;
    }

    private static void settledPart(VisTable card, String headingKey, List<String> lines, String name, String colour) {
        card.add(com.rndmodgames.futtoboru.tables.player.Cards.dim(text(headingKey))).left().padTop(UiTheme.space("xs"))
                .row();
        if (lines.isEmpty()) {
            card.add(new WrapLabel(text("contracts_summary_none"))).left().row();
            return;
        }
        for (String line : lines) {
            VisLabel label = new WrapLabel(line);
            label.setName(name);
            label.setWrap(true);
            label.setColor(UiTheme.color(colour));
            card.add(label).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        }
    }

    /** An in-game link (INTERFACE_GUIDE): the man's player screen */
    private LinkLabel nameLink(Player p) {
        LinkLabel name = new LinkLabel(p.getPerson().getName() + " " + p.getPerson().getLastname());
        name.setEllipsis(true); // UiFit shrinks the column on a small screen; the link still opens the man
        name.setListener(new LinkLabel.LinkLabelListener() {
            @Override
            public void clicked(String url) {
                if (menuManager != null) {
                    menuManager.setSelectedPlayer(p);
                    menuManager.setActiveMainScreen(GameScreenId.PLAYER_DETAIL);
                }
            }
        });
        return name;
    }

    private void buildRows(ContractManager manager, List<PlayerContract> ending) {
        rows.clear();
        String[] headers = { "contracts_col_name", "contracts_col_position", "contracts_col_age", "contracts_col_type",
                "contracts_col_now", "retained_asks", "contracts_col_decision" };
        for (String h : headers) {
            rows.add(new WrapLabel(text(h))).left();
        }
        rows.row();
        if (ending.isEmpty()) {
            rows.add(new WrapLabel(text("contracts_list_empty"))).colspan(headers.length).left();
            return;
        }
        for (PlayerContract c : ending) {
            Player p = ContractManager.playerOf(currentClub, c);
            if (p == null) {
                continue;
            }
            BigDecimal asks = asking(manager, p);
            addRow(manager, p, c, asks, headers.length);
            RetainedAdvice.Advice a = advice.get(c);
            if (a != null) {
                rows.add(adviceCell(p, a, asks)).colspan(headers.length).left().padBottom(UiTheme.space("sm")).row();
            }
        }
    }

    /** RET-01: the weekly wage he asks for next season (his asking wage in next season's band) */
    private BigDecimal asking(ContractManager manager, Player p) {
        SaveGame save = game.getSession().getGame();
        ContractBand band = com.rndmodgames.futtoboru.engine.contracts.StartingTerms.meansBand(save, currentClub,
                manager.bandOf(currentClub, manager.runningSeason(save, currentClub) + 1),
                manager.runningSeason(save, currentClub) + 1, save.getGameDate().toLocalDate()); // ARG68-09
        return ContractTerms.askingWage(p, band, save.getGameDate().toLocalDate());
    }

    /**
     * RET-02d: one man, the state table of RETAINED_LIST.md 3.2: his facts and the presses his state offers (no
     * disabled control: a state with nothing to press shows none), then the state in a sentence.
     */
    private void addRow(ContractManager manager, Player p, PlayerContract c, BigDecimal asking, int columns) {
        LocalDate today = game.getSession().getGame().getGameDate().toLocalDate();
        rows.add(nameLink(p)).left().width(UiTheme.size("col.label"));
        rows.add(WrapLabel.wrapped(com.rndmodgames.futtoboru.engine.positions.PlaceWords.name(p))) // UXP-24: wraps at 1280
                .left();
        rows.add(new WrapLabel(String.valueOf(ContractTerms.age(p, today)))).left();
        rows.add(WrapLabel.wrapped(text(ContractType.labelKey(c.getContractType())))).left();
        rows.add(WrapLabel.wrapped(ContractManager.terms(c))).left();
        rows.add(new WrapLabel(c.isAmateur() || asking.signum() <= 0 ? text("contracts_terms_amateur_short")
                : com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(asking))).left();

        VisTable buttons = new VisTable(true);
        buttons.setName("actions");
        int more = ContractTerms.wantsMore(c, c.getOfferedWage(), c.getOfferedSummerWage(), asking);
        // ROLL-FLOW: the presses stack in the column (three side by side ran past the right edge at 1280x720,
        // "Offer what he asks" cut off on an undecided man)
        for (RetainedTerms.Action action : RetainedTerms.actions(c, more, manager.eastham(currentClub))) {
            buttons.add(actionButton(manager, p, c, action)).left().fillX().row();
        }
        rows.add(buttons).left();
        rows.row();

        RetainedTerms.RowState state = RetainedTerms.stateOf(c);
        VisLabel sentence = new WrapLabel(rowSentence(p, c, asking, today));
        sentence.setName("row-state");
        sentence.setWrap(true);
        sentence.setColor(UiTheme.color(stateColour(state)));
        rows.add(sentence).colspan(columns).left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
    }

    /** The row's sentence for his state ("Offer ready: 28s a week, 14s in summer. Likely answer: may refuse.") */
    String rowSentence(Player p, PlayerContract c, BigDecimal asking, LocalDate today) {
        int season = contracts().runningSeason(game.getSession().getGame(), currentClub);
        switch (RetainedTerms.stateOf(c)) {
            case DRAFTED:
                return LanguageModLoader.format("retained_row_drafted", offerTerms(c),
                        text(RetainedTerms.likelyKey(RetainedTerms.chance(game.getSession().getGame(), currentClub,
                                p, c, asking, today))));
            case SENT:
                return LanguageModLoader.format("retained_row_sent",
                        ContractManager.formatDate(c.getOfferSentDate().toLocalDate()));
            case ACCEPTED:
            case DECLINED:
                return ContractManager.replyLine(p, c); // RET-02e: the replies letter's sentence, word for word
            case LISTED: // TRF-05
                return LanguageModLoader.format("trf05_row_listed",
                        com.rndmodgames.futtoboru.engine.recruitment.Signings.money(c.getListedFeePence()),
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(c.getWeeklyWage()));
            case NOT_RETAINED:
                return LanguageModLoader.format("retained_row_not_retained",
                        ContractManager.formatDate(ContractCalendar.seasonEnd(currentClub, season).toLocalDate()));
            default:
                RetainedAdvice.Advice a = advice.get(c);
                return a == null ? text("retained_row_undecided_plain")
                        : LanguageModLoader.format("retained_row_undecided",
                                AdviceWords.verdict(a.committee().verdict(), a.committee().wage()));
        }
    }

    private static String stateColour(RetainedTerms.RowState s) {
        switch (s) {
            case ACCEPTED:
            case DRAFTED:
                return "state.positive";
            case DECLINED:
            case NOT_RETAINED:
                return "state.negative";
            default:
                return "text.secondary";
        }
    }

    /** The terms offered in words: "30s a week, 15s in summer", "30s a week" or "Expenses only" */
    static String offerTerms(PlayerContract c) {
        return ContractManager.offeredTerms(c);
    }

    /** One press of the state table: it changes the man, redraws the list and names the change in the status strip */
    private VisTextButton actionButton(ContractManager manager, Player p, PlayerContract c,
            RetainedTerms.Action action) {
        VisTextButton button = new VisTextButton(text(action.key()));
        button.setName(action.id());
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, "tip_ux_" + action.key());
        String man = lastName(p);
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                switch (action) {
                    case OFFER_ASKING:
                        manager.offerAsking(currentClub, c);
                        selected = c;
                        afterPress(true, LanguageModLoader.format("retained_status_offer", man, offerTerms(c),
                                nextSeason(), nextBill()));
                        break;
                    case OFFER_OTHER:
                        manager.retain(c);
                        selected = c;
                        afterPress(true, LanguageModLoader.format("retained_status_terms_open", man, offerTerms(c),
                                nextSeason(), nextBill()));
                        break;
                    case CHANGE_TERMS:
                        selected = c;
                        afterPress(true, LanguageModLoader.format("retained_status_change", man));
                        break;
                    case WITHDRAW:
                        manager.withdraw(c);
                        afterPress(false, LanguageModLoader.format("retained_status_withdrawn", man, nextSeason(),
                                nextBill()));
                        break;
                    case MEET_TERMS:
                        int added = manager.meetHisTerms(currentClub, c);
                        selected = c;
                        afterPress(added > 0, LanguageModLoader.format("retained_status_met", man,
                                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(ContractBand.ofShillings(added)), offerTerms(c), nextSeason(),
                                nextBill()));
                        break;
                    case KEEP_AFTER_ALL:
                        manager.retain(c);
                        selected = c;
                        afterPress(true, LanguageModLoader.format("retained_status_kept", man, offerTerms(c),
                                nextSeason(), nextBill()));
                        break;
                    case LIST: // TRF-05
                        manager.list(currentClub, c);
                        selected = c;
                        afterPress(true, LanguageModLoader.format("trf05_status_listed", man,
                                com.rndmodgames.futtoboru.engine.recruitment.Signings.money(c.getListedFeePence())));
                        break;
                    case LET_GO:
                        SpendConfirm.release(button.getStage(), // BUG-06: asks first
                                p.getPerson().getName() + " " + p.getPerson().getLastname(), () -> {
                                    manager.release(c);
                                    afterPress(false, LanguageModLoader.format("retained_status_let_go", man,
                                            ContractManager.formatDate(ContractCalendar
                                                    .seasonEnd(currentClub, manager.runningSeason(game.getSession().getGame(), currentClub))
                                                    .toLocalDate()),
                                            nextSeason(), nextBill()));
                                });
                        break;
                    default:
                        break;
                }
            }
        });
        return button;
    }

    /** Redraws the list, then writes the change in the status strip */
    private void afterPress(boolean positive, String line) {
        updateDynamicComponents();
        status(positive, line);
    }

    private void status(boolean positive, String line) {
        statusLabel.setColor(UiTheme.color(positive ? "state.positive" : "text.secondary"));
        statusLabel.setText(line);
    }

    private String nextSeason() {
        return ContractCalendar.seasonName(currentClub, contracts().runningSeason(game.getSession().getGame(), currentClub) + 1);
    }

    private String nextBill() {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(RetainedTerms.billAsListStands(currentClub,
                contracts().runningSeason(game.getSession().getGame(), currentClub)));
    }

    private static String lastName(Player p) {
        return p.getPerson() != null ? p.getPerson().getLastname() : "";
    }

    // ------------------------------------------------------------------------------------------ RET-02d terms

    /** The man the terms panel shows: the one last pressed, else the first with a draft or a refusal, else the first */
    private PlayerContract pickSelected(List<PlayerContract> ending) {
        for (PlayerContract c : ending) {
            if (c == selected) {
                return c;
            }
        }
        for (PlayerContract c : ending) {
            if (RetainedTerms.termsEditable(c)) {
                return c;
            }
        }
        return ending.isEmpty() ? null : ending.get(0);
    }

    /**
     * The terms panel for the selected man: the band bar with his ask and the wage offered, the wage stepper and the
     * summer switch (only when his terms can change, else the reason in a line), the year's cost, the change to his
     * weekly pay and the wage bill, and his likely answer in a word (the chance only with "Show figures").
     */
    private VisTable termsPanel(ContractManager manager, int season) {
        VisTable panel = Cards.card();
        panel.setName("terms-panel");
        PlayerContract c = selected;
        Player p = c != null ? ContractManager.playerOf(currentClub, c) : null;
        if (p == null) {
            panel.add(new WrapLabel(text("retained_terms_none"))).left();
            return panel;
        }
        LocalDate today = game.getSession().getGame().getGameDate().toLocalDate();
        BigDecimal asks = asking(manager, p);
        VisLabel name = PerceptionCard.strong(LanguageModLoader.format("retained_terms_for",
                p.getPerson().getName() + " " + p.getPerson().getLastname()));
        name.setName("terms-name");
        panel.add(name).left().colspan(2).row();

        RetainedTerms.RowState state = RetainedTerms.stateOf(c);
        if (c.isAmateur()) {
            panel.add(new WrapLabel(LanguageModLoader.format("retained_terms_amateur",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(c.getWeeklyExpenses())))).left().colspan(2).row();
        } else {
            ContractBand wageBand = manager.bandOf(currentClub, season + 1);
            BandBar bar = new BandBar(RetainedTerms.marks(wageBand, asks, c));
            panel.add(bar).left();
            VisLabel askLine = new WrapLabel(LanguageModLoader.format("retained_terms_ask", com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(asks),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(c.getOfferedWage() != null ? c.getOfferedWage() : c.getWeeklyWage())));
            askLine.setName("terms-ask");
            panel.add(askLine).left().padLeft(UiTheme.space("sm")).row();
            // HON-a: the band the wage is set in is an estimate where the data does not source it
            if (com.rndmodgames.futtoboru.ui.RecordMarks.enabled()
                    && com.rndmodgames.futtoboru.engine.finances.FinanceEstimates.wageBand(wageBand)) {
                panel.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated("record_estimated_wages_tip")).left()
                        .colspan(2).row();
            }
        }

        if (RetainedTerms.termsEditable(c)) {
            VisTable stepper = new VisTable(true);
            VisTextButton less = new VisTextButton(text("contracts_less"));
            less.setName("wage-less");
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(less, "tip_ux_retained_wage_less");
            less.addListener(termsChange(() -> manager.changeOfferedWage(currentClub, c, -1), p, c));
            VisTextButton more = new VisTextButton(text("contracts_more"));
            more.setName("wage-more");
            com.rndmodgames.futtoboru.ui.UiTooltips.tip(more, "tip_ux_retained_wage_more");
            more.addListener(termsChange(() -> manager.changeOfferedWage(currentClub, c, 1), p, c));
            VisLabel offered = new WrapLabel(com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(c.getOfferedWage()));
            offered.setName("terms-offer");
            stepper.add(less);
            stepper.add(offered).width(UiTheme.size("col.value"));
            stepper.add(more);
            VisCheckBox summer = new VisCheckBox(text("contracts_summer_short"));
            summer.setName("summer");
            com.rndmodgames.futtoboru.ui.UiTooltips.term(summer, "contracts_summer_short"); // QOL-06
            summer.setChecked(c.getOfferedSummerWage() != null && c.getOfferedSummerWage().signum() > 0);
            summer.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    manager.setOfferedSummerPay(currentClub, c, summer.isChecked());
                    afterPress(true, LanguageModLoader.format("retained_status_offer", lastName(p), offerTerms(c),
                            nextSeason(), nextBill()));
                }
            });
            stepper.add(summer).padLeft(UiTheme.space("sm"));
            panel.add(stepper).left().colspan(2).row();
            helpLine(panel, "retained_help_wage");
            helpLine(panel, "retained_help_summer");
            if (manager.eastham(currentClub)) { // TRF-05: why the stepper stops at his present terms
                VisLabel floor = new WrapLabel(LanguageModLoader.format("trf05_floor_line",
                        ContractManager.terms(c)));
                floor.setName("terms-no-worse");
                floor.setColor(UiTheme.color("text.muted"));
                panel.add(floor).left().colspan(2).row();
            }
            termStepper(manager, panel, p, c, today);
        } else {
            VisLabel why = new WrapLabel(text(lockedKey(state, c)));
            why.setName("terms-why");
            why.setColor(UiTheme.color("text.muted"));
            panel.add(why).left().colspan(2).row();
        }

        if (state != RetainedTerms.RowState.NOT_RETAINED) {
            BigDecimal summer = c.getOfferedSummerWage() != null ? c.getOfferedSummerWage() : c.getSummerWage();
            VisLabel cost = new WrapLabel(LanguageModLoader.format("retained_terms_cost",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(RetainedTerms.yearCost(c)),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(c.getOfferedWage() != null ? c.getOfferedWage() : c.getWeeklyWage()),
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(summer != null ? summer : BigDecimal.ZERO)));
            cost.setName("terms-cost");
            panel.add(cost).left().colspan(2).row();
            panel.add(new WrapLabel(changeLine(c, season))).left().colspan(2).row();
        }
        if (state == RetainedTerms.RowState.UNDECIDED || state == RetainedTerms.RowState.DRAFTED
                || state == RetainedTerms.RowState.DECLINED || state == RetainedTerms.RowState.SENT) {
            double chance = RetainedTerms.chance(game.getSession().getGame(), currentClub, p, c, asks, today);
            String word = text(RetainedTerms.likelyKey(chance));
            String line = com.rndmodgames.futtoboru.system.GameOptions.showFigures()
                    ? LanguageModLoader.format("retained_terms_likely_figure", word, Math.round(chance * 100))
                    : LanguageModLoader.format("retained_terms_likely", word);
            VisLabel likely = new WrapLabel(line);
            likely.setName("terms-likely");
            likely.setColor(UiTheme.color(RetainedTerms.likelyKey(chance).endsWith("refuse")
                    || RetainedTerms.likelyKey(chance).endsWith("doubtful") ? "state.warning" : "state.positive"));
            panel.add(likely).left().colspan(2).row();
        }
        return panel;
    }

    /**
     * TRF-04: in a multi-season era, the seasons offered (the era's term for him until changed), a stepper inside the
     * era's longest term. Before the era there is one season only and nothing is drawn.
     */
    private void termStepper(ContractManager manager, VisTable panel, Player p, PlayerContract c, LocalDate today) {
        int max = com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.maxSeasons(currentClub, today);
        if (max <= 1 || c.isAmateur()) {
            return;
        }
        VisTable term = new VisTable(true);
        term.add(new WrapLabel(text("trf04_term"))).left();
        VisTextButton shorter = new VisTextButton(text("contracts_less"));
        shorter.setName("term-less");
        shorter.addListener(termsChange(() -> manager.changeOfferedSeasons(currentClub, c, -1), p, c));
        VisTextButton longer = new VisTextButton(text("contracts_more"));
        longer.setName("term-more");
        longer.addListener(termsChange(() -> manager.changeOfferedSeasons(currentClub, c, 1), p, c));
        int offered = com.rndmodgames.futtoboru.engine.contracts.EngagementTerm.offered(c, currentClub, p, today);
        VisLabel value = new WrapLabel(com.rndmodgames.localization.GameFormat.plural("trf04_seasons", offered));
        value.setName("term-offer");
        term.add(shorter);
        term.add(value).width(UiTheme.size("col.value"));
        term.add(longer);
        panel.add(term).left().colspan(2).row();
        helpLine(panel, "retained_help_term");
    }

    /** FIX-SHEET1888-b: a muted why line under a term, the same widget as the signing form's (REC-READ) */
    private static void helpLine(VisTable panel, String key) {
        VisLabel l = new WrapLabel(text(key));
        l.setWrap(true);
        l.setName("terms-help");
        l.setColor(UiTheme.color("text.muted"));
        panel.add(l).left().colspan(2).width(UiTheme.size("text.wrap.narrow")).minWidth(WrapLabel.narrowest()).row();
    }

    /** "3s a week more than he has now; the wage bill for 1889-90 stands at £14 2s a week." */
    private String changeLine(PlayerContract c, int season) {
        BigDecimal change = RetainedTerms.weeklyChange(c);
        String bill = com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(RetainedTerms.billAsListStands(currentClub, season));
        String next = ContractCalendar.seasonName(currentClub, season + 1);
        if (change.signum() == 0) {
            return LanguageModLoader.format("retained_terms_same", next, bill);
        }
        return LanguageModLoader.format(change.signum() > 0 ? "retained_terms_more" : "retained_terms_less",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.careerText(change.abs()), next, bill);
    }

    /** Why the panel offers no stepper: undecided, with him, settled, let go, or an amateur */
    private static String lockedKey(RetainedTerms.RowState state, PlayerContract c) {
        if (c.isAmateur()) {
            return "retained_terms_why_amateur";
        }
        switch (state) {
            case SENT:
                return "retained_terms_why_sent";
            case ACCEPTED:
                return "retained_terms_why_accepted";
            case NOT_RETAINED:
                return "retained_terms_why_let_go";
            case LISTED:
                return "trf05_terms_why_listed";
            default:
                return "retained_terms_why_undecided";
        }
    }

    /** The stepper's presses: change the wage, redraw, and say what the offer is now */
    private ChangeListener termsChange(Runnable action, Player p, PlayerContract c) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                action.run();
                afterPress(true, LanguageModLoader.format("retained_status_offer", lastName(p), offerTerms(c),
                        nextSeason(), nextBill()));
            }
        };
    }

    // ------------------------------------------------------------------------------------------ RET-02c advice

    /** Reads the advice on the club's ending men once per build (no draw: the same forks the 1 May rule uses) */
    private void readAdvice(SaveGame save, int season) {
        advice.clear();
        judges = null;
        if (save.getGameDate() == null) {
            return;
        }
        RandomSource root = Futtoboru.randomOf(game);
        if (root == null) {
            return;
        }
        for (RetainedAdvice.Advice a : RetainedAdvice.forClub(save, root, currentClub, season,
                save.getGameDate().toLocalDate())) {
            advice.put(a.contract(), a);
        }
        judges = ClubJudges.of(save, currentClub, root);
    }

    /** The two bulk presses: each fills every undecided man from one voice, drafts only, and says what changed */
    private VisTable bulkBar(ContractManager manager) {
        VisTable bar = new VisTable(true);
        bar.add(followButton(manager, true, "retained_follow_trainer")).left();
        bar.add(followButton(manager, false, "retained_follow_committee")).left();
        VisLabel note = new WrapLabel(text("retained_follow_hint"));
        note.setColor(UiTheme.color("text.muted"));
        note.setWrap(true); // UXP-24: under the buttons, wrapped, so the card can share a row with the others
        bar.row();
        bar.add(note).left().colspan(2).growX().minWidth(WrapLabel.narrowest());
        return bar;
    }

    private VisTextButton followButton(ContractManager manager, boolean trainer, String key) {
        VisTextButton button = new VisTextButton(text(key));
        button.setName(trainer ? "follow-trainer" : "follow-committee");
        com.rndmodgames.futtoboru.ui.UiTooltips.tip(button, trainer ? "tip_ux_retained_follow_trainer" : "tip_ux_retained_follow_committee");
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                FollowAdvice.Result result = manager.followAdvice(currentClub, trainer);
                updateDynamicComponents();
                statusLabel.setColor(UiTheme.color(result.changed() > 0 ? "state.positive" : "text.secondary"));
                statusLabel.setText(followText(trainer, result));
            }
        });
        return button;
    }

    /** The status line after a bulk press */
    String statusText() {
        return statusLabel.getText().toString();
    }

    /** "As the trainer advises: kept Holmes, Ross; let go Brown." or "Nobody is undecided: nothing changed." */
    public static String followText(boolean trainer, FollowAdvice.Result result) {
        if (result.changed() == 0) {
            return text("retained_follow_none");
        }
        return LanguageModLoader.format("retained_follow_done",
                text(trainer ? "retained_follow_as_trainer" : "retained_follow_as_committee"), names(result.kept()),
                names(result.letGo()));
    }

    private static String names(List<Player> men) {
        if (men.isEmpty()) {
            return text("retained_follow_nobody");
        }
        StringBuilder sb = new StringBuilder();
        for (Player p : men) {
            if (sb.length() > 0) {
                sb.append(text("retained_follow_comma"));
            }
            sb.append(p.getPerson() != null ? p.getPerson().getLastname() : "");
        }
        return sb.toString();
    }

    /**
     * The advice part of a man's row: "Trainer:" his quality word and stars (D46: as precise as the trainer's eye),
     * then his verdict and reasons; "Committee:" its verdict and reasons; a mark when they disagree.
     */
    private VisTable adviceCell(Player p, RetainedAdvice.Advice a, BigDecimal asks) {
        LocalDate today = game.getSession().getGame().getGameDate().toLocalDate();
        RetainedAdvice.TrainerFacts facts = RetainedAdvice.trainerFacts(currentClub, p, today);
        VisTable cell = new VisTable();
        cell.setName("advice");
        float gap = UiTheme.space("xs");
        cell.add(com.rndmodgames.futtoboru.tables.player.Cards.dim(text("retained_voice_trainer"))).left()
                .width(UiTheme.size("col.long")).padRight(gap);
        Perception.Range quality = judges != null ? judges.quality(p) : Perception.UNSEEN;
        cell.add(qualityWord(quality)).left().padRight(gap);
        cell.add(PerceptionCard.stars(quality)).left().padRight(gap);
        cell.add(wrapped(AdviceWords.advice(a.trainer(), REASONS_SHOWN, facts, asks), verdictColour(a.trainer())))
                .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        cell.row();
        cell.add(com.rndmodgames.futtoboru.tables.player.Cards.dim(text("retained_voice_committee"))).left()
                .width(UiTheme.size("col.long")).padRight(gap);
        cell.add().colspan(2);
        cell.add(wrapped(AdviceWords.advice(a.committee(), REASONS_SHOWN, facts, asks), verdictColour(a.committee())))
                .left().width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest());
        cell.row();
        if (a.disagree()) {
            VisLabel mark = new WrapLabel(text("retained_advice_disagree"));
            mark.setName("advice-disagree");
            mark.setColor(UiTheme.color("state.warning"));
            cell.add(mark).colspan(4).left();
            cell.row();
        }
        return cell;
    }

    /** The register's column: the trainer's quality word, his stars and his verdict in a word ("good, keep") */
    private VisTable trainerWord(Player p, RetainedAdvice.Advice a) {
        VisTable t = new VisTable();
        t.setName("trainer-word");
        float gap = UiTheme.space("xs");
        Perception.Range quality = judges != null ? judges.quality(p) : Perception.UNSEEN;
        t.add(qualityWord(quality)).left().padRight(gap);
        t.add(PerceptionCard.stars(quality)).left().padRight(gap);
        if (a != null) {
            VisLabel verdict = WrapLabel.wrapped(AdviceWords.verdict(a.trainer().verdict(), a.trainer().wage())); // POL-23
            verdict.setColor(UiTheme.color(verdictColour(a.trainer())));
            t.add(verdict).left();
        }
        return t;
    }

    /** D46: the quality word in strong type ("good"), or "no opinion" muted */
    private static VisLabel qualityWord(Perception.Range r) {
        if (r == null || !r.seen()) {
            VisLabel none = new WrapLabel(text("perceive_no_opinion"));
            none.setColor(UiTheme.color("text.muted"));
            return none;
        }
        return PerceptionCard.strong(text(Perception.bandKey(r)));
    }

    private static String verdictColour(RetainedAdvice.Voice v) {
        return v.verdict() == RetainedAdvice.Verdict.LET_GO ? "state.negative"
                : v.verdict() == RetainedAdvice.Verdict.KEEP ? "state.positive" : "text.secondary";
    }

    private static VisLabel wrapped(String line, String colour) {
        VisLabel label = new WrapLabel(line);
        label.setWrap(true);
        label.setColor(UiTheme.color(colour));
        return label;
    }

    private static String text(String key) {
        return LanguageModLoader.getValue(key);
    }
}
