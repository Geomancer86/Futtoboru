package com.rndmodgames.futtoboru.engine.report;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.data.TeamShape;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEvent;
import com.rndmodgames.futtoboru.match.ecs.events.MatchEventLog;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * F-06: per-player match ratings, 1.0 to 10.0 in tenths, and the man of the match. Index {@code i} is home slot
 * {@code i} for 0..10 and away slot {@code i - 11} for 11..21; an empty slot is unrated (0).
 *
 * <p>The model is a handful of weights ({@link #BASE} and the constants below, all tunable) added to a base of 6.0:
 * from the ECS event log (goals, shots, saves, fairly won charges, fouls given away, offsides, injuries, lace cuts,
 * sendings-off) and, per position line, goals conceded and clean sheets. A match the instant engine played has no
 * events: {@link #fallback} rates from the result, the goals conceded and the scorers, with a small steady spread
 * so one line is not all one number.
 *
 * <p>Stored on {@link Match#getRatings()} as {@code "22 tenths separated by commas;motm index"}.
 */
public final class MatchRatings {

    static final int N = TeamShape.SLOTS * 2;
    static final double BASE = 6.0;
    static final double WIN = 0.4, LOSS = -0.3;
    static final double GOAL = 1.2, GOAL_FORWARD = 1.2, OWN_GOAL = -1.0;
    static final double SHOT = 0.1, SHOT_FORWARD = 0.2, SAVE_KEEPER = 0.35, SHOT_SAVED = 0.1;
    static final double CONCEDED_KEEPER = -0.5, CONCEDED_BACK = -0.3, CONCEDED_HALF = -0.1;
    static final double CLEAN_KEEPER = 1.0, CLEAN_BACK = 0.6, CLEAN_HALF = 0.3;
    static final double CHARGE_WON = 0.15, FOUL_GIVEN = -0.35, OFFSIDE = -0.25, HURT = -0.2, LACE = -0.1,
            SENT_OFF = -2.0, FOULED = 0.1;
    static final double JITTER = 0.3;

    private final int[] tenths;
    private final int motm;

    private MatchRatings(int[] tenths, int motm) {
        this.tenths = tenths;
        this.motm = motm;
    }

    /** @return the rating of index {@code i} in tenths (0 = unrated) */
    public int tenths(int i) {
        return tenths[i];
    }

    /** @return the rating of home ({@code home}) or away slot {@code slot}, 0.0 when unrated */
    public double rating(boolean home, int slot) {
        return tenths[(home ? 0 : TeamShape.SLOTS) + slot] / 10.0;
    }

    /** @return the man of the match's index (see the class comment), -1 when nobody is rated */
    public int motm() {
        return motm;
    }

    public boolean isMotm(boolean home, int slot) {
        return motm == (home ? 0 : TeamShape.SLOTS) + slot;
    }

    // ------------------------------------------------------------------------------------------------- model

    /**
     * @param log events of the match
     * @param home position per home slot, null for an empty slot; {@code away} likewise
     */
    public static MatchRatings fromEvents(MatchEventLog log, Position[] home, Position[] away, int homeGoals,
            int awayGoals) {
        Position[] pos = join(home, away);
        double[] score = new double[N];
        for (int i = 0; i < N; i++) {
            score[i] = BASE;
        }
        for (MatchEvent e : log.events()) {
            int a = idx(e.actor());
            int o = idx(e.other());
            switch (e.type()) {
                case GOAL:
                    if (a >= 0) {
                        score[a] += e.ownGoal() ? OWN_GOAL : (line(pos, a) == Position.Line.FORWARD ? GOAL_FORWARD : GOAL);
                    }
                    break;
                case SHOT:
                    if (a >= 0) {
                        score[a] += line(pos, a) == Position.Line.FORWARD ? SHOT_FORWARD : SHOT;
                    }
                    break;
                case SAVE:
                    if (a >= 0) {
                        score[a] += SAVE_KEEPER;
                    }
                    if (o >= 0) {
                        score[o] += SHOT_SAVED;
                    }
                    break;
                case FOUL:
                    if (e.given()) {
                        if (a >= 0) {
                            score[a] += FOUL_GIVEN;
                        }
                        if (o >= 0) {
                            score[o] += FOULED;
                        }
                    } else if (a >= 0) {
                        score[a] += CHARGE_WON;
                    }
                    break;
                case OFFSIDE_APPEAL:
                    if (e.given() && a >= 0) {
                        score[a] += OFFSIDE;
                    }
                    break;
                case INJURY:
                    if (e.severity() >= MatchEvent.PASSENGER && a >= 0) {
                        score[a] += HURT;
                    }
                    break;
                case LACE_CUT:
                    if (a >= 0) {
                        score[a] += LACE;
                    }
                    break;
                case SENDING_OFF:
                    if (a >= 0) {
                        score[a] += SENT_OFF;
                    }
                    break;
                default:
                    break;
            }
        }
        team(score, pos, 0, homeGoals, awayGoals);
        team(score, pos, TeamShape.SLOTS, awayGoals, homeGoals);
        return finish(score, pos, homeGoals, awayGoals);
    }

    /**
     * Instant-engine fallback: from the result, goals conceded and the scorers.
     *
     * @param homeScorers home slot of each home goal (-1 unknown), {@code awayScorers} likewise
     * @param seed        any number steady for the match (its id): the same match always rates the same
     */
    public static MatchRatings fallback(Position[] home, Position[] away, int homeGoals, int awayGoals,
            int[] homeScorers, int[] awayScorers, long seed) {
        Position[] pos = join(home, away);
        double[] score = new double[N];
        for (int i = 0; i < N; i++) {
            long h = (seed * 31 + i) * 0x9E3779B97F4A7C15L;
            h ^= h >>> 29;
            score[i] = BASE + ((h & 0xFFFF) / 65535.0 * 2 - 1) * JITTER;
        }
        for (int s : homeScorers) {
            if (s >= 0 && s < TeamShape.SLOTS) {
                score[s] += GOAL;
            }
        }
        for (int s : awayScorers) {
            if (s >= 0 && s < TeamShape.SLOTS) {
                score[TeamShape.SLOTS + s] += GOAL;
            }
        }
        team(score, pos, 0, homeGoals, awayGoals);
        team(score, pos, TeamShape.SLOTS, awayGoals, homeGoals);
        return finish(score, pos, homeGoals, awayGoals);
    }

    /** Result and defence: the side's win or loss for all, goals conceded and clean sheets by line. */
    private static void team(double[] score, Position[] pos, int from, int goalsFor, int goalsAgainst) {
        for (int i = from; i < from + TeamShape.SLOTS; i++) {
            if (pos[i] == null) {
                continue;
            }
            score[i] += goalsFor > goalsAgainst ? WIN : goalsFor < goalsAgainst ? LOSS : 0;
            boolean clean = goalsAgainst == 0;
            switch (pos[i].getLine()) {
                case GOAL:
                    score[i] += clean ? CLEAN_KEEPER : CONCEDED_KEEPER * goalsAgainst;
                    break;
                case BACK:
                    score[i] += clean ? CLEAN_BACK : CONCEDED_BACK * goalsAgainst;
                    break;
                case HALF:
                    score[i] += clean ? CLEAN_HALF : CONCEDED_HALF * goalsAgainst;
                    break;
                default:
                    break;
            }
        }
    }

    private static MatchRatings finish(double[] score, Position[] pos, int homeGoals, int awayGoals) {
        int[] tenths = new int[N];
        int best = -1;
        for (int i = 0; i < N; i++) {
            if (pos[i] == null) {
                continue;
            }
            tenths[i] = (int) Math.round(Math.max(1.0, Math.min(10.0, score[i])) * 10);
            if (best < 0 || better(tenths, i, best, homeGoals, awayGoals)) {
                best = i;
            }
        }
        return new MatchRatings(tenths, best);
    }

    /** Higher rating wins; a tie goes to the side that did not lose, then to the lower index. */
    private static boolean better(int[] tenths, int i, int best, int homeGoals, int awayGoals) {
        if (tenths[i] != tenths[best]) {
            return tenths[i] > tenths[best];
        }
        return lost(i, homeGoals, awayGoals) < lost(best, homeGoals, awayGoals);
    }

    private static int lost(int i, int homeGoals, int awayGoals) {
        boolean home = i < TeamShape.SLOTS;
        return (home ? homeGoals < awayGoals : awayGoals < homeGoals) ? 1 : 0;
    }

    private static Position.Line line(Position[] pos, int i) {
        return pos[i] == null ? null : pos[i].getLine();
    }

    private static int idx(int ref) {
        int slot = MatchEvent.refSlot(ref);
        if (slot < 0 || slot >= TeamShape.SLOTS) {
            return -1;
        }
        return MatchEvent.refTeam(ref).ordinal() * TeamShape.SLOTS + slot;
    }

    private static Position[] join(Position[] home, Position[] away) {
        Position[] all = new Position[N];
        System.arraycopy(home, 0, all, 0, TeamShape.SLOTS);
        System.arraycopy(away, 0, all, TeamShape.SLOTS, TeamShape.SLOTS);
        return all;
    }

    // ----------------------------------------------------------------------------------------- the match

    /**
     * Rates a played match from its stored events (or, with none, the fallback) and stores the result on it.
     * Does nothing without both team sheets.
     */
    public static void apply(Match match, Club homeClub, Club awayClub) {
        if (match == null || match.getHomeSheet() == null || match.getAwaySheet() == null) {
            return;
        }
        Position[] home = positions(match.getHomeSheet());
        Position[] away = positions(match.getAwaySheet());
        int hg = match.getHomeGoals() != null ? match.getHomeGoals() : 0;
        int ag = match.getAwayGoals() != null ? match.getAwayGoals() : 0;
        MatchEventLog log = MatchEvents.of(match);
        MatchRatings r;
        if (log != null) {
            r = fromEvents(log, home, away, hg, ag);
        } else {
            long seed = match.getId() != null ? match.getId() : 0L;
            r = fallback(home, away, hg, ag, scorerSlots(match.getHomeSheet(), homeClub, match.getHomeScorerIds()),
                    scorerSlots(match.getAwaySheet(), awayClub, match.getAwayScorerIds()), seed);
        }
        match.setRatings(r.encode());
        Log.debug(Log.ENGINE_MATCH, "MatchRatings: man of the match index " + r.motm());
    }

    private static Position[] positions(TeamSheet sheet) {
        Position[] p = new Position[TeamShape.SLOTS];
        for (int i = 0; i < p.length; i++) {
            p[i] = sheet.getPlayerId(i) != null ? sheet.position(i) : null;
        }
        return p;
    }

    /** The sheet slot of each scorer (a person id), -1 when he is not on the sheet. */
    private static int[] scorerSlots(TeamSheet sheet, Club club, List<Long> personIds) {
        int[] out = new int[personIds == null ? 0 : personIds.size()];
        for (int k = 0; k < out.length; k++) {
            out[k] = -1;
            for (int s = 0; s < TeamShape.SLOTS && club != null && club.getPlayers() != null; s++) {
                Long id = sheet.getPlayerId(s);
                for (Player p : club.getPlayers()) {
                    if (p != null && id != null && id.equals(p.getId()) && p.getPerson() != null
                            && personIds.get(k) != null && personIds.get(k).equals(p.getPerson().getId())) {
                        out[k] = s;
                    }
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------------------------------- the saved form

    /** @return {@code "t0,t1,...,t21;motm"} */
    public String encode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < N; i++) {
            sb.append(i == 0 ? "" : ",").append(tenths[i]);
        }
        return sb.append(';').append(motm).toString();
    }

    /** @return the ratings stored on the match, null when it has none or they are unreadable */
    public static MatchRatings of(Match match) {
        return match == null ? null : decode(match.getRatings());
    }

    public static MatchRatings decode(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            String[] parts = text.split(";");
            String[] t = parts[0].split(",");
            if (t.length != N) {
                return null;
            }
            int[] tenths = new int[N];
            for (int i = 0; i < N; i++) {
                tenths[i] = Math.max(0, Math.min(100, Integer.parseInt(t[i].trim())));
            }
            int motm = parts.length > 1 ? Integer.parseInt(parts[1].trim()) : -1;
            return new MatchRatings(tenths, motm >= 0 && motm < N ? motm : -1);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ----------------------------------------------------------------------------------------- by player

    /** @return the rating of the player in this match (0.0 when he did not play or it has none) */
    public static double ratingOf(Match match, boolean home, Long playerId) {
        MatchRatings r = of(match);
        TeamSheet sheet = home ? match.getHomeSheet() : match.getAwaySheet();
        if (r == null || sheet == null || playerId == null) {
            return 0;
        }
        int slot = sheet.slotOf(playerId);
        return slot < 0 ? 0 : r.rating(home, slot);
    }

    /** @return his average rating over the club's matches played in the football season of {@code today}, 0 when none */
    public static double seasonAverage(Club club, Long playerId, LocalDate today) {
        if (club == null || playerId == null || club.getPlayedMatches() == null || today == null) {
            return 0;
        }
        LocalDate from = SeasonWindow.startOf(today, java.time.Month.AUGUST); // ARG-PLAY-2
        double sum = 0;
        int n = 0;
        for (Match m : club.getPlayedMatches()) {
            if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().toLocalDate().isBefore(from)) {
                continue;
            }
            boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
            double r = ratingOf(m, home, playerId);
            if (r > 0) {
                sum += r;
                n++;
            }
        }
        return n == 0 ? 0 : sum / n;
    }
}
