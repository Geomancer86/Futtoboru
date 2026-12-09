package com.rndmodgames.futtoboru.engine.club;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * D60 P6 / CLUB_GROWTH CG-D3: a club's stature, the spine of its growth. Stored on the {@link Club} as points 0-100 and
 * read as one of five words (parish, local, established, leading, great) and 1-5 stars (D46,
 * {@link PerceptionStars}); the word cuts are those of the hearsay standing ({@link #CUTS}).
 *
 * <ul>
 * <li>{@link #initial} gives the first value from today's standing signals: the committee's standing, the fans'
 * regard for its men, its honours and record gate, its ground and its books.</li>
 * <li>{@link #rollover} moves it once a season, slowly (at most {@code mover/max-step} points), by the season's place
 * in the table, a title, the average gate and the finances, and never above the era's ceiling
 * ({@code gamedata/core/club/stature.json}, dated, every club alike: the player's included, D31).</li>
 * <li>{@link #of(Club)} is the one reading others use (derby, press, tickets); {@link #gateFactor},
 * {@link #capacityFactor} are the small effects (placeholder, D30).</li>
 * </ul>
 * No dice: nothing here draws from a random stream, so seeded runs stay reproducible.
 */
public final class ClubStature {

    /** the four cuts between the five words (the same as the standing by hearsay) */
    public static final double[] CUTS = { 20, 40, 60, 80 };
    /** a club never falls below this (the parish side is still a club) */
    public static final double FLOOR = 5;
    /** the code default of the era ceiling (data {@code ceiling/points} overrides by era) and of the step cap */
    static final double DEFAULT_CEILING = 75;
    static final double DEFAULT_MAX_STEP = 3;

    /** the committee's standing sets the base of a first value (placeholder, D30) */
    static final double BASE_SMALL = 12;
    static final double BASE_MIDDLING = 24;
    static final double BASE_LEADING = 36;
    /** points a ground can add: nothing at {@link #GROUND_SMALL} to this at {@link #GROUND_LARGE} */
    static final double GROUND_POINTS = 15;
    static final double GROUND_SMALL = 2000;
    static final double GROUND_LARGE = 20000;
    /** points a title adds to a first value, and the most honours can add */
    static final double TITLE_POINTS = 4;
    static final double TITLE_MAX = 12;
    /** points the fans' regard for the club's men adds at tier 5 (the squad's mean tier / 5) */
    static final double FANS_POINTS = 10;
    static final double RECORD_GATE_POINTS = 3;
    static final double RECORD_GATE_FULL = 10000;
    static final double BOOKS_POINTS = 2;

    /** the pull on the season's place: a share of the gap to what the place says */
    static final double PLACE_PULL = 0.15;
    static final double TITLE_STEP = 1.5;
    static final double GATE_STEP = 0.5;
    static final double GATE_FULL = 0.7;
    static final double GATE_EMPTY = 0.3;
    static final double BOOKS_STEP = 0.3;
    static final double DEBT_STEP = 0.5;

    /** the effects at the top and bottom word, against 1 at the middle (placeholder, D30) */
    static final double GATE_SPREAD = 0.05;
    static final double CAPACITY_BASE = 0.6;
    static final double CAPACITY_SPREAD = 0.1;

    private ClubStature() {
    }

    /** What a rollover did to a club: its points and word before and after. */
    public record Change(Club club, double before, double after) {
        public int bandBefore() {
            return band(before);
        }

        public int bandAfter() {
            return band(after);
        }

        /** @return true when the club crossed into another word */
        public boolean crossed() {
            return bandBefore() != bandAfter();
        }
    }

    // ------------------------------------------------------------------------------------------ reading

    /** @return the club's stature points (0-100), or null when none is set yet (an older save before its load step) */
    public static Double pointsOrNull(Club club) {
        return club != null ? club.getStature() : null;
    }

    /** @return the club's stature points; a club with none set reads as the middle word */
    public static double points(Club club) {
        Double p = pointsOrNull(club);
        return p != null ? p : CUTS[1];
    }

    /** @return the club's stature word and star band, 1 (parish) to 5 (great): the one reading others use */
    public static int of(Club club) {
        return band(points(club));
    }

    /** @return the band 1..5 of stature points */
    public static int band(double points) {
        return PerceptionStars.band(points, CUTS);
    }

    /** @return the bundle key of the word of a band ({@code club_stature_1..5}) */
    public static String wordKey(int band) {
        return "club_stature_" + Math.max(1, Math.min(5, band));
    }

    /** @return the exact stars of the club's stature (everyone sees the same word; D46) */
    public static PerceptionStars.Rating stars(Club club) {
        return PerceptionStars.onScale(points(club), CUTS);
    }

    /**
     * The factor on a home club's crowd for its stature: 1 at the middle word and for a club with none set, a little
     * more for a great name, a little less for a parish side (placeholder, D30). Every club alike.
     */
    public static double gateFactor(Club club) {
        if (pointsOrNull(club) == null) {
            return 1.0;
        }
        return 1.0 + GATE_SPREAD * (of(club) - 3);
    }

    /**
     * The factor on the ground's capacity cap for the club's stature: a parish club may build up to 60% of the cap, a
     * great one the whole of it; 1 for a club with none set (placeholder, D30).
     */
    public static double capacityFactor(Club club) {
        if (pointsOrNull(club) == null) {
            return 1.0;
        }
        return CAPACITY_BASE + CAPACITY_SPREAD * (of(club) - 1);
    }

    // ------------------------------------------------------------------------------------------ data

    /** The era's ceiling on stature points (season start year); the code default when the data lists none. */
    public static double ceiling(GameData data, int season) {
        return number(data, "ceiling", "points", season, DEFAULT_CEILING);
    }

    /** The most points a club moves in one season. */
    public static double maxStep(GameData data, int season) {
        return Math.max(0, number(data, "mover", "max-step", season, DEFAULT_MAX_STEP));
    }

    private static double number(GameData data, String group, String key, int season, double fallback) {
        if (data == null) {
            return fallback;
        }
        DataRecord best = null;
        for (DataRecord r : data.records("stature_tuning", null)) {
            if (group.equals(r.str("group", null)) && key.equals(r.str("key", null)) && r.decimal("value") != null
                    && r.integer("from") != null && season >= r.integer("from")
                    && (r.integer("to") == null || season <= r.integer("to"))
                    && (best == null || r.integer("from") > best.integer("from"))) {
                best = r;
            }
        }
        return best != null ? best.decimal("value").doubleValue() : fallback;
    }

    // ------------------------------------------------------------------------------------------ the first value

    /**
     * Sets the stature of every club that has none (a new game, an older save): from {@link #initial}. A club that has
     * one is left alone, so loading twice changes nothing.
     */
    public static void ensureAll(SaveGame game, GameData data) {
        if (game == null || game.getAllClubs() == null) {
            return;
        }
        int season = seasonOf(game);
        for (Club club : game.getAllClubs()) {
            if (club != null && club.getStature() == null) {
                club.setStature(initial(game, club, ceiling(data, season)));
            }
        }
    }

    /**
     * FIX-PACKROLL: sets the stature of one club that has none (a club entering a running career), leaving every other
     * club as it is, so a later pack's club arriving never moves the clubs already in the world.
     */
    public static void ensure(SaveGame game, Club club, GameData data) {
        if (game == null || club == null || club.getStature() != null) {
            return;
        }
        club.setStature(initial(game, club, ceiling(data, seasonOf(game))));
    }

    /** @return the first stature of a club, from today's signals, kept under {@code ceiling} */
    public static double initial(SaveGame game, Club club, double ceiling) {
        String standing = CommitteeManager.standingOf(game, club);
        double p = "leading".equals(standing) ? BASE_LEADING : "middling".equals(standing) ? BASE_MIDDLING : BASE_SMALL;
        int capacity = club.getStadium() != null && club.getStadium().getCapacity() != null
                ? club.getStadium().getCapacity() : 0;
        p += GROUND_POINTS * clamp01((capacity - GROUND_SMALL) / (GROUND_LARGE - GROUND_SMALL));
        p += Math.min(TITLE_MAX, TITLE_POINTS * titles(game, club));
        p += FANS_POINTS * fanTier(club) / 5.0;
        if (club.getRecords() != null && club.getRecords().getRecordGate() != null) {
            p += RECORD_GATE_POINTS * clamp01(club.getRecords().getRecordGate() / RECORD_GATE_FULL);
        }
        p += balance(club).signum() >= 0 ? BOOKS_POINTS : -BOOKS_POINTS;
        return round1(Math.max(FLOOR, Math.min(ceiling, p)));
    }

    /** the mean tier (0-5) the fans give the club's men, 0 when none is recorded */
    static double fanTier(Club club) {
        double sum = 0;
        int n = 0;
        if (club.getPlayers() != null) {
            for (Player pl : club.getPlayers()) {
                if (pl != null && pl.getFans() != null) {
                    sum += pl.getFans().getTier();
                    n++;
                }
            }
        }
        return n == 0 ? 0 : sum / n;
    }

    static int titles(SaveGame game, Club club) {
        League league = CommitteeManager.leagueOf(game, club);
        int n = 0;
        if (league != null && league.getEditions() != null && club.getId() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && club.getId().equals(e.getChampionsId())) {
                    n++;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------ the rollover

    /**
     * Once a season, at the rollover of {@code season} (the season that ended): every club's stature moves by the
     * season's results, a title, the average gate and the finances, by at most the era's step and never past its
     * ceiling. Call it before the season's money is reset. No dice.
     *
     * @return what happened to each club that has a stature, in club order
     */
    public static List<Change> rollover(SaveGame game, GameData data, int season) {
        List<Change> out = new java.util.ArrayList<>();
        if (game == null || game.getAllClubs() == null) {
            return out;
        }
        double cap = ceiling(data, season);
        double step = maxStep(data, season);
        for (Club club : uniqueClubs(game)) {
            if (club.getStature() == null) {
                club.setStature(initial(game, club, cap));
                continue; // a first value this rollover: it moves from the next
            }
            double before = club.getStature();
            double delta = clampStep(desire(game, club, season, before), step);
            double after = round1(Math.max(FLOOR, Math.min(Math.max(cap, FLOOR), before + delta)));
            club.setStature(after);
            out.add(new Change(club, before, after));
        }
        return out;
    }

    /** the unclamped move: the pull to the season's place, a title, the gate and the books */
    static double desire(SaveGame game, Club club, int season, double now) {
        double d = 0;
        League league = CommitteeManager.leagueOf(game, club);
        Integer place = null;
        int size = 0;
        boolean champion = false;
        if (league != null && league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e == null || e.getStartDate() == null || CommitteeManager.footballYear(e.getStartDate()) != season) {
                    continue;
                }
                size = e.getFinalStandings().size();
                for (LeagueStandingRow row : e.getFinalStandings()) {
                    if (row != null && club.getId() != null && club.getId().equals(row.getClubId())) {
                        place = row.getPosition();
                    }
                }
                champion = club.getId() != null && club.getId().equals(e.getChampionsId());
            }
        }
        if (place != null && size > 0) {
            double frac = size == 1 ? 1 : clamp01((double) (size - place) / (size - 1));
            int level = com.rndmodgames.futtoboru.engine.season.Leagues.effectiveLevelOf(game, league); // ARG67-04b: a regional league ranks below the national ones
            double target = level <= 1 ? 40 + 60 * frac : 10 + 50 * frac;
            d += PLACE_PULL * (target - now);
        }
        if (champion) {
            d += TITLE_STEP;
        }
        Double fill = averageFill(club, season);
        if (fill != null) {
            d += fill >= GATE_FULL ? GATE_STEP : fill <= GATE_EMPTY ? -GATE_STEP : 0;
        }
        if (balance(club).signum() < 0) {
            d -= DEBT_STEP;
        } else if (club.getSeasonIncome() != null && club.getSeasonExpenditure() != null
                && club.getSeasonIncome().compareTo(club.getSeasonExpenditure()) > 0) {
            d += BOOKS_STEP;
        }
        return d;
    }

    /** the season's average home gate as a share of the ground, null when no gate is known or no ground */
    static Double averageFill(Club club, int season) {
        int capacity = club.getStadium() != null && club.getStadium().getCapacity() != null
                ? club.getStadium().getCapacity() : 0;
        if (capacity <= 0 || club.getId() == null || club.getPlayedMatches() == null) {
            return null;
        }
        LocalDate from = SeasonWindow.startOfSeason(season, java.time.Month.JULY); // ARG-PLAY-2
        LocalDate to = SeasonWindow.endOfSeason(season, java.time.Month.JULY);
        long sum = 0;
        int n = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m != null && club.getId().equals(m.getHomeClubId()) && m.getAttendance() != null && m.getAttendance() > 0
                    && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isBefore(from)
                    && !m.getMatchDateTime().toLocalDate().isAfter(to)) {
                sum += m.getAttendance();
                n++;
            }
        }
        return n == 0 ? null : (double) sum / n / capacity;
    }

    private static List<Club> uniqueClubs(SaveGame game) {
        List<Club> out = new java.util.ArrayList<>();
        java.util.Set<Long> seen = new java.util.HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && (c.getId() == null || seen.add(c.getId()))) {
                out.add(c);
            }
        }
        return out;
    }

    private static int seasonOf(SaveGame game) {
        return game.getGameDate() != null ? CommitteeManager.footballYear(game.getGameDate()) : 1888;
    }

    private static BigDecimal balance(Club club) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club) /* ECO-06: weighed against pounds */;
    }

    private static double clampStep(double v, double step) {
        return Math.max(-step, Math.min(step, v));
    }

    private static double clamp01(double v) {
        return Math.max(0, Math.min(1, v));
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }
}
