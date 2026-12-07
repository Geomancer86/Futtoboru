package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.GameData;

/**
 * CONT-11 (CONTINENTAL_CUPS 5, D76 Q5): the ties of a continental edition between two clubs the world does not hold as
 * playable (foreign entrants, in no league of the save) are settled in the background by a seeded result model per
 * leg from the clubs' strength (placeholder, D30): no squad, no team sheet, no instant result. A tie with a club of
 * the world (the player's or an AI British club) keeps the CONT-09 path: the instant result, then
 * {@link ContinentalCups#afterMatch}. Notable foreign results reach the paper's "Abroad" column ({@link #weekLines}).
 */
public final class ContinentalBackground {

    /** Placeholder (D30): Elo-style points a home side is worth (club_strength_1965-66's home advantage). */
    public static final double HOME_ADVANTAGE = 110;

    /** Placeholder (D30): the mean goals of a background match, both sides together. */
    public static final double MEAN_GOALS = 2.8;

    /** Placeholder (D30): a background result is notable from this winning margin on. */
    public static final int NOTABLE_MARGIN = 3;

    /** Most continental lines the paper prints from abroad in one week. */
    public static final int PAPER_LINES = 6;

    private ContinentalBackground() {
    }

    /** True for a club the world holds as playable: one in a league of the save, or the player's club. */
    public static boolean held(SaveGame game, Club club) {
        return club != null && (club == game.getCurrentClub() || Leagues.of(game, club) != null);
    }

    /** True when neither club of {@code m} is held: the tie is settled in the background. */
    public static boolean background(SaveGame game, Match m) {
        if (m == null || m.getHomeClubId() == null || m.getAwayClubId() == null) {
            return false;
        }
        return !held(game, game.getClubById(m.getHomeClubId())) && !held(game, game.getClubById(m.getAwayClubId()));
    }

    // ------------------------------------------------------------------------------------------ the result model

    /**
     * A background match's score from the two strengths: the home side's share of the goals from the Elo expectation
     * (home advantage unless {@code neutral}), each side's goals a Poisson draw around its share of
     * {@link #MEAN_GOALS} (placeholder, D30).
     *
     * @return {home goals, away goals}
     */
    public static int[] score(double home, double away, boolean neutral, RandomSource r) {
        double diff = home + (neutral ? 0 : HOME_ADVANTAGE) - away;
        double share = 1.0 / (1.0 + Math.pow(10, -diff / 400.0));
        return new int[] { poisson(MEAN_GOALS * share, r), poisson(MEAN_GOALS * (1 - share), r) };
    }

    private static int poisson(double mean, RandomSource r) {
        double limit = Math.exp(-mean);
        double p = r.nextDouble();
        int k = 0;
        while (p > limit && k < 9) {
            p *= r.nextDouble();
            k++;
        }
        return k;
    }

    /**
     * A club's strength in competition {@code c}'s edition starting in {@code start}: a staged entrant's own rating, a
     * placeholder entrant's slot rating, else the field's default (1500 without a field).
     */
    public static double rating(ContinentalCompetitions.Competition c, String key, Club club) {
        ContinentalCompetitions.Field f = c != null ? c.field(
                com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys.startYear(key)) : null;
        double fallback = f != null ? f.rating() : 1500;
        if (club == null) {
            return fallback;
        }
        ContinentalCompetitions.Edition row = c != null ? c.edition(key) : null;
        for (ContinentalCompetitions.Entrant en : row != null ? row.entries() : List.<ContinentalCompetitions.Entrant>of()) {
            if (en.rating() != null && (en.club().equalsIgnoreCase(club.getName())
                    || en.club().equals(club.getDataId()))) {
                return en.rating();
            }
        }
        if (f != null && club.getDataId() != null) {
            for (ContinentalCompetitions.Slot s : f.slots()) {
                if (club.getDataId().equals(ContinentalCups.slotId(c.id(), s.country()))) {
                    return s.rating();
                }
            }
        }
        return fallback;
    }

    // ------------------------------------------------------------------------------------------ the day's settling

    /**
     * Settles every background match of the save's playable continental editions due on or before {@code date}: the
     * score from {@link #score} on the match's own stream ({@code cont:ai:<match id>}), then the tie goes on through
     * {@link ContinentalCups#afterMatch} exactly as a played match would (second leg, play-off, coin, next draw).
     *
     * @return the matches settled, in order
     */
    public static List<Match> settle(SaveGame game, LocalDate date, RandomSource random, ContinentalCompetitions data) {
        List<Match> settled = new ArrayList<>();
        if (game == null || date == null || data == null || game.getAllCups() == null) {
            return settled;
        }
        for (Competition comp : new ArrayList<>(game.getAllCups())) {
            ContinentalCompetitions.Competition c = comp != null && comp.isContinental() ? data.get(comp.getDataId()) : null;
            if (!ContinentalCups.playable(c) || comp.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : new ArrayList<>(comp.getEditions())) {
                if (e == null || e.getChampionsId() != null || e.getStartDate() == null
                        || e.getStartDate().toLocalDate().isAfter(date)) {
                    continue;
                }
                Match next;
                while ((next = due(game, e, date)) != null) {
                    play(game, c, e, next, random);
                    settled.add(next);
                    ContinentalCups.afterMatch(game, next, random, data);
                }
            }
        }
        return settled;
    }

    /** The first background match of {@code e} (by id) not played and due by {@code date}, or null. */
    private static Match due(SaveGame game, CompetitionEdition e, LocalDate date) {
        for (Match m : ContinentalCups.matches(game, e)) {
            if (!Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                    && !m.getMatchDateTime().toLocalDate().isAfter(date) && background(game, m)) {
                return m;
            }
        }
        return null;
    }

    /** One background match played: the model's score, the match moved to both clubs' played lists. */
    static void play(SaveGame game, ContinentalCompetitions.Competition c, CompetitionEdition e, Match m,
            RandomSource random) {
        String key = e.getDataId().substring(c.id().length() + 1);
        Club home = game.getClubById(m.getHomeClubId());
        Club away = game.getClubById(m.getAwayClubId());
        int rounds = c.calendar().rounds().size();
        boolean neutral = (m.getRound() != null && m.getRound() >= rounds)
                || (m.getBracketPath() != null && m.getBracketPath().endsWith("R"));
        int[] g = score(rating(c, key, home), rating(c, key, away), neutral,
                random.fork(ContinentalCups.STREAM + "ai:" + m.getId()));
        m.setHomeGoals(g[0]);
        m.setAwayGoals(g[1]);
        m.setIsPlayed(Boolean.TRUE);
        for (Club club : new Club[] { home, away }) {
            if (club == null) {
                continue;
            }
            if (club.getScheduledMatches() != null) {
                club.getScheduledMatches().remove(m);
            }
            if (club.getPlayedMatches() == null) {
                club.setPlayedMatches(new ArrayList<>());
            }
            if (!club.getPlayedMatches().contains(m)) {
                club.getPlayedMatches().add(m);
            }
        }
        Log.info(Log.ENGINE_CUP, "ContinentalBackground", e.getName() + " " + m.getBracketPath() + ": "
                + (home != null ? home.getName() : m.getHomeClubId()) + " " + g[0] + "-" + g[1] + " "
                + (away != null ? away.getName() : m.getAwayClubId()) + " (background, placeholder model)");
    }

    // ------------------------------------------------------------------------------------------ the paper

    /** {@link #weekLines(SaveGame, LocalDate, LocalDate, Function, ContinentalCompetitions)} with the loaded data. */
    public static List<String> weekLines(SaveGame game, LocalDate from, LocalDate to, Function<String, String> text) {
        boolean any = false;
        for (Competition c : game != null && game.getAllCups() != null ? game.getAllCups() : List.<Competition>of()) {
            any |= c != null && c.isContinental();
        }
        if (!any) {
            return new ArrayList<>(); // no continental cup in this save (every pre-1955 career): no database read
        }
        ContinentalCompetitions data = ContinentalCups.testData;
        if (data == null) {
            DatabaseLoader db = DatabaseLoader.getInstance();
            GameData g = db != null ? db.getGameData() : null;
            data = g != null ? g.continental() : null;
        }
        return weekLines(game, from, to, text, data);
    }

    /**
     * The paper's "Abroad" lines for the week [from, to): the notable background results of the continental editions
     * (the semi-finals and the final, a play-off, a win by {@link #NOTABLE_MARGIN} or more), then a foreign winner of
     * an edition whose final fell in the week; at most {@link #PAPER_LINES} result lines. Wording from {@code text}
     * ({@code paper_abroad_cont_*}, {@code cont_round_*}).
     */
    public static List<String> weekLines(SaveGame game, LocalDate from, LocalDate to, Function<String, String> text,
            ContinentalCompetitions data) {
        List<String> lines = new ArrayList<>();
        List<String> champions = new ArrayList<>();
        if (game == null || from == null || to == null || data == null || game.getAllCups() == null) {
            return lines;
        }
        for (Competition comp : game.getAllCups()) {
            ContinentalCompetitions.Competition c = comp != null && comp.isContinental() ? data.get(comp.getDataId()) : null;
            if (!ContinentalCups.playable(c) || comp.getEditions() == null) {
                continue;
            }
            int rounds = c.calendar().rounds().size();
            for (CompetitionEdition e : comp.getEditions()) {
                List<Match> week = new ArrayList<>();
                for (Match m : ContinentalCups.matches(game, e)) {
                    LocalDate d = m.getMatchDateTime() != null ? m.getMatchDateTime().toLocalDate() : null;
                    if (Boolean.TRUE.equals(m.getIsPlayed()) && d != null && !d.isBefore(from) && d.isBefore(to)
                            && background(game, m) && notable(m, rounds)) {
                        week.add(m);
                    }
                }
                week.sort(Comparator.comparing((Match m) -> m.getMatchDateTime()).thenComparing(Match::getId));
                for (Match m : week) {
                    if (lines.size() >= PAPER_LINES) {
                        break;
                    }
                    int r = m.getRound() != null ? m.getRound() : rounds;
                    lines.add(fill(text.apply("paper_abroad_cont_row"), comp.getName(), roundName(c, r, text),
                            name(game, m.getHomeClubId()), m.getHomeGoals(), m.getAwayGoals(),
                            name(game, m.getAwayClubId())));
                }
                Match fin = finalOf(game, e, rounds);
                if (e.getChampionsId() != null && fin != null && background(game, fin)
                        && fin.getMatchDateTime() != null && !fin.getMatchDateTime().toLocalDate().isBefore(from)
                        && fin.getMatchDateTime().toLocalDate().isBefore(to)) {
                    champions.add(fill(text.apply("paper_abroad_cont_champions"), name(game, e.getChampionsId()),
                            comp.getName()));
                }
            }
        }
        lines.addAll(champions);
        return lines;
    }

    /** The semi-finals and the final, a play-off or replay, or a big margin. */
    static boolean notable(Match m, int rounds) {
        int margin = Math.abs((m.getHomeGoals() != null ? m.getHomeGoals() : 0)
                - (m.getAwayGoals() != null ? m.getAwayGoals() : 0));
        return (m.getRound() != null && m.getRound() >= rounds - 1) || margin >= NOTABLE_MARGIN
                || (m.getBracketPath() != null && m.getBracketPath().endsWith("R"));
    }

    private static Match finalOf(SaveGame game, CompetitionEdition e, int rounds) {
        Match last = null;
        for (Match m : ContinentalCups.matches(game, e)) {
            if (m.getRound() != null && m.getRound() == rounds && Boolean.TRUE.equals(m.getIsPlayed())) {
                last = m;
            }
        }
        return last;
    }

    private static String roundName(ContinentalCompetitions.Competition c, int round, Function<String, String> text) {
        String id = ContinentalCups.roundName(c, round);
        String t = text.apply("cont_round_" + id);
        return t == null || t.isEmpty() || t.startsWith("cont_round_") || t.startsWith("!") ? id : t;
    }

    private static String name(SaveGame game, Long id) {
        Club c = game.getClubById(id);
        return c != null ? c.getName() : String.valueOf(id);
    }

    private static String fill(String pattern, Object... args) {
        String out = pattern != null ? pattern : "";
        for (int i = 0; i < args.length; i++) {
            out = out.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return out;
    }
}
