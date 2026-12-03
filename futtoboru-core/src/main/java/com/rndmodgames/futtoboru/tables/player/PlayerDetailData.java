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

    /** AGE-01: @return the season name he retired in ("1889-90"), or null while he plays on */
    public static String retiredSeasonText(Player p) {
        if (p == null || p.getPerson() == null || p.getPerson().getRetiredSeason() == null) {
            return null;
        }
        return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonName(p.getPerson().getRetiredSeason());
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

    // ------------------------------------------------------------------------------------------ PT-C02d: form words

    /** How many matches the form line shows. */
    public static final int FORM = 5;
    /** placeholder (D30): a mark at or above this is "great" */
    public static final double GREAT_FROM = 7.5;
    /** placeholder (D30): at or above this "good" */
    public static final double GOOD_FROM = 6.5;
    /** placeholder (D30): at or above this "fair"; below it "poor" */
    public static final double FAIR_FROM = 5.5;
    /** placeholder (D30): the newest two marks against the older ones must differ by this to be a trend */
    public static final double TREND_GAP = 0.4;

    /** The mark words, best first; keys in the bundles. */
    public enum MarkWord {
        GREAT("player_form_great"), GOOD("player_form_good"), FAIR("player_form_fair"), POOR("player_form_poor");

        private final String key;

        MarkWord(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /** The direction of his last marks. */
    public enum Trend {
        IMPROVING("player_form_improving"), STEADY("player_form_steady"), GOING_BACK("player_form_going_back");

        private final String key;

        Trend(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }
    }

    /** @return the word for a match mark 1.0 to 10.0 */
    public static MarkWord markWord(double mark) {
        return mark >= GREAT_FROM ? MarkWord.GREAT : mark >= GOOD_FROM ? MarkWord.GOOD
                : mark >= FAIR_FROM ? MarkWord.FAIR : MarkWord.POOR;
    }

    /** placeholder (D30): below this a poor mark is one star, at or above it two ("poor" spans both) */
    public static final double POOR_STAR_FROM = 4.5;
    /** STARS-01 (D46): the cuts of a mark's five star bands: the word thresholds, "poor" split in two */
    static final double[] MARK_CUTS = { POOR_STAR_FROM, FAIR_FROM, GOOD_FROM, GREAT_FROM };

    /**
     * STARS-01 (D46): a match mark as stars: fair three, good four, great five, poor one or two; exact, as everyone at
     * the ground saw the same match.
     */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating markStars(double mark) {
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(mark, MARK_CUTS);
    }

    /**
     * @param marks the last marks, oldest first (the stored match ratings; nothing is drawn)
     * @return improving or going back when the newest two differ from the older ones by {@link #TREND_GAP}; steady
     *         otherwise and with fewer than three marks
     */
    public static Trend trend(List<Double> marks) {
        int n = marks.size();
        if (n < 3) {
            return Trend.STEADY;
        }
        int recent = Math.min(2, n - 1);
        double newer = 0;
        double older = 0;
        for (int i = 0; i < n; i++) {
            if (i >= n - recent) {
                newer += marks.get(i) / recent;
            } else {
                older += marks.get(i) / (n - recent);
            }
        }
        double gap = newer - older;
        return gap >= TREND_GAP ? Trend.IMPROVING : gap <= -TREND_GAP ? Trend.GOING_BACK : Trend.STEADY;
    }

    /**
     * STARS-02 (D46): the word under the last-ratings bars: the word of their mean (null when there are none), so the
     * graph reads in words, never a figure.
     */
    public static MarkWord sparkWord(List<Double> marks) {
        if (marks == null || marks.isEmpty()) {
            return null;
        }
        double sum = 0;
        for (double m : marks) {
            sum += m;
        }
        return markWord(sum / marks.size());
    }

    /** @return his last {@link #FORM} marks, oldest first (matches with no stored mark are skipped) */
    public static List<Double> lastMarks(Club club, Player player) {
        List<Double> marks = new ArrayList<>();
        for (Match m : playedOldestFirst(club, player)) {
            double r = ratingIn(m, club, player);
            if (r > 0) {
                marks.add(r);
            }
        }
        return marks.size() > FORM ? new ArrayList<>(marks.subList(marks.size() - FORM, marks.size())) : marks;
    }

    /** @return one mark as shown: the word, then the figure when {@code figures} (the "Show figures" setting) */
    public static String markText(double mark, boolean figures, Function<String, String> text) {
        String word = text.apply(markWord(mark).key());
        return figures ? word + " " + String.format(java.util.Locale.ROOT, "%.1f", mark) : word;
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

    /** STARS-03 (D46): the cuts of the fan meter (0-100 % of the way to the next tier): five words, the stars alike */
    public static final double[] FAN_METER_CUTS = { 20, 40, 60, 80 };

    /**
     * STARS-03 (D46): the bundle key of the fan meter's words ({@code player_fan_meter_1} barely started ..
     * {@code _5} nearly there; {@code player_fan_meter_top} at the top tier, {@code percent} below 0).
     */
    public static String fanMeterKey(int percent) {
        return percent < 0 ? "player_fan_meter_top"
                : "player_fan_meter_" + com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.band(percent,
                        FAN_METER_CUTS);
    }

    /** STARS-03 (D46): the fan meter as exact stars (the crowd's voice is plain); five at the top tier */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating fanMeterStars(int percent) {
        return percent < 0 ? com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.whole(5)
                : com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.onScale(percent, FAN_METER_CUTS);
    }
}
