package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.Locale;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.data.Currency;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * ARG-PLAY-4 (D71 Q3): the money of the career's country. Engine figures (prices, quotes, offers, contract terms) are
 * pounds; a career at a club of a country with its own money ({@code countries.json} {@code currencyCode},
 * {@link Currency}) shows them in that money at the fixed era rate: "$1,250.50 m$n" in English, "$ 1.250,50 m$n" in
 * Spanish. A club's books are already in its own money (ECO-06) and read directly ({@link BookMoney#text}), with no
 * rate applied. A £ career (England, Scotland) has
 * no currency and keeps the £sd text byte for byte ({@link GameFormat#money}). Display only: no amount changes.
 * <p>
 * The {@linkplain #poundLine £ comparison line} gives a sum in sterling at the dated era rate: the peso amount over
 * {@code goldPerPound x} the day's {@linkplain GoldPremium gold premium}.
 */
public final class CareerCurrency {

    private static volatile SaveGame game;
    private static volatile SaveGame lastGame;
    private static volatile Club lastClub;

    private CareerCurrency() {
    }

    /** {@code Futtoboru.setCurrentGame}: the game whose career club decides the money */
    public static void useGame(SaveGame current) {
        game = current;
        if (current != null && current.getGameDate() != null) {
            BookMoney.useDay(current.getGameDate().toLocalDate()); // FIX-ECORATE: the game's day for the pound rate
        }
    }

    /** @return the country of the career's club (also while the committee runs it), or null */
    public static Country country() {
        Club club = club();
        if (club == null) { // NATARG-11: a desk-only national manager is paid in his side's money
            SaveGame g = game;
            com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.loadedOrNull();
            String side = g == null || db == null ? null : com.rndmodgames.futtoboru.engine.internationals.NationalJob.country(g);
            return side == null || !com.rndmodgames.futtoboru.engine.internationals.NationalJob.deskOnly(g) ? null
                    : db.getCountryByDataId(side);
        }
        return club.getCountry();
    }

    /** ECO-06: the career's club (also while the committee runs it), whose books the desk shows; or null */
    public static Club careerClub() {
        return club();
    }

    /** @return the career's club (also while the committee runs it), or null */
    private static Club club() {
        SaveGame g = game;
        if (g == null || g.getOwner() == null || g.getOwner().getCurrentClubId() == null) {
            return null;
        }
        Long id = g.getOwner().getCurrentClubId();
        Club club = lastClub;
        if (club == null || lastGame != g || !id.equals(club.getId())) { // every money label asks: skip the club scan
            club = g.getClubById(id);
            lastClub = club;
            lastGame = g;
        }
        return club;
    }

    /** ECO-11: a club of the career's game by id (null without a game or such a club), for its terms' money */
    public static Club clubOfGame(Long id) {
        SaveGame g = game;
        if (g == null || id == null) {
            return null;
        }
        Club career = club();
        return career != null && id.equals(career.getId()) ? career : g.getClubById(id);
    }

    /** @return the career's own money, or null for pounds sterling */
    public static Currency active() {
        Country c = country();
        return c == null ? null : c.getCurrency();
    }

    /** @return {@code pounds} (engine pounds) in {@code currency} at its era rate, to the centavo, half up */
    public static BigDecimal toLocal(BigDecimal pounds, Currency currency) {
        BigDecimal value = pounds != null ? pounds : BigDecimal.ZERO;
        BigDecimal rate = currency.perPound();
        Club club = club();
        if (club != null && club.getCountry() != null && currency.equals(club.getCountry().getCurrency())) {
            BigDecimal dated = BookMoney.rate(club); // FIX-ECORATE: the career's money at the day's rate, as its books
            if (dated != null) {
                rate = dated;
            }
        }
        return value.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    /** {@link #format(BigDecimal, Currency, Locale)} in the game language */
    public static String format(BigDecimal pounds, Currency currency) {
        return format(pounds, currency, GameFormat.locale());
    }

    /**
     * "m$n 1,250.50" (English) or "m$n 1.250,50" (Spanish); "-" first when negative.
     */
    public static String format(BigDecimal pounds, Currency currency, Locale in) {
        BigDecimal local = toLocal(pounds, currency);
        boolean spanish = in != null && "es".equals(in.getLanguage());
        Locale marks = spanish ? new Locale("es", "ES") : Locale.UK;
        String digits = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(marks)).format(local.abs());
        // ECO-09: after a redenomination the career club's books are in the new money ("$a" from 1970, not "m$n")
        Currencies.Money book = bookMoney(currency);
        String sym = book != null ? book.symbol() : currency.symbol();
        String codeText = book != null && book.code() != null ? book.code() : currency.code();
        // ARG67R-11: a bare "$" with a code that carries its own "$" is written once, as the code leads: "m$n 1,250.50"
        if ("$".equals(sym) && codeText != null && codeText.indexOf('$') >= 0) {
            return (local.signum() < 0 ? "-" : "") + codeText + " " + digits;
        }
        String symbol = sym == null || sym.isEmpty() ? "" : sym + (spanish ? " " : "");
        String code = codeText == null || codeText.isEmpty() ? "" : " " + codeText;
        return (local.signum() < 0 ? "-" : "") + symbol + digits + code;
    }

    /** ECO-09: the career club's book money (currencies.json) when {@code currency} is its country's, else null */
    private static Currencies.Money bookMoney(Currency currency) {
        Club club = club();
        if (club == null || club.getBookCurrency() == null || Amount.GBP.equals(club.getBookCurrency())
                || club.getCountry() == null || !currency.equals(club.getCountry().getCurrency())) {
            return null;
        }
        return Currencies.table().get(club.getBookCurrency());
    }

    /**
     * @return {@code pounds} (engine pounds) in pounds sterling on {@code day}: the local sum over {@code goldPerPound
     *         x premium} (the paper money's gold value that day); the engine pounds themselves when the money has no
     *         gold rate or the country no series
     */
    public static BigDecimal sterling(BigDecimal pounds, Currency currency, BigDecimal premium) {
        BigDecimal value = pounds != null ? pounds : BigDecimal.ZERO;
        if (currency == null || currency.goldPerPound() == null || premium == null || premium.signum() <= 0) {
            return value;
        }
        return toLocal(value, currency).divide(currency.goldPerPound().multiply(premium), 4, RoundingMode.HALF_UP);
    }

    /**
     * @return the faint "(about £98)" under a sum in a non-£ career on {@code day}, or null in a £ career, with the
     *         option off ({@link GameOptions#poundLine()}) or no amount; whole pounds from a pound up, £sd below
     */
    public static String poundLine(BigDecimal pounds, LocalDate day) {
        Currency currency = active();
        if (currency == null || !GameOptions.poundLine() || pounds == null) {
            return null;
        }
        if (BookMoney.tableRate(club(), day) != null) {
            return line(pounds); // FIX-ARG-WAGES: on the dated table (1965) engine pounds are sterling at the day's rate
        }
        return poundLine(pounds, currency, GoldPremium.on(country(), day));
    }

    /**
     * @return {@code pounds} as money text followed, in a non-£ career with the option on, by " (about £98)" at the
     *         game's date: for sums in a sentence (a letter, a spend dialog); just the money text otherwise
     */
    public static String withPoundLine(BigDecimal pounds) {
        SaveGame g = game;
        String line = g == null || g.getGameDate() == null ? null : poundLine(pounds, g.getGameDate().toLocalDate());
        return line == null ? GameFormat.money(pounds) : GameFormat.money(pounds) + " " + line;
    }

    /** @return the game's date, or null without a game */
    public static LocalDate today() {
        SaveGame g = game;
        return g == null || g.getGameDate() == null ? null : g.getGameDate().toLocalDate();
    }

    /**
     * ECO-04: the id of the career club's money on {@code day}: its {@code bookCurrency} (ECO-05), else the country's
     * dated {@code currencies} ({@code currencies.json}); "gbp" without a career, a country or a period on that day.
     */
    public static String clubMoney(LocalDate day) {
        Club club = club();
        // ECO-05: the club's own book money once it has one
        if (club != null && club.getBookCurrency() != null) {
            return club.getBookCurrency();
        }
        return clubMoney(club == null ? null : club.getCountry(), day, Currencies.table());
    }

    /** {@link #clubMoney(LocalDate)} for any country and table */
    public static String clubMoney(Country country, LocalDate day, Currencies.Table table) {
        String id = country == null || table == null ? null : table.countryCurrency(country.getDataId(), day);
        return id != null ? id : Amount.GBP;
    }

    /**
     * ECO-04: the money of the comparison line under a club's sums: pounds sterling (the D71 "£ line"; a US$ setting
     * may follow, ECONOMY_1965 §2.1).
     */
    public static String referenceMoney() {
        return Amount.GBP;
    }

    /**
     * ECO-04: engine pounds as an {@link Amount} in the career club's money at its era rate ({@link #toLocal}); pounds
     * stay pounds in a £ career. Bridge until ECO-05 keeps the books in their own money.
     */
    public static Amount clubAmount(BigDecimal pounds) {
        Currency currency = active();
        if (currency == null) {
            return Amount.gbp(pounds);
        }
        return Amount.of(toLocal(pounds, currency), clubMoney(today()));
    }

    /**
     * ECO-04: the faint "(about £98)" reference line under {@code amount} on {@code day}: null when the amount is
     * already in the {@linkplain #referenceMoney reference money}, the option is off, or there is no rate to it yet
     * (only the career country's gold rate exists before ECO-02's exchange rates).
     */
    public static String referenceLine(Amount amount, LocalDate day) {
        if (amount == null || referenceMoney().equals(amount.currency()) || !GameOptions.poundLine()) {
            return null;
        }
        Currency currency = active();
        if (currency == null || !amount.currency().equals(clubMoney(day))) {
            return null;
        }
        // FIX-ARG-WAGES: once the money's dated table has started (m$n from 1881, FX-ARG) the line is the sum at the day's
        // exchange rate; before it (1891/1893) the era rate and the gold premium, as ARG-PLAY-4 had it
        BigDecimal dated = BookMoney.tableRate(club(), day);
        if (dated != null) {
            return line(amount.value().divide(dated, 4, RoundingMode.HALF_UP));
        }
        BigDecimal pounds = amount.value().divide(currency.perPound(), 10, RoundingMode.HALF_UP);
        return poundLine(pounds, currency, GoldPremium.on(country(), day));
    }

    /** {@link #poundLine(BigDecimal, LocalDate)} with the currency and premium given (always a line) */
    public static String poundLine(BigDecimal pounds, Currency currency, BigDecimal premium) {
        return line(sterling(pounds, currency, premium));
    }

    /** the faint "(about £98)" for a sum already in sterling: whole pounds from a pound up, £sd below */
    private static String line(BigDecimal st) {
        BigDecimal shown = st.abs().compareTo(BigDecimal.ONE) >= 0 ? st.setScale(0, RoundingMode.HALF_UP) : st;
        return LanguageModLoader.format("money_pound_line", Money.formatSd(shown));
    }
}
