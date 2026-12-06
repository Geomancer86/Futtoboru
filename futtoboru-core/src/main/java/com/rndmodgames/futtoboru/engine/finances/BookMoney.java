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
 * ECO-05 (D73 Q1 A + Q3 A, docs/design/ECONOMY_1965.md §2.5): the money each club keeps its books in
 * ({@link Club#getBookCurrency()}, a {@code currencies.json} id from its country's dated money) and the save's books in
 * that money.
 * <p>
 * A save holds a club's books (balance, season and month totals, the committee's start balance, weekly snapshots,
 * match incomes, expense weeks, contracts, budget) in its book money: an Argentine club's in pesos m$n, the engine
 * pounds times the country's {@code currencyPerPound} (11.45). The engine itself still reckons in pounds until ECO-06,
 * so the codec converts at its boundary: {@link #toBooks} when it writes, {@link #toEngine} when it reads. The player
 * sees the same figures as before (CareerCurrency shows engine pounds at the same rate). A £ club's books are never
 * touched, so an English save is byte for byte what it was plus its {@code bookCurrency}.
 * <p>
 * Old saves (version 8 and older) held engine pounds: the v8 to v9 step ({@link #migrate}) tags each club with its
 * money and turns its books into that money once; a club already tagged is left alone, so the step never converts twice.
 */
public final class BookMoney {

    /** a club's own money fields (top level of its save object) */
    static final Set<String> CLUB_FIELDS = Set.of("clubBalance", "seasonIncome", "seasonExpenditure",
            "seasonPrizeIncome", "monthIncome", "monthExpenditure");
    /** the money fields of each object in a club's book lists, by list */
    static final Map<String, Set<String>> LIST_FIELDS = Map.of(
            "financialHistory", Set.of("balance", "income", "expenditure", "matchDayIncome", "ticketSales",
                    "otherIncome", "playerWages", "staffWages", "facilityCosts", "otherExpenditure"),
            "matchIncomes", Set.of("ticketRevenue", "hospitalityRevenue", "merchandiseRevenue", "guarantee"),
            "expensesHistory", Set.of("playerWages", "staffWages", "secretaryWage", "stadiumMaintenance",
                    "pitchMaintenance", "materialsEquipment", "travelExpenses", "matchdayExpenses",
                    "administrativeExpenses", "stadiumRent", "otherExpenses", "interestExpenses", "totalExpenses",
                    "subscriptions", "otherIncome", "stadiumValue"),
            // relegationWageDrop and sellOnFeePercentage are percentages, not money
            "playerContracts", Set.of("weeklyWage", "signingBonus", "loyaltyBonus", "agentFee", "appearanceFee",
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

    private BookMoney() {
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
     * Gives every club without a book money its country's money on {@code day} (the player's and the AI's, D31).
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
        if (currency == null || Amount.GBP.equals(currency) || countryId == null || data == null) {
            return null;
        }
        DataRecord country = data.get(GameData.COUNTRY, countryId);
        BigDecimal rate = country == null ? null : country.decimal("currencyPerPound");
        return rate == null || rate.signum() <= 0 || rate.compareTo(BigDecimal.ONE) == 0 ? null : rate;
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
            scaleClub(c, perPound(country, money, data), true);
        }
        return root;
    }

    /** Writing: the engine pounds of each club's books in the tree become its book money. */
    public static void toBooks(JsonValue root, GameData data) {
        convert(root, data, true);
    }

    /** Reading: each club's books in the tree, in its book money, become engine pounds. */
    public static void toEngine(JsonValue root, GameData data) {
        convert(root, data, false);
    }

    private static void convert(JsonValue root, GameData data, boolean toBooks) {
        for (JsonValue c = list(root, "clubs"); c != null; c = c.next) {
            if (c.isObject()) {
                scaleClub(c, perPound(string(c, "country"), string(c, "bookCurrency"), data), toBooks);
            }
        }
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
