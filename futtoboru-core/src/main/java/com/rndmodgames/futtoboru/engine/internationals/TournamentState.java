package com.rndmodgames.futtoboru.engine.internationals;

import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-08 (D88): one edition of an international tournament as the career plays it, kept in the save
 * ({@code game.tournaments}, saveVersion 15). It holds the matches played so far, one {@link Match} per fixture of the
 * data ({@code tournament_*.json}); the tables and the knock-out bracket are rebuilt from them and the fixtures
 * ({@link Tournament#fromState}), so the save never holds a derived number that could disagree with its matches.
 * {@link TournamentPlay} adds the matches day by day. An edition already under way when a save older than version 15
 * was loaded is {@link #isSeededModel() seeded}: it keeps the H-14a seeded model to its end and nothing is added.
 */
public final class TournamentState {

    /** One played fixture: country ids, goals after 90 minutes and after extra time, how it was decided. */
    public static final class Match {

        private String fixtureId;
        private String home;
        private String away;
        private int homeGoals;
        private int awayGoals;
        private int homeEt;
        private int awayEt;
        private boolean extraTime;
        private boolean replay;
        private boolean lots;
        private String winner;
        /** the engine that played it ({@code instant}, or {@code strength} for a side with no squad in the game) */
        private String engine;

        /** For the save codec. */
        public Match() {
        }

        public Match(String fixtureId, String home, String away, int homeGoals, int awayGoals, int homeEt, int awayEt,
                boolean extraTime, boolean replay, boolean lots, String winner, String engine) {
            this.fixtureId = fixtureId;
            this.home = home;
            this.away = away;
            this.homeGoals = homeGoals;
            this.awayGoals = awayGoals;
            this.homeEt = homeEt;
            this.awayEt = awayEt;
            this.extraTime = extraTime;
            this.replay = replay;
            this.lots = lots;
            this.winner = winner;
            this.engine = engine;
        }

        public String fixtureId() {
            return fixtureId;
        }

        public String home() {
            return home;
        }

        public String away() {
            return away;
        }

        public int homeGoals() {
            return homeGoals;
        }

        public int awayGoals() {
            return awayGoals;
        }

        public String winner() {
            return winner;
        }

        /** Goals at the end of extra time (the 90 minutes' goals plus extra time's; equal to them without extra time). */
        public int homeEt() {
            return homeEt;
        }

        public int awayEt() {
            return awayEt;
        }

        public boolean extraTime() {
            return extraTime;
        }

        public boolean replay() {
            return replay;
        }

        public boolean lots() {
            return lots;
        }

        public String engine() {
            return engine;
        }

        /** As the tournament's played match on its fixture. */
        public Tournament.Played toPlayed(Tournament.Fixture f) {
            return new Tournament.Played(f, home, away, homeGoals, awayGoals, homeEt, awayEt, extraTime, replay, lots,
                    winner);
        }

        /** A stable text of the result, for tests and logs. */
        @Override
        public String toString() {
            return fixtureId + " " + home + " " + homeEt + "-" + awayEt + " " + away + (extraTime ? " aet" : "")
                    + (replay ? " replay" : "") + (lots ? " lots" : "") + " -> " + winner + " [" + engine + "]";
        }
    }

    private String competition;
    private boolean seededModel;
    private List<Match> played = new ArrayList<>();
    /** NAT-11b: the finals field of a generated edition, drawn once its qualifying ended (null until then; optional). */
    private List<String> field;
    /** NAT66C-01: places of a sourced finals the career's qualifying gave away: the data's side, then who took it (optional). */
    private List<String> places;

    /** For the save codec. */
    public TournamentState() {
    }

    public TournamentState(String competition, boolean seededModel) {
        this.competition = competition;
        this.seededModel = seededModel;
    }

    public String getCompetition() {
        return competition;
    }

    /** True for an edition an older save had under way: it ends on the H-14a seeded model. */
    public boolean isSeededModel() {
        return seededModel;
    }

    /** The matches played, in play order (live list). */
    public List<Match> getPlayed() {
        if (played == null) {
            played = new ArrayList<>();
        }
        return played;
    }

    /** The drawn finals field of a generated edition, null before the draw (or for an edition not drawn from qualifying). */
    public List<String> getField() {
        return field;
    }

    public void setField(List<String> field) {
        this.field = field == null ? null : new ArrayList<>(field);
    }

    /** NAT66C-01: pairs (the data's side, the side that took its place), flat; empty when the finals stand as sourced (live). */
    public List<String> getPlaces() {
        if (places == null) {
            places = new ArrayList<>();
        }
        return places;
    }

    /** The match of a fixture, null while it is not played. */
    public Match match(String fixtureId) {
        for (Match m : getPlayed()) {
            if (m.fixtureId().equals(fixtureId)) {
                return m;
            }
        }
        return null;
    }

    /** The edition's state in the save, null when the career has none. */
    public static TournamentState find(SaveGame game, String competition) {
        if (game == null || competition == null) {
            return null;
        }
        for (TournamentState s : game.getTournaments()) {
            if (competition.equals(s.getCompetition())) {
                return s;
            }
        }
        return null;
    }

    /**
     * Q-8, the v14 -> v15 load step: in a save from before saved tournaments, each edition under way on the save's day
     * (opened and not yet over) keeps the seeded model to its end. Editions to come get their state on their first day;
     * those already over stay history. A current save is never passed here.
     *
     * @return how many editions were marked
     */
    public static int legacy(SaveGame game, com.rndmodgames.futtoboru.system.data.GameData data) {
        if (game == null || data == null || game.getGameDate() == null) {
            return 0;
        }
        java.time.LocalDate day = game.getGameDate().toLocalDate();
        long seed = game.getSeed() == null ? 0L : game.getSeed();
        int marked = 0;
        for (String id : Tournament.competitions(data)) {
            Tournament.Result r = Tournament.fromState(data, id, null, seed);
            if (r != null && find(game, id) == null && !day.isBefore(r.opens()) && !day.isAfter(r.closes())) {
                ensure(game, id, true);
                marked++;
            }
        }
        return marked;
    }

    /** The edition's state, made (live) when the career has none yet. */
    public static TournamentState ensure(SaveGame game, String competition, boolean seededModel) {
        TournamentState s = find(game, competition);
        if (s == null) {
            s = new TournamentState(competition, seededModel);
            game.getTournaments().add(s);
        }
        return s;
    }
}
