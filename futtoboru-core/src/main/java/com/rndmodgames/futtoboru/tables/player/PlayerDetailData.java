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

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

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

    /** TRF-03: the why lines of the bars standing on him today (empty when none) */
    public static java.util.List<String> barLines(Player p, java.time.LocalDateTime now) {
        return com.rndmodgames.futtoboru.engine.recruitment.Bars.whyLines(p, now != null ? now.toLocalDate() : null);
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
        /** SUB-06: the matches he started (on the sheet at kick-off) */
        public final int apps;
        /** SUB-06: the matches he came on in as a substitute, counted apart from {@link #apps} */
        public final int subApps;
        public final int goals;
        /** 0 when none rated */
        public final double average;
        public final List<Double> lastRatings;

        Season(int apps, int goals, double average, List<Double> lastRatings) {
            this(apps, 0, goals, average, lastRatings);
        }

        Season(int apps, int subApps, int goals, double average, List<Double> lastRatings) {
            this.apps = apps;
            this.subApps = subApps;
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
        // SUB-06: the matches he came on in as a substitute count apart, his goals in them with his others
        int subApps = 0;
        for (Match m : subbedOnOldestFirst(club, player)) {
            if (!m.getMatchDateTime().toLocalDate().isBefore(from)) {
                subApps++;
                goals += goalsOf(m, club, player);
            }
        }
        if (last.size() > SPARK) {
            last = new ArrayList<>(last.subList(last.size() - SPARK, last.size()));
        }
        return new Season(apps, subApps, goals, rated == 0 ? 0 : sum / rated, last);
    }

    /** @return the matches he played for the club, newest first, at most {@code limit} */
    public static List<LogRow> log(Club club, Player player, Function<Long, String> clubName,
            Function<Long, String> competitionName, int limit) {
        List<Match> played = playedOldestFirst(club, player);
        // SUB-06: a match he came on in is a match he played
        played.addAll(subbedOnOldestFirst(club, player));
        played.sort(Comparator.comparing(Match::getMatchDateTime));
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

    // ------------------------------------------------------------------------------------------ STAT-01: his count

    /**
     * STAT-01: his count this season from the matches that stored their events, e.g. "Shots 5, On target 3, Passes
     * 14 (9 found). Matches counted: 2"; a count of nothing is left out. Null when no match of his kept a log (the
     * instant result), so the page stays as it was.
     */
    public static String seasonCountText(Club club, Player player, LocalDate today, Function<String, String> text) {
        if (player == null) {
            return null;
        }
        com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Season s =
                com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.season(club, player.getId(), today);
        if (s.matches == 0) {
            return null;
        }
        List<String> parts = new ArrayList<>();
        for (com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count c
                : com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count.values()) {
            if (c == com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count.GOALS
                    || c == com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count.PASSES_FOUND
                    || c == com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count.LONG_FOUND
                    || s.count(c) == 0) {
                continue; // goals have their own line; passes found go with the passes
            }
            String part = text.apply(c.labelKey()) + " " + s.count(c);
            com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.Count found =
                    com.rndmodgames.futtoboru.engine.report.PlayerMatchStats.foundOf(c); // passes, long balls (PASS-WHY)
            if (found != null) {
                part += " " + text.apply("player_season_count_found").replace("{0}", String.valueOf(s.count(found)));
            }
            parts.add(part);
        }
        String counts = parts.isEmpty() ? text.apply("player_season_count_nothing") : String.join(", ", parts);
        return text.apply("player_season_count_line").replace("{0}", counts).replace("{1}", String.valueOf(s.matches));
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
        return SeasonWindow.startOf(today, java.time.Month.AUGUST); // ARG-PLAY-2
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

    /** SUB-06: the club's matches he came on in as a substitute (never on its sheet at kick-off), oldest first */
    private static List<Match> subbedOnOldestFirst(Club club, Player player) {
        List<Match> out = new ArrayList<>();
        if (club == null || player == null || player.getId() == null || club.getPlayedMatches() == null) {
            return out;
        }
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null) {
                continue;
            }
            for (com.rndmodgames.futtoboru.data.Substitution s : m.getSubstitutions()) {
                if (s != null && player.getId().equals(s.getOnId()) && club.getId() != null
                        && club.getId().equals(s.getClubId())) {
                    out.add(m);
                    break;
                }
            }
        }
        out.sort(Comparator.comparing(Match::getMatchDateTime));
        return out;
    }

    /** SUB-06: "12", or "12 (+3 sub)" when he came on in 3 more (starts and substitute games apart) */
    public static String appsText(int apps, int subApps, Function<String, String> text) {
        return appsText(apps, subApps, "player_sub_apps", text);
    }

    /** SUB-06: the career table's narrow form, "12+3" */
    public static String appsShort(int apps, int subApps, Function<String, String> text) {
        return appsText(apps, subApps, "player_sub_apps_short", text);
    }

    private static String appsText(int apps, int subApps, String key, Function<String, String> text) {
        if (subApps <= 0) {
            return String.valueOf(apps);
        }
        return text.apply(key).replace("{0}", String.valueOf(apps)).replace("{1}", String.valueOf(subApps));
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

    // ------------------------------------------------------------------------------------------- HIST-01: career

    /** One line of the career table: a season at a club. */
    public static final class CareerRow {
        /** the season (1888 = 1888-89, the engagements' year from 1 May) */
        public final int season;
        public final Long clubId;
        public final String club;
        public final int apps;
        /** SUB-06: the matches he came on in as a substitute that season, apart from {@link #apps} */
        public final int subApps;
        public final int goals;
        /** 0 when none rated */
        public final double average;
        /** true for the season running today at the club whose squad holds him */
        public final boolean current;

        CareerRow(int season, Long clubId, String club, int apps, int goals, double average, boolean current) {
            this(season, clubId, club, apps, 0, goals, average, current);
        }

        CareerRow(int season, Long clubId, String club, int apps, int subApps, int goals, double average,
                boolean current) {
            this.season = season;
            this.clubId = clubId;
            this.club = club;
            this.apps = apps;
            this.subApps = subApps;
            this.goals = goals;
            this.average = average;
            this.current = current;
        }

        /** @return "1888-89" */
        public String seasonName() {
            return com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonName(season);
        }
    }

    /**
     * HIST-01: his career, oldest season first: one row per season and club he played for, read from every club's
     * played matches (they are kept across the 1 May rollover and in the save; nothing new is stored). The season
     * running today at his present club is always there, live (no apps yet reads 0). Any man: the player's club's,
     * an AI club's, a free agent or a retired man.
     *
     * @param clubs   every club of the game
     * @param current the club whose squad holds him today, or null
     */
    public static List<CareerRow> career(List<Club> clubs, Player player, Club current, LocalDate today,
            Function<Long, String> clubName) {
        List<CareerRow> rows = new ArrayList<>();
        if (player == null) {
            return rows;
        }
        int now = today == null ? Integer.MIN_VALUE
                : com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(today);
        // season -> club -> {apps, goals, rated, sum of marks}
        java.util.TreeMap<Integer, java.util.LinkedHashMap<Long, double[]>> by = new java.util.TreeMap<>();
        if (clubs != null) {
            for (Club club : clubs) {
                if (club == null || club.getId() == null) {
                    continue;
                }
                for (Match m : playedOldestFirst(club, player)) {
                    int season = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar
                            .seasonOf(m.getMatchDateTime().toLocalDate());
                    double[] t = by.computeIfAbsent(season, s -> new java.util.LinkedHashMap<>())
                            .computeIfAbsent(club.getId(), c -> new double[5]);
                    t[0]++;
                    t[1] += goalsOf(m, club, player);
                    double r = ratingIn(m, club, player);
                    if (r > 0) {
                        t[2]++;
                        t[3] += r;
                    }
                }
                // SUB-06: the matches he came on in, counted apart (t[4]); his goals in them with his others
                for (Match m : subbedOnOldestFirst(club, player)) {
                    int season = com.rndmodgames.futtoboru.engine.contracts.ContractCalendar
                            .seasonOf(m.getMatchDateTime().toLocalDate());
                    double[] t = by.computeIfAbsent(season, s -> new java.util.LinkedHashMap<>())
                            .computeIfAbsent(club.getId(), c -> new double[5]);
                    t[4]++;
                    t[1] += goalsOf(m, club, player);
                }
            }
        }
        if (current != null && current.getId() != null && today != null) {
            by.computeIfAbsent(now, s -> new java.util.LinkedHashMap<>()).computeIfAbsent(current.getId(),
                    c -> new double[5]);
        }
        for (java.util.Map.Entry<Integer, java.util.LinkedHashMap<Long, double[]>> s : by.entrySet()) {
            List<Long> ids = new ArrayList<>(s.getValue().keySet());
            // a season at two clubs: the present club last, so the live row closes the table
            if (current != null && ids.remove(current.getId())) {
                ids.add(current.getId());
            }
            for (Long id : ids) {
                double[] t = s.getValue().get(id);
                boolean live = s.getKey() == now && current != null && id.equals(current.getId());
                rows.add(new CareerRow(s.getKey(), id, clubName.apply(id), (int) t[0], (int) t[4], (int) t[1],
                        t[2] == 0 ? 0 : t[3] / t[2], live));
            }
        }
        return rows;
    }

    /** placeholder (D30): the doubt (attribute points either side) of a club that has never seen the man */
    public static final double UNSEEN_SPREAD = 6.0;

    /**
     * HIST-01 (D46): how far the club's view of the man spreads his career marks: none for its own men (known), the
     * mean half width of its view of his attributes for a man it has watched, {@link #UNSEEN_SPREAD} at most (and for
     * one nobody has seen).
     */
    public static double markSpread(com.rndmodgames.futtoboru.engine.recruitment.Perception.Report report) {
        if (report == null) {
            return UNSEEN_SPREAD;
        }
        if (report.known()) {
            return 0;
        }
        double sum = 0;
        int n = 0;
        for (com.rndmodgames.futtoboru.engine.recruitment.Perception.Range r : report.consensus().values()) {
            if (r != null && r.seen()) {
                sum += r.width() / 2.0;
                n++;
            }
        }
        return n == 0 ? UNSEEN_SPREAD : Math.min(UNSEEN_SPREAD, sum / n);
    }

    /** HIST-01 (D46): a season's average mark as stars through the club's view of the man ({@link #markSpread}) */
    public static com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.Rating careerStars(double average,
            double spread) {
        if (average <= 0) {
            return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.NONE;
        }
        return com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars.around(average, MARK_CUTS, spread);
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
