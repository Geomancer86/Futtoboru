package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubEconomy;
import com.rndmodgames.futtoboru.data.ExpectedGate;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POST-MATCH-GATE: the full-time panel's gate line and the assistant's crowd note for a home match. Display only: it
 * reads the gate model's own factors ({@link GatePrice#crowd(SaveGame, Club, Match, ClubEconomy)}: derby, the club's
 * standing, the price, the form of the two sides; the doubtful ground) and the recorded gate; it never changes either.
 */
public final class GateNote {

    /** the factors the crowd model used, by id; each 1.0 when neutral */
    public static final String DERBY = "derby";
    public static final String GROUND = "ground";
    public static final String PRICE = "price";
    public static final String FORM = "form";
    public static final String RIVAL = "rival";
    public static final String STATURE = "stature";

    /** how the gate stood against the forecast */
    public enum Verdict { MORE, LESS, ABOUT }

    /** most reasons the assistant names in one note */
    public static final int MAX_REASONS = 3;

    /**
     * the note: the verdict, how far past the forecast (engine pounds, zero for ABOUT) and the reason ids, the one
     * leaning furthest first (FIX-SHEET1888-b: every factor that leaned the way the gate went, not only the strongest)
     */
    public record Note(Verdict verdict, BigDecimal pounds, java.util.List<String> reasons, ExpectedGate expected) {
        /** the strongest reason id, or null */
        public String reason() {
            return reasons == null || reasons.isEmpty() ? null : reasons.get(0);
        }
    }

    private GateNote() {
    }

    /** What the home club's book recorded for the gate of {@code match}, in its own money (the one the panel shows). */
    public static BigDecimal recordedBooks(Club home, Match match) {
        if (home == null || match == null) {
            return BigDecimal.ZERO;
        }
        for (MatchIncome in : home.getMatchIncomes()) {
            if (in != null && in.getMatchId() != null && in.getMatchId().equals(match.getId())
                    && in.getTicketRevenue() != null) {
                return in.getTicketRevenue();
            }
        }
        return match.getMatchRevenue() != null ? BookMoney.toBooks(home, match.getMatchRevenue()) : BigDecimal.ZERO;
    }

    /** The recorded gate as money text, through {@link BookMoney} (the one display point). */
    public static String gateText(Club home, Match match) {
        return BookMoney.text(home, recordedBooks(home, match));
    }

    /** The factors the model used for this match, by id (1.0 where neutral). */
    public static Map<String, Double> factors(SaveGame game, Club home, Match match, LocalDate day) {
        Map<String, Double> f = new LinkedHashMap<>();
        ClubEconomy economy = ClubEconomies.of(game, home, day);
        Integer type = match.getMatchType();
        double pence = GatePrice.pence(home, economy, type);
        Club away = match.getAwayClubId() != null ? game.getClubById(match.getAwayClubId()) : null;
        double neutral = GatePrice.NEUTRAL_PULL;
        double flat = GatePrice.crowd(economy, type, neutral, pence);
        double homePull = (GatePrice.pointsAMatch(home) + neutral) / 2;
        double awayPull = (neutral + GatePrice.pointsAMatch(away)) / 2;
        f.put(DERBY, com.rndmodgames.futtoboru.engine.fans.Derbies.isDerby(game, match) ? GatePrice.DERBY_CROWD : 1.0);
        f.put(GROUND, com.rndmodgames.futtoboru.engine.temporal.GroundCalls.crowdFactor(match));
        f.put(PRICE, flat);
        f.put(FORM, flat > 0 ? GatePrice.crowd(economy, type, homePull, pence) / flat : 1.0);
        f.put(RIVAL, flat > 0 ? GatePrice.crowd(economy, type, awayPull, pence) / flat : 1.0);
        f.put(STATURE, com.rndmodgames.futtoboru.engine.club.ClubStature.gateFactor(home));
        return f;
    }

    /**
     * NAC67-35: why a home gate was priced as it was, in words: a Cup tie or a holiday charges a step dearer for every
     * club (GATE-02, a placeholder tier, D30), a national-stage tie of an interior club included. Empty for an
     * ordinary day or before the sale charged a price.
     */
    public static String priceWhy(Club home, Match match) {
        if (home != null && match != null && match.getAdmissionCharged() != null
                && com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.isFriendly(match)) {
            // FIX-FRGATE: a friendly has its own price tier and the visitors' guarantee or share comes off its gate
            return LanguageModLoader.format("pmg_price_friendly",
                    BookMoney.text(home, BookMoney.toBooks(home, match.getAdmissionCharged())));
        }
        if (home == null || match == null || match.getAdmissionCharged() == null || !GatePrice.isOccasion(match)
                || !GatePrice.occasionStep(home)) {
            return "";
        }
        return LanguageModLoader.format("pmg_price_step",
                BookMoney.text(home, BookMoney.toBooks(home, match.getAdmissionCharged())));
    }

    /** The factor leaning furthest the way the gate went, or null when none does. */
    public static String reasonOf(Map<String, Double> factors, boolean more) {
        java.util.List<String> all = reasonsOf(factors, more);
        return all.isEmpty() ? null : all.get(0);
    }

    /** Every factor leaning the way the gate went (above noise), strongest first, at most {@link #MAX_REASONS}. */
    public static java.util.List<String> reasonsOf(Map<String, Double> factors, boolean more) {
        java.util.List<Map.Entry<String, Double>> leaning = new java.util.ArrayList<>();
        for (Map.Entry<String, Double> e : factors.entrySet()) {
            double v = e.getValue() == null || e.getValue() <= 0 ? 1.0 : e.getValue();
            double lean = more ? Math.log(v) : -Math.log(v);
            if (lean > 0.02) { // below this a factor is noise, not a reason
                leaning.add(Map.entry(e.getKey(), lean));
            }
        }
        leaning.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        java.util.List<String> out = new java.util.ArrayList<>();
        for (Map.Entry<String, Double> e : leaning) {
            if (out.size() < MAX_REASONS) {
                out.add(e.getKey());
            }
        }
        return out;
    }

    /** The verdict of {@code taken} (engine pounds) against {@code expected}: outside its low..high either way. */
    public static Note judge(ExpectedGate expected, BigDecimal taken, Map<String, Double> factors) {
        if (expected == null || taken == null) {
            return null;
        }
        if (taken.compareTo(expected.getHigh()) > 0) {
            return new Note(Verdict.MORE, taken.subtract(expected.getHigh()), reasonsOf(factors, true), expected);
        }
        if (taken.compareTo(expected.getLow()) < 0) {
            return new Note(Verdict.LESS, expected.getLow().subtract(taken), reasonsOf(factors, false), expected);
        }
        return new Note(Verdict.ABOUT, BigDecimal.ZERO, java.util.List.of(), expected);
    }

    /** The note for a played home match of {@code home}: the forecast kept on it, else the one at the start of the sale. */
    public static Note of(SaveGame game, Club home, Match match) {
        if (game == null || home == null || match == null || match.getMatchDateTime() == null
                || match.getMatchRevenue() == null || home.getId() == null
                || !home.getId().equals(match.getHomeClubId())) {
            return null;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        ExpectedGate expected = match.getExpectedGate() != null ? match.getExpectedGate()
                : GateBook.forecast(game, match, day.minusDays(GateBook.SELLING_DAYS - 1));
        return judge(expected, match.getMatchRevenue(), factors(game, home, match, day));
    }

    /** The note in words, the sums in the club's own money; empty without a note. */
    public static String words(Club home, Note note) {
        if (note == null) {
            return "";
        }
        if (note.verdict() == Verdict.ABOUT) {
            return LanguageModLoader.format("pmg_about", BookMoney.text(home, BookMoney.toBooks(home, note.expected().getLow())),
                    BookMoney.text(home, BookMoney.toBooks(home, note.expected().getHigh())));
        }
        boolean more = note.verdict() == Verdict.MORE;
        String by = BookMoney.text(home, BookMoney.toBooks(home, note.pounds()));
        String base = LanguageModLoader.format(more ? "pmg_more" : "pmg_less", by);
        StringBuilder out = new StringBuilder(base);
        for (String reason : note.reasons()) {
            out.append(' ').append(LanguageModLoader.getValue((more ? "pmg_more_" : "pmg_less_") + reason));
        }
        return out.toString();
    }
}
