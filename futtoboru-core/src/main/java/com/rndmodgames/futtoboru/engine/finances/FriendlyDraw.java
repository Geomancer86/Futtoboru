package com.rndmodgames.futtoboru.engine.finances;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * ARGMD-06: what a friendly draws by who comes and when. A side of a lower division draws less than one of the host's
 * own level ({@link #PER_LEVEL} a level, never under {@link #FLOOR}), and a friendly in the off-season (no League
 * match of the host in the {@link #OFF_SEASON_DAYS} days before it) draws {@link #OFF_SEASON} of an in-season one.
 * All placeholders (D30); 1.0 for any other match. One factor for every path that counts a friendly's crowd (the day's
 * sale, the gate book's forecast, the committee's price pick, the gate recorded at the whistle).
 */
public final class FriendlyDraw {

    /** share kept for each division the visitor sits below the host (placeholder) */
    public static final double PER_LEVEL = 0.7;
    /** the least a visitor's standing takes the crowd to (placeholder) */
    public static final double FLOOR = 0.3;
    /** days without a League match of the host before a friendly counts as off-season */
    public static final int OFF_SEASON_DAYS = 45;
    /** the share of an in-season friendly's crowd an off-season one draws (placeholder) */
    public static final double OFF_SEASON = 0.6;

    private FriendlyDraw() {
    }

    /** @return the factor on a friendly's crowd; 1.0 for any other match or when the clubs are unknown */
    public static double factor(SaveGame game, Match match) {
        if (game == null || match == null || !FriendlyArranger.isFriendly(match) || match.getHomeClubId() == null) {
            return 1.0;
        }
        Club home = game.getClubById(match.getHomeClubId());
        Club away = match.getAwayClubId() != null ? game.getClubById(match.getAwayClubId()) : null;
        return opponent(game, home, away) * season(home, match);
    }

    /**
     * FIX-L4-MISC (L4-07): the most a friendly of {@code match} may draw: the host's average attendance at its own League
     * matches played so far (a friendly never out-draws the League); 0 when the host has none on the books (no cap).
     */
    public static int cap(SaveGame game, Match match) {
        if (game == null || match == null || !FriendlyArranger.isFriendly(match) || match.getHomeClubId() == null) {
            return 0;
        }
        Club home = game.getClubById(match.getHomeClubId());
        if (home == null) {
            return 0;
        }
        long sum = 0;
        int n = 0;
        for (Match m : home.getPlayedMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                    && home.getId() != null && home.getId().equals(m.getHomeClubId()) && m.getAttendance() != null
                    && m.getAttendance() > 0) {
                sum += m.getAttendance();
                n++;
            }
        }
        return n == 0 ? 0 : (int) (sum / n);
    }

    /** {@code gate} held to {@link #cap}: unchanged when there is no cap */
    public static int capped(SaveGame game, Match match, int gate) {
        int cap = cap(game, match);
        return cap > 0 ? Math.min(gate, cap) : gate;
    }

    /** the share of the crowd the visitor's division takes: 1.0 at the host's level or above */
    static double opponent(SaveGame game, Club home, Club away) {
        League mine = Leagues.of(game, home);
        League theirs = Leagues.of(game, away);
        if (mine == null || theirs == null) {
            return 1.0;
        }
        int below = Leagues.effectiveLevelOf(game, theirs) - Leagues.effectiveLevelOf(game, mine);
        return below <= 0 ? 1.0 : Math.max(FLOOR, Math.pow(PER_LEVEL, below));
    }

    /** {@link #OFF_SEASON} when the host has played no League match in the days before the match */
    static double season(Club home, Match match) {
        if (home == null || match.getMatchDateTime() == null) {
            return 1.0;
        }
        LocalDate day = match.getMatchDateTime().toLocalDate();
        for (Match m : home.getPlayedMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                    && m.getMatchDateTime() != null) {
                long ago = ChronoUnit.DAYS.between(m.getMatchDateTime().toLocalDate(), day);
                if (ago >= 0 && ago <= OFF_SEASON_DAYS) {
                    return 1.0;
                }
            }
        }
        return OFF_SEASON;
    }
}
