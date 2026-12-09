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

    /** the note: the verdict, how far past the forecast (engine pounds, zero for ABOUT) and the reason id (or null) */
    public record Note(Verdict verdict, BigDecimal pounds, String reason, ExpectedGate expected) {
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

    /** The factor leaning furthest the way the gate went, or null when none does. */
    public static String reasonOf(Map<String, Double> factors, boolean more) {
        String best = null;
        double bestLean = 0.02; // below this a factor is noise, not a reason
        for (Map.Entry<String, Double> e : factors.entrySet()) {
            double v = e.getValue() == null || e.getValue() <= 0 ? 1.0 : e.getValue();
            double lean = more ? Math.log(v) : -Math.log(v);
            if (lean > bestLean) {
                bestLean = lean;
                best = e.getKey();
            }
        }
        return best;
    }

    /** The verdict of {@code taken} (engine pounds) against {@code expected}: outside its low..high either way. */
    public static Note judge(ExpectedGate expected, BigDecimal taken, Map<String, Double> factors) {
        if (expected == null || taken == null) {
            return null;
        }
        if (taken.compareTo(expected.getHigh()) > 0) {
            return new Note(Verdict.MORE, taken.subtract(expected.getHigh()), reasonOf(factors, true), expected);
        }
        if (taken.compareTo(expected.getLow()) < 0) {
            return new Note(Verdict.LESS, expected.getLow().subtract(taken), reasonOf(factors, false), expected);
        }
        return new Note(Verdict.ABOUT, BigDecimal.ZERO, null, expected);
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
        if (note.reason() == null) {
            return base;
        }
        return base + " " + LanguageModLoader.getValue((more ? "pmg_more_" : "pmg_less_") + note.reason());
    }
}
