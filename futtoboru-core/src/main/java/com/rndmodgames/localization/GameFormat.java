package com.rndmodgames.localization;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAccessor;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dates and numbers in the <b>game language</b>, never the machine's (U-12). A Spanish Windows running an English
 * game must show "Oct 13, 1888" and "11.0", not "13 oct. 1888" and "11,0".
 * <ul>
 * <li>The game language is the loaded bundle's ({@link LanguageModLoader#setBundle}); with no bundle (headless tests,
 * early statics) it is English (US), like the label fallback.</li>
 * <li>Date patterns come from the bundles ({@code date_*_pattern}, {@code time_pattern}), so each language orders day,
 * month and year its own way; month and day names come from the matching {@link Locale} ({@link #locale()}).</li>
 * <li>Money: {@link #money} (pounds sterling, the same in every language) in the format the player chose, pounds,
 * shillings and pence by default or decimal (CRAM-MONEY); {@code Money.format} is the same call.</li>
 * </ul>
 * UI code, screens and inbox texts format through here; {@code GameFormatGuardTest} fails on a new
 * {@code DateTimeFormatter.ofPattern}, {@code String.format}, {@code DecimalFormat} or {@code SimpleDateFormat} in them.
 */
public final class GameFormat {

    /** Month and year, "October 1888" (F-15 calendar title). */
    public static final String MONTH = "date_month_pattern";
    /** Date without the year, "Oct 13" (US), "13 Oct"; only where the year is plain from the screen. */
    public static final String SHORT = "date_short_pattern";
    /** Date with a short month name, "Oct 13, 1888" (US), "13 Oct 1888", "13 oct 1888". */
    public static final String MEDIUM = "date_medium_pattern";
    /** Date with the day of the week and the month in full, "Saturday, October 13, 1888". */
    public static final String LONG = "date_long_pattern";
    /** Date with short day and month names, "Sat, Oct 13, 1888". */
    public static final String WEEKDAY = "date_weekday_pattern";
    /** Time of day, "3:00 PM" (US) or "15:00". */
    public static final String TIME = "time_pattern";
    /** The top bar clock: short day name and time, "Sat 03:00:00 PM" (US) or "sáb 15:00:00". */
    public static final String CLOCK = "clock_pattern";

    /** Built-in patterns when a bundle lacks a key or holds a bad pattern (English US, like the label fallback). */
    private static final Map<String, String> FALLBACK = Map.of(
            SHORT, "MMM d",
            MONTH, "MMMM yyyy",
            MEDIUM, "MMM d, yyyy",
            LONG, "EEEE, MMMM d, yyyy",
            WEEKDAY, "EEE, MMM d, yyyy",
            TIME, "h:mm a",
            CLOCK, "EEE hh:mm:ss a");

    private static final Locale SPANISH_SPAIN = new Locale("es", "ES");
    private static final Locale SPANISH_LATIN_AMERICA = Locale.forLanguageTag("es-419");

    private static volatile Locale locale = Locale.US;

    private static final Map<String, DateTimeFormatter> FORMATTERS = new ConcurrentHashMap<>();

    private GameFormat() {
    }

    /** @return the {@link Locale} of the game language (month and day names, decimal and grouping marks) */
    public static Locale locale() {
        return locale;
    }

    /** Sets the game language from a bundle locale or a language id; null means English (US). */
    static void setLanguage(Locale bundleLocale) {
        locale = bundleLocale == null ? Locale.US : localeOf(bundleLocale.toString());
    }

    /** MOD-01: a language pack's own locale (its {@code language.json} "locale" tag), used as it is. */
    static void setLocale(Locale exact) {
        locale = exact == null ? Locale.US : exact;
    }

    /**
     * The {@link Locale} of a game language id: {@code en_US}, {@code en_UK}, {@code sp_SP}, {@code sp_LA} (any case,
     * as the preferences and the bundle loader spell them); an unknown id is English (US).
     */
    public static Locale localeOf(String languageId) {
        String id = languageId == null ? "" : languageId.toLowerCase(Locale.ROOT).replace('-', '_');
        switch (id) {
        case "en_uk":
        case "en_gb":
            return Locale.UK;
        case "sp_sp":
        case "es_es":
        case "sp":
        case "es":
            return SPANISH_SPAIN;
        case "sp_la":
        case "es_419":
            return SPANISH_LATIN_AMERICA;
        default:
            return Locale.US;
        }
    }

    /**
     * A formatter for the bundle pattern {@code patternKey} in the game language (falls back to the English (US)
     * pattern when the key is missing or the pattern is bad).
     */
    public static DateTimeFormatter formatter(String patternKey) {
        String fallback = FALLBACK.getOrDefault(patternKey, FALLBACK.get(MEDIUM));
        return formatter(patternKey, fallback);
    }

    /** A formatter for the bundle pattern {@code patternKey}, or {@code fallbackPattern} when it is missing or bad. */
    public static DateTimeFormatter formatter(String patternKey, String fallbackPattern) {
        String pattern = LanguageModLoader.getValue(patternKey);
        if (pattern == null || pattern.isBlank() || pattern.equals(patternKey)) {
            pattern = fallbackPattern;
        }
        Locale current = locale;
        try {
            return ofPattern(pattern, current);
        } catch (IllegalArgumentException badPattern) { // a bad pattern in a language file
            return ofPattern(fallbackPattern, current);
        }
    }

    private static DateTimeFormatter ofPattern(String pattern, Locale in) {
        // month and day names: es-419 abbreviations differ between JDK/CLDR builds ("oct." or "oct"), so Latin America
        // takes Spain's names (the full names are the same); numbers keep the real locale (decimal point)
        Locale names = in.equals(SPANISH_LATIN_AMERICA) ? SPANISH_SPAIN : in;
        return FORMATTERS.computeIfAbsent(in.toLanguageTag() + "|" + pattern, k -> DateTimeFormatter.ofPattern(pattern, names));
    }

    /** {@code value} (a date or date-time) with the bundle pattern {@code patternKey}; "" for null. */
    public static String date(TemporalAccessor value, String patternKey) {
        return value == null ? "" : formatter(patternKey).format(value);
    }

    /** "Oct 13" (US), "13 Oct": no year. There is no numeric form: all game dates are words (QOL2-U5). */
    public static String shortDate(TemporalAccessor value) {
        return date(value, SHORT);
    }

    /**
     * A letter title without its trailing " (Oct 13, 1888)" when that is the day of the letter itself: the inbox date
     * column already says it (QOL2-U5). Any other bracket is kept.
     */
    public static String withoutOwnDate(String title, TemporalAccessor day) {
        if (title == null || day == null) {
            return title;
        }
        String suffix = " (" + mediumDate(day) + ")";
        return title.endsWith(suffix) ? title.substring(0, title.length() - suffix.length()) : title;
    }

    /**
     * "1 club", "2 clubs": the bundle key {@code base + "_one"} when {@code count} is 1, else {@code base + "_other"}
     * (QOL2-U5). {@code args} fill the label; with none, {@code count} is {0}.
     */
    public static String plural(String base, long count, Object... args) {
        return LanguageModLoader.format(base + (count == 1 ? "_one" : "_other"), args.length == 0 ? new Object[] { count } : args);
    }

    /** "Oct 13, 1888" (US), "13 Oct 1888" (UK), "13 oct 1888" */
    public static String mediumDate(TemporalAccessor value) {
        return date(value, MEDIUM);
    }

    /** "Saturday, October 13, 1888" (US), "Saturday 13 October 1888" (UK), "sábado 13 de octubre de 1888" */
    public static String longDate(TemporalAccessor value) {
        return date(value, LONG);
    }

    /** "Sat, Oct 13, 1888" (US), "Sat 13 Oct 1888" (UK), "sáb 13 oct 1888" */
    public static String weekdayDate(TemporalAccessor value) {
        return date(value, WEEKDAY);
    }

    /** "3:00 PM" (US) or "15:00" */
    public static String time(TemporalAccessor value) {
        return date(value, TIME);
    }

    /** {@code value} with exactly {@code fractionDigits} decimals: "11.0" (English), "11,0" (Spanish, Spain). */
    public static String decimal(double value, int fractionDigits) {
        DecimalFormat format = new DecimalFormat("0", DecimalFormatSymbols.getInstance(locale));
        format.setMinimumFractionDigits(fractionDigits);
        format.setMaximumFractionDigits(fractionDigits);
        return format.format(value);
    }

    /** A whole number with the language's grouping mark: "12,000" (English), "12.000" (Spanish, Spain). */
    public static String integer(long value) {
        return new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(locale)).format(value);
    }

    /**
     * CRAM-MONEY: money in the chosen format, "£3 7s 6d" (default), "£3/7/6" (short £sd, FIN-WORDS) or "£3.38". Display only, the amount is never
     * changed; the one place every finance label goes through.
     */
    public static String money(java.math.BigDecimal amount) {
        // ARG-PLAY-4 (D71 Q3): a career in a country with its own money shows it ("$1,250.50 m$n"); £ careers below
        com.rndmodgames.futtoboru.data.Currency own = com.rndmodgames.futtoboru.engine.finances.CareerCurrency.active();
        if (own != null) {
            return com.rndmodgames.futtoboru.engine.finances.CareerCurrency.format(amount, own);
        }
        // ECO-09: from Decimal Day (15 Feb 1971) the pound is shown decimal, whatever the chosen style
        if (com.rndmodgames.futtoboru.system.GameOptions.moneyFormat() == com.rndmodgames.futtoboru.system.GameOptions.MoneyFormat.DECIMAL
                || com.rndmodgames.futtoboru.engine.finances.Money.decimalPounds(
                        com.rndmodgames.futtoboru.engine.finances.Money.displayDay())) {
            return com.rndmodgames.futtoboru.engine.finances.Money.formatDecimal(amount);
        }
        // FIN-WORDS: the ledger "£3 4s 6d" or the short "£3/4/6"
        return com.rndmodgames.futtoboru.system.GameOptions.lsdStyle() == com.rndmodgames.futtoboru.system.GameOptions.LsdStyle.SHORT
                ? com.rndmodgames.futtoboru.engine.finances.Money.formatShort(amount)
                : com.rndmodgames.futtoboru.engine.finances.Money.formatSd(amount);
    }

    /** {@link String#format} in the game language (for {@code %.1f}, {@code %,d}, {@code %+.1f}). */
    public static String format(String pattern, Object... args) {
        return String.format(locale, pattern, args);
    }
}
