package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.localization.GameFormat;

/**
 * One place for money text (P2-7): pounds sterling, "£1,234.50", whatever the machine's locale.
 * The game font has the £ glyph (droid-sans-13, added for P2-7).
 */
public final class Money {

    public static final String SYMBOL = "£";

    private Money() {
    }

    /** pence in the pound (12d = 1s, 20s = 1 pound) */
    private static final BigDecimal PENCE_PER_POUND = BigDecimal.valueOf(240);

    /**
     * The one place for money text, in the player's chosen format (CRAM-MONEY): pounds, shillings and pence by
     * default, decimal when chosen. Display only; the amount stays a decimal.
     * <p>
     * FIX-ARG-MONEY: {@code amount} is in <b>engine pounds</b> (rules, prices, a match's revenue, offers): a career in a
     * country with its own money converts it at the day's rate. A club's ledger figure (balance, season totals,
     * expense weeks, match incomes) and its contract terms are already in its book money: write those with
     * {@link BookMoney#text(com.rndmodgames.futtoboru.data.Club, BigDecimal)} (or {@link BookMoney#careerText}), never
     * here, or an m$n figure is turned into m$n twice (about 480 times too much).
     */
    public static String format(BigDecimal amount) {
        return GameFormat.money(amount);
    }

    /**
     * "£3 7s 6d": parts at zero are left out ("£3", "7s 6d", "9d", "£0"), but "£3 0s 6d" keeps its place;
     * "-" first when negative.
     */
    public static String formatSd(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        long pence = value.abs().multiply(PENCE_PER_POUND).setScale(0, RoundingMode.HALF_UP).longValueExact();
        if (pence == 0) {
            return SYMBOL + "0";
        }
        long pounds = pence / 240;
        long shillings = pence % 240 / 12;
        long rest = pence % 12;
        StringBuilder text = new StringBuilder(value.signum() < 0 ? "-" : "");
        if (pounds > 0) {
            text.append(SYMBOL).append(new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.UK)).format(pounds));
        }
        if (shillings > 0 || pounds > 0 && rest > 0) {
            text.append(pounds > 0 ? " " : "").append(shillings).append('s');
        }
        if (rest > 0) {
            text.append(pounds > 0 || shillings > 0 ? " " : "").append(rest).append('d');
        }
        return text.toString();
    }

    /**
     * FIN-WORDS: the short £sd style of tight cells (ERA_ECONOMY_MONEY 1.2), position carrying the meaning: "£1/5/6",
     * "£5/0/6", "£1,234/10/-", "£12", "5/6", "5/-", "4d"; "-" for nothing; "-" first when negative. Rounded to the
     * penny, half up, once.
     */
    public static String formatShort(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        long pence = value.abs().multiply(PENCE_PER_POUND).setScale(0, RoundingMode.HALF_UP).longValueExact();
        if (pence == 0) {
            return "-";
        }
        long pounds = pence / 240;
        long shillings = pence % 240 / 12;
        long rest = pence % 12;
        StringBuilder text = new StringBuilder(value.signum() < 0 ? "-" : "");
        if (pounds > 0) {
            text.append(SYMBOL).append(new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.UK)).format(pounds));
            if (shillings > 0 || rest > 0) {
                text.append('/').append(shillings).append('/').append(rest > 0 ? String.valueOf(rest) : "-");
            }
        } else if (shillings > 0) {
            text.append(shillings).append('/').append(rest > 0 ? String.valueOf(rest) : "-");
        } else {
            text.append(rest).append('d');
        }
        return text.toString();
    }

    /** "£1,234.50" ("£0.00" for null); negative amounts as "-£12.00" */
    public static String formatDecimal(BigDecimal amount) {
        BigDecimal value = amount != null ? amount : BigDecimal.ZERO;
        String digits = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.UK)).format(value.abs());
        return (value.signum() < 0 ? "-" : "") + SYMBOL + digits;
    }

    /** Same as {@link #format(BigDecimal)} for any number */
    public static String format(Number amount) {
        return format(amount == null ? null : new BigDecimal(amount.toString()));
    }

    /** DC-04a: the era flag of the pound's Decimal Day (100 new pence from its dated row; used with no currency data) */
    static final String DECIMAL_POUNDS = "league.decimalPounds";

    /**
     * ECO-09: true from the pound's Decimal Day ({@code currencies.json} gbp display switch, 15 Feb 1971 without data):
     * from that day a £ career shows "£1,234.50" whatever style was chosen; before it (and without a day) the chosen
     * style holds. Display only, no amount changes.
     */
    public static boolean decimalPounds(LocalDate day) {
        if (day == null) {
            return false;
        }
        Currencies.Table table = Currencies.table();
        String display = table.get(Amount.GBP) != null ? table.display(Amount.GBP, day) : null;
        return display != null ? Currencies.DECIMAL.equals(display) : com.rndmodgames.futtoboru.engine.era.EraRules.on(day, null, DECIMAL_POUNDS);
    }

    /** ECO-09: the game's day for {@link #decimalPounds}: the career game's date, else the books' day */
    public static LocalDate displayDay() {
        LocalDate day = CareerCurrency.today();
        return day != null ? day : BookMoney.day();
    }

    /**
     * ECO-04: an {@link Amount} in its own money's display style on the game's date ({@link CareerCurrency#today()};
     * see {@link #format(Amount, LocalDate, Currencies.Table, Locale)}).
     */
    public static String format(Amount amount) {
        return format(amount, CareerCurrency.today());
    }

    /** ECO-04: {@link #format(Amount, LocalDate, Currencies.Table, Locale)} with the loaded data and game language */
    public static String format(Amount amount, LocalDate day) {
        return format(amount, day, Currencies.table(), GameFormat.locale());
    }

    /**
     * ECO-04 (D73, ECONOMY_1965 §2.1): an amount in its money's style on {@code day}. Pounds sterling before Decimal Day
     * (15 Feb 1971) read exactly as {@link #format(BigDecimal)} in a £ career (£sd, short £sd or decimal, as chosen);
     * from that day "£1,234.50". Other moneys: symbol, digits to their minor units ("L. 1,250,000" whole lire,
     * "DM 1,250.50", "$1,250.50 m$n": a bare "$" carries its code), Spanish marks in Spanish ("$ 1.250,50 m$n");
     * "-" first when negative. Display only.
     */
    public static String format(Amount amount, LocalDate day, Currencies.Table table, Locale in) {
        if (amount == null) {
            return format((BigDecimal) null);
        }
        String id = amount.currency();
        Currencies.Money money = table == null ? null : table.get(id);
        String display = money != null ? table.display(id, day)
                : Amount.GBP.equals(id) ? (com.rndmodgames.futtoboru.engine.era.EraRules.on(day, null, DECIMAL_POUNDS) ? Currencies.DECIMAL : Currencies.SD)
                : Currencies.DECIMAL;
        if (Amount.GBP.equals(id)) {
            if (Currencies.SD.equals(display)) {
                return poundsInChosenStyle(amount.value());
            }
            return formatDecimal(amount.value());
        }
        int minor = money != null ? table.minorUnits(id, day) : 100;
        String symbol = money != null ? money.symbol() : "";
        String code = money != null ? money.code() : id;
        return decimal(amount.value(), decimals(minor), symbol, "$".equals(symbol) || symbol.isEmpty() ? code : null, in);
    }

    /** The £ branch of {@link GameFormat#money}: chosen decimal, short £sd or ledger £sd */
    private static String poundsInChosenStyle(BigDecimal pounds) {
        if (GameOptions.moneyFormat() == GameOptions.MoneyFormat.DECIMAL) {
            return formatDecimal(pounds);
        }
        return GameOptions.lsdStyle() == GameOptions.LsdStyle.SHORT ? formatShort(pounds) : formatSd(pounds);
    }

    /** decimal places for {@code minorUnits} to the main unit (100 = 2, 1 = 0, 1000 = 3; others 2) */
    private static int decimals(int minorUnits) {
        int places = 0;
        for (int u = minorUnits; u > 1; u /= 10) {
            if (u % 10 != 0) {
                return 2;
            }
            places++;
        }
        return places;
    }

    private static String decimal(BigDecimal value, int places, String symbol, String code, Locale in) {
        boolean spanish = in != null && "es".equals(in.getLanguage());
        Locale marks = spanish ? new Locale("es", "ES") : Locale.UK;
        BigDecimal rounded = value.setScale(places, RoundingMode.HALF_UP);
        String pattern = places == 0 ? "#,##0" : "#,##0." + "0".repeat(places);
        String digits = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(marks)).format(rounded.abs());
        // ARG67R-11: "m$n 1,250.50": the code carries the "$", so a bare "$" is not written before it as well
        if ("$".equals(symbol) && code != null && code.indexOf('$') >= 0) {
            return (rounded.signum() < 0 ? "-" : "") + code + " " + digits;
        }
        String sym = symbol == null || symbol.isEmpty() ? ""
                : symbol + (spanish || spaced(symbol) ? " " : "");
        String suffix = code == null || code.isEmpty() ? "" : " " + code;
        return (rounded.signum() < 0 ? "-" : "") + sym + digits + suffix;
    }

    /** a symbol ending in a letter or a dot ("DM", "L.", "Pts") stands apart from the digits; "$", "£", "US$" do not */
    private static boolean spaced(String symbol) {
        char last = symbol.charAt(symbol.length() - 1);
        return Character.isLetter(last) || last == '.';
    }
}
