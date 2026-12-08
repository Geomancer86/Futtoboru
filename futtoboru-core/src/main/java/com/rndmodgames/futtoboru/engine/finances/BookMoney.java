package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Set;

import com.badlogic.gdx.utils.JsonValue;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * ECO-05 + ECO-06 (D73 Q1 A + Q3 A, docs/design/ECONOMY_1965.md §2.5): the money each club keeps its books in
 * ({@link Club#getBookCurrency()}, a {@code currencies.json} id from its country's dated money) and its books in that
 * money, in the save and in memory alike.
 * <p>
 * A club's ledger (balance, season and month totals, the committee's start balance, weekly snapshots, match incomes,
 * expense weeks, budget) is in its book money: an Argentine club's in pesos m$n. Engine data and every figure that is
 * not on a ledger (rules, admission prices, a match's revenue, quotes, offers and contract terms) stay in engine pounds,
 * the pivot; a pound figure becomes book money where it reaches a club's ledger ({@link #toBooks(Club, BigDecimal)},
 * at the day's rate, to the centavo) and book money goes back to pounds where it meets pound
 * figures ({@link #toPounds}). FIX-ECORATE: the rate is the dated one ({@link FxRates}, pounds to the book money on the
 * game's day, {@link #useDay}) once the money's exchange table has started; before it (Argentina's m$n table starts in
 * 1930) the country's era {@code currencyPerPound} holds, so a 1891/1893 career is what it was. Stored balances are
 * never rescaled when the rate moves: they are already in the club's money. A £ club (and a club of a country with no era rate) has no rate: its books are pounds
 * and nothing it does is touched, so an English game is byte for byte what it was.
 * <p>
 * ECO-11: contract terms are in the club's book money too, in memory and in the save alike (no conversion in the
 * codec): its wage band comes in that money ({@link #termsBand}), so asking wages, offers, AI terms and amateur
 * expenses are reckoned in it, and its wage bill reaches the ledger as it is. Where a club's terms meet a pound figure
 * (a rule in pounds, another money's club) they go through {@link #toPounds} / {@link #convert}.
 * <p>
 * A new club's books start in pounds (its starting balance from the data): {@link #assign} tags it with its money and
 * turns them into it once ({@link #open}). Old saves (version 8 and older) held engine pounds: the v8 to v9 step
 * ({@link #migrate}) tags each club with its money and turns its books into that money once; a club already tagged is
 * left alone, so neither step ever converts twice.
 */
public final class BookMoney {

    /** a club's own money fields (top level of its save object) */
    static final Set<String> CLUB_FIELDS = Set.of("clubBalance", "seasonIncome", "seasonExpenditure",
            "seasonPrizeIncome", "monthIncome", "monthExpenditure");
    /** the club's contracts: terms in its book money, in memory and in the save (ECO-11) */
    static final String CONTRACTS = "playerContracts";
    /** the money fields of each object in a club's book lists, by list */
    static final Map<String, Set<String>> LIST_FIELDS = Map.of(
            "financialHistory", Set.of("balance", "income", "expenditure", "matchDayIncome", "ticketSales",
                    "otherIncome", "playerWages", "staffWages", "facilityCosts", "otherExpenditure"),
            "matchIncomes", Set.of("ticketRevenue", "hospitalityRevenue", "merchandiseRevenue", "guarantee",
                    "leagueLevy", "visitorsShare", "organiserLevy"), // CONT-14: organiserLevy (gateAmount is
                    // in the ground's money, not the club's: never converted)
            "expensesHistory", Set.of("playerWages", "staffWages", "secretaryWage", "stadiumMaintenance",
                    "pitchMaintenance", "materialsEquipment", "travelExpenses", "matchdayExpenses",
                    "administrativeExpenses", "stadiumRent", "otherExpenses", "interestExpenses", "totalExpenses",
                    "subscriptions", "otherIncome", "stadiumValue", "menExpenses"), // SCOT-PLAY-2: menExpenses
            // relegationWageDrop and sellOnFeePercentage are percentages, not money
            CONTRACTS, Set.of("weeklyWage", "signingBonus", "loyaltyBonus", "agentFee", "appearanceFee",
                    "unusedSubstituteFee", "goalBonus", "assistBonus", "cleanSheetBonus", "manOfTheMatchBonus",
                    "leagueWinBonus", "leagueRunnerUpBonus", "cupWinBonus", "cupRunnerUpBonus", "promotionBonus",
                    "top3FinishBonus", "topHalfFinishBonus", "avoidRelegationBonus", "topGoalscorerBonus",
                    "mostAssistsBonus", "playerOfTheYearBonus", "mostCleanSheetsBonus", "goodConductBonus",
                    "gentlemanBonus", "partnershipBonus", "minimumFeeRelease", "relegationReleaseFee",
                    "promotionReleaseFee", "totalWagesPaid", "totalBonusesPaid", "summerWage", "weeklyExpenses",
                    "jobWage", "offeredWage", "offeredSummerWage"));
    /** the money fields of a club's nested objects, by object */
    static final Map<String, Set<String>> OBJECT_FIELDS = Map.of(
            "committee", Set.of("startBalance"),
            "budget", Set.of("expectedGates", "expectedWages", "expectedGround", "expectedOther", "facilityLimit",
                    "actualGates", "actualWages", "actualGround", "actualOther", "actualInterest"));

    /** FIX-ECORATE: the game's day, for the dated pound rate ({@link #rate(Club)}); null before any game */
    private static volatile LocalDate today;

    private BookMoney() {
    }

    /** FIX-ECORATE: the game's day the pound rate is read on ({@code SaveGame.setGameDate}, game load, a new game) */
    public static void useDay(LocalDate day) {
        today = day;
    }

    /** @return the day the pound rate is read on, or null */
    public static LocalDate day() {
        return today;
    }

    // ------------------------------------------------------------------------------------------------ the money

    /** @return the money {@code countryId} keeps its books in on {@code day}; "gbp" without a dated money */
    public static String resolve(String countryId, LocalDate day, Currencies.Table table) {
        String id = countryId == null || table == null ? null : table.countryCurrency(countryId, day);
        return id != null ? id : Amount.GBP;
    }

    /** @return the club's book money: its own, else its country's on {@code day} */
    public static String of(Club club, LocalDate day) {
        if (club == null) {
            return Amount.GBP;
        }
        if (club.getBookCurrency() != null) {
            return club.getBookCurrency();
        }
        return resolve(club.getCountry() == null ? null : club.getCountry().getDataId(), day, Currencies.table());
    }

    /**
     * Gives every club without a book money its country's money on {@code day} (the player's and the AI's, D31) and
     * turns its books, pounds until then, into that money ({@link #open}).
     *
     * @return how many clubs got one
     */
    public static int assign(Collection<Club> clubs, LocalDateTime day) {
        int n = 0;
        LocalDate on = day != null ? day.toLocalDate() : null;
        Currencies.Table table = Currencies.table();
        for (Club c : clubs) {
            if (c != null && c.getBookCurrency() == null) {
                c.setBookCurrency(resolve(c.getCountry() == null ? null : c.getCountry().getDataId(), on, table));
                open(c, on); // ECO-06: its pound books become its money once, at the day's rate
                n++;
            }
        }
        return n;
    }

    /**
     * @return the book money units per engine pound for a club of {@code countryId} keeping {@code currency}: null
     *         (no conversion) for pounds, or when the country has no era rate ({@code currencyPerPound})
     */
    public static BigDecimal perPound(String countryId, String currency, GameData data) {
        return perPound(countryId, currency, data, null);
    }

    /** FIX-ECORATE: {@link #perPound(String, String, GameData)} at the dated rate on {@code day} ({@link #dated}) */
    public static BigDecimal perPound(String countryId, String currency, GameData data, LocalDate day) {
        if (currency == null || Amount.GBP.equals(currency) || countryId == null || data == null) {
            return null;
        }
        DataRecord country = data.get(GameData.COUNTRY, countryId);
        BigDecimal rate = country == null ? null : country.decimal("currencyPerPound");
        rate = rate == null || rate.signum() <= 0 || rate.compareTo(BigDecimal.ONE) == 0 ? null : rate;
        return rate == null ? null : dated(FxRates.table(data), currency, rate, day);
    }

    /**
     * FIX-ECORATE: units of {@code currency} per pound on {@code day} from the dated exchange table, once that
     * money's own table has started; {@code fallback} (the country's era rate) before it, without a day or a rate
     */
    static BigDecimal dated(FxRates.Table table, String currency, BigDecimal fallback, LocalDate day) {
        if (day == null || table == null || currency == null) {
            return fallback;
        }
        java.util.List<FxRates.Rate> own = table.records(currency);
        if (own.isEmpty() || day.isBefore(own.get(0).day())) {
            return fallback;
        }
        BigDecimal r = table.rate(Amount.GBP, currency, day);
        return r == null || r.signum() <= 0 ? fallback : r;
    }

    // ------------------------------------------------------------------------------------------------ the ledger

    /**
     * @return the club's book money units per engine pound: null (its books are pounds) for a £ club, a club not yet
     *         given a money ({@link #assign}) or one whose country has no era rate ({@code currencyPerPound})
     */
    public static BigDecimal rate(Club club) {
        return rate(club, today);
    }

    /** FIX-ECORATE: {@link #rate(Club)} on {@code day} (the dated pound rate once the money's table starts) */
    public static BigDecimal rate(Club club, LocalDate day) {
        if (club == null || club.getBookCurrency() == null || Amount.GBP.equals(club.getBookCurrency())
                || club.getCountry() == null || club.getCountry().getCurrency() == null) {
            return null;
        }
        BigDecimal rate = club.getCountry().getCurrency().perPound();
        if (rate == null || rate.signum() <= 0 || rate.compareTo(BigDecimal.ONE) == 0) {
            return null; // a club of a country with no era rate keeps pound books, untouched
        }
        return day == null ? rate : dated(FxRates.table(), club.getBookCurrency(), rate, day);
    }

    /** @return the money the club's ledger figures are in: its book money when it has a rate, else pounds */
    public static String ledgerMoney(Club club) {
        return rate(club) == null ? Amount.GBP : club.getBookCurrency();
    }

    /**
     * @return {@code pounds} (an engine figure) in the club's book money, to the centavo, half up (D73 Q1 A: minor
     *         units at entry); the very same object for a club without a rate (a £ club's books are untouched)
     */
    public static BigDecimal toBooks(Club club, BigDecimal pounds) {
        return toBooks(club, pounds, today);
    }

    /** FIX-ECORATE: {@link #toBooks(Club, BigDecimal)} at the rate of {@code day} */
    public static BigDecimal toBooks(Club club, BigDecimal pounds, LocalDate day) {
        BigDecimal rate = rate(club, day);
        if (rate == null || pounds == null) {
            return pounds;
        }
        return pounds.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * @return {@code books} (a figure of the club's ledger) in engine pounds, to compare with or feed pound figures;
     *         the very same object for a club without a rate
     */
    public static BigDecimal toPounds(Club club, BigDecimal books) {
        return toPounds(club, books, today);
    }

    /** FIX-ECORATE: {@link #toPounds(Club, BigDecimal)} at the rate of {@code day} */
    public static BigDecimal toPounds(Club club, BigDecimal books, LocalDate day) {
        BigDecimal rate = rate(club, day);
        if (rate == null || books == null) {
            return books;
        }
        return scale(books, rate, false);
    }

    /** ECO-11: the club's balance in its book money (zero without one), to weigh against its terms and wage bill */
    public static BigDecimal balanceBooks(Club club) {
        BigDecimal balance = club != null ? club.getClubBalance() : null;
        return balance == null ? BigDecimal.ZERO : balance;
    }

    /** ECO-11: pence of the club's own money (its terms' 1/240) as engine pence; the same number for a £ club */
    public static int enginePence(Club club, int pence) {
        BigDecimal rate = rate(club);
        return rate == null ? pence : BigDecimal.valueOf(pence).divide(rate, 0, RoundingMode.HALF_UP).intValue();
    }

    /** ECO-11: {@code band} (engine pounds) in the club's book money; the same band for a club without a rate */
    public static com.rndmodgames.futtoboru.data.ContractBand termsBand(Club club,
            com.rndmodgames.futtoboru.data.ContractBand band) {
        if (band == null) {
            return null;
        }
        // FIX-ARG-WAGES: a start pack's club (1965 Argentina) prices its band as its opening contracts were set: the
        // book money times the pack's wage scale (PackBooks); no scale, the plain rate (every other club unchanged)
        BigDecimal rate = rate(club);
        BigDecimal scale = club != null ? club.getWageScale() : null;
        if (scale != null && scale.signum() > 0) {
            rate = (rate != null ? rate : BigDecimal.ONE).multiply(scale);
        }
        return band.inMoney(rate);
    }

    /**
     * FIX-ARG-WAGES: the club's units per pound from the dated exchange table on {@code day}, once its money's table
     * has started (Argentina's m$n from 1930); null before it, for a £ club or without a day (the era rate governs then)
     */
    public static BigDecimal tableRate(Club club, LocalDate day) {
        if (day == null || rate(club, day) == null) {
            return null;
        }
        FxRates.Table table = FxRates.table();
        java.util.List<FxRates.Rate> own = table == null ? java.util.List.of() : table.records(club.getBookCurrency());
        if (own.isEmpty() || day.isBefore(own.get(0).day())) {
            return null;
        }
        BigDecimal r = table.rate(Amount.GBP, club.getBookCurrency(), day);
        return r == null || r.signum() <= 0 ? null : r;
    }

    /**
     * ECO-11: a figure of {@code from}'s books (its terms or ledger) in {@code to}'s book money, through pounds; the very
     * same object when both keep the same money (or neither has a rate)
     */
    public static BigDecimal convert(Club from, Club to, BigDecimal books) {
        if (books == null || ledgerMoney(from).equals(ledgerMoney(to)) && java.util.Objects.equals(rate(from), rate(to))) {
            return books;
        }
        BigDecimal pounds = toPounds(from, books);
        BigDecimal rate = rate(to);
        return rate == null ? pounds : pounds.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * ECO-11: a contract term of the club {@code clubId} (of the career's game) as money text in that club's money
     * ({@link #text}); {@link Money#format(BigDecimal)} when the club is not known
     */
    public static String termsText(Long clubId, BigDecimal amount) {
        Club club = CareerCurrency.clubOfGame(clubId);
        return club == null ? Money.format(amount) : text(club, amount);
    }

    /** @return the club's balance in engine pounds (zero without one), for rules and prices reckoned in pounds */
    public static BigDecimal balancePounds(Club club) {
        BigDecimal balance = club != null ? club.getClubBalance() : null;
        return balance == null ? BigDecimal.ZERO : toPounds(club, balance);
    }

    /** @return a figure of the club's ledger as an {@link Amount} in its {@linkplain #ledgerMoney ledger money} */
    public static Amount amount(Club club, BigDecimal books) {
        return Amount.of(books, ledgerMoney(club));
    }

    /**
     * @return a figure of the club's ledger as money text, read directly in its own money ("$1,250.50 m$n", no
     *         conversion); a £ club's figure exactly as {@link Money#format(BigDecimal)} writes it in a £ career
     */
    public static String text(Club club, BigDecimal books) {
        String money = ledgerMoney(club);
        if (Amount.GBP.equals(money) && CareerCurrency.active() == null) {
            return Money.format(books);
        }
        return Money.format(Amount.of(books, money));
    }

    /** @return a figure of the career club's ledger as money text ({@link #text}), for the desk's screens and letters */
    public static String careerText(BigDecimal books) {
        return text(CareerCurrency.careerClub(), books);
    }

    /**
     * Turns a week's expenses, worked out in engine pounds, into the club's book money, each line to the centavo and
     * the total their sum (nothing for a £ club).
     */
    public static void weekToBooks(Club club, com.rndmodgames.futtoboru.data.ClubExpenses week) {
        BigDecimal rate = rate(club);
        if (rate != null && week != null) {
            scaleObject(week, LIST_FIELDS.get("expensesHistory"), rate, true);
            week.calculateTotal();
        }
    }

    /**
     * Turns a club's books, kept in pounds until it has a money, into its book money once: the in-memory twin of the
     * save's v8 step (every field the save holds in book money, the contract terms included since ECO-11).
     */
    static void open(Club club, LocalDate day) {
        BigDecimal rate = rate(club, day != null ? day : today);
        if (rate == null) {
            return;
        }
        rescale(club, rate);
    }

    /**
     * Multiplies every book money field of the club (balance and totals, committee start balance, budget, weekly
     * snapshots, match incomes, expense weeks, contract terms) by {@code factor}, exactly: {@link #open} with the day's
     * rate, ECO-09's redenomination with {@code 1 / ratio}.
     */
    static void rescale(Club club, BigDecimal factor) {
        if (club == null || factor == null) {
            return;
        }
        BigDecimal rate = factor;
        scaleObject(club, CLUB_FIELDS, rate, false);
        if (club.getCommittee() != null) {
            scaleObject(club.getCommittee(), OBJECT_FIELDS.get("committee"), rate, false);
        }
        if (club.getBudget() != null) {
            scaleObject(club.getBudget(), OBJECT_FIELDS.get("budget"), rate, false);
        }
        for (Object o : club.getFinancialHistory()) {
            scaleObject(o, LIST_FIELDS.get("financialHistory"), rate, false);
        }
        for (Object o : club.getMatchIncomes()) {
            scaleObject(o, LIST_FIELDS.get("matchIncomes"), rate, false);
        }
        for (Object o : club.getExpensesHistory()) {
            scaleObject(o, LIST_FIELDS.get("expensesHistory"), rate, false);
        }
        for (Object o : club.getPlayerContracts()) { // ECO-11: the terms too, as the v8 step does
            scaleObject(o, LIST_FIELDS.get(CONTRACTS), rate, false);
        }
        for (Object o : club.getMoneyEvents()) { // MONEY-EVENTS: grants, loans, repayments
            scaleObject(o, MONEY_EVENT_FIELDS, rate, false);
        }
        if (club.getMembership() != null) { // ECO-15: dues, directors' loans, dividend (never in a v8 save)
            scaleObject(club.getMembership(), MEMBERSHIP_FIELDS, rate, false);
            for (Object o : club.getMembership().getDues()) {
                scaleObject(o, DUES_FIELDS, rate, false);
            }
        }
    }

    /** ARG65-08: the club's contract money fields times {@code factor}, exactly (a pack's wage bill set over the opening terms) */
    static void scaleContracts(Club club, BigDecimal factor) {
        for (Object o : club.getPlayerContracts()) {
            scaleObject(o, LIST_FIELDS.get(CONTRACTS), factor, false);
        }
    }

    /** ECO-15: the money fields of a club's membership books and of each month's dues */
    static final Set<String> MEMBERSHIP_FIELDS = Set.of("directorsLoans", "dividendBase", "lastDividend");
    static final Set<String> DUES_FIELDS = Set.of("amount");
    /** MONEY-EVENTS: the money fields of each line of a club's money-event ledger */
    static final Set<String> MONEY_EVENT_FIELDS = Set.of("amount", "owed", "perSeason");

    /** multiplies each named BigDecimal field of {@code o} (and its superclasses) by {@code rate}: exactly, or to the centavo */
    private static void scaleObject(Object o, Set<String> fields, BigDecimal rate, boolean centavos) {
        if (o == null) {
            return;
        }
        for (Class<?> k = o.getClass(); k != null && k != Object.class; k = k.getSuperclass()) {
            for (java.lang.reflect.Field f : k.getDeclaredFields()) {
                if (f.getType() != BigDecimal.class || !fields.contains(f.getName())
                        || java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    BigDecimal v = (BigDecimal) f.get(o);
                    if (v != null) {
                        BigDecimal scaled = v.multiply(rate);
                        f.set(o, centavos ? scaled.setScale(2, RoundingMode.HALF_UP) : scaled);
                    }
                } catch (IllegalAccessException | RuntimeException e) {
                    throw new IllegalStateException("cannot convert " + k.getSimpleName() + "." + f.getName(), e);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the save

    /**
     * Save step v8 to v9: every club object without a {@code bookCurrency} gets its country's money on the game's
     * date, and its books (engine pounds until now) are turned into that money once.
     */
    public static JsonValue migrate(JsonValue root, GameData data) {
        if (root == null) {
            return root;
        }
        LocalDate day = gameDay(root);
        Currencies.Table table = Currencies.table(data);
        for (JsonValue c = list(root, "clubs"); c != null; c = c.next) {
            if (!c.isObject() || c.has("bookCurrency")) {
                continue;
            }
            String country = string(c, "country");
            String money = resolve(country, day, table);
            c.addChild("bookCurrency", new JsonValue(money));
            scaleClub(c, perPound(country, money, data, day), true);
        }
        return root;
    }

    /**
     * Save step v9 to v10 (ECO-11): the committee's wage band ({@code committee.wageBandPence}) of a club with its own
     * money was reckoned in engine pence; its terms are now in its book money, so the band is turned into that money
     * once (a £ club is not touched).
     */
    public static JsonValue migrateTerms(JsonValue root, GameData data) {
        if (root == null) {
            return root;
        }
        for (JsonValue c = list(root, "clubs"); c != null; c = c.next) {
            if (!c.isObject()) {
                continue;
            }
            BigDecimal rate = perPound(string(c, "country"), string(c, "bookCurrency"), data, gameDay(root));
            JsonValue committee = c.get("committee");
            JsonValue band = committee != null && committee.isObject() ? committee.get("wageBandPence") : null;
            if (rate == null || band == null || !band.isNumber()) {
                continue;
            }
            long pence = BigDecimal.valueOf(band.asLong()).multiply(rate).setScale(0, RoundingMode.HALF_UP).longValue();
            band.set(pence, null);
        }
        return root;
    }

    /** multiplies (to books) or divides (to the engine) every money field of one club object by {@code rate} */
    static void scaleClub(JsonValue club, BigDecimal rate, boolean toBooks) {
        if (rate == null) {
            return;
        }
        scaleFields(club, CLUB_FIELDS, rate, toBooks);
        for (Map.Entry<String, Set<String>> e : OBJECT_FIELDS.entrySet()) {
            JsonValue o = club.get(e.getKey());
            if (o != null && o.isObject()) {
                scaleFields(o, e.getValue(), rate, toBooks);
            }
        }
        for (Map.Entry<String, Set<String>> e : LIST_FIELDS.entrySet()) {
            for (JsonValue o = list(club, e.getKey()); o != null; o = o.next) {
                if (o.isObject()) {
                    scaleFields(o, e.getValue(), rate, toBooks);
                }
            }
        }
    }

    private static void scaleFields(JsonValue o, Set<String> fields, BigDecimal rate, boolean toBooks) {
        for (JsonValue v = o.child; v != null; v = v.next) {
            if (v.name == null || !fields.contains(v.name) || !(v.isString() || v.isNumber())) {
                continue;
            }
            BigDecimal value;
            try {
                value = new BigDecimal(v.asString());
            } catch (NumberFormatException e) {
                continue;
            }
            String scaled = scale(value, rate, toBooks).toPlainString();
            if (v.isString()) {
                v.set(scaled);
            } else {
                v.set(Double.parseDouble(scaled), scaled);
            }
        }
    }

    /**
     * @return {@code value x rate} (exact) or {@code value / rate}: exact when the quotient terminates (a figure the
     *         game wrote comes back to the very same pounds, scale and all), else to 12 places, half up
     */
    static BigDecimal scale(BigDecimal value, BigDecimal rate, boolean toBooks) {
        if (toBooks) {
            return value.multiply(rate);
        }
        try {
            return value.divide(rate);
        } catch (ArithmeticException e) {
            return value.divide(rate, Math.max(12, value.scale()), RoundingMode.HALF_UP);
        }
    }

    private static LocalDate gameDay(JsonValue root) {
        JsonValue game = root.get("game");
        String text = game == null ? null : string(game, "gameDate");
        if (text == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(text).toLocalDate();
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static String string(JsonValue o, String field) {
        JsonValue v = o == null ? null : o.get(field);
        return v != null && v.isString() ? v.asString() : null;
    }

    private static JsonValue list(JsonValue v, String field) {
        JsonValue l = v == null ? null : v.get(field);
        return l == null ? null : l.child;
    }
}
