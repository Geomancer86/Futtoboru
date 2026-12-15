package com.rndmodgames.futtoboru.engine.finances;

import java.math.BigDecimal;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchIncome;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * POST-MATCH-GATE-2: the full-time panel's gate lines for either side of a match: the gross gate, the League levy, the
 * visitors' share and the club's own take, all read from what the economy booked for the match (the clubs'
 * {@link MatchIncome} rows, filled by the gate rules of the era's data), plus how full the ground was. Display only.
 * Every sum is in the observing club's book money.
 */
public final class GateFacts {

    /** fill of the ground (attendance over capacity) where the word, and the stars, step up: four cuts, five words */
    public static final double[] FILL_CUTS = { 0.25, 0.5, 0.75, 0.95 };

    private static final String[] FILL_WORDS = { "pmg_fill_1", "pmg_fill_2", "pmg_fill_3", "pmg_fill_4", "pmg_fill_5" };

    /** what the books hold for the match, in the observer's book money; {@code fill} is -1 when the ground's size is unknown */
    public record Facts(BigDecimal gross, BigDecimal levy, BigDecimal visitorsShare, BigDecimal take, double fill) {
    }

    private GateFacts() {
    }

    /** FIX-TICKER-GATE: true when a levy or a visitors' share comes off the gross gate (else gross = take) */
    public static boolean hasDeduction(Facts f) {
        return f.levy().signum() != 0 || f.visitorsShare().signum() != 0 || f.gross().compareTo(f.take()) != 0;
    }

    private static MatchIncome entry(Club club, Match match) {
        if (club == null || match == null || club.getMatchIncomes() == null) {
            return null;
        }
        for (MatchIncome in : club.getMatchIncomes()) {
            if (in != null && in.getMatchId() != null && in.getMatchId().equals(match.getId())) {
                return in;
            }
        }
        return null;
    }

    /** the facts for {@code observer}'s books ({@code home} is the match's home club); null without a gate */
    public static Facts of(Club observer, Club home, Match match, Stadium ground) {
        return of(null, observer, home, match, ground, null);
    }

    /**
     * FIX-REV88-B (REV88-05): as {@link #of(Club, Club, Match, Stadium)}; while a friendly's guarantee is not yet booked
     * (the match is on), the visitors' take is the expected one (terms or economy figure), the final one after.
     */
    public static Facts of(SaveGame game, Club observer, Club home, Match match, Stadium ground, Club away) {
        if (observer == null || home == null || match == null || match.getMatchRevenue() == null
                || match.getAttendance() == null) {
            return null;
        }
        MatchIncome homeEntry = entry(home, match);
        MatchIncome own = observer == home ? homeEntry : entry(observer, match);
        BigDecimal gross = BookMoney.toBooks(observer, match.getMatchRevenue());
        BigDecimal levy = homeEntry != null ? BookMoney.convert(home, observer, homeEntry.getLeagueLevy()) : BigDecimal.ZERO;
        BigDecimal share = own != null ? own.getVisitorsShare() : BigDecimal.ZERO;
        BigDecimal take = own != null && own.getTicketRevenue() != null ? own.getTicketRevenue()
                : observer == home ? GateNote.recordedBooks(home, match) : BigDecimal.ZERO;
        if (game != null && away != null && observer == away && observer != home && match.getGuarantee() == null
                && match.getMatchDateTime() != null
                && com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger.isFriendly(match)) {
            share = BookMoney.toBooks(observer, FriendlyGuarantee.expected(game, match, home, away));
            take = share;
        }
        double fill = ground != null && ground.getCapacity() != null && ground.getCapacity() > 0
                ? (double) match.getAttendance() / ground.getCapacity() : -1;
        return new Facts(gross, levy, share, take, fill);
    }

    /**
     * FIX-FH-ARG: the bundle key of the line that says why an away club's take is nothing, or null: the visitors got no
     * share of the gate (the era's data, {@code gate_shares.json}, gives them none) and no friendly guarantee came in
     */
    public static String awayNothingWhyKey(Facts facts, boolean home) {
        if (facts == null || home || facts.take().signum() != 0 || facts.visitorsShare().signum() != 0) {
            return null;
        }
        return "pmg_take_none_why";
    }

    /** the fill as "A full house, 97% (5 stars)", empty when the ground's size is unknown */
    public static String fillText(Facts facts) {
        if (facts == null || facts.fill() < 0) {
            return "";
        }
        int band = PerceptionStars.band(facts.fill(), FILL_CUTS);
        String word = LanguageModLoader.getValue(FILL_WORDS[band - 1]);
        String percent = GameFormat.integer((int) Math.round(facts.fill() * 100)) + "%";
        return PerceptionStars.withText(LanguageModLoader.format("pmg_fill_line", word, percent),
                PerceptionStars.whole(band));
    }
}
