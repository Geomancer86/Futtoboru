package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-07 (D88): the record the game keeps of the internationals it has played ({@link InternationalPlay}): one
 * {@link Entry} per match, kept in the save, with the scorers' names so the paper and the views never look a man up.
 */
public final class NationalRecord {

    /** One played international; {@code date} is {@code yyyy-mm-dd}; scorers' names in goal order. */
    public static final class Entry implements java.io.Serializable {

        private static final long serialVersionUID = 1L;

        private String fixtureId;
        private String date;
        private String competition;
        private String venue;
        private String home;
        private String away;
        private int homeGoals;
        private int awayGoals;
        private List<String> homeScorers = new ArrayList<>();
        private List<String> awayScorers = new ArrayList<>();
        private List<Integer> homeMinutes = new ArrayList<>();
        private List<Integer> awayMinutes = new ArrayList<>();
        private String engine;

        /** For the save codec. */
        public Entry() {
        }

        public Entry(String fixtureId, String date, String competition, String venue, String home, String away,
                int homeGoals, int awayGoals, List<String> homeScorers, List<String> awayScorers,
                List<Integer> homeMinutes, List<Integer> awayMinutes, String engine) {
            this.fixtureId = fixtureId;
            this.date = date;
            this.competition = competition;
            this.venue = venue;
            this.home = home;
            this.away = away;
            this.homeGoals = homeGoals;
            this.awayGoals = awayGoals;
            this.homeScorers = new ArrayList<>(homeScorers);
            this.awayScorers = new ArrayList<>(awayScorers);
            this.homeMinutes = new ArrayList<>(homeMinutes);
            this.awayMinutes = new ArrayList<>(awayMinutes);
            this.engine = engine;
        }

        public String fixtureId() {
            return fixtureId;
        }

        public String date() {
            return date;
        }

        public String competition() {
            return competition;
        }

        public String venue() {
            return venue;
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

        public List<String> homeScorers() {
            return homeScorers;
        }

        public List<String> awayScorers() {
            return awayScorers;
        }

        public List<Integer> homeMinutes() {
            return homeMinutes;
        }

        public List<Integer> awayMinutes() {
            return awayMinutes;
        }

        public String engine() {
            return engine;
        }

        public LocalDate day() {
            return LocalDate.parse(date);
        }

        /** As a tournament's played match, what the views already read. */
        public Tournament.Played toPlayed() {
            Tournament.Fixture f = new Tournament.Fixture(fixtureId, competition, null, null, day(), home, away, null,
                    null, venue);
            String winner = homeGoals > awayGoals ? home : awayGoals > homeGoals ? away : null;
            return new Tournament.Played(f, home, away, homeGoals, awayGoals, homeGoals, awayGoals, false, false, false,
                    winner);
        }
    }

    private NationalRecord() {
    }

    /** @return the matches played, oldest first */
    public static List<Entry> all(SaveGame game) {
        return game == null ? List.of() : game.getNationalRecord();
    }

    /** @return true when the fixture has a result */
    public static boolean has(SaveGame game, String fixtureId) {
        for (Entry e : all(game)) {
            if (e.fixtureId().equals(fixtureId)) {
                return true;
            }
        }
        return false;
    }

    /** @return the matches played in [from, to) */
    public static List<Entry> between(SaveGame game, LocalDate from, LocalDate to) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : all(game)) {
            LocalDate d = e.day();
            if (!d.isBefore(from) && d.isBefore(to)) {
                out.add(e);
            }
        }
        return out;
    }
}
