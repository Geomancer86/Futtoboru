package com.rndmodgames.futtoboru.engine.era;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.LeagueStandingRow;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.newgame.WorldMode;
import com.rndmodgames.futtoboru.system.newgame.WorldOptions;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;

import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * W-04 (WORLD_SETTINGS 4.3): the pressure ledger. Once a month, in Living History only, six readers measure the world
 * (every club, AI included) over the last three seasons (the career's own length in its first years) and the level of
 * each word is kept in the save ({@link SaveGame#getPressureLedger()}: word to its last 36 monthly levels, 0-100).
 * Historical never measures, so its saves stay unchanged. Nothing acts on the levels yet (W-05's meetings will).
 * <p>
 * A level is 0..1 where 0.5 means "as the era baseline" (the raw measure over its baseline); the baselines are
 * placeholders (D30). A word with no reader (discipline, time-wasting...) reads {@link #NEUTRAL} (D63 Q9). The
 * "share caused by fouls" of the injury measure is not read: the instant result records no cause for an injury.
 */
public final class PressureLedger {

    public static final String INJURIES = "injuries";
    public static final String SCORING = "scoring";
    public static final String CROWD_SAFETY = "crowd-safety";
    public static final String SOLVENCY = "solvency";
    public static final String COMPETITIVENESS = "competitiveness";
    public static final String WAGES = "wages";
    /** W-10b: clubs outside the League against the clubs in it (applicants per place) */
    public static final String LEAGUE_SIZE = "league-size";

    /** the words that have a reader */
    public static final List<String> WORDS = List.of(INJURIES, SCORING, CROWD_SAFETY, SOLVENCY, COMPETITIVENESS, WAGES,
            LEAGUE_SIZE);

    /** the level of a word nobody reads (and of a reader with nothing to read yet) */
    public static final double NEUTRAL = 0.5;
    /** months kept per word */
    public static final int KEEP = 36;

    /** placeholder era baselines of the raw measures (D30) */
    static final double BASE_INJURY_DAYS_PER_1000 = 40;
    static final double BASE_GOALS = 3.5;
    static final double BASE_FULL_GATES = 0.10;
    static final double BASE_BROKE = 0.15;
    static final double BASE_WIN_GAP = 0.35;
    static final double BASE_WAGE_SHARE = 0.45;
    /** W-10b: clubs outside the League per club in it (applicants per place) */
    static final double BASE_OUTSIDE = 0.5;

    private static final double PLAYERS_PER_MATCH = 22;
    private static final double FULL_GATE = 0.9;
    private static final int MIN_WEEKS_OF_INCOME = 4;

    /** One word's reading: the level, and the words + 1-5 stars form (D46). */
    public record Reading(String word, double level, int stars) {
        /** bundle key of the level's word ({@code pressure_level_3}) */
        public String levelKey() {
            return "pressure_level_" + stars;
        }

        /** bundle key of the pressure's name */
        public String wordKey() {
            return "pressure_word_" + word;
        }

        /** the stars as a rating (exact) */
        public PerceptionStars.Rating rating() {
            return new PerceptionStars.Rating(true, stars * 2, stars * 2);
        }
    }

    private PressureLedger() {
    }

    /** 1-5 stars of a 0..1 level: 3 is "as usual" (0.4..0.6). */
    public static int stars(double level) {
        return Math.max(1, Math.min(5, 1 + (int) Math.floor(clamp(level) * 5)));
    }

    /** The words + stars form of a level. */
    public static Reading reading(String word, double level) {
        double l = clamp(level);
        return new Reading(word, l, stars(l));
    }

    /** The level of {@code word} over {@code [from, to]}; {@link #NEUTRAL} for a word with no reader or no data. */
    public static double level(SaveGame game, String word, LocalDate from, LocalDate to) {
        if (game == null || word == null) {
            return NEUTRAL;
        }
        Double v = switch (word) {
            case INJURIES -> injuries(game, from, to);
            case SCORING -> scoring(game, from, to);
            case CROWD_SAFETY -> crowdSafety(game, from, to);
            case SOLVENCY -> solvency(game);
            case COMPETITIVENESS -> competitiveness(game, from, to);
            case WAGES -> wages(game, to);
            case LEAGUE_SIZE -> leagueSize(game);
            default -> null;
        };
        // W-09: a hazard that struck in the window raises the word it feeds (none in Historical: no log)
        double bump = Hazards.bump(game, word, from, to);
        if (bump > 0) {
            return clamp((v == null ? NEUTRAL : v) + bump);
        }
        return v == null ? NEUTRAL : v;
    }

    /** The newest stored level of a word (0..1), or {@link #NEUTRAL} when none is stored. */
    public static double stored(SaveGame game, String word) {
        List<Integer> v = values(game, word);
        return v.isEmpty() ? NEUTRAL : v.get(v.size() - 1) / 100.0;
    }

    /** The stored monthly levels of a word (0-100), oldest first. */
    public static List<Integer> values(SaveGame game, String word) {
        List<Integer> out = new ArrayList<>();
        String text = game == null ? null : game.getPressureLedger().get(word);
        if (text != null && !text.isBlank()) {
            for (String p : text.split(",")) {
                try {
                    out.add(Integer.parseInt(p.trim()));
                } catch (NumberFormatException ex) {
                    // skip an unreadable value
                }
            }
        }
        return out;
    }

    /**
     * The monthly measure: on the 1st of a month, in Living History, each reader's level is appended to its word.
     * Anywhere else it does nothing.
     *
     * @return true when it measured
     */
    public static boolean monthly(SaveGame game, LocalDate today) {
        if (game == null || today == null || today.getDayOfMonth() != 1
                || WorldOptions.worldMode(game) != WorldMode.LIVING_HISTORY) {
            return false;
        }
        LocalDate from = today.minusYears(3);
        LocalDate start = game.getGameStartDate() == null ? null : game.getGameStartDate().toLocalDate();
        if (start != null && start.minusYears(1).isAfter(from)) {
            from = start.minusYears(1);
        }
        for (String word : WORDS) {
            record(game, word, level(game, word, from, today));
        }
        return true;
    }

    private static void record(SaveGame game, String word, double level) {
        List<Integer> v = values(game, word);
        v.add((int) Math.round(clamp(level) * 100));
        while (v.size() > KEEP) {
            v.remove(0);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < v.size(); i++) {
            sb.append(i == 0 ? "" : ",").append(v.get(i));
        }
        game.getPressureLedger().put(word, sb.toString());
    }

    // ------------------------------------------------------------------------------------------------ readers

    /** injury-days per 1 000 player-matches over baseline (the match records, all competitions) */
    static Double injuries(SaveGame game, LocalDate from, LocalDate to) {
        int matches = 0;
        long days = 0;
        for (Match m : matches(game, from, to)) {
            matches++;
            days += daysOut(m.getHomeInjuries()) + daysOut(m.getAwayInjuries());
        }
        if (matches == 0) {
            return null;
        }
        return level(days * 1000.0 / (matches * PLAYERS_PER_MATCH), BASE_INJURY_DAYS_PER_1000);
    }

    /** goals per match over baseline (league and cup matches) */
    static Double scoring(SaveGame game, LocalDate from, LocalDate to) {
        int matches = 0;
        long goals = 0;
        for (Match m : matches(game, from, to)) {
            matches++;
            goals += n(m.getHomeGoals()) + n(m.getAwayGoals());
        }
        return matches == 0 ? null : level((double) goals / matches, BASE_GOALS);
    }

    /** share of matches with a gate above 90% of the home ground's capacity, over baseline */
    static Double crowdSafety(SaveGame game, LocalDate from, LocalDate to) {
        Map<Long, Club> clubs = clubsById(game);
        int counted = 0;
        int full = 0;
        for (Match m : matches(game, from, to)) {
            Club home = clubs.get(m.getHomeClubId());
            if (home == null || home.getStadium() == null || n(home.getStadium().getCapacity()) <= 0) {
                continue;
            }
            counted++;
            if (n(m.getAttendance()) > FULL_GATE * home.getStadium().getCapacity()) {
                full++;
            }
        }
        return counted == 0 ? null : level((double) full / counted, BASE_FULL_GATES);
    }

    /** share of clubs with a negative balance now, over baseline */
    static Double solvency(SaveGame game) {
        int clubs = 0;
        int broke = 0;
        for (Club c : uniqueClubs(game)) {
            if (c.getClubBalance() == null) {
                continue;
            }
            clubs++;
            if (c.getClubBalance().signum() < 0) {
                broke++;
            }
        }
        return clubs == 0 ? null : level((double) broke / clubs, BASE_BROKE);
    }

    /**
     * W-10b: clubs of the world that sit outside the Football League (its applicants) per club in it, over baseline;
     * a world with no League formed, or none in it, has nothing to read.
     */
    static Double leagueSize(SaveGame game) {
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues.topOf(game, com.rndmodgames.futtoboru.engine.season.Leagues.ENGLAND_FL);
        if (league == null) {
            return null;
        }
        int in = 0;
        int out = 0;
        for (Club c : uniqueClubs(game)) {
            if (com.rndmodgames.futtoboru.engine.season.Leagues.lists(league, c)) {
                in++;
            } else {
                out++;
            }
        }
        return in == 0 ? null : level((double) out / in, BASE_OUTSIDE);
    }

    /** gap in win share between first and fifth in the league tables finished in the window, over baseline */
    static Double competitiveness(SaveGame game, LocalDate from, LocalDate to) {
        double sum = 0;
        int tables = 0;
        for (Competition comp : game.getAllLeagues()) {
            for (CompetitionEdition ed : comp.getEditions()) {
                LocalDate end = ed.getEndDate() == null ? null : ed.getEndDate().toLocalDate();
                if (end == null || end.isBefore(from) || end.isAfter(to) || ed.getFinalStandings().size() < 5) {
                    continue;
                }
                List<LeagueStandingRow> rows = new ArrayList<>(ed.getFinalStandings());
                rows.sort((a, b) -> Integer.compare(n(a.getPosition()), n(b.getPosition())));
                LeagueStandingRow first = rows.get(0);
                LeagueStandingRow fifth = rows.get(4);
                if (n(first.getPlayed()) > 0 && n(fifth.getPlayed()) > 0) {
                    sum += (double) n(first.getWon()) / first.getPlayed() - (double) n(fifth.getWon()) / fifth.getPlayed();
                    tables++;
                }
            }
        }
        return tables == 0 ? null : level(sum / tables, BASE_WIN_GAP);
    }

    /** wage bill over income this season so far (median and top 10% of the clubs averaged), over baseline */
    static Double wages(SaveGame game, LocalDate today) {
        LocalDate seasonStart = SeasonWindow.leagueMonthsStart(today); // ARG-PLAY-2
        long weeks = ChronoUnit.WEEKS.between(seasonStart, today);
        if (weeks < MIN_WEEKS_OF_INCOME) {
            return null;
        }
        List<Double> shares = new ArrayList<>();
        for (Club c : uniqueClubs(game)) {
            BigDecimal income = c.getSeasonIncome().add(c.getSeasonPrizeIncome());
            if (income.signum() > 0) {
                shares.add(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(c, ContractTerms.wageBill(c, false)).multiply(BigDecimal.valueOf(weeks)).doubleValue()
                        / income.doubleValue());
            }
        }
        if (shares.isEmpty()) {
            return null;
        }
        shares.sort(Double::compare);
        double median = shares.get(shares.size() / 2);
        double top = shares.get(Math.min(shares.size() - 1, (int) Math.floor(shares.size() * 0.9)));
        return level((median + top) / 2, BASE_WAGE_SHARE);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static double level(double raw, double baseline) {
        return clamp(0.5 * raw / baseline);
    }

    private static double clamp(double v) {
        return Double.isNaN(v) ? NEUTRAL : Math.max(0, Math.min(1, v));
    }

    private static int n(Integer v) {
        return v == null ? 0 : v;
    }

    private static long daysOut(List<MatchInjury> list) {
        long d = 0;
        if (list != null) {
            for (MatchInjury i : list) {
                d += n(i.getDaysOut());
            }
        }
        return d;
    }

    /** every played competition match in the window, once each */
    private static List<Match> matches(SaveGame game, LocalDate from, LocalDate to) {
        List<Match> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : uniqueClubs(game)) {
            if (c.getPlayedMatches() == null) {
                continue;
            }
            for (Match m : c.getPlayedMatches()) {
                if (m == null || m.getCompetitionId() == null || !Boolean.TRUE.equals(m.getIsPlayed())
                        || m.getMatchDateTime() == null || m.getHomeClubId() == null) {
                    continue;
                }
                LocalDate d = m.getMatchDateTime().toLocalDate();
                if (d.isBefore(from) || d.isAfter(to)) {
                    continue;
                }
                if (m.getId() != null ? !seen.add(m.getId()) : !m.getHomeClubId().equals(c.getId())) {
                    continue; // already counted (by id, or from the home side when it has none)
                }
                out.add(m);
            }
        }
        return out;
    }

    private static Map<Long, Club> clubsById(SaveGame game) {
        Map<Long, Club> out = new HashMap<>();
        for (Club c : uniqueClubs(game)) {
            out.put(c.getId(), c);
        }
        return out;
    }

    private static List<Club> uniqueClubs(SaveGame game) {
        List<Club> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        for (Club c : game.getAllClubs()) {
            if (c != null && (c.getId() == null || seen.add(c.getId()))) {
                out.add(c);
            }
        }
        return out;
    }
}
