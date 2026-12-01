package com.rndmodgames.futtoboru.tables.player;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.report.MatchRatings;

/**
 * F-17: what the player page shows besides his attributes, computed headless so it can be tested: the season block
 * (apps, goals, average rating, the last ratings for the sparkline), the match log, and the attribute value bands.
 */
public final class PlayerDetailData {

    /** How many ratings the sparkline shows. */
    public static final int SPARK = 10;
    /** The attribute scale tops out at 23 (3d6 plus modifiers). */
    public static final float ATTRIBUTE_MAX = 23f;

    private PlayerDetailData() {
    }

    // ------------------------------------------------------------------------------------------- attribute bands

    /** @return the theme colour token of an attribute value band; a missing value is muted */
    public static String bandToken(Float value) {
        if (value == null) {
            return "text.muted";
        }
        if (value >= 20) {
            return "rating.exceptional";
        } else if (value >= 18) {
            return "rating.excellent";
        } else if (value >= 15) {
            return "rating.good";
        } else if (value >= 12) {
            return "rating.average";
        } else if (value >= 9) {
            return "rating.below";
        }
        return "rating.poor";
    }

    /** @return the colour token of a match rating (1.0 to 10.0), banded like the attributes */
    public static String ratingBandToken(double rating) {
        return bandToken((float) (rating * ATTRIBUTE_MAX / 10.0));
    }

    /** @return the fraction 0..1 of a bar for an attribute value */
    public static float barFraction(Float value) {
        return value == null ? 0f : Math.max(0f, Math.min(1f, value / ATTRIBUTE_MAX));
    }

    // ------------------------------------------------------------------------------------------------ season block

    /** Apps, goals and ratings in the football season of the date, plus his latest ratings, oldest first. */
    public static final class Season {
        public final int apps;
        public final int goals;
        /** 0 when none rated */
        public final double average;
        public final List<Double> lastRatings;

        Season(int apps, int goals, double average, List<Double> lastRatings) {
            this.apps = apps;
            this.goals = goals;
            this.average = average;
            this.lastRatings = lastRatings;
        }
    }

    /** One line of the match log. */
    public static final class LogRow {
        public final Match match;
        public final LocalDateTime date;
        public final String opponent;
        public final String competition;
        /** own goals first, e.g. "2-1" */
        public final String result;
        /** 1 win, 0 draw, -1 defeat */
        public final int outcome;
        /** 0 when unrated */
        public final double rating;
        public final int goals;

        LogRow(Match match, LocalDateTime date, String opponent, String competition, String result, int outcome,
                double rating, int goals) {
            this.match = match;
            this.date = date;
            this.opponent = opponent;
            this.competition = competition;
            this.result = result;
            this.outcome = outcome;
            this.rating = rating;
            this.goals = goals;
        }
    }

    /** @return the season block of a player of this club on this date (never null) */
    public static Season season(Club club, Player player, LocalDate today) {
        LocalDate from = seasonStart(today);
        List<Match> played = playedOldestFirst(club, player);
        int apps = 0;
        int goals = 0;
        double sum = 0;
        int rated = 0;
        List<Double> last = new ArrayList<>();
        for (Match m : played) {
            double r = ratingIn(m, club, player);
            if (r > 0) {
                last.add(r);
            }
            if (m.getMatchDateTime().toLocalDate().isBefore(from)) {
                continue;
            }
            apps++;
            goals += goalsOf(m, club, player);
            if (r > 0) {
                sum += r;
                rated++;
            }
        }
        if (last.size() > SPARK) {
            last = new ArrayList<>(last.subList(last.size() - SPARK, last.size()));
        }
        return new Season(apps, goals, rated == 0 ? 0 : sum / rated, last);
    }

    /** @return the matches he played for the club, newest first, at most {@code limit} */
    public static List<LogRow> log(Club club, Player player, Function<Long, String> clubName,
            Function<Long, String> competitionName, int limit) {
        List<Match> played = playedOldestFirst(club, player);
        List<LogRow> rows = new ArrayList<>();
        for (int i = played.size() - 1; i >= 0 && rows.size() < limit; i--) {
            Match m = played.get(i);
            boolean home = isHome(m, club);
            int own = value(home ? m.getHomeGoals() : m.getAwayGoals());
            int other = value(home ? m.getAwayGoals() : m.getHomeGoals());
            String opponent = clubName.apply(home ? m.getAwayClubId() : m.getHomeClubId());
            String comp = m.getCompetitionId() == null ? null : competitionName.apply(m.getCompetitionId());
            rows.add(new LogRow(m, m.getMatchDateTime(), opponent, comp, own + "-" + other,
                    Integer.compare(own, other), ratingIn(m, club, player), goalsOf(m, club, player)));
        }
        return rows;
    }

    /** First day (1 August) of the football season that {@code today} falls in. */
    static LocalDate seasonStart(LocalDate today) {
        return LocalDate.of(today.getMonthValue() >= 8 ? today.getYear() : today.getYear() - 1, 8, 1);
    }

    private static List<Match> playedOldestFirst(Club club, Player player) {
        List<Match> out = new ArrayList<>();
        if (club == null || player == null || club.getPlayedMatches() == null) {
            return out;
        }
        for (Match m : club.getPlayedMatches()) {
            TeamSheet sheet = m == null ? null : sheet(m, club);
            if (m != null && m.getMatchDateTime() != null && sheet != null && sheet.slotOf(player.getId()) >= 0) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime));
        return out;
    }

    private static boolean isHome(Match m, Club club) {
        return club.getId() != null && club.getId().equals(m.getHomeClubId());
    }

    private static TeamSheet sheet(Match m, Club club) {
        return isHome(m, club) ? m.getHomeSheet() : m.getAwaySheet();
    }

    private static double ratingIn(Match m, Club club, Player player) {
        return MatchRatings.ratingOf(m, isHome(m, club), player.getId());
    }

    private static int goalsOf(Match m, Club club, Player player) {
        List<Long> scorers = isHome(m, club) ? m.getHomeScorerIds() : m.getAwayScorerIds();
        Long personId = player.getPerson() == null ? null : player.getPerson().getId();
        int n = 0;
        if (scorers != null && personId != null) {
            for (Long s : scorers) {
                if (personId.equals(s)) {
                    n++;
                }
            }
        }
        return n;
    }

    private static int value(Integer i) {
        return i == null ? 0 : i;
    }
}
