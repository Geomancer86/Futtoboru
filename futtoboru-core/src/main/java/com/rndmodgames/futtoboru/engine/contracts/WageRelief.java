package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.generators.PositionAssigner;

/**
 * MEANS-01 (playtest 5 Dec, D31 dead end): the ways out of a wage budget that no longer carries a side. The champions
 * Preston of a fresh 1889-90 start had eleven men, means of 21 pounds a week against a bill of 19, and every signing
 * struck. Three rules, the player's club and every AI club alike, all numbers placeholders (D30):
 * <ol>
 * <li>{@link #menShort}: a club under its band's minimum squad, or unable to field a 2-3-5, may always sign up to that
 * minimum, at most the band's season maximum a man, the wages carried on the bank's overdraft facility; the
 * committee lets it without a vote ({@code Committee.approveSigning}, {@code ContractManager.unaffordable}).</li>
 * <li>{@link #recentHomeGate}: the club's means read its own crowds once it has played {@link #MIN_GATES} home League
 * games ({@code StartingTerms.weeklyMeans}).</li>
 * <li>{@link #grantPercent}: a carried "more for wages" motion ({@code Motions}, kind {@code wage_means}) adds
 * {@link #GRANT_PERCENT} per cent to that season's means.</li>
 * </ol>
 */
public final class WageRelief {

    /** a carried "more for wages" motion adds this share of the season's means (per cent, placeholder D30) */
    public static final int GRANT_PERCENT = 25;
    /** the committee grants more for wages at most this many times a season (placeholder) */
    public static final int GRANTS_A_SEASON = 2;
    /** the home League gates a club needs before its means read its own crowds */
    public static final int MIN_GATES = 4;
    /** the latest home League gates the means read */
    public static final int RECENT_GATES = 8;

    private WageRelief() {
    }

    /**
     * Rule 1: how many men the club may still sign whatever its means: the band's minimum squad less its men and the
     * offers it has out; at least one while it cannot field a 2-3-5 and has none out. 0 when it is not short.
     */
    public static int menShort(SaveGame g, Club club, ContractBand band) {
        if (club == null || band == null || club.getPlayers() == null) {
            return 0;
        }
        int out = openOffers(g, club);
        int shortBy = Math.max(0, band.getMinimumSquad() - club.getPlayers().size() - out);
        if (shortBy == 0 && out == 0 && !PositionAssigner.canFieldTwoThreeFive(club.getPlayers())) {
            shortBy = 1;
        }
        return shortBy;
    }

    /** {@link #menShort(SaveGame, Club, ContractBand)} on the band of the season of {@code day}. */
    public static int menShort(SaveGame g, Club club, LocalDate day) {
        if (g == null || club == null || day == null) {
            return 0;
        }
        return menShort(g, club, ContractManager.bandOf(g, club, ContractCalendar.seasonOf(day)));
    }

    /** the squad the committee lets a short club sign up to: the band's minimum */
    public static int upTo(SaveGame g, Club club, LocalDate day) {
        return ContractManager.bandOf(g, club, ContractCalendar.seasonOf(day)).getMinimumSquad();
    }

    /** May a short club sign a man at {@code weekly} without the means: short of men and within the band's maximum. */
    public static boolean letsSign(SaveGame g, Club club, BigDecimal weekly, LocalDate day) {
        if (g == null || club == null || weekly == null || day == null) {
            return false;
        }
        ContractBand band = ContractManager.bandOf(g, club, ContractCalendar.seasonOf(day));
        BigDecimal max = band.getSeasonWageMax();
        return menShort(g, club, band) > 0 && (max == null || weekly.compareTo(max) <= 0);
    }

    private static int openOffers(SaveGame g, Club club) {
        if (g == null || g.getOffers() == null || club.getId() == null) {
            return 0;
        }
        int n = 0;
        for (Offer o : g.getOffers()) {
            if (o != null && o.isOpen() && club.getId().equals(o.getClub())) {
                n++;
            }
        }
        return n;
    }

    /**
     * Rule 2: the mean of the club's latest {@link #RECENT_GATES} home League gates (pounds taken), or null with fewer
     * than {@link #MIN_GATES} (a fresh start, a new club). A champion's crowds count.
     */
    public static BigDecimal recentHomeGate(Club club) {
        if (club == null || club.getId() == null || club.getPlayedMatches() == null) {
            return null;
        }
        List<Match> gates = new ArrayList<>();
        for (Match m : club.getPlayedMatches()) {
            if (m != null && Boolean.TRUE.equals(m.getIsPlayed()) && club.getId().equals(m.getHomeClubId())
                    && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH && m.getVenue() == null
                    && m.getMatchRevenue() != null && m.getMatchRevenue().signum() > 0 && m.getMatchDateTime() != null) {
                gates.add(m);
            }
        }
        if (gates.size() < MIN_GATES) {
            return null;
        }
        gates.sort(Comparator.comparing(Match::getMatchDateTime).reversed());
        List<Match> recent = gates.subList(0, Math.min(RECENT_GATES, gates.size()));
        BigDecimal sum = BigDecimal.ZERO;
        for (Match m : recent) {
            sum = sum.add(m.getMatchRevenue());
        }
        return sum.divide(BigDecimal.valueOf(recent.size()), 4, RoundingMode.HALF_UP);
    }

    /** Rule 3: the per cent the committee granted on top of the means for wages of {@code season}; 0 when none. */
    public static int grantPercent(Club club, int season) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || c.getMeansGrantYear() == null || c.getMeansGrantYear() != season
                || c.getMeansGrantPercent() == null) {
            return 0;
        }
        return Math.max(0, c.getMeansGrantPercent());
    }

    /** Rule 3: records a grant of {@link #GRANT_PERCENT} for {@code season} (adding to one already made that season). */
    public static void grant(Club club, int season) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null) {
            return;
        }
        int had = grantPercent(club, season);
        c.setMeansGrantYear(season);
        c.setMeansGrantPercent(had + GRANT_PERCENT);
    }

    /** {@code means} with the season's grant added; null stays null. */
    public static BigDecimal withGrant(BigDecimal means, Club club, int season) {
        int pct = grantPercent(club, season);
        if (means == null || pct <= 0) {
            return means;
        }
        return means.multiply(BigDecimal.valueOf(100 + pct)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }
}
