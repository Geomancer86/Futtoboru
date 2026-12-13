package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubMoneyEntry;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * MONEY-EVENTS (FUT-05 G6, "money with a memory"): dated real club money events, data in any pack's
 * {@code economy/money_events.json} (spec {@code club_money_event}, docs/DATA_MODEL.md). On the event's date the club's
 * balance moves by its signed amount, in the club's own book money, for the AI's clubs and the player's alike (D31); a
 * loan keeps what is still owed and is repaid by its terms on each anniversary of its day until clear. Every line lands
 * in the club's money-event ledger ({@link Club#getMoneyEvents()}), which the Finances screen shows as its own line; the
 * player's club also gets a letter. No country or era is named here: the rows carry it all.
 */
public final class MoneyEvents {

    static final String SPEC = "club_money_event";

    /** one money event: {@code amount} signed in the club's book money; a loan owes {@code principal} (default the amount) */
    public record Row(String id, String club, LocalDate date, BigDecimal amount, String kind, BigDecimal principal,
            BigDecimal perSeason, int years, String reason, String confidence) {
    }

    private MoneyEvents() {
    }

    /** @return the events of the loaded game data (none before a database is loaded) */
    public static List<Row> rows() {
        DatabaseLoader db = DatabaseLoader.loadedOrNull();
        GameData data = db != null ? db.getGameData() : null;
        List<Row> out = new ArrayList<>();
        if (data != null) {
            for (DataRecord r : data.records(SPEC, null)) {
                BigDecimal principal = r.decimal("principal");
                BigDecimal perSeason = r.decimal("repaymentPerSeason");
                Integer years = r.integer("years");
                out.add(new Row(r.str("id", null), r.ref("club"), LocalDate.parse(r.str("date")), r.decimal("amount"),
                        r.str("kind", "other"), principal, perSeason, years != null ? years : 0, r.str("reason", null),
                        r.str("confidence", "placeholder")));
            }
        }
        return out;
    }

    /** The day step: today's events, then today's loan repayments. @return the lines booked */
    public static int daily(SaveGame game, LocalDate day, Consumer<Message> deliver) {
        return daily(game, day, rows(), deliver);
    }

    /** {@link #daily(SaveGame, LocalDate, Consumer)} over the given rows (the data's, or a test's) */
    public static int daily(SaveGame game, LocalDate day, List<Row> rows, Consumer<Message> deliver) {
        if (game == null || day == null) {
            return 0;
        }
        int n = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            for (Row r : rows) {
                if (r.date().equals(day) && r.club() != null && r.club().equals(club.getDataId())
                        && !booked(club, r.id(), day)) {
                    apply(club, r);
                    n++;
                    if (club == game.getCurrentClub() && deliver != null) {
                        deliver.accept(letter(club, r));
                    }
                }
            }
            n += repay(club, day);
        }
        return n;
    }

    private static boolean booked(Club club, String id, LocalDate day) {
        for (ClubMoneyEntry e : club.getMoneyEvents()) {
            if (id.equals(e.getEventId()) && e.getDay() != null && e.getDay().toLocalDate().equals(day)) {
                return true;
            }
        }
        return false;
    }

    private static void apply(Club club, Row r) {
        BigDecimal amount = r.amount() != null ? r.amount() : BigDecimal.ZERO;
        ClubMoneyEntry e = new ClubMoneyEntry(r.id(), r.date().atStartOfDay(), r.kind(), amount, r.reason());
        if ("loan".equals(r.kind())) {
            BigDecimal principal = r.principal() != null ? r.principal() : amount;
            e.setOwed(principal);
            BigDecimal per = r.perSeason() != null ? r.perSeason()
                    : principal.divide(BigDecimal.valueOf(Math.max(1, r.years())), 2, RoundingMode.HALF_UP);
            e.setPerSeason(per);
        }
        club.getMoneyEvents().add(e);
        move(club, amount);
        if (isIncome(e)) {
            club.setSeasonIncome(club.getSeasonIncome().add(amount));
            club.setMonthIncome(club.getMonthIncome().add(amount));
        }
    }

    /** a loan's anniversary: its yearly sum (never more than what is owed) leaves the balance */
    private static int repay(Club club, LocalDate day) {
        int n = 0;
        for (ClubMoneyEntry loan : new ArrayList<>(club.getMoneyEvents())) {
            if (!loan.isOpenLoan() || loan.getDay() == null) {
                continue;
            }
            LocalDate taken = loan.getDay().toLocalDate();
            if (day.getYear() <= taken.getYear() || day.getMonthValue() != taken.getMonthValue()
                    || day.getDayOfMonth() != taken.getDayOfMonth() || booked(club, loan.getEventId(), day)) {
                continue;
            }
            BigDecimal pay = loan.getPerSeason().min(loan.getOwed());
            if (pay.signum() <= 0) {
                continue;
            }
            loan.setOwed(loan.getOwed().subtract(pay));
            club.getMoneyEvents().add(new ClubMoneyEntry(loan.getEventId(), day.atStartOfDay(), "repayment", pay.negate(),
                    loan.getReason()));
            move(club, pay.negate());
            club.setSeasonExpenditure(club.getSeasonExpenditure().add(pay)); // MONEY-EVENTS-b: an expense line
            club.setMonthExpenditure(club.getMonthExpenditure().add(pay));
            n++;
        }
        return n;
    }

    /** a grant or other receipt is income; a loan is debt, a payment only leaves the balance */
    private static boolean isIncome(ClubMoneyEntry e) {
        return !"loan".equals(e.getKind()) && !"repayment".equals(e.getKind()) && e.getAmount().signum() > 0;
    }

    /** the balance moves */
    private static void move(Club club, BigDecimal amount) {
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        club.setClubBalance(balance.add(amount));
    }

    private static Message letter(Club club, Row r) {
        BigDecimal amount = r.amount() != null ? r.amount() : BigDecimal.ZERO;
        String[] key = "loan".equals(r.kind()) ? new String[] { "money_event_loan_title", "money_event_loan_text" }
                : amount.signum() < 0 ? new String[] { "money_event_charge_title", "money_event_charge_text" }
                        : "grant".equals(r.kind()) ? new String[] { "money_event_grant_title", "money_event_grant_text" }
                                : new String[] { "money_event_other_title", "money_event_other_text" };
        String reason = r.reason() != null ? r.reason() : "";
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType("MONEY_EVENT");
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.getValue(key[0]));
        m.setPlainTextMessage(LanguageModLoader.format(key[1], BookMoney.text(club, amount.abs()), reason,
                club.getName()));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    // ------------------------------------------------------------------------------------------------ reading

    /** @return what the club's money events brought in as income (grants and other receipts) since {@code from}, book money */
    public static BigDecimal receivedSince(Club club, java.time.LocalDateTime from) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubMoneyEntry e : club.getMoneyEvents()) {
            if (isIncome(e) && e.getDay() != null && (from == null || !e.getDay().isBefore(from))) {
                sum = sum.add(e.getAmount());
            }
        }
        return sum;
    }

    /** @return what the club's loans repaid since {@code from} (positive), book money */
    public static BigDecimal repaidSince(Club club, java.time.LocalDateTime from) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubMoneyEntry e : club.getMoneyEvents()) {
            if ("repayment".equals(e.getKind()) && e.getDay() != null && (from == null || !e.getDay().isBefore(from))) {
                sum = sum.subtract(e.getAmount());
            }
        }
        return sum;
    }

    /** what is still to come for a club by a day: events on their dates and loan repayments on their anniversaries */
    public record Ahead(BigDecimal events, int eventCount, BigDecimal repayments, int repaymentCount) {
    }

    /** @return the club's known future money events and due repayments after {@code today} up to {@code end} (book money) */
    public static Ahead ahead(Club club, List<Row> rows, LocalDate today, LocalDate end) {
        BigDecimal events = BigDecimal.ZERO;
        int eventCount = 0;
        for (Row r : rows) {
            if (r.club() != null && r.club().equals(club.getDataId()) && r.date().isAfter(today)
                    && !r.date().isAfter(end) && r.amount() != null && r.amount().signum() != 0
                    && !booked(club, r.id(), r.date())) {
                events = events.add(r.amount());
                eventCount++;
            }
        }
        BigDecimal repayments = BigDecimal.ZERO;
        int repaymentCount = 0;
        for (ClubMoneyEntry loan : club.getMoneyEvents()) {
            if (!loan.isOpenLoan() || loan.getDay() == null) {
                continue;
            }
            LocalDate taken = loan.getDay().toLocalDate();
            BigDecimal left = loan.getOwed();
            for (int year = Math.max(today.getYear(), taken.getYear() + 1); year <= end.getYear() && left.signum() > 0;
                    year++) {
                LocalDate due = taken.getMonthValue() == 2 && taken.getDayOfMonth() == 29 && !java.time.Year.isLeap(year) // SEASON-WINDOW-OK: a loan due on its calendar anniversary
                        ? LocalDate.of(year, 2, 28) : LocalDate.of(year, taken.getMonth(), taken.getDayOfMonth()); // SEASON-WINDOW-OK: a loan due on its calendar anniversary
                if (due.isAfter(today) && !due.isAfter(end)) {
                    BigDecimal pay = loan.getPerSeason().min(left);
                    if (pay.signum() > 0) {
                        repayments = repayments.add(pay);
                        repaymentCount++;
                        left = left.subtract(pay);
                    }
                }
            }
        }
        return new Ahead(events, eventCount, repayments, repaymentCount);
    }

    /** @return what the club's money-event loans still owe, book money */
    public static BigDecimal owed(Club club) {
        BigDecimal sum = BigDecimal.ZERO;
        for (ClubMoneyEntry e : club.getMoneyEvents()) {
            sum = sum.add(e.getOwed());
        }
        return sum;
    }
}
