package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Country;
import com.rndmodgames.futtoboru.engine.club.ClubStature;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RIVAL-MONEY (producer 10 Dec: "Estimate it"): another club's money is an estimate, not an exact figure. The one
 * helper every screen uses for a money figure of a club that is not the viewer's: a word and a rough band ("comfortable,
 * about 1,000 to 1,500"). The band always holds the true value but is not centred on it; its width is the observer's
 * doubt: narrow for a club of his own league, wider for another league of his country, widest for a foreign club, and
 * narrower the better known (the stature) the club is. The offsets come from a fork keyed by observer and club, so the
 * same band shows every frame and moves only as the figure does. The exact figure shows only from a club's published
 * accounts ({@link #lastReport}: the annual meeting's record). Your own club is exact. Spreads are placeholder (D30).
 */
public final class PerceivedMoney {

    /** half-width of the band as a share of the figure: own league, same country, abroad (placeholder, D30) */
    static final double SPREAD_LEAGUE = 0.20;
    static final double SPREAD_COUNTRY = 0.35;
    static final double SPREAD_ABROAD = 0.60;
    /** the best known club (stature 100) has this share less doubt (placeholder) */
    static final double KNOWN_RELIEF = 0.40;
    /** the band's centre may sit this far (share of its half-width) from the truth */
    static final double SKEW = 0.6;
    /** weeks of the wage bill in the bank: below TIGHT "tight", below COMFORTABLE "comfortable", else "wealthy" */
    static final double TIGHT_WEEKS = 8;
    static final double COMFORTABLE_WEEKS = 40;

    /** the estimate: the true value lies in [lo, hi]; {@code exact} for the viewer's own club */
    public record Band(boolean exact, BigDecimal lo, BigDecimal hi) {
    }

    private PerceivedMoney() {
    }

    /** @return the viewer's doubt (half-width share) about this club's money */
    public static double spread(SaveGame game, Club viewer, Club club) {
        double base;
        com.rndmodgames.futtoboru.data.League mine = viewer == null ? null : Leagues.of(game, viewer);
        if (mine != null && mine == Leagues.of(game, club)) {
            base = SPREAD_LEAGUE;
        } else if (sameCountry(viewer, club)) {
            base = SPREAD_COUNTRY;
        } else {
            base = SPREAD_ABROAD;
        }
        Double stature = ClubStature.pointsOrNull(club);
        double known = stature == null ? 0 : Math.max(0, Math.min(100, stature)) / 100.0;
        return base * (1 - KNOWN_RELIEF * known);
    }

    private static boolean sameCountry(Club a, Club b) {
        Country x = a == null ? null : a.getCountry();
        Country y = b == null ? null : b.getCountry();
        return x == null || y == null || x.getId() == null ? x == y : x.getId().equals(y.getId());
    }

    /**
     * @param kind which figure ("balance", "wages", "gate", "debt"), so each has its own offset
     * @return the band of {@code truth} (a figure of {@code club}'s books) as {@code viewer} sees it; exact when the
     *         club is his own
     */
    public static Band band(SaveGame game, RandomSource root, Club viewer, Club club, String kind, BigDecimal truth) {
        if (truth == null) {
            return null;
        }
        if (club == null || viewer == null || club == viewer
                || (club.getId() != null && club.getId().equals(viewer.getId()))) {
            return new Band(true, truth, truth);
        }
        RandomSource r = root.fork("perceive:money:" + viewer.getId() + ":" + club.getId() + ":" + kind);
        double u = (r.nextDouble() * 2 - 1) * SKEW;
        double half = spread(game, viewer, club) * Math.abs(truth.doubleValue());
        BigDecimal lo = truth.subtract(BigDecimal.valueOf(half * (1 + u)));
        BigDecimal hi = truth.add(BigDecimal.valueOf(half * (1 - u)));
        double width = Math.max(1, hi.subtract(lo).doubleValue());
        double step = Math.pow(10, Math.floor(Math.log10(width))) / 2; // outward to a round figure: truth stays inside
        BigDecimal s = BigDecimal.valueOf(step);
        lo = lo.divide(s, 0, RoundingMode.FLOOR).multiply(s);
        hi = hi.divide(s, 0, RoundingMode.CEILING).multiply(s);
        return new Band(false, lo, hi);
    }

    /** @return the band in words: "about {lo} to {hi}", in the club's money; the exact figure when own */
    public static String text(Club club, Band b) {
        if (b == null) {
            return "";
        }
        if (b.exact()) {
            return BookMoney.text(club, b.lo());
        }
        return LanguageModLoader.format("money_band", BookMoney.text(club, b.lo()), BookMoney.text(club, b.hi()));
    }

    /** @return any money figure of {@code club} for {@code viewer}: exact if his own, else the band */
    public static String figure(SaveGame game, RandomSource root, Club viewer, Club club, String kind,
            BigDecimal truth) {
        return text(club, band(game, root, viewer, club, kind, truth));
    }

    /** @return the club's balance: exact if his own, else "comfortable, about 1,000 to 1,500" */
    public static String balance(SaveGame game, RandomSource root, Club viewer, Club club) {
        if (club == null || club.getClubBalance() == null) {
            return "";
        }
        Band b = band(game, root, viewer, club, "balance", club.getClubBalance());
        return b.exact() ? text(club, b)
                : LanguageModLoader.format("money_word_band", LanguageModLoader.getValue(wordKey(club)), text(club, b));
    }

    /** @return the bundle key of the word for a balance: in debt, tight, comfortable or wealthy (by weeks of wages) */
    public static String wordKey(Club club) {
        BigDecimal bal = club.getClubBalance();
        if (bal == null || bal.signum() < 0) {
            return "money_word_debt";
        }
        BigDecimal wages = com.rndmodgames.futtoboru.engine.contracts.ContractTerms.wageBill(club, false);
        if (wages == null || wages.signum() <= 0) {
            return "money_word_comfortable";
        }
        double weeks = bal.doubleValue() / wages.doubleValue();
        return weeks < TIGHT_WEEKS ? "money_word_tight"
                : weeks < COMFORTABLE_WEEKS ? "money_word_comfortable" : "money_word_wealthy";
    }

    /** @return the record of the club's latest published accounts (its annual meeting), or null when none */
    public static AnnualMeetingRecord latestReport(SaveGame game, Club club) {
        if (game == null || club == null || club.getId() == null) {
            return null;
        }
        AnnualMeetingRecord best = null;
        for (AnnualMeetingRecord r : game.getAnnualMeetings()) {
            if (r != null && club.getId().equals(r.getClubId()) && r.getBalanceEnd() != null
                    && r.getSeasonYear() != null
                    && (best == null || r.getSeasonYear() > best.getSeasonYear())) {
                best = r;
            }
        }
        return best;
    }

    /**
     * @return "at its last report (date): the figure" from the club's published accounts, or null when it has
     *         published none (only the estimate shows)
     */
    public static String lastReport(SaveGame game, Club club) {
        AnnualMeetingRecord r = latestReport(game, club);
        if (r == null) {
            return null;
        }
        LocalDate day = r.getHeld() == null ? null : r.getHeld().toLocalDate();
        return LanguageModLoader.format("money_last_report", day == null ? "" : GameFormat.mediumDate(day),
                BookMoney.text(club, r.getBalanceEnd()));
    }
}
