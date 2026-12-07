package com.rndmodgames.futtoboru.engine.cup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.cup.TieRules.Step;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * POL-11: the state of one cup tie on a date, in one place: the legs played, the aggregate and how the tie was decided.
 * The match preview, the result and the cup page all read this and recompute nothing. It is built from the tie's
 * matches and its dated {@link TieRules} (so a rule never shows before its date) through the one {@link TieResolver},
 * which draws lots and coins from the same seeded stream the engine drew them from, so the method shown is the one
 * that was used. Side A is the home side of the tie's first match.
 */
public final class TieState {

    /** Where the tie stands. */
    public enum Phase {
        /** Nothing of the tie has been played. */
        NOT_STARTED,
        /** A two-legged tie with its first leg played. */
        FIRST_LEG_PLAYED,
        /** Played but not settled (extra time, a replay or a play-off is still to come). */
        OPEN,
        /** Settled (see {@link #how()} and {@link #winnerId()}). */
        DECIDED
    }

    /** What a tie is built from: its rules, its season and its matches (the first match first). */
    record Setting(TieRules rules, int season, List<Match> chain) {
    }

    /** One played match of the tie. */
    public record Leg(Long matchId, Long homeId, Long awayId, int homeGoals, int awayGoals, boolean extraTime) {
    }

    private final Phase phase;
    private final boolean twoLegged;
    private final Long sideA;
    private final Long sideB;
    private final List<Leg> played;
    private final int aggregateA;
    private final int aggregateB;
    private final int awayGoalsA;
    private final int awayGoalsB;
    private final boolean awayGoalsRule;
    private final String how;
    private final boolean shared;
    private final Long winnerId;
    private final boolean legacy;
    /** ER66-09: a tie settled by a shoot-out: the winner's and the loser's kicks scored (null otherwise). */
    private Integer shootoutWinner;
    private Integer shootoutLoser;

    private TieState(Phase phase, boolean twoLegged, Long sideA, Long sideB, List<Leg> played, int[] totals,
            boolean awayGoalsRule, String how, boolean shared, Long winnerId, boolean legacy) {
        this.phase = phase;
        this.twoLegged = twoLegged;
        this.sideA = sideA;
        this.sideB = sideB;
        this.played = Collections.unmodifiableList(played);
        this.aggregateA = totals[0];
        this.aggregateB = totals[1];
        this.awayGoalsA = totals[2];
        this.awayGoalsB = totals[3];
        this.awayGoalsRule = awayGoalsRule;
        this.how = how;
        this.shared = shared;
        this.winnerId = winnerId;
        this.legacy = legacy;
    }

    // ------------------------------------------------------------------------------------------------ build

    /**
     * The state of the tie {@code match} belongs to, or null when it is not a cup tie. {@code editionMatches} are the
     * matches of the match's edition (null: found in the clubs' lists); {@code random} is the game's root stream.
     */
    public static TieState of(SaveGame game, Match match, List<Match> editionMatches, RandomSource random) {
        if (game == null || match == null || match.getCompetitionEditionId() == null || match.getRound() == null
                || match.getMatchType() == null || match.getMatchType() != Match.CUP_MATCH) {
            return null;
        }
        Setting s;
        if (ContinentalCups.isContinentalTie(game, match)) {
            s = ContinentalCups.tieSetting(game, match);
        } else {
            s = nationalSetting(game, match, editionMatches);
        }
        return s == null ? null : of(s.rules(), s.chain(), s.season(), random);
    }

    private static Setting nationalSetting(SaveGame game, Match match, List<Match> edition) {
        Competition cup = null;
        CompetitionEdition ed = null;
        for (Competition c : game.getAllCups() != null ? game.getAllCups() : List.<Competition>of()) {
            for (CompetitionEdition e : c != null && c.getEditions() != null ? c.getEditions()
                    : List.<CompetitionEdition>of()) {
                if (e != null && match.getCompetitionEditionId().equals(e.getId())) {
                    cup = c;
                    ed = e;
                }
            }
        }
        if (cup == null) {
            return null;
        }
        List<Match> all = edition != null ? edition : editionMatches(game, match.getCompetitionEditionId());
        java.util.Map<Long, Match> byId = new java.util.HashMap<>();
        int lastRound = 0;
        for (Match m : all) {
            if (m.getId() != null) {
                byId.put(m.getId(), m);
            }
            if (m.getRound() != null) {
                lastRound = Math.max(lastRound, m.getRound());
            }
        }
        java.util.LinkedList<Match> chain = new java.util.LinkedList<>();
        Match m = match;
        while (m != null) {
            chain.addFirst(m);
            if (!CupBracketManager.isFollowUp(m) || m.getParentMatch1Id() == null) {
                break;
            }
            m = byId.get(m.getParentMatch1Id());
        }
        java.time.LocalDateTime when = match.getMatchDateTime() != null ? match.getMatchDateTime() : game.getGameDate();
        java.time.LocalDate day = when != null ? when.toLocalDate() : null;
        TieRules rules = TieRules.at(game, day, cup.getDataId(),
                CupStructure.token(match.getRound(), lastRound, ed.getQualifyingRounds()));
        Match root = chain.get(0);
        java.time.LocalDateTime rootWhen = root.getMatchDateTime() != null ? root.getMatchDateTime()
                : game.getGameDate();
        int season = rootWhen != null ? SeasonCalendar.defaultStartYearOf(rootWhen.toLocalDate()) : 0;
        return new Setting(rules, season, new ArrayList<>(chain));
    }

    /** Every match of the edition in the clubs' lists (scheduled and played), once each, by id. */
    public static List<Match> editionMatches(SaveGame game, Long editionId) {
        java.util.Map<Long, Match> byId = new java.util.TreeMap<>();
        for (Club club : game.getAllClubs() != null ? game.getAllClubs() : List.<Club>of()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : java.util.Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
                for (Match m : list != null ? list : List.<Match>of()) {
                    if (m != null && m.getId() != null && editionId.equals(m.getCompetitionEditionId())) {
                        byId.putIfAbsent(m.getId(), m);
                    }
                }
            }
        }
        return new ArrayList<>(byId.values());
    }

    /**
     * The state from the tie's matches (first match first; an unplayed match ends the list) under {@code rules}; pure,
     * so tests build it without a game. {@code random} null: the lots favour side A's home side.
     */
    public static TieState of(TieRules rules, List<Match> chain, int seasonYear, RandomSource random) {
        List<Match> playedMatches = new ArrayList<>();
        for (Match m : chain) {
            if (!Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeGoals() == null || m.getAwayGoals() == null) {
                break;
            }
            playedMatches.add(m);
        }
        Match first = chain.get(0);
        Long a = first.getHomeClubId();
        Long b = first.getAwayClubId();
        boolean two = rules.legs() == 2;
        boolean awayRule = two && seasonYear >= rules.awayGoalsFrom()
                && rules.steps().stream().anyMatch(r -> r.step == Step.AWAY_GOALS);
        List<Leg> legs = new ArrayList<>();
        int[] t = new int[4];
        int counted = 0;
        for (Match m : playedMatches) {
            legs.add(new Leg(m.getId(), m.getHomeClubId(), m.getAwayClubId(), m.getHomeGoals(), m.getAwayGoals(),
                    Boolean.TRUE.equals(m.getExtraTime())));
            if (two && counted++ < 2) { // the aggregate is the two legs (a play-off is a match of its own)
                boolean aHome = a != null && a.equals(m.getHomeClubId());
                t[0] += aHome ? m.getHomeGoals() : m.getAwayGoals();
                t[1] += aHome ? m.getAwayGoals() : m.getHomeGoals();
                t[aHome ? 3 : 2] += m.getAwayGoals(); // the away side's goals: side B's when A is at home
            }
        }
        if (playedMatches.isEmpty()) {
            return new TieState(Phase.NOT_STARTED, two, a, b, legs, t, awayRule, null, false, null, rules.legacy());
        }
        if (!two) {
            Match tail = playedMatches.get(playedMatches.size() - 1);
            boolean aHome = a != null && a.equals(tail.getHomeClubId());
            t[0] = aHome ? tail.getHomeGoals() : tail.getAwayGoals();
            t[1] = aHome ? tail.getAwayGoals() : tail.getHomeGoals();
        }
        TieResolver.Decision d;
        try {
            d = TieResolver.resolve(rules, ContinentalCups.played(playedMatches), null, seasonYear, random);
        } catch (IllegalStateException | IllegalArgumentException e) {
            d = null; // a tie the data cannot read: shown as played, not as decided
        }
        boolean done = d != null && (d.kind == TieResolver.Kind.DECIDED || d.kind == TieResolver.Kind.SHARED);
        if (done) {
            boolean shared = d.kind == TieResolver.Kind.SHARED;
            Long winner = shared ? null : d.aWins ? a : b;
            TieState decided = new TieState(Phase.DECIDED, two, a, b, legs, t, awayRule, shared ? "SHARED" : d.how,
                    shared, winner, rules.legacy());
            Match tail = playedMatches.get(playedMatches.size() - 1);
            if ("PENALTIES".equals(d.how) && tail.getShootoutHome() != null && tail.getShootoutAway() != null) {
                int hi = Math.max(tail.getShootoutHome(), tail.getShootoutAway());
                int lo = Math.min(tail.getShootoutHome(), tail.getShootoutAway());
                decided.shootoutWinner = hi;
                decided.shootoutLoser = lo;
            }
            return decided;
        }
        Phase phase = two && playedMatches.size() < 2 ? Phase.FIRST_LEG_PLAYED : Phase.OPEN;
        return new TieState(phase, two, a, b, legs, t, awayRule, null, false, null, rules.legacy());
    }

    // ------------------------------------------------------------------------------------------------ read

    public Phase phase() {
        return phase;
    }

    /** ER66-09: the winner's kicks scored in the shoot-out that settled the tie (null: none). */
    public Integer shootoutWinner() {
        return shootoutWinner;
    }

    /** ER66-09: the loser's kicks scored in the shoot-out (null: none). */
    public Integer shootoutLoser() {
        return shootoutLoser;
    }

    /** True when the tie is two legs on aggregate (in the rules of its date). */
    public boolean twoLegged() {
        return twoLegged;
    }

    /** The home side of the tie's first match. */
    public Long sideA() {
        return sideA;
    }

    public Long sideB() {
        return sideB;
    }

    /** The matches played so far, in order. */
    public List<Leg> legsPlayed() {
        return played;
    }

    /** Side A's goals over the two legs (the one match of a single-leg tie). */
    public int aggregateA() {
        return aggregateA;
    }

    public int aggregateB() {
        return aggregateB;
    }

    /** Away goals scored over the two legs: by side A / by side B. */
    public int awayGoalsA() {
        return awayGoalsA;
    }

    public int awayGoalsB() {
        return awayGoalsB;
    }

    /** True when away goals count in this tie's season (a two-legged tie whose rules name them, dated). */
    public boolean awayGoalsApply() {
        return awayGoalsRule;
    }

    /**
     * What settled it, once decided: {@code SCORE}, {@code AGGREGATE}, {@code AWAY_GOALS}, {@code EXTRA_TIME},
     * {@code REPLAY} (a replay or a play-off), {@code COIN_TOSS}, {@code LOTS}, {@code PENALTIES},
     * {@code UPPER_STAYS} or {@code SHARED}; null while open.
     */
    public String how() {
        return how;
    }

    /** True when the tie was settled with the aggregate level after the legs (so by a tiebreak). */
    public boolean levelOnAggregate() {
        return twoLegged && phase == Phase.DECIDED && !"AGGREGATE".equals(how);
    }

    /** The club that went through (null while open, or when the honour is shared). */
    public Long winnerId() {
        return winnerId;
    }

    public boolean decided() {
        return phase == Phase.DECIDED;
    }

    public boolean shared() {
        return shared;
    }

    /** True for a save on the legacy tie rules. */
    public boolean legacy() {
        return legacy;
    }
}
