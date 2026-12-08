package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;

/**
 * GP-12 (CONT-02/18 history rows): the Europe tab's data. Past finals of every European club competition in the
 * continental pack (winner, runner-up, score) up to the game's day, and a club's own European record: its played
 * continental matches and the trophies and finals the history rows give it by name. Pure; nothing is drawn.
 */
public final class EuropeHistory {

    private EuropeHistory() {
    }

    /** One past final. */
    public record Row(String season, String competition, String winner, String runnerUp, String score, boolean extraTime) {
    }

    /** A club's European record. */
    public record Record(int played, int won, int drawn, int lost, int goalsFor, int goalsAgainst,
            List<Row> titles, int finals) {
    }

    /** @return the finals played on or before {@code today}, newest season first, then by competition name */
    public static List<Row> rows(ContinentalCompetitions data, LocalDate today) {
        List<Row> out = new ArrayList<>();
        if (data == null) {
            return out;
        }
        for (ContinentalCompetitions.Competition c : data.all()) {
            if (!c.continents().contains("europe")) {
                continue;
            }
            for (ContinentalCompetitions.Edition e : c.editions()) {
                ContinentalCompetitions.Final f = e.fin();
                if (f != null && (today == null || !f.date().isAfter(today))) {
                    out.add(new Row(e.season(), c.at(e.season()).name(), f.winner(), f.runnerUp(), f.score(),
                            f.extraTime()));
                }
            }
        }
        out.sort(Comparator.comparing(Row::season).reversed().thenComparing(Row::competition));
        return out;
    }

    /** @return true when a printed name is the club's name (either of its two names, case ignored) */
    public static boolean isClub(Club club, String printed) {
        if (club == null || printed == null) {
            return false;
        }
        String n = printed.trim();
        return n.equalsIgnoreCase(club.getName()) || (club.getFullName() != null && n.equalsIgnoreCase(club.getFullName()));
    }

    /** @return the club's continental matches played, with the trophies and finals of the rows by its name */
    public static Record recordOf(Club club, List<Row> rows) {
        int p = 0, w = 0, d = 0, l = 0, gf = 0, ga = 0;
        if (club != null && club.getPlayedMatches() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || !m.isContinental() || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getHomeGoals() == null
                        || m.getAwayGoals() == null) {
                    continue;
                }
                boolean home = club.getId() != null && club.getId().equals(m.getHomeClubId());
                int mine = home ? m.getHomeGoals() : m.getAwayGoals();
                int theirs = home ? m.getAwayGoals() : m.getHomeGoals();
                p++;
                gf += mine;
                ga += theirs;
                if (mine > theirs) {
                    w++;
                } else if (mine == theirs) {
                    d++;
                } else {
                    l++;
                }
            }
        }
        List<Row> titles = new ArrayList<>();
        int finals = 0;
        for (Row r : rows) {
            if (isClub(club, r.winner())) {
                titles.add(r);
                finals++;
            } else if (isClub(club, r.runnerUp())) {
                finals++;
            }
        }
        return new Record(p, w, d, l, gf, ga, titles, finals);
    }
}
