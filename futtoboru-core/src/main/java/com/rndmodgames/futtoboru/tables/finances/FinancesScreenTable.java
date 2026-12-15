package com.rndmodgames.futtoboru.tables.finances;

import java.math.BigDecimal;
import com.rndmodgames.futtoboru.ui.WrapLabel;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.finances.FinanceForecast;
import com.rndmodgames.futtoboru.engine.finances.FinanceWords;
import com.rndmodgames.futtoboru.engine.finances.TodayValue;
import com.rndmodgames.futtoboru.engine.finances.FriendlyGuarantee;
import com.rndmodgames.futtoboru.finances.Budget;
import java.time.LocalDateTime;
import java.util.List;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.utils.Align;
import com.kotcrab.vis.ui.widget.VisLabel;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.kotcrab.vis.ui.widget.VisTable;
import com.kotcrab.vis.ui.widget.VisTextButton;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubExpenses;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.FinanceEstimates;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.club.Cards;
import com.rndmodgames.futtoboru.ui.UiTheme;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * Finances Screen Table v1
 * 
 * Sources:
 * 
 *      - https://1.bp.blogspot.com/-3nyvCcmf3E4/WorvJ19hyEI/AAAAAAAAZmE/670HWamx3EQ1DOT1F999nHh7nIhqO0Y-gCLcBGAs/s1600/FM18-Money-Cheat-4.gif
 * 
 * @author Geomancer86
 */
public class FinancesScreenTable extends VisTable {

    /** FIX-INCOME: a difference under a penny is rounding, not a missing line */
    private static final BigDecimal PENNY = new BigDecimal("0.005");

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    /** ECO-06: the screen's sums are the club's books, read directly in its own money ("$1,250.50 m$n") */
    private String books(BigDecimal money) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club(), money);
    }

    private Club club() {
        return currentGame != null ? currentGame.getCurrentClub() : null;
    }

    /** UXP-08: where the helpers put what they build: the page itself, or one of its two columns */
    private VisTable page = this;
    private com.rndmodgames.futtoboru.menu.MainMenuManager menu;

    /** UXP-08: the menu, for the action card's way to the gate prices (the Fixtures page) */
    public void setMenuManager(com.rndmodgames.futtoboru.menu.MainMenuManager menu) {
        this.menu = menu;
    }

    // keep track for easy access
    Futtoboru game;
    SaveGame currentGame;
    
    // TODO: international formats in Settings Menu saved on User Properties File
    
    public FinancesScreenTable(Game parent) {
        
        // automatic vis spacing
        super(true);
        
        //
        this.game = ((Futtoboru) parent);
        this.currentGame = game.getSession().getGame();
    }
    
    /**
     * U-20 lane D: a summary card on top (the balance large in its state colour, the month's and the season's profit
     * or loss beside it), then income, expenditure, the wage bill and the budget as tables: the category labels dim,
     * the money right-aligned, each total on its own emphasised row.
     */
    public void updateDynamicComponents() {

        this.clear();
        this.top().left();
        page = this;

        Club club = game.getSession().getGame().getCurrentClub();
        if (club == null) {
            page.add(new WrapLabel(LanguageModLoader.getValue("finances_no_club"))).left().pad(UiTheme.space("lg")).row();
            return;
        }
        float gap = UiTheme.space("sm");
        VisTable left = new VisTable(); // UXP-08: the summary and the charts; the ledger beside them from 1600
        left.top().left();
        VisTable right = new VisTable();
        right.top().left();
        page.add(deskHead(club)).left().growX().pad(gap).row();
        page = left;

        // ======================================== SUMMARY
        page.add(Cards.heading(LanguageModLoader.getValue("finances_summary"), "title")).left().pad(gap).row();
        // FIN-WORDS (D46): the head line, health and wage bill in words + stars with a why
        page.add(FinanceReadout.card(FinanceWords.of(club, getCurrentSeasonStart()), true)).left().growX().pad(gap)
                .row();
        String priceText = currentGame != null && currentGame.getGameDate() != null // PRESS-FIN: prices since the start season
                ? com.rndmodgames.futtoboru.engine.messages.PriceLine.sinceOrNull(currentGame,
                        currentGame.getGameDate().toLocalDate(), LanguageModLoader::getValue) : null;
        if (priceText != null) {
            VisLabel prices = Cards.tinted(priceText, "text.secondary");
            prices.setName("finance-prices");
            prices.setWrap(true);
            page.add(prices).left().growX().padLeft(gap).padRight(gap).row();
        }
        page.add(summaryCard(club)).left().growX().pad(gap).row();
        com.rndmodgames.futtoboru.engine.finances.WageBudget wages = // MGR65-DESK: the board's wage budget
                com.rndmodgames.futtoboru.engine.finances.WageBudget.of(currentGame, club);
        if (wages != null) {
            VisLabel budget = new WrapLabel(LanguageModLoader.format("finances_wage_budget_line",
                    com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, wages.budget()), com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, wages.bill()),
                    LanguageModLoader.getValue(wages.over() ? "finances_wage_budget_over"
                            : "finances_wage_budget_within"))
                    // FIX-REV3-MONEY (REV3-01): what it is reckoned on, as the chairman's letter says
                    + (wages.basisKey() != null ? " " + LanguageModLoader.getValue(wages.basisKey()) : ""));
            budget.setName(WAGE_BUDGET_NAME);
            page.add(budget).left().growX().minWidth(WrapLabel.narrowest()).padLeft(gap).padRight(gap).row();
            String boardWhy = boardWagesMark(club); // SEEN-M1
            if (boardWhy != null) {
                page.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated(boardWhy)).left().padLeft(gap).row();
            }
            VisLabel keeping = WrapLabel.wrapped(wages.keepingLine(club)); // FIX-REV88-09b: words and stars
            keeping.setName(WAGE_KEEPING_NAME);
            keeping.setColor(UiTheme.color(wages.over() ? "state.negative" : "state.positive"));
            page.add(keeping).left().growX().minWidth(WrapLabel.narrowest()).padLeft(gap).padRight(gap).row();
            java.math.BigDecimal transfers = // GP-09a: the transfer budget beside it, shaped by the chairman's trait
                    com.rndmodgames.futtoboru.engine.finances.TransferBudget.of(currentGame, club);
            if (transfers != null) {
                VisLabel line = WrapLabel.wrapped(LanguageModLoader.format(committeeKey(club, "finances_transfer_budget_line"),
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, transfers),
                        LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.club.BoardAsks.key(com.rndmodgames.futtoboru.engine.club.BoardAsks.TRAIT_PREFIX,
                                com.rndmodgames.futtoboru.engine.club.BoardTraits.chairmanOf(club)))));
                line.setName(TRANSFER_BUDGET_NAME);
                page.add(line).left().growX().minWidth(WrapLabel.narrowest()).padLeft(gap).padRight(gap).row();
                page.add(purseCard(club)).left().growX().padLeft(gap).padRight(gap).row(); // GP-09b
            }
        }
        page.add(seasonForecastCard(club)).left().growX().pad(gap).row(); // GP-11
        page.add(forecastCard(club)).left().growX().pad(gap).row(); // FIN-02
        page.add(WeeklyChart.card(club, getCurrentSeasonStart(), currentGame.getGameDate())).left().growX().pad(gap)
                .row(); // FIN-CHART
        page.add(travelPolicyCard(club)).left().growX().pad(gap).row(); // TRAVEL-01
        VisTable menExpenses = menExpensesCard(club); // SCOT-PLAY-2: a strictly amateur Scottish club only
        if (menExpenses != null) {
            page.add(menExpenses).left().growX().pad(gap).row();
        }
        VisTable members = membersCard(club); // ECO-15: socios and election risk, or the board's loans and dividend
        if (members != null) {
            page.add(members).left().growX().pad(gap).row();
        }

        // ======================================== INCOME
        page = right;
        section(LanguageModLoader.getValue("finances_income_season"));
        sub(LanguageModLoader.getValue("finances_match_income"));
        VisTable income = new VisTable(true);
        income.add(Cards.header(LanguageModLoader.getValue("finances_match_type"))).left().minWidth(UiTheme.size("col.wide"));
        moneyHeader(income, LanguageModLoader.getValue("finances_revenue"));
        moneyHeader(income, LanguageModLoader.getValue("finances_avg_attendance"));
        moneyHeader(income, LanguageModLoader.getValue("finances_matches"));
        income.row();
        String gate = gateMark(club); // HON-a
        // FIX-INCOME (bug 8): away ties count in Matches ("0 + 1 away"): the gate is the home club's
        displayMatchIncomeRow(income, LanguageModLoader.getValue("finances_league_matches"),
                calculateMatchIncomeStats(club, Match.LEAGUE_MATCH), awayPlayed(club, Match.LEAGUE_MATCH), gate);
        displayMatchIncomeRow(income, LanguageModLoader.getValue("finances_cup_matches"),
                calculateMatchIncomeStats(club, Match.CUP_MATCH), awayPlayed(club, Match.CUP_MATCH), gate);
        displayMatchIncomeRow(income, LanguageModLoader.getValue("finances_friendly_matches"),
                calculateMatchIncomeStats(club, Match.FRIENDLY_MATCH), awayPlayed(club, Match.FRIENDLY_MATCH), gate);
        // CONT-14: each continental cup has its own line, by name (its gates are out of the cup row)
        for (String competition : continentalNames(club)) {
            displayMatchIncomeRow(income, competition, calculateMatchIncomeStats(club, Match.CUP_MATCH, competition), 0, gate);
        }
        // FIX-INCOME (playtest 4 Dec, bug 6): the rows add up to the total: tickets already sold for a home match
        // still to come, and any match of another kind, were in the total but in no row
        BigDecimal[] rest = aheadAndOther(club);
        if (rest[1].signum() != 0) {
            category(income, LanguageModLoader.getValue("finances_other_matches"));
            amount(income, rest[1], null);
            amount(income, "-", null);
            amount(income, "-", null);
            income.row();
        }
        if (rest[0].signum() != 0) {
            category(income, LanguageModLoader.getValue("finances_tickets_ahead"));
            amount(income, rest[0], null);
            amount(income, "-", null);
            amount(income, "-", null);
            income.row();
        }
        BigDecimal matchDay = calculateMatchDayIncome(club);
        totalRow(income, LanguageModLoader.getValue("finances_total_match_income"), matchDay, null, 4);
        page.add(income).left().pad(gap).row();
        VisLabel awayNote = Cards.prose(LanguageModLoader.getValue("finances_away_note"), "text.secondary");
        awayNote.setName("finance-away-note");
        page.add(awayNote).left().padLeft(gap).padRight(gap).row();
        // GATE65-01: what the gate rules took and gave this season (levy, visitors' shares), when any rule ran
        com.rndmodgames.futtoboru.engine.finances.GateRuleTotals rules =
                com.rndmodgames.futtoboru.engine.finances.GateRuleTotals.of(club, getCurrentSeasonStart(), null);
        if (!rules.isEmpty()) {
            VisLabel gateRules = Cards.prose(LanguageModLoader.format("finances_gate_rules", books(rules.levy()),
                    books(rules.shareGiven()), books(rules.shareTaken())), "text.secondary");
            gateRules.setName("finance-gate-rules-line");
            page.add(gateRules).left().padLeft(gap).padRight(gap).row();
        }

        // G-13: friendly guarantees, season and month; then the season's whole income
        LocalDateTime monthStart = currentGame.getGameDate().toLocalDate().withDayOfMonth(1).atStartOfDay();
        VisTable ledger = new VisTable(true);
        String guaranteeWhy = guaranteeMark(club); // SEEN-M1: the guarantee is a game estimate where the economy is
        guaranteeRow(ledger, "finances_guarantees_received", FriendlyGuarantee.received(club, getCurrentSeasonStart()),
                FriendlyGuarantee.received(club, monthStart), "state.positive", guaranteeWhy);
        guaranteeRow(ledger, "finances_guarantees_paid", FriendlyGuarantee.paid(club, getCurrentSeasonStart()),
                FriendlyGuarantee.paid(club, monthStart), "state.negative", guaranteeWhy);
        // BUG-09: the prize money and the members' subscriptions (season)
        plainRow(ledger, "finances_income_prize", club.getSeasonPrizeIncome());
        plainRow(ledger, "finances_income_subscriptions", seasonSubscriptions(club), gateMark(club)); // SEEN-67
        // ECO-15: a member club's socio dues, booked monthly
        BigDecimal dues = com.rndmodgames.futtoboru.engine.finances.MemberClubs.duesSince(club, getCurrentSeasonStart());
        if (dues.signum() != 0 || memberRow(club) != null) {
            category(ledger, LanguageModLoader.getValue("eco15_finances_dues"));
            VisLabel d = hover(new WrapLabel(books(dues)), dues);
            d.setName(DUES_ROW);
            d.setAlignment(Align.right);
            if (dues.signum() != 0) {
                d.setColor(UiTheme.color("state.positive"));
            }
            ledger.add(d).right().minWidth(moneyMin(d));
            ledger.row();
        }
        // MONEY-EVENTS: a dated real grant, as its own line (the loan shows under the debts)
        BigDecimal grants = com.rndmodgames.futtoboru.engine.finances.MoneyEvents.receivedSince(club,
                getCurrentSeasonStart());
        if (grants.signum() != 0) {
            VisLabel g = hover(new WrapLabel(books(grants)), grants);
            g.setName(MONEY_EVENT_ROW);
            g.setAlignment(Align.right);
            g.setColor(UiTheme.color("state.positive"));
            category(ledger, LanguageModLoader.getValue("money_event_finances_line"));
            ledger.add(g).right().minWidth(moneyMin(g));
            ledger.row();
        }
        // FIX-LEDGER: one-off income (fines paid by the men, fees repaid, fees received)
        plainRow(ledger, "finances_income_other", seasonOtherIncome(club));
        // FIX-INCOME (bug 8): whatever the club booked as income this season and no line above names shows itself,
        // so the lines always add up to Total Income
        BigDecimal listed = matchDay.add(FriendlyGuarantee.received(club, getCurrentSeasonStart()))
                .add(nz(club.getSeasonPrizeIncome())).add(seasonSubscriptions(club)).add(seasonOtherIncome(club))
                .add(dues).add(grants);
        BigDecimal unlisted = nz(club.getSeasonIncome()).subtract(listed);
        if (unlisted.abs().compareTo(PENNY) >= 0) {
            plainRow(ledger, "finances_unitemised_receipts", unlisted);
        }
        totalRow(ledger, LanguageModLoader.getValue("finances_total_income"), club.getSeasonIncome(),
                null, 3);
        page.add(ledger).left().pad(gap).row();
        // GATE-02: the season tickets sold at the start of the season (in other income), and who passes the gate free
        VisLabel tickets = Cards.tinted(com.rndmodgames.futtoboru.engine.finances.SeasonTickets.line(club,
                currentGame.getGameDate().toLocalDate()), "text.secondary");
        tickets.setName("finance-tickets");
        sourceOfEconomy(tickets, club); // FILLER-MARK: where the season-ticket price comes from
        tickets.setWrap(true);
        page.add(tickets).left().growX().padLeft(gap).padRight(gap).row();
        // POL-07: the season's fees that crossed moneys, ours in normal type and theirs in small
        VisTable fees = feesAcrossMoneys(club);
        if (fees != null) {
            page.add(fees).left().padLeft(gap).padRight(gap).row();
        }
        // POL-09: the pools and television money still to come at season end, from last year's share
        VisLabel coming = distributionForecast(club);
        if (coming != null) {
            page.add(coming).left().growX().padLeft(gap).padRight(gap).row();
        }
        // VH-4b: what illness, hurt and drink did to the books, in words (doctor's bills, fines, wages to men abed)
        String vices = vicesLine(club);
        if (vices != null) {
            VisLabel v = Cards.tinted(vices, "text.secondary");
            v.setName("finance-vices");
            v.setWrap(true);
            page.add(v).left().growX().padLeft(gap).padRight(gap).row();
        }

        // ======================================== EXPENDITURE
        section(LanguageModLoader.getValue("finances_expenditure_season"));
        sub(LanguageModLoader.getValue("finances_expense_breakdown"));
        ExpenseBreakdown breakdown = calculateExpenseBreakdown(club);
        VisTable expenses = new VisTable(true);
        expenses.add(Cards.header(LanguageModLoader.getValue("finances_category"))).left().minWidth(UiTheme.size("col.xwide"));
        moneyHeader(expenses, LanguageModLoader.getValue("finances_amount"));
        expenses.row();
        // HON-a: a row built from placeholder rules, fares, wages or gate figures carries a quiet "estimated" mark
        String running = estimateMark(FinanceEstimates.runningCosts(gameData()), "record_estimated_costs_tip");
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_stadium_maintenance"), breakdown.stadiumMaintenance, running);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_pitch_maintenance"), breakdown.pitchMaintenance, running);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_materials"), breakdown.materialsEquipment, running);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_staff_wages"), breakdown.staffWages, running);
        // BUG-10: the secretary's salary, every week
        postLabel = com.rndmodgames.futtoboru.engine.club.RoleTitles.shown(currentGame, club());
        displayExpenseRow(expenses, postLabel, breakdown.secretaryWage,
                estimateMark(FinanceEstimates.secretary(gameData()), "record_estimated_costs_tip"));
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_administrative"), breakdown.administrativeExpenses, running);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_stadium_rent"), breakdown.stadiumRent);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_other"), breakdown.otherExpenses);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_interest"), breakdown.interest);
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_player_wages"), breakdown.playerWages, wageMark(club));
        if (breakdown.menExpenses.signum() != 0 || menExpensesApply(club)) { // SCOT-PLAY-2: amateur Scots' expenses
            displayExpenseRow(expenses, LanguageModLoader.getValue("scotplay2_finances_men_expenses"),
                    breakdown.menExpenses);
        }
        // FIX-INCOME (bug 8): the journeys and the friendly guarantees paid were in the season's expenditure but in
        // no row; whatever else the club booked shows as its own line, so the rows add up to the total
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_expense_travel"), breakdown.travel,
                estimateMark(FinanceEstimates.fares(gameData()), "record_estimated_fares_tip"));
        BigDecimal guaranteesPaid = FriendlyGuarantee.paid(club, getCurrentSeasonStart());
        displayExpenseRow(expenses, LanguageModLoader.getValue("finances_expense_guarantees"), guaranteesPaid,
                guaranteeMark(club)); // SEEN-M1
        // MONEY-EVENTS-b: a loan repayment is an expense line of its own
        BigDecimal loanRepaid = com.rndmodgames.futtoboru.engine.finances.MoneyEvents.repaidSince(club,
                getCurrentSeasonStart());
        if (loanRepaid.signum() != 0) {
            namedRow(expenses, MONEY_EVENT_REPAID_ROW, LanguageModLoader.getValue("money_event_repaid"), loanRepaid);
        }
        BigDecimal seasonExpenditure = nz(club.getSeasonExpenditure());
        BigDecimal unlistedPaid = seasonExpenditure.subtract(breakdown.getTotal()).subtract(guaranteesPaid)
                .subtract(loanRepaid);
        if (unlistedPaid.abs().compareTo(PENNY) >= 0) {
            displayExpenseRow(expenses, LanguageModLoader.getValue("finances_unitemised_payments"), unlistedPaid);
        }
        BigDecimal totalExpenditure = seasonExpenditure;
        totalRow(expenses, LanguageModLoader.getValue("finances_total_expenditure"), totalExpenditure,
                totalExpenditure.signum() > 0 ? "state.negative" : null, 2);
        page.add(expenses).left().pad(gap).row();

        // G-04: what the engagements cost each week
        displayWageBill(club);

        // G-12: the season's budget against what happened, and the debt
        displayBudget(club);

        page = this;
        if (com.rndmodgames.futtoboru.ui.UiScale.isWide()) { // 1600 design pixels and more: the ledger beside the charts
            VisTable body = new VisTable();
            body.top().left();
            body.add(left).top().left().growX().uniformX().padRight(UiTheme.space("lg"));
            body.add(right).top().left().growX().uniformX();
            body.setName(BODY_NAME);
            page.add(body).left().growX().row();
        } else {
            page.add(left).left().growX().row();
            page.add(right).left().growX().row();
        }
    }

    public static final String BODY_NAME = "uxp08.body";

    /** UXP-08: the action card and the summary strip */
    private VisTable deskHead(Club club) {
        FinanceWords.Reading reading = FinanceWords.of(club, getCurrentSeasonStart());
        boolean askAvailable = false;
        boolean purseSpent = false;
        if (currentGame.getGameDate() != null && club.getBoard() != null) {
            com.rndmodgames.futtoboru.engine.finances.TransferBudget.Purse purse =
                    com.rndmodgames.futtoboru.engine.finances.TransferBudget.purse(currentGame, club,
                            DatabaseLoader.getInstance().getGameData());
            askAvailable = purse != null && club.getBoard().getMoneyAskedSeason() != com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                    .footballYear(currentGame.getGameDate());
            purseSpent = purse != null && purse.left().signum() <= 0;
        }
        VisTable head = new VisTable(true);
        head.top().left();
        head.add(FinanceDesk.actions(com.rndmodgames.futtoboru.tables.club.ClubActions.bodyWord(currentGame, club),
                reading.health(), askAvailable, purseSpent, calculateMatchDayIncome(club), club.getSeasonIncome(),
                () -> askMoney(club), () -> {
                    if (menu != null) {
                        menu.setActiveMainScreen(com.rndmodgames.futtoboru.menu.GameScreenId.SCHEDULE);
                    }
                })).left().growX().row();
        com.rndmodgames.futtoboru.engine.finances.WageBudget wages = com.rndmodgames.futtoboru.engine.finances.WageBudget
                .of(currentGame, club);
        head.add(FinanceDesk.strip(club, currentGame.getGameDate(), getCurrentSeasonStart(), balanceBlock(club), wages,
                ContractTerms.wageBill(club, false), reading.wageBill(), boardWagesMark(club))).left().growX().row();
        return head;
    }

    /** UXP-08: the chairman is asked for money for a signing (once a football year, the same as the purse's button) */
    private void askMoney(Club club) {
        com.rndmodgames.futtoboru.engine.finances.TransferBudget.request(currentGame, club,
                com.rndmodgames.futtoboru.engine.finances.TransferBudget.MONEY, DatabaseLoader.getInstance().getGameData(),
                game != null && game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null);
        updateDynamicComponents();
    }

    // ------------------------------------------------------------------ U-20 lane D: layout helpers

    /** FIN-WORDS: today's value of {@code money} on hover when the player turned it on (off by default) */
    private <T extends com.badlogic.gdx.scenes.scene2d.Actor> T hover(T label, BigDecimal money) {
        if (money != null && currentGame != null && currentGame.getGameDate() != null) {
            com.rndmodgames.futtoboru.ui.UiTooltips.tipText(label,
                    TodayValue.hover(com.rndmodgames.futtoboru.engine.finances.BookMoney.toPounds(club(), money), currentGame.getGameDate().getYear()));
        }
        return label;
    }

    /**
     * ARG-PLAY-4 (D71 Q3): under {@code money}, a faint "(about £98)" at the era rate in a non-£ career with the option
     * on; nothing in a £ career
     */
    private void poundLine(VisTable t, String name, BigDecimal money) {
        String line = currentGame == null || currentGame.getGameDate() == null ? null
                : com.rndmodgames.futtoboru.engine.finances.CareerCurrency.referenceLine(
                        com.rndmodgames.futtoboru.engine.finances.BookMoney.amount(club(), money), currentGame.getGameDate().toLocalDate()); // ECO-06: from the books
        if (line != null) {
            com.rndmodgames.futtoboru.ui.WrapLabel l = new com.rndmodgames.futtoboru.ui.WrapLabel(line); // short: wrap stays off (a wrapped label in a bare cell widened the column)
            l.setColor(UiTheme.color("text.secondary"));
            l.setName(name);
            t.row();
            t.add(l).left();
        }
    }

    /**
     * POL-09: "Pools and television money, paid in June: about £X (last season's share)", or null when the League pays
     * none in this era or this season's money is already in the books. A first season without history says the figure
     * is a rough one (placeholder, D30).
     */
    VisLabel distributionForecast(Club club) {
        if (club == null || currentGame == null || currentGame.getGameDate() == null) {
            return null;
        }
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues.of(currentGame, club);
        if (league == null || league.getDataId() == null) {
            return null;
        }
        java.time.LocalDate today = currentGame.getGameDate().toLocalDate();
        int season = SeasonCalendar.playedSeasonOf(today,
                com.rndmodgames.futtoboru.engine.season.Leagues.calendarCountry(league));
        java.time.LocalDate due = null;
        if (league.getEditions() != null) {
            for (com.rndmodgames.futtoboru.data.CompetitionEdition ed : league.getEditions()) {
                if (ed != null && ed.getStartDate() != null && ed.getEndDate() != null
                        && ed.getStartDate().getYear() == season) {
                    due = ed.getEndDate().toLocalDate();
                }
            }
        }
        int members = league.getLeagueClubs() != null ? league.getLeagueClubs().size() : 0;
        com.rndmodgames.futtoboru.engine.finances.DistributionForecast.Forecast f =
                com.rndmodgames.futtoboru.engine.finances.DistributionForecast.of(club, league.getDataId(), season,
                        getCurrentSeasonStart(),
                        due, com.rndmodgames.futtoboru.engine.finances.LeagueDistributions.series(), members);
        if (f == null) {
            return null;
        }
        String money = com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, f.books());
        String key = (f.due() != null ? "pol09_finances_coming" : "pol09_finances_coming_end")
                + (f.lastYear() ? "" : "_rough");
        String text = f.due() != null
                ? LanguageModLoader.format(key, com.rndmodgames.futtoboru.engine.messages.MessageManager
                        .monthName(f.due().getMonthValue()), money)
                : LanguageModLoader.format(key, money);
        VisLabel l = Cards.tinted(text, "text.secondary");
        l.setName("finance-distribution-forecast");
        l.setWrap(true);
        return l;
    }

    /**
     * POL-07: this season's transfer fees that crossed moneys, one row each: who the other club was, our side of the
     * fee in normal type and theirs after it in small type (as the fee passed, at the rate of its day). Null when
     * there were none.
     */
    VisTable feesAcrossMoneys(Club club) {
        if (club == null || club.getId() == null || currentGame == null) {
            return null;
        }
        LocalDateTime seasonStart = getCurrentSeasonStart();
        VisTable t = null;
        for (com.rndmodgames.futtoboru.data.recruitment.Approach a : currentGame.getApproaches()) {
            if (a == null || a.getFeeOriginal() == null || a.getFeeCurrency() == null
                    || a.getFeeReceivedCurrency() == null || a.getFeeRate() == null
                    || a.getFeeAgreed() == null || a.getFeeAgreed().isBefore(seasonStart)) {
                continue;
            }
            boolean bought = club.getId().equals(a.getClub());
            if (!bought && !club.getId().equals(a.getOwnClub())) {
                continue;
            }
            Club other = currentGame.getClubById(bought ? a.getOwnClub() : a.getClub());
            java.time.LocalDate day = a.getFeeAgreed().toLocalDate();
            BigDecimal original = a.getFeeOriginal();
            BigDecimal received = original.multiply(a.getFeeRate()).setScale(2, java.math.RoundingMode.HALF_UP);
            com.rndmodgames.futtoboru.engine.finances.Amount paid = com.rndmodgames.futtoboru.engine.finances.Amount
                    .of(original, a.getFeeCurrency());
            com.rndmodgames.futtoboru.engine.finances.Amount got = com.rndmodgames.futtoboru.engine.finances.Amount
                    .of(received, a.getFeeReceivedCurrency());
            com.rndmodgames.futtoboru.engine.finances.ForeignMoney pair = bought
                    ? com.rndmodgames.futtoboru.engine.finances.ForeignMoney.of(paid, got, day)
                    : com.rndmodgames.futtoboru.engine.finances.ForeignMoney.of(got, paid, day);
            if (pair == null) {
                continue;
            }
            if (t == null) {
                t = new VisTable(true);
                VisLabel head = Cards.tinted(LanguageModLoader.getValue("pol07_finances_fees"), "text.secondary");
                head.setName("finance-fees-head");
                t.add(head).left().colspan(2).row();
            }
            VisLabel who = Cards.tinted(LanguageModLoader.format(
                    bought ? "pol07_finances_fee_bought" : "pol07_finances_fee_sold",
                    other != null ? other.getName() : ""), "text.secondary");
            t.add(who).left().minWidth(UiTheme.size("col.xwide"));
            t.add(com.rndmodgames.futtoboru.tables.ForeignMoneyCell.of(pair.ours(), pair,
                    UiTheme.size("col.xwide") * 2)).left().row();
        }
        return t;
    }

    /** FILLER-MARK: the game data the world was built from (null in a bare test world) */
    private com.rndmodgames.futtoboru.system.data.GameData gameData() {
        return game.getSession().database() == null ? null : game.getSession().database().getGameData();
    }

    /** FILLER-MARK: the source line of the club's economy (admission, subscriptions) on {@code label} */
    private void sourceOfEconomy(VisLabel label, Club club) {
        if (currentGame != null && currentGame.getGameDate() != null) {
            com.rndmodgames.futtoboru.data.ClubEconomy e = com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(
                    currentGame, club, currentGame.getGameDate().toLocalDate());
            com.rndmodgames.futtoboru.ui.FillerMark.source(label, e.getConfidence(), e.getSources());
        }
    }

    /** UX-03: label keys of this screen whose words carry a short tip, tip key = "tip_ux_" + label key */
    public static final java.util.List<String> TIPPED_LABELS = java.util.List.of("finances_balance", "finances_profit_month",
            "finances_profit_season", "finances_income_season", "finances_expenditure_season", "finances_match_income",
            "finances_avg_attendance", "finances_revenue", "finances_stadium_maintenance", "finances_pitch_maintenance",
            "finances_materials", "finances_staff_wages", "finances_expense_secretary", "finances_administrative",
            "finances_stadium_rent", "finances_other", "finances_interest", "finances_player_wages", "finances_wage_bill",
            "finances_budget", "finances_budget_season_col", "finances_budget_to_date", "finances_budget_actual",
            "finances_debt", "finances_debt_bank", "finances_debt_patrons", "finances_debt_facility",
            "finances_forecast_heading");

    /** UX-03: the tip of the words {@code text} when they are the label of one of {@link #TIPPED_LABELS} */
    private static <T extends com.badlogic.gdx.scenes.scene2d.Actor> T tipped(T actor, String text) {
        String plain = bare(text);
        if (postLabel != null && plain.equals(bare(postLabel))) {
            return com.rndmodgames.futtoboru.ui.UiTooltips.tip(actor, "tip_ux_finances_expense_secretary");
        }
        for (String key : TIPPED_LABELS) {
            if (bare(LanguageModLoader.getValue(key)).equals(plain)) {
                return com.rndmodgames.futtoboru.ui.UiTooltips.tip(actor, "tip_ux_" + key);
            }
        }
        return actor;
    }

    /** REV65-03: the shown title of the club's top post, the label of the secretary expense row */
    private static String postLabel;

    private static String bare(String label) {
        String s = label == null ? "" : label.trim();
        return s.endsWith(":") ? s.substring(0, s.length() - 1) : s;
    }

    /** the token of an amount: green when it is a gain (or nothing), red when a loss */
    static String stateToken(BigDecimal amount) {
        return amount != null && amount.signum() < 0 ? "state.negative" : "state.positive";
    }

    /** the balance large in its state colour, with its quiet lines (UXP-08: the first cell of the summary strip) */
    private VisTable balanceBlock(Club club) {
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        VisTable left = new VisTable();
        left.top().left();
        left.add(tipped(Cards.header(bare(LanguageModLoader.getValue("finances_balance"))), "finances_balance")).left().row();
        VisLabel balanceLabel = hover(new WrapLabel(books(balance)), balance);
        balanceLabel.setFontScale(UiTheme.fontScale("display"));
        balanceLabel.setUserObject(com.rndmodgames.futtoboru.ui.shell.ShellSkin.MONEY); // QOL2-U5: lowercase s and d
        balanceLabel.setColor(UiTheme.color(stateToken(balance)));
        // SEEN-67 (D30): the opening balance is a placeholder in the start packs; the quiet mark stays beside it
        if (com.rndmodgames.futtoboru.ui.RecordMarks.enabled()
                && FinanceEstimates.openingBalance(gameData(), club.getDataId())) {
            left.add(balanceLabel).left().row();
            left.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated("record_estimated_balance_tip")).left();
        } else {
            left.add(balanceLabel).left();
        }
        poundLine(left, "finance-pound-line", balance);
        // ARG-PLAY-4 (D71 Q3): a paper-money country's gold premium of the day, "Gold at 3.2"
        java.time.LocalDate today = currentGame == null || currentGame.getGameDate() == null ? null
                : currentGame.getGameDate().toLocalDate();
        String gold = com.rndmodgames.futtoboru.engine.finances.GoldPremium.note(today == null ? null
                : com.rndmodgames.futtoboru.engine.finances.GoldPremium.shownOn(club.getCountry(), today)); // ARGREV-14: no gold line past the series
        if (gold != null) {
            VisLabel goldLine = Cards.tinted(gold, "text.secondary");
            goldLine.setName("finance-gold-line");
            left.row();
            left.add(goldLine).left();
        }
        return left;
    }

    /** the summary card: the month's and the season's profit or loss */
    private VisTable summaryCard(Club club) {
        VisTable card = Cards.card();
        BigDecimal month = club.getMonthIncome().subtract(club.getMonthExpenditure());
        BigDecimal season = club.getSeasonIncome().subtract(club.getSeasonExpenditure());
        card.add(stat(LanguageModLoader.getValue("finances_profit_month"), month)).left().top()
                .padRight(UiTheme.space("xl"));
        card.add(stat(LanguageModLoader.getValue("finances_profit_season"), season)).left().top();
        return card;
    }

    /** TRAVEL-01: name of the standing travel policy button, for the flow test */
    public static final String WAGE_BUDGET_NAME = "finance-wage-budget";
    public static final String TRANSFER_BUDGET_NAME = "finance-transfer-budget";
    public static final String PURSE_NAME = "finance-purse";
    static final String ASK_PREFIX = "finances_ask_";
    public static final String ASK_MONEY_NAME = "finance-ask-money";
    public static final String ASK_GROUND_NAME = "finance-ask-ground";

    /**
     * FIX-REV88-B (REV88-01): a club run by a members' committee (1888) reads the committee's words ({@code <key>_committee},
     * a President, no chairman or directors); a board or comisión club keeps the key and its country overrides.
     */
    String committeeKey(Club club, String key) {
        return key + committeeSuffix(club, key);
    }

    private String committeeSuffix(Club club, String key) {
        boolean committee = com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.MEMBERS_COMMITTEE
                .equals(com.rndmodgames.futtoboru.engine.committee.CommitteeBodies.kindOf(currentGame, club));
        return committee && LanguageModLoader.hasValue(key + "_committee") ? "_committee" : "";
    }

    /** GP-09b: what is left of the purse, and the two asks of the chairman (more money for a signing, the ground) */
    private VisTable purseCard(Club club) {
        com.rndmodgames.futtoboru.system.data.GameData data = DatabaseLoader.getInstance().getGameData();
        com.rndmodgames.futtoboru.engine.finances.TransferBudget.Purse purse =
                com.rndmodgames.futtoboru.engine.finances.TransferBudget.purse(currentGame, club, data);
        VisTable t = new VisTable(true);
        java.time.LocalDate day = currentGame.getGameDate().toLocalDate();
        VisLabel line = WrapLabel.wrapped(LanguageModLoader.format("finances_purse_line",
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, com.rndmodgames.futtoboru.engine.finances.BookMoney
                        .toBooks(club, purse.spent(), day)),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, com.rndmodgames.futtoboru.engine.finances.BookMoney
                        .toBooks(club, purse.left().max(java.math.BigDecimal.ZERO), day))));
        line.setName(PURSE_NAME);
        t.add(line).left().growX().colspan(2).minWidth(WrapLabel.narrowest()).row();
        for (String kind : new String[] { com.rndmodgames.futtoboru.engine.finances.TransferBudget.MONEY,
                com.rndmodgames.futtoboru.engine.finances.TransferBudget.GROUND }) {
            com.rndmodgames.futtoboru.data.BoardBook book = club.getBoard();
            boolean money = com.rndmodgames.futtoboru.engine.finances.TransferBudget.MONEY.equals(kind);
            int asked = money ? book.getMoneyAskedSeason() : book.getGroundAskedSeason();
            boolean done = asked == com.rndmodgames.futtoboru.engine.committee.CommitteeManager
                    .footballYear(currentGame.getGameDate());
            String askText = LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.club.BoardAsks.key(ASK_PREFIX, kind)
                    + committeeSuffix(club, ASK_PREFIX + kind));
            VisTextButton ask = new VisTextButton(askText);
            ask.setName(money ? ASK_MONEY_NAME : ASK_GROUND_NAME);
            ask.setDisabled(done);
            com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(ask, "tip_help_board_ask_done", null); // HELP-CTX-02
            ask.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    if (!ask.isDisabled()) {
                        com.rndmodgames.futtoboru.engine.finances.TransferBudget.request(currentGame, club, kind, data,
                                game != null && game.getGameEngine() != null ? game.getGameEngine().getMessageManager() : null);
                        updateDynamicComponents();
                    }
                }
            });
            t.add(ask).left();
            String last = book.getLastRequest();
            if (done && last != null && last.startsWith(kind + ":")) {
                t.add(new WrapLabel(LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.club.BoardAsks.key(ASK_PREFIX, last.replace(':', '_')) + committeeSuffix(club, ASK_PREFIX + last.replace(':', '_'))))).left().growX();
            }
            t.row();
        }
        return t;
    }
    public static final String TRAVEL_POLICY_NAME = "finance-travel-policy";

    /**
     * TRAVEL-01: the club's usual way of going to an away match; a press goes to the next policy (the secretary's own
     * choice by distance and means, then each plan). The match card can still change it for one match.
     */
    private VisTable travelPolicyCard(Club club) {
        VisTable card = Cards.card();
        Cards.section(card, LanguageModLoader.getValue("finances_travel_policy"), 2);
        java.util.List<com.rndmodgames.futtoboru.engine.travel.TravelPlan> plans =
                com.rndmodgames.futtoboru.engine.travel.TravelPlan.all();
        com.rndmodgames.futtoboru.engine.travel.TravelPlan now =
                com.rndmodgames.futtoboru.engine.travel.TravelPlan.decode(club.getTravelPolicy());
        String label = LanguageModLoader.getValue(now == null ? "travel_policy_auto" : now.nameKey());
        com.kotcrab.vis.ui.widget.VisTextButton button = new com.kotcrab.vis.ui.widget.VisTextButton(label);
        button.setName(TRAVEL_POLICY_NAME);
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                int next = now == null ? 0 : plans.indexOf(now) + 1;
                club.setTravelPolicy(next >= plans.size() ? null : plans.get(next).encode());
                updateDynamicComponents();
            }
        });
        card.add(button).left();
        VisLabel hint = new WrapLabel(LanguageModLoader.getValue("finances_travel_policy_hint"));
        hint.setWrap(true);
        hint.setColor(UiTheme.color("text.secondary"));
        card.add(hint).left().growX().padLeft(UiTheme.space("sm"));
        return card;
    }

    /** SCOT-PLAY-2: names of the men's expenses card, its why line and its two choices, for the layout test */
    public static final String MEN_EXPENSES_NAME = "finance-men-expenses";
    public static final String MEN_EXPENSES_WHY = "finance-men-expenses-why";
    public static final String MEN_EXPENSES_STRICT = "finance-expenses-strict";
    public static final String MEN_EXPENSES_GENEROUS = "finance-expenses-generous";

    /** SCOT-PLAY-2: true when the club pays its men expenses under a strictly amateur body today */
    private boolean menExpensesApply(Club club) {
        return currentGame != null && currentGame.getGameDate() != null
                && com.rndmodgames.futtoboru.engine.era.AmateurExpenses.applies(currentGame, club,
                        currentGame.getGameDate().toLocalDate());
    }

    /**
     * SCOT-PLAY-2: what the club pays its men in "expenses" while its body allows no wages, why, and the choice:
     * true travel only (cheap; the men grumble and England tempts them more) or lost time paid generously (dear; the
     * men are content and refuse English offers more often). Null for any other club.
     */
    private VisTable menExpensesCard(Club club) {
        if (!menExpensesApply(club)) {
            return null;
        }
        String policy = com.rndmodgames.futtoboru.engine.era.AmateurExpenses.policyOf(currentGame, club);
        int men = com.rndmodgames.futtoboru.engine.era.AmateurExpenses.menPaid(club);
        int perMan = com.rndmodgames.futtoboru.engine.era.AmateurExpenses.pencePerMan(policy);
        BigDecimal week = BigDecimal.valueOf((long) perMan * men).divide(BigDecimal.valueOf(240), 2,
                java.math.RoundingMode.HALF_UP);
        String body = com.rndmodgames.futtoboru.engine.era.Amateurism.bodyName(currentGame, club);
        VisTable card = Cards.card();
        card.setName(MEN_EXPENSES_NAME);
        Cards.section(card, LanguageModLoader.getValue("scotplay2_expenses_heading"), 2);
        // ECO-06: the amounts are worked out in engine pounds and shown in the club's own money
        VisLabel why = new WrapLabel(LanguageModLoader.format("scotplay2_expenses_why",
                LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.era.AmateurExpenses.nameKey(policy)),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pence(perMan))),
                GameFormat.integer(men),
                com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, week)),
                body != null ? body : "SFA")
                + " " + LanguageModLoader.getValue(com.rndmodgames.futtoboru.engine.era.AmateurExpenses.whyKey(policy)));
        why.setWrap(true);
        why.setColor(UiTheme.color("text.secondary"));
        why.setName(MEN_EXPENSES_WHY);
        card.add(why).left().growX().colspan(2).row();
        VisTable buttons = new VisTable(true);
        buttons.add(policyButton(club, com.rndmodgames.futtoboru.engine.era.AmateurExpenses.STRICT, policy,
                MEN_EXPENSES_STRICT, "scotplay2_expenses_strict",
                "scotplay2_expenses_strict_tip")).left();
        buttons.add(policyButton(club, com.rndmodgames.futtoboru.engine.era.AmateurExpenses.GENEROUS, policy,
                MEN_EXPENSES_GENEROUS, "scotplay2_expenses_generous",
                "scotplay2_expenses_generous_tip")).left();
        card.add(buttons).left().colspan(2).row();
        return card;
    }

    private com.kotcrab.vis.ui.widget.VisTextButton policyButton(Club club, String policy, String current, String name,
            String key, String tipKey) {
        int perMan = com.rndmodgames.futtoboru.engine.era.AmateurExpenses.pencePerMan(policy);
        com.kotcrab.vis.ui.widget.VisTextButton button = new com.kotcrab.vis.ui.widget.VisTextButton(
                LanguageModLoader.format(key, com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, pence(perMan)))));
        button.setName(name);
        button.setDisabled(policy.equals(current));
        com.rndmodgames.futtoboru.ui.UiTooltips.whyOff(button, "tip_help_policy_in_force", tipKey); // HELP-CTX-02
        button.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override
            public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) {
                if (button.isDisabled()) {
                    return;
                }
                com.rndmodgames.futtoboru.engine.era.AmateurExpenses.choose(currentGame, club, policy);
                updateDynamicComponents();
            }
        });
        return button;
    }

    private static BigDecimal pence(int pence) {
        return BigDecimal.valueOf(pence).divide(BigDecimal.valueOf(240), 4, java.math.RoundingMode.HALF_UP);
    }

    /** ECO-15: names of the members' card, its lines and the dues row, for the layout test */
    public static final String MEMBERS_NAME = "finance-members";
    public static final String MEMBERS_SOCIOS = "finance-members-socios";
    public static final String MEMBERS_RISK = "finance-members-risk";
    public static final String MEMBERS_BOARD = "finance-members-board";
    public static final String DUES_ROW = "finance-dues";
    /** MONEY-EVENTS: the ledger line of the season's grants, and the debts line of a money-event loan */
    public static final String MONEY_EVENT_ROW = "finance-money-events";
    public static final String MONEY_EVENT_REPAID_ROW = "finance-money-event-repaid";
    public static final String MONEY_EVENT_LOAN_ROW = "finance-money-event-loan";

    /** ECO-15: the member row the club counts socios by today, or null */
    private com.rndmodgames.futtoboru.engine.finances.MemberClubs.Row memberRow(Club club) {
        return currentGame == null || currentGame.getGameDate() == null ? null
                : com.rndmodgames.futtoboru.engine.finances.MemberClubs.memberRow(currentGame, club,
                        currentGame.getGameDate().toLocalDate());
    }

    /**
     * ECO-15: a member club's socios (with their trend), last month's dues and the election risk in words + stars with
     * its why; a board club's directors' loans and the dividend it last declared under the cap. Null for any other club
     * (an English club before its board date sees nothing new).
     */
    private VisTable membersCard(Club club) {
        com.rndmodgames.futtoboru.engine.finances.MemberClubs.Row row = memberRow(club);
        java.time.LocalDate today = currentGame != null && currentGame.getGameDate() != null
                ? currentGame.getGameDate().toLocalDate() : null;
        boolean board = row == null && today != null
                && com.rndmodgames.futtoboru.engine.finances.MemberClubs.boardRung(currentGame, club, today);
        if (row == null && !board) {
            return null;
        }
        com.rndmodgames.futtoboru.data.ClubMembership m = club.getMembership();
        VisTable card = Cards.card();
        card.setName(MEMBERS_NAME);
        if (row != null) {
            Cards.section(card, LanguageModLoader.getValue("eco15_members_heading"), 3);
            int socios = m != null && m.getSocios() > 0 ? m.getSocios()
                    : com.rndmodgames.futtoboru.engine.finances.MemberClubs.target(club, row);
            int before = m != null && m.getSociosBefore() > 0 ? m.getSociosBefore() : socios;
            String trend = LanguageModLoader.getValue(socios > before ? "eco15_trend_up"
                    : socios < before ? "eco15_trend_down" : "eco15_trend_level");
            com.rndmodgames.futtoboru.data.DuesEntry last = com.rndmodgames.futtoboru.engine.finances.MemberClubs
                    .lastDues(club);
            String text = LanguageModLoader.format("eco15_socios_line", GameFormat.integer(socios), trend)
                    + " " + (last != null ? LanguageModLoader.format("eco15_dues_last", books(last.getAmount()))
                            : LanguageModLoader.getValue("eco15_dues_none"));
            VisLabel line = WrapLabel.wrapped(text);
            line.setName(MEMBERS_SOCIOS);
            line.setColor(UiTheme.color("text.secondary"));
            card.add(line).left().growX().minWidth(WrapLabel.narrowest()).colspan(3).row();
            com.rndmodgames.futtoboru.engine.finances.MemberClubs.Risk risk = m != null && m.getElectionWhy() != null
                    ? new com.rndmodgames.futtoboru.engine.finances.MemberClubs.Risk(m.getElectionRisk(),
                            m.getElectionWhy())
                    : com.rndmodgames.futtoboru.engine.finances.MemberClubs.electionRisk(club, today);
            card.add(Cards.header(LanguageModLoader.getValue("eco15_risk_label"))).left();
            VisTable words = new VisTable();
            VisLabel word = Cards.tinted(LanguageModLoader.getValue(
                    com.rndmodgames.futtoboru.engine.finances.MemberClubs.riskKey(risk.points())), "text.primary");
            word.setName(MEMBERS_RISK);
            words.add(word).left().padRight(UiTheme.space("sm"));
            words.add(com.rndmodgames.futtoboru.tables.recruitment.PerceptionCard.stars(
                    com.rndmodgames.futtoboru.engine.finances.MemberClubs.riskStars(risk.points()))).left();
            card.add(words).left().colspan(2).row();
            VisLabel why = WrapLabel.wrapped(LanguageModLoader.getValue(risk.whyKey()));
            why.setName(MEMBERS_RISK + "-why");
            why.setColor(UiTheme.color("text.secondary"));
            card.add(why).left().growX().minWidth(WrapLabel.narrowest()).colspan(3).row();
        } else {
            Cards.section(card, LanguageModLoader.getValue("eco15_board_heading"), 3);
            BigDecimal loans = m != null ? m.getDirectorsLoans() : BigDecimal.ZERO;
            BigDecimal cap = com.rndmodgames.futtoboru.engine.finances.MemberClubs.dividendCap(today);
            String text = LanguageModLoader.format("eco15_board_loans", books(loans),
                    books(com.rndmodgames.futtoboru.engine.finances.MemberClubs.loanLimit(club, today)))
                    + " " + (cap != null ? LanguageModLoader.format("eco15_board_cap",
                            com.rndmodgames.futtoboru.engine.finances.Overdraft.percent(cap),
                            books(com.rndmodgames.futtoboru.engine.finances.MemberClubs.shareCapital(club, today)))
                            : LanguageModLoader.getValue("eco15_board_nocap"))
                    + (m != null && m.getLastDividendOn() != null
                            ? " " + LanguageModLoader.format("eco15_board_dividend", books(m.getLastDividend()))
                            : "");
            VisLabel line = WrapLabel.wrapped(text);
            line.setName(MEMBERS_BOARD);
            line.setColor(UiTheme.color("text.secondary"));
            card.add(line).left().growX().minWidth(WrapLabel.narrowest()).colspan(3).row();
        }
        return card;
    }

    /** GP-11 card name; its lines are {@code finance-season-<id>}, the warning {@link #SEASON_WARNING} */
    public static final String WAGE_KEEPING_NAME = "finance-wage-keeping";
    public static final String SEASON_CARD = "finance-season-forecast";
    public static final String SEASON_WARNING = "finance-season-warning";
    private static final java.util.Map<String, String[]> SEASON_KEYS = java.util.Map.of(
            "gate", new String[] { "finances_season_gate", "finances_season_gate_why" },
            "gate_guess", new String[] { "finances_season_gate_guess", "finances_season_gate_guess_why" },
            "dues", new String[] { "finances_season_dues", "finances_season_dues_why" },
            "wages", new String[] { "finances_season_wages", "finances_season_wages_why" },
            "running", new String[] { "finances_season_running", "finances_season_running_why" },
            "fees", new String[] { "finances_season_fees", "finances_season_fees_why" },
            "cup", new String[] { "finances_season_cup", "finances_season_cup_why" },
            "paid", new String[] { "finances_season_paid", "finances_season_paid_why" },
            "money_event", new String[] { "finances_season_money_event", "finances_season_money_event_why" },
            "loan_due", new String[] { "finances_season_loan_due", "finances_season_loan_due_why" });

    private static final java.util.Map<String, String> BASIS_KEYS = java.util.Map.of(
            "sourced", "finances_season_basis_sourced", "placeholder", "finances_season_basis_placeholder",
            "books", "finances_season_basis_books");

    /** GP-11: today to the season's end, each line with its why, the end balance and a warning below zero */
    private VisTable seasonForecastCard(Club club) {
        VisTable card = Cards.card();
        card.setName(SEASON_CARD);
        Cards.section(card, LanguageModLoader.getValue("finances_season_heading"), 2);
        if (currentGame == null || currentGame.getGameDate() == null || club.getId() == null) {
            return card;
        }
        com.rndmodgames.futtoboru.engine.finances.SeasonForecast.Forecast f = com.rndmodgames.futtoboru.engine.finances.SeasonForecast
                .of(currentGame, club, currentGame.getGameDate().toLocalDate(), this::books);
        card.add(Cards.prose(LanguageModLoader.format("finances_season_intro", GameFormat.integer(f.weeksLeft())),
                "text.secondary")).colspan(2).left().growX().minWidth(WrapLabel.narrowest()).row();
        for (com.rndmodgames.futtoboru.engine.finances.SeasonForecast.Line l : f.lines()) {
            String id = l.id();
            VisLabel name = new WrapLabel(LanguageModLoader.getValue(SEASON_KEYS.get(id)[0])
                    + (l.included() ? "" : " " + LanguageModLoader.getValue(l.id().equals(com.rndmodgames.futtoboru.engine.finances.SeasonForecast.PAID)
                            ? "finances_season_in_balance" : "finances_season_excluded")));
            name.setName("finance-season-" + id);
            card.add(name).left().growX().padTop(UiTheme.space("xxs"));
            amount(card, l.amount(), !l.included() ? "text.secondary"
                    : l.amount().signum() < 0 ? "state.negative" : "state.positive");
            card.row();
            java.util.List<String> whyArgs = new java.util.ArrayList<>(l.args());
            if (id.equals(com.rndmodgames.futtoboru.engine.finances.SeasonForecast.GATE)) { // R88B-03: the season's own rules
                whyArgs.addAll(com.rndmodgames.futtoboru.engine.finances.SeasonForecast.gateBasis(club,
                        currentGame.getGameDate().toLocalDate()));
            }
            VisLabel why = Cards.prose(LanguageModLoader.format(SEASON_KEYS.get(id)[1], whyArgs.toArray()),
                    "text.secondary"); // wraps: the card narrows with the panel
            card.add(why).colspan(2).left().growX().minWidth(WrapLabel.narrowest()).row();
            if (l.basis() != null && !l.id().equals(com.rndmodgames.futtoboru.engine.finances.SeasonForecast.PAID)) { // MON-65a: a quiet mark, how firm the rate is (D82)
                VisLabel mark = Cards.prose(LanguageModLoader.getValue(BASIS_KEYS.get(l.basis())), "text.secondary");
                mark.setName("finance-season-basis-" + id);
                mark.setFontScale(UiTheme.fontScale("small"));
                card.add(mark).colspan(2).left().growX().minWidth(WrapLabel.narrowest()).row();
            }
        }
        card.addSeparator().colspan(2);
        card.add(new WrapLabel(LanguageModLoader.getValue("finances_season_change"))).left().growX();
        amount(card, f.total(), f.total().signum() < 0 ? "state.negative" : "state.positive");
        card.row();
        card.add(new WrapLabel(LanguageModLoader.getValue("finances_season_end"))).left().growX();
        amount(card, f.endBalance(), f.overdrawn() ? "state.negative" : "text.primary");
        card.row();
        if (f.overdrawn()) {
            VisLabel warn = Cards.prose(LanguageModLoader.format("finances_season_warning",
                    books(f.endBalance().abs())), "state.negative");
            warn.setName(SEASON_WARNING);
            card.add(warn).colspan(2).left().growX().minWidth(WrapLabel.narrowest()).row();
        }
        return card;
    }

    /** FIN-02: how long the money lasts at this rate, and the last weeks' balances */
    private VisTable forecastCard(Club club) {
        VisTable card = Cards.card();
        Cards.section(card, LanguageModLoader.getValue("finances_forecast_heading"), 2);
        FinanceForecast.Forecast f = FinanceForecast.of(club.getFinancialHistory(), club.getClubBalance(),
                club.getBudget() != null ? club.getBudget().getFacilityLimit() : null);
        if (currentGame != null && currentGame.getGameDate() != null && club.getId() != null) {
            // FIX-REV3-MONEY (REV3-08): the run-out line agrees with the season forecast card below it
            com.rndmodgames.futtoboru.engine.finances.SeasonForecast.Forecast season = com.rndmodgames.futtoboru.engine.finances.SeasonForecast
                    .of(currentGame, club, currentGame.getGameDate().toLocalDate(), this::books);
            f = FinanceForecast.agree(f, season.endBalance(), season.weeksLeft());
        }
        String line;
        switch (f.kind()) {
            case FACILITY:
                line = LanguageModLoader.format("finances_forecast_facility", GameFormat.integer(f.weeks()));
                break;
            case BALANCE:
                line = LanguageModLoader.format("finances_forecast_balance", GameFormat.integer(f.weeks()));
                break;
            case SPENT:
                line = LanguageModLoader.getValue("finances_forecast_spent");
                break;
            case HOLDS:
                line = LanguageModLoader.getValue("finances_forecast_holds");
                break;
            case MENDING: // QOL2-U3
                line = LanguageModLoader.getValue("finances_forecast_mending");
                break;
            case IN_DEBT:
                line = LanguageModLoader.getValue("finances_forecast_in_debt");
                break;
            case SEASON_CARRIES:
                line = LanguageModLoader.getValue("finances_forecast_season_carries");
                break;
            case SEASON_SHORT:
                line = LanguageModLoader.getValue("finances_forecast_season_short");
                break;
            default:
                line = LanguageModLoader.getValue("finances_forecast_unknown");
        }
        card.add(Cards.prose(line, f.kind() == FinanceForecast.Kind.SPENT || f.kind() == FinanceForecast.Kind.IN_DEBT
                ? "state.negative" : f.kind() == FinanceForecast.Kind.MENDING || f.kind() == FinanceForecast.Kind.SEASON_SHORT
                || f.kind() == FinanceForecast.Kind.SEASON_CARRIES ? "state.warning"
                : f.kind() == FinanceForecast.Kind.HOLDS ? "state.positive" : "text.primary")).colspan(2).left()
                .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).row();
        if (GameOptions.showFigures() && f.kind() != FinanceForecast.Kind.UNKNOWN) {
            card.add(Cards.tinted(LanguageModLoader.format("finances_forecast_rate", books(f.weeklyRate())),
                    "text.secondary")).colspan(2).left().row();
        }
        if (!f.recent().isEmpty()) {
            card.add(Cards.tinted(LanguageModLoader.getValue("finances_forecast_recent"), "text.secondary"))
                    .colspan(2).left().padTop(UiTheme.space("xxs")).row();
            for (com.rndmodgames.futtoboru.data.FinancialSnapshot s : f.recent()) {
                card.add(Cards.tinted(GameFormat.mediumDate(s.getSnapshotDate().toLocalDate()), "text.secondary"))
                        .left().minWidth(UiTheme.size("col.wide"));
                amount(card, s.getBalance(), s.getBalance().signum() < 0 ? "state.negative"
                        : "text.primary");
                card.row();
            }
        }
        return card;
    }

    private VisTable stat(String label, BigDecimal amount) {
        VisTable t = new VisTable();
        t.add(tipped(Cards.header(bare(label)), label)).left().row();
        VisLabel value = hover(new WrapLabel(books(amount)), amount);
        value.setFontScale(UiTheme.fontScale("heading"));
        value.setUserObject(com.rndmodgames.futtoboru.ui.shell.ShellSkin.MONEY); // QOL2-U5: lowercase s and d
        value.setColor(UiTheme.color(stateToken(amount)));
        t.add(value).left().padTop(UiTheme.space("xxs"));
        return t;
    }

    /** a section: the heading font in the heading colour, left, air above */
    private void section(String title) {
        page.add(tipped(Cards.heading(bare(title), "heading"), title)).left().padLeft(UiTheme.space("sm")).padTop(UiTheme.space("md"))
                .row();
    }

    /**
     * POL-23: a money column is never narrower than its widest figure: {@code col.long} where the figures are short
     * (pounds), the label's own width where they are long ("-$33,966,999.95 m$n"), read at layout time because the
     * game's font is dressed on after the label is built.
     */
    private static com.badlogic.gdx.scenes.scene2d.ui.Value moneyMin(VisLabel label) {
        return new com.badlogic.gdx.scenes.scene2d.ui.Value() {
            @Override
            public float get(com.badlogic.gdx.scenes.scene2d.Actor context) {
                return Math.max(UiTheme.size("col.long"), label.getPrefWidth());
            }
        };
    }

    /** a sub-title of a section */
    private void sub(String title) {
        page.add(tipped(Cards.tinted(bare(title), "text.secondary"), title)).left().padLeft(UiTheme.space("sm")).row();
    }

    /** a header over a column of money or counts: right-aligned */
    private static void moneyHeader(VisTable t, String text) {
        VisLabel h = tipped(Cards.header(text), text);
        h.setAlignment(Align.right);
        t.add(h).right().minWidth(moneyMin(h));
    }

    /** the category label of a row: dim, left */
    private static void category(VisTable t, String text) {
        t.add(tipped(Cards.tinted(text, "text.secondary"), text)).left();
    }

    /** HON-a: the category label with a quiet "estimated" mark beside it when {@code whyKey} is not null */
    private static void category(VisTable t, String text, String whyKey) {
        if (whyKey == null) {
            category(t, text);
            return;
        }
        VisTable cell = new VisTable();
        cell.add(tipped(Cards.tinted(text, "text.secondary"), text)).left();
        cell.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated(whyKey)).left().padLeft(UiTheme.space("xs"));
        t.add(cell).left();
    }

    /** an amount: right-aligned in its column, in a colour token (null: the plain text) */
    private void amount(VisTable t, BigDecimal money, String token) {
        amount(t, books(money), token, money);
    }

    /** a count in a money column: right-aligned, no hover */
    private void amount(VisTable t, String text, String token) {
        amount(t, text, token, null);
    }

    private void amount(VisTable t, String text, String token, BigDecimal money) {
        VisLabel l = hover(new WrapLabel(text), money);
        l.setAlignment(Align.right);
        if (token != null) {
            l.setColor(UiTheme.color(token));
        }
        t.add(l).right().minWidth(moneyMin(l));
    }

    /** the total of a table: a rule above, the label and the amount in the subheading font, the amount right */
    private void totalRow(VisTable t, String label, BigDecimal amount, String token, int columns) {
        t.addSeparator().colspan(columns).padTop(UiTheme.space("xxs"));
        VisLabel l = tipped(new WrapLabel(bare(label)), label);
        l.setFontScale(UiTheme.fontScale("subheading"));
        t.add(l).left();
        VisLabel a = hover(new WrapLabel(books(amount)), amount);
        a.setFontScale(UiTheme.fontScale("subheading"));
        a.setAlignment(Align.right);
        if (token != null) {
            a.setColor(UiTheme.color(token));
        }
        t.add(a).right().minWidth(moneyMin(a));
        for (int i = 2; i < columns; i++) {
            t.add();
        }
        t.row();
    }

    /** VH-4b: "Doctor's and bone-setter's bills £x; fines collected £y; n men abed still on the wage (£z a week)", or null */
    String vicesLine(Club club) {
        BigDecimal medical = com.rndmodgames.futtoboru.engine.vices.VicesForm.medicalSince(club, getCurrentSeasonStart());
        BigDecimal fines = com.rndmodgames.futtoboru.engine.vices.VicesForm.finesSince(club, getCurrentSeasonStart());
        java.time.LocalDate day = currentGame != null && currentGame.getGameDate() != null
                ? currentGame.getGameDate().toLocalDate() : null;
        BigDecimal abedWage = day == null ? BigDecimal.ZERO
                : com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, com.rndmodgames.futtoboru.engine.vices.VicesForm.wagesToMenAbed(club, day));
        if (medical.signum() == 0 && fines.signum() == 0 && abedWage.signum() == 0) {
            return null;
        }
        StringBuilder out = new StringBuilder();
        if (medical.signum() > 0) {
            out.append(LanguageModLoader.format("finances_vices_medical", books(medical)));
        }
        if (fines.signum() > 0) {
            out.append(out.length() > 0 ? " " : "").append(LanguageModLoader.format("finances_vices_fines", books(fines)));
        }
        if (abedWage.signum() > 0) {
            out.append(out.length() > 0 ? " " : "").append(LanguageModLoader.format("finances_vices_abed", books(abedWage)));
        }
        return out.toString();
    }

    /** a row of the expense breakdown: the category dim, the amount right (dim when nothing was spent) */
    private void displayExpenseRow(VisTable t, String category, BigDecimal amount) {
        displayExpenseRow(t, category, amount, null);
    }

    /** HON-a: the tooltip key of an "estimated" mark, or null when the switch is off or the line rests on sources */
    private static String estimateMark(boolean estimated, String whyKey) {
        return estimated && com.rndmodgames.futtoboru.ui.RecordMarks.enabled() ? whyKey : null;
    }

    /** HON-a: the wage lines' mark, from the band the club's engagements are made in */
    private String wageMark(Club club) {
        com.rndmodgames.futtoboru.data.ContractBand band = currentGame == null || currentGame.getGameDate() == null ? null
                : ContractManager.bandOf(currentGame, club, ContractCalendar.seasonOf(currentGame.getGameDate().toLocalDate()));
        return estimateMark(FinanceEstimates.wageBand(band), "record_estimated_wages_tip");
    }

    /** HON-a: the gate lines' mark, from the club's economy (admission prices, friendly crowds) */
    private String gateMark(Club club) {
        com.rndmodgames.futtoboru.data.ClubEconomy e = currentGame == null || currentGame.getGameDate() == null ? null
                : com.rndmodgames.futtoboru.engine.finances.ClubEconomies.of(currentGame, club,
                        currentGame.getGameDate().toLocalDate());
        return estimateMark(FinanceEstimates.gate(e), "record_estimated_gate_tip");
    }

    /** a row of the expense breakdown with an "estimated" mark (tooltip {@code whyKey}) beside the category, or none */
    private void displayExpenseRow(VisTable t, String category, BigDecimal amount, String whyKey) {
        category(t, category, whyKey);
        amount(t, amount, amount.signum() == 0 ? "text.muted" : null);
        t.row();
    }

    /** FIN-OD: an expense row whose amount label carries {@code name} (for the headless tests) */
    private void namedRow(VisTable t, String name, String category, BigDecimal amount) {
        BigDecimal money = amount != null ? amount : BigDecimal.ZERO;
        category(t, category);
        VisLabel l = hover(new WrapLabel(books(money)), money);
        l.setName(name);
        l.setAlignment(Align.right);
        if (money.signum() == 0) {
            l.setColor(UiTheme.color("text.muted"));
        }
        t.add(l).right().minWidth(moneyMin(l));
        t.row();
    }

    /** BUG-09: a season-income row: label and amount */
    private void plainRow(VisTable t, String key, BigDecimal season) {
        t.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(Cards.tinted(LanguageModLoader.getValue(key), "text.secondary"), key)).left().minWidth(UiTheme.size("col.xwide"));
        amount(t, season, season.signum() != 0 ? "state.positive" : null);
        t.row();
    }

    /** SEEN-67: a plain row with the quiet "estimated" mark beside its label when {@code whyKey} is not null */
    private void plainRow(VisTable t, String key, BigDecimal season, String whyKey) {
        if (whyKey == null) {
            plainRow(t, key, season);
            return;
        }
        VisTable cell = new VisTable();
        cell.add(com.rndmodgames.futtoboru.ui.UiTooltips.term(Cards.tinted(LanguageModLoader.getValue(key), "text.secondary"), key)).left();
        cell.add(com.rndmodgames.futtoboru.ui.RecordMarks.estimated(whyKey)).left().padLeft(UiTheme.space("xs"));
        t.add(cell).left().minWidth(UiTheme.size("col.xwide"));
        amount(t, season, season.signum() != 0 ? "state.positive" : null);
        t.row();
    }

    /** BUG-09: the season's members' subscriptions, from the weekly books */
    private BigDecimal seasonSubscriptions(Club club) {
        LocalDateTime seasonStart = getCurrentSeasonStart();
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && e.getPeriodStart() != null && !e.getPeriodStart().isBefore(seasonStart)) {
                sum = sum.add(e.getSubscriptions());
            }
        }
        return sum;
    }

    /** FIX-LEDGER: the season's one-off income (fines, retaining fees repaid, transfer fees), from the books */
    private BigDecimal seasonOtherIncome(Club club) {
        LocalDateTime seasonStart = getCurrentSeasonStart();
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubExpenses e : club.getExpensesHistory()) {
            if (e != null && e.getPeriodStart() != null && !e.getPeriodStart().isBefore(seasonStart)) {
                sum = sum.add(e.getOtherIncome());
            }
        }
        return sum;
    }

    /** SEEN-M1: the tooltip key of the "estimated" mark of the friendly guarantee lines, or null */
    private String guaranteeMark(Club club) {
        return currentGame == null || currentGame.getGameDate() == null ? null
                : estimateMark(FinanceEstimates.friendlyGuarantee(currentGame, club,
                        currentGame.getGameDate().toLocalDate()), "record_estimated_guarantee_tip");
    }

    /** SEEN-M1: the tooltip key of the "estimated" mark of the wage bill as the board reads it, or null */
    private String boardWagesMark(Club club) {
        return estimateMark(FinanceEstimates.boardWages(currentGame, club), "record_estimated_board_wages_tip");
    }

    /** SEEN-M1: a guarantee row with the quiet "estimated" mark beside its label when {@code whyKey} is not null */
    private void guaranteeRow(VisTable t, String key, BigDecimal season, BigDecimal month, String colorToken,
            String whyKey) {
        VisLabel label = com.rndmodgames.futtoboru.ui.UiTooltips.term(Cards.tinted(LanguageModLoader.getValue(key), "text.secondary"), key);
        t.add(whyKey == null ? label : com.rndmodgames.futtoboru.ui.RecordMarks.beside(label,
                com.rndmodgames.futtoboru.ui.RecordMarks.estimated(whyKey))).left().minWidth(UiTheme.size("col.xwide"));
        amount(t, season, season.signum() != 0 ? colorToken : null);
        VisLabel monthLabel = Cards.tinted(LanguageModLoader.format("finances_guarantees_month", books(month)),
                month.signum() != 0 ? colorToken : "text.secondary");
        t.add(monthLabel).left().padLeft(UiTheme.space("md"));
        t.row();
    }

    /** a row of the match income table */
    private void displayMatchIncomeRow(VisTable t, String matchTypeLabel, MatchIncomeStats stats, int away,
            String whyKey) {
        category(t, matchTypeLabel, whyKey);
        amount(t, stats.totalRevenue, null);
        amount(t, stats.matchCount > 0 ? GameFormat.integer((int) Math.round(stats.getAverageAttendance())) : "-", null);
        amount(t, away > 0 ? LanguageModLoader.format("finances_matches_away", GameFormat.integer(stats.matchCount),
                GameFormat.integer(away)) : GameFormat.integer(stats.matchCount), null);
        t.row();
    }

    /**
     * FIX-REV88-E (REV88-10): true for a bare entry the club holds as the visitor of a match (the guarantee it took,
     * no gate, no crowd): those are the "away" count, never a home match of the row.
     */
    static boolean visitorsEntry(Club club, MatchIncome income) {
        if (club == null || club.getId() == null || income == null || income.getMatchId() == null
                || club.getPlayedMatches() == null) {
            return false;
        }
        boolean bare = (income.getTicketRevenue() == null || income.getTicketRevenue().signum() == 0)
                && (income.getAttendance() == null || income.getAttendance() == 0);
        if (!bare) {
            return false;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m != null && income.getMatchId().equals(m.getId())) {
                return club.getId().equals(m.getAwayClubId());
            }
        }
        return false;
    }

    /** FIX-INCOME (bug 8): this season's played matches of that type where the club was the visitor */
    int awayPlayed(Club club, int matchType) {
        if (club.getPlayedMatches() == null || club.getId() == null) {
            return 0;
        }
        LocalDateTime seasonStart = getCurrentSeasonStart();
        int n = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == matchType
                    && !m.isContinental() // CONT-14: a continental cup has its own line
                    && club.getId().equals(m.getAwayClubId()) && m.getMatchDateTime() != null
                    && !m.getMatchDateTime().isBefore(seasonStart)) {
                n++;
            }
        }
        return n;
    }

    /** G-04: the club's weekly wage bill from its engagements (playing season, close season) and its men by type */
    private void displayWageBill(Club club) {
        section(LanguageModLoader.getValue("finances_wage_bill"));
        int professionals = 0;
        int amateurs = 0;
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !Boolean.TRUE.equals(c.getIsActive())) {
                continue;
            }
            if (c.isAmateur()) {
                amateurs++;
            } else {
                professionals++;
            }
        }
        VisTable t = new VisTable(true);
        t.add().minWidth(UiTheme.size("col.xwide"));
        t.add().minWidth(UiTheme.size("col.long"));
        t.row();
        // ECO-06: the bill is contract terms (engine pounds), shown as the books will pay it
        BigDecimal seasonBill = ContractTerms.wageBill(club, false);
        String wageMark = wageMark(club); // HON-a
        displayExpenseRow(t, LanguageModLoader.getValue("finances_wage_bill_season"), seasonBill, wageMark);
        poundLine(t, "finance-wage-pound-line", seasonBill);
        t.row();
        displayExpenseRow(t, LanguageModLoader.getValue("finances_wage_bill_summer"),
                ContractTerms.wageBill(club, true), wageMark);
        VisLabel men = Cards.tinted(LanguageModLoader.format("finances_wage_bill_men", professionals, amateurs),
                "text.secondary");
        men.setName("finance-wage-men");
        com.rndmodgames.futtoboru.data.ContractBand band = currentGame == null || currentGame.getGameDate() == null ? null
                : ContractManager.bandOf(currentGame, club, ContractCalendar.seasonOf(currentGame.getGameDate().toLocalDate()));
        if (band != null) { // FILLER-MARK: where the wage band comes from
            com.rndmodgames.futtoboru.ui.FillerMark.source(men, band.getConfidence(), band.getSources());
        }
        t.add(men)
                .colspan(2).left().padTop(UiTheme.space("xxs")).row();
        page.add(t).left().pad(UiTheme.space("sm")).row();
    }

    private static final String[] DEBT_LEVEL = { null, "finances_debt_level1", "finances_debt_level2",
            "finances_debt_level3" };

    /**
     * FIX-REV88-E (REV88-09): the lines that tie the Season Budget to the committee's weekly wage budget and to the
     * Expenditure total: the wage row is the engaged wage bill over the weeks, the weekly budget is what the means
     * allow, and what the books spent outside the four heads (fees, journeys, guarantees) is named.
     */
    java.util.List<String> budgetNotes(Club club, Budget b) {
        java.util.List<String> notes = new java.util.ArrayList<>();
        SaveGame save = game.getSession().getGame();
        com.rndmodgames.futtoboru.engine.finances.WageBudget wb = com.rndmodgames.futtoboru.engine.finances.WageBudget
                .of(save, club);
        if (wb != null) {
            notes.add(LanguageModLoader.format("finances_budget_wages_basis", books(wb.bill()), books(wb.budget())));
        }
        BigDecimal outside = club.getSeasonExpenditure() == null ? BigDecimal.ZERO
                : club.getSeasonExpenditure().subtract(b.actualSpend());
        if (outside.signum() > 0) {
            notes.add(LanguageModLoader.format("finances_budget_outside", books(outside)));
        }
        return notes;
    }

    /** G-12: budget vs actual (whole season, to date, so far) and the club's debt */
    private void displayBudget(Club club) {
        Budget b = club.getBudget();
        section(LanguageModLoader.getValue("finances_budget"));
        if (b == null || !b.isPlanned()) {
            page.add(Cards.prose(LanguageModLoader.getValue("finances_budget_none"), "text.secondary")).left()
                    .width(UiTheme.size("text.wrap")).minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("sm")).row();
            return;
        }
        sub(LanguageModLoader.format("finances_budget_season", ContractCalendar.seasonName(b.getSeason())));
        VisTable t = new VisTable(true);
        t.add(Cards.header(LanguageModLoader.getValue("finances_category"))).left().minWidth(UiTheme.size("col.wide"));
        moneyHeader(t, LanguageModLoader.getValue("finances_budget_season_col"));
        moneyHeader(t, LanguageModLoader.getValue("finances_budget_to_date"));
        moneyHeader(t, LanguageModLoader.getValue("finances_budget_actual"));
        t.row();
        budgetRow(t, LanguageModLoader.getValue("finances_budget_gates"), b.getExpectedGates(), b.gatesToDate(),
                b.getActualGates(), b.getActualGates().compareTo(b.gatesToDate()) >= 0);
        budgetRow(t, LanguageModLoader.getValue("finances_player_wages"), b.getExpectedWages(), b.wagesToDate(),
                b.getActualWages(), b.getActualWages().compareTo(b.wagesToDate()) <= 0);
        budgetRow(t, LanguageModLoader.getValue("finances_budget_ground"), b.getExpectedGround(), b.groundToDate(),
                b.getActualGround(), b.getActualGround().compareTo(b.groundToDate()) <= 0);
        budgetRow(t, LanguageModLoader.getValue("finances_other"), b.getExpectedOther(), b.otherToDate(),
                b.getActualOther(), b.getActualOther().compareTo(b.otherToDate()) <= 0);
        budgetRow(t, LanguageModLoader.getValue("finances_interest"), BigDecimal.ZERO, BigDecimal.ZERO,
                b.getActualInterest(), b.getActualInterest().signum() == 0);
        // the total: a rule, then the three columns emphasised
        t.addSeparator().colspan(4).padTop(UiTheme.space("xxs"));
        VisLabel total = new WrapLabel(bare(LanguageModLoader.getValue("finances_total_expenditure")));
        total.setFontScale(UiTheme.fontScale("subheading"));
        t.add(total).left();
        boolean onBudget = b.actualSpend().compareTo(b.spendToDate()) <= 0;
        BigDecimal[] totals = { b.expectedSpend(), b.spendToDate(), b.actualSpend() };
        for (int i = 0; i < totals.length; i++) {
            VisLabel l = hover(new WrapLabel(books(totals[i])), totals[i]);
            l.setFontScale(UiTheme.fontScale("subheading"));
            l.setAlignment(Align.right);
            if (i == totals.length - 1) {
                l.setColor(UiTheme.color(onBudget ? "state.positive" : "state.negative"));
            }
            t.add(l).right().minWidth(moneyMin(l));
        }
        t.row();
        page.add(t).left().pad(UiTheme.space("sm")).row();
        for (String note : budgetNotes(club, b)) { // FIX-REV88-E (REV88-09): the budget's figures come from one reckoning
            VisLabel l = Cards.prose(note, "text.secondary");
            l.setName("finance-budget-note");
            page.add(l).left().growX().minWidth(WrapLabel.narrowest()).padLeft(UiTheme.space("sm")).padRight(UiTheme.space("sm")).row();
        }

        // the debt
        section(LanguageModLoader.getValue("finances_debt"));
        VisTable d = new VisTable(true);
        d.add().minWidth(UiTheme.size("col.xwide"));
        d.add().minWidth(UiTheme.size("col.long"));
        d.row();
        BigDecimal debt = BudgetManager.debt(club);
        if (debt.signum() == 0) {
            d.add(Cards.tinted(LanguageModLoader.getValue("finances_debt_none"), "state.positive")).colspan(2).left().row();
        } else {
            category(d, LanguageModLoader.getValue("finances_debt_owed"));
            amount(d, debt, "state.negative");
            d.row();
            namedRow(d, "finance-overdraft", LanguageModLoader.getValue("finances_debt_bank"),
                    BudgetManager.bankDebt(club));
            displayExpenseRow(d, LanguageModLoader.getValue("finances_debt_patrons"), BudgetManager.patronDebt(club));
        }
        com.rndmodgames.futtoboru.data.GroundLoan groundLoan = com.rndmodgames.futtoboru.engine.grounds.GroundWorks
                .loanOf(club);
        if (groundLoan != null) { // GRD-01b: the committee's loan for a ground work, repaid from the home gates
            namedRow(d, "finance-ground-loan", LanguageModLoader.getValue("finances_debt_ground_loan"), com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, groundLoan.getOwed())); // ECO-06: the loan is pounds
        }
        BigDecimal eventLoan = com.rndmodgames.futtoboru.engine.finances.MoneyEvents.owed(club);
        if (eventLoan.signum() > 0) { // MONEY-EVENTS: a dated real loan, repaid each anniversary
            namedRow(d, MONEY_EVENT_LOAN_ROW, LanguageModLoader.getValue("money_event_loan_owed"), eventLoan);
        }
        namedRow(d, "finance-overdraft-limit", LanguageModLoader.getValue("finances_debt_facility"),
                b.getFacilityLimit());
        // FIN-OD: this week's interest at Bank Rate plus the margin, the rate and why it stands where it does
        java.time.LocalDate today = currentGame != null && currentGame.getGameDate() != null
                ? currentGame.getGameDate().toLocalDate() : null;
        if (today != null) {
            namedRow(d, "finance-overdraft-interest", LanguageModLoader.getValue("finances_debt_interest_week"),
                    BudgetManager.weeklyInterest(club, today));
        }
        displayExpenseRow(d, LanguageModLoader.getValue("finances_debt_interest"), b.getActualInterest());
        if (today != null) {
            // ECO-16: the club borrows at its own country's series (Argentina's banks), the Bank of England's elsewhere
            com.rndmodgames.futtoboru.engine.finances.BankRate.Change now = com.rndmodgames.futtoboru.engine.finances
                    .BankRate.changeOn(com.rndmodgames.futtoboru.engine.finances.BankRate.forClub(club), today);
            if (now != null) {
                VisLabel rate = Cards.tinted(BudgetManager.bankRateLine(club, today), "text.primary");
                rate.setName("finance-bank-rate");
                com.rndmodgames.futtoboru.system.data.GameData data = gameData(); // FILLER-MARK: Bank Rate and margin
                com.rndmodgames.futtoboru.ui.UiTooltips.tipText(rate, com.rndmodgames.futtoboru.system.data.Provenance.weakest(
                        com.rndmodgames.futtoboru.system.data.Provenance.bankRate(data,
                                com.rndmodgames.futtoboru.engine.finances.BankRate.ownSeriesOf(club), now.day().toString()),
                        data == null ? null : data.get(com.rndmodgames.futtoboru.system.data.GameData.FINANCE_RULE,
                                com.rndmodgames.futtoboru.engine.finances.FinanceRules.OVERDRAFT_MARGIN)));
                d.add(rate).colspan(2).left().padTop(UiTheme.space("xxs")).row();
                VisLabel why = Cards.prose(BudgetManager.bankRateWhy(club, today), "text.secondary");
                why.setName("finance-bank-why");
                d.add(why).colspan(2).left().growX().row();
            }
        }
        int level = BudgetManager.debtLevel(club);
        if (level > 0) {
            d.add(Cards.tinted(LanguageModLoader.getValue(DEBT_LEVEL[level]), level >= 3 ? "state.negative" : "state.warning"))
                    .colspan(2).left().padTop(UiTheme.space("xxs")).row();
        }
        if (b.isCommitteeConcern()) {
            d.add(Cards.tinted(LanguageModLoader.getValue("finances_debt_concern"), "state.negative")).colspan(2).left()
                    .row();
        }
        page.add(d).left().pad(UiTheme.space("sm")).row();
    }

    /** One line of the budget table: the category dim, the money right, the actual green on budget, red over */
    private void budgetRow(VisTable t, String category, BigDecimal season, BigDecimal toDate, BigDecimal actual,
            boolean good) {
        category(t, category);
        amount(t, season, null);
        amount(t, toDate, null);
        amount(t, actual, good ? "state.positive" : "state.negative");
        t.row();
    }

    /**
     * Expense Breakdown helper class
     */
    private static class ExpenseBreakdown {
        BigDecimal playerWages = BigDecimal.ZERO;
        BigDecimal staffWages = BigDecimal.ZERO;
        BigDecimal secretaryWage = BigDecimal.ZERO;
        BigDecimal stadiumMaintenance = BigDecimal.ZERO;
        BigDecimal pitchMaintenance = BigDecimal.ZERO;
        BigDecimal materialsEquipment = BigDecimal.ZERO;
        BigDecimal administrativeExpenses = BigDecimal.ZERO;
        BigDecimal stadiumRent = BigDecimal.ZERO;
        BigDecimal otherExpenses = BigDecimal.ZERO;
        BigDecimal interest = BigDecimal.ZERO;
        BigDecimal travel = BigDecimal.ZERO;
        BigDecimal menExpenses = BigDecimal.ZERO;
        
        BigDecimal getTotal() {
            return playerWages.add(menExpenses).add(staffWages)
                             .add(secretaryWage)
                             .add(stadiumMaintenance)
                             .add(pitchMaintenance)
                             .add(materialsEquipment)
                             .add(administrativeExpenses)
                             .add(stadiumRent)
                             .add(otherExpenses)
                             .add(interest)
                             .add(travel);
        }
    }
    
    /**
     * Calculate expense breakdown for current season
     */
    private ExpenseBreakdown calculateExpenseBreakdown(Club club) {
        ExpenseBreakdown breakdown = new ExpenseBreakdown();
        List<ClubExpenses> expensesHistory = club.getExpensesHistory();
        
        if (expensesHistory == null) {
            return breakdown;
        }
        
        LocalDateTime seasonStart = getCurrentSeasonStart();
        
        for (ClubExpenses expense : expensesHistory) {
            if (expense != null && 
                expense.getPeriodStart() != null && 
                !expense.getPeriodStart().isBefore(seasonStart)) {
                
                breakdown.playerWages = breakdown.playerWages.add(expense.getPlayerWages());
                breakdown.staffWages = breakdown.staffWages.add(expense.getStaffWages());
                breakdown.secretaryWage = breakdown.secretaryWage.add(expense.getSecretaryWage());
                breakdown.stadiumMaintenance = breakdown.stadiumMaintenance.add(expense.getStadiumMaintenance());
                breakdown.pitchMaintenance = breakdown.pitchMaintenance.add(expense.getPitchMaintenance());
                breakdown.materialsEquipment = breakdown.materialsEquipment.add(expense.getMaterialsEquipment());
                breakdown.administrativeExpenses = breakdown.administrativeExpenses.add(expense.getAdministrativeExpenses());
                breakdown.stadiumRent = breakdown.stadiumRent.add(expense.getStadiumRent());
                breakdown.otherExpenses = breakdown.otherExpenses.add(expense.getOtherExpenses());
                breakdown.interest = breakdown.interest.add(expense.getInterestExpenses());
                breakdown.travel = breakdown.travel.add(nz(expense.getTravelExpenses()));
                breakdown.menExpenses = breakdown.menExpenses.add(expense.getMenExpenses());
            }
        }
        
        return breakdown;
    }
    
    /**
     * Calculate total match day income for current season
     */
    /**
     * FIX-INCOME: this season's match income the type rows leave out: [0] tickets sold for home matches still to come,
     * [1] played matches of no league, cup or friendly type. With the rows they make {@link #calculateMatchDayIncome}.
     */
    BigDecimal[] aheadAndOther(Club club) {
        BigDecimal ahead = BigDecimal.ZERO;
        BigDecimal other = BigDecimal.ZERO;
        List<MatchIncome> matchIncomes = club.getMatchIncomes();
        if (matchIncomes == null) {
            return new BigDecimal[] { ahead, other };
        }
        LocalDateTime seasonStart = getCurrentSeasonStart();
        LocalDateTime now = currentGame.getGameDate();
        for (MatchIncome income : matchIncomes) {
            if (income.getMatchDate() == null || income.getMatchDate().isBefore(seasonStart)
                    || income.getTicketRevenue() == null) {
                continue;
            }
            if (now != null && income.getMatchDate().isAfter(now)) {
                ahead = ahead.add(income.getTicketRevenue());
                continue;
            }
            Integer type = income.getMatchType();
            boolean typed = type != null && (type == Match.LEAGUE_MATCH || type == Match.CUP_MATCH
                    || type == Match.FRIENDLY_MATCH);
            if (!typed || income.getMatchId() == null) {
                other = other.add(income.getTicketRevenue());
            }
        }
        return new BigDecimal[] { ahead, other };
    }

    private BigDecimal calculateMatchDayIncome(Club club) {
        BigDecimal total = BigDecimal.ZERO;
        List<MatchIncome> matchIncomes = club.getMatchIncomes();
        
        if (matchIncomes == null) {
            return total;
        }
        
        LocalDateTime seasonStart = getCurrentSeasonStart();
        
        for (MatchIncome income : matchIncomes) {
            if (income.getMatchDate() != null && 
                !income.getMatchDate().isBefore(seasonStart)) {
                total = total.add(income.getTicketRevenue());
            }
        }
        
        return total;
    }
    
    /**
     * Calculate income by match type for current season
     */
    private BigDecimal calculateIncomeByType(Club club, Integer matchType) {
        MatchIncomeStats stats = calculateMatchIncomeStats(club, matchType);
        return stats.totalRevenue;
    }
    
    /**
     * Match Income Statistics helper class
     */
    private static class MatchIncomeStats {
        BigDecimal totalRevenue = BigDecimal.ZERO;
        int totalAttendance = 0;
        int matchCount = 0;
        
        double getAverageAttendance() {
            return matchCount > 0 ? (double)totalAttendance / matchCount : 0.0;
        }
    }
    
    /**
     * Calculate match income statistics by match type for current season
     * 
     * Counts all MatchIncome records for the specified match type in the current season.
     * If MatchIncome exists, it means tickets were sold, so we count it.
     */
    private MatchIncomeStats calculateMatchIncomeStats(Club club, Integer matchType) {
        return calculateMatchIncomeStats(club, matchType, null);
    }

    /** CONT-14: the names of the continental cups the club booked a gate in this season, in first-booked order */
    java.util.List<String> continentalNames(Club club) {
        java.util.LinkedHashSet<String> names = new java.util.LinkedHashSet<>();
        LocalDateTime seasonStart = getCurrentSeasonStart();
        for (MatchIncome i : club.getMatchIncomes()) {
            if (i != null && i.getCompetitionName() != null && i.getMatchDate() != null
                    && !i.getMatchDate().isBefore(seasonStart)) {
                names.add(i.getCompetitionName());
            }
        }
        return new java.util.ArrayList<>(names);
    }

    /**
     * CONT-14: as {@link #calculateMatchIncomeStats(Club, Integer)} for the gates of one continental cup
     * ({@code competition}, its name on the gate entry); null counts only the gates of no continental cup.
     */
    private MatchIncomeStats calculateMatchIncomeStats(Club club, Integer matchType, String competition) {
        MatchIncomeStats stats = new MatchIncomeStats();
        List<MatchIncome> matchIncomes = club.getMatchIncomes();
        
        if (matchIncomes == null) {
            return stats;
        }
        
        LocalDateTime seasonStart = getCurrentSeasonStart();
        LocalDateTime currentDate = currentGame.getGameDate();
        
        // Track which matches we've already counted (by match ID) to avoid duplicates
        java.util.Set<Long> countedMatchIds = new java.util.HashSet<Long>();
        
        for (MatchIncome income : matchIncomes) {
            // Check match type match (use == for Integer comparison to handle null)
            boolean typeMatches = false;
            if (income.getMatchType() != null && matchType != null) {
                typeMatches = income.getMatchType().equals(matchType);
            } else if (income.getMatchType() == null && matchType == null) {
                typeMatches = true;
            }
            
            if (typeMatches && java.util.Objects.equals(competition, income.getCompetitionName()) &&
                income.getMatchDate() != null &&
                !income.getMatchDate().isBefore(seasonStart)) {
                
                // Only count each match once (by match ID)
                if (income.getMatchId() != null && !countedMatchIds.contains(income.getMatchId())
                        && !visitorsEntry(club, income)) {
                    // If match date is in the past, assume it was played (tickets were sold)
                    // If match date is in the future, it's still selling tickets, so we can count it too
                    // (income represents tickets sold so far)
                    boolean shouldCount = true;
                    
                    // For matches in the future, only count if match date has passed
                    // This prevents counting matches that haven't happened yet
                    if (income.getMatchDate() != null && currentDate != null) {
                        if (income.getMatchDate().isAfter(currentDate)) {
                            // Match is in the future, don't count it yet
                            shouldCount = false;
                        }
                    }
                    
                    if (shouldCount) {
                        // Include in statistics
                        stats.totalRevenue = stats.totalRevenue.add(income.getTicketRevenue());
                        if (income.getAttendance() != null) {
                            stats.totalAttendance += income.getAttendance();
                        }
                        stats.matchCount++;
                        countedMatchIds.add(income.getMatchId());
                    }
                }
            }
        }
        
        return stats;
    }
    
    /**
     * The start of the club's financial season (G-04): the last 1 May rollover of the engagements, or the game's start
     * in its first season (the club's season totals are reset at the rollover). It used to be the game start forever,
     * with the machine's clock as a fallback.
     */
    private LocalDateTime getCurrentSeasonStart() {
        SaveGame save = game.getSession().getGame();
        ContractManager contracts = game.getGameEngine() != null ? game.getGameEngine().getContractManager() : null;
        // FIX-REV3-MONEY (REV3-07): the one window Home's wage cue reads too
        return FinanceWords.seasonStart(save, contracts != null && save.getGameStartDate() != null
                ? Integer.valueOf(contracts.runningSeason(save)) : null);
    }


}