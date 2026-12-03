package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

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
}
