package com.rndmodgames.futtoboru.engine.internationals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.CapRecord;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * NAT-23 (D88): one national side's history in the career: the internationals it played ({@link NationalRecord}, never
 * the real pre-start results, D17), its caps leaders and scorers (the {@link CapRecord}s {@link Caps} keeps) and its
 * honours (tournaments the career played to the end, from their saved state). Pure: no UI, no draw.
 */
public final class NationalHistory {

    /** One man of the caps table. */
    public record Man(String name, int caps, int goals) {
    }

    /** One honour: the edition's name, its end year and whether the side won it or was the runner-up. */
    public record Honour(String competition, int year, boolean won) {
    }

    /** The page: matches (newest first), the tally, the leaders, the honours. */
    public record Page(String country, List<NationalRecord.Entry> results, int won, int drawn, int lost, int goalsFor,
            int goalsAgainst, List<Man> capsLeaders, List<Man> scorers, List<Honour> honours) {
        public int played() {
            return won + drawn + lost;
        }

        /** The band 1..5 of the side's record (points share of those on offer; 0 when nothing is played). */
        public int formBand() {
            if (played() == 0) {
                return 0;
            }
            double share = (2.0 * won + drawn) / (2.0 * played());
            return share >= 0.75 ? 5 : share >= 0.6 ? 4 : share >= 0.4 ? 3 : share >= 0.25 ? 2 : 1;
        }
    }

    /** How many men each table shows. */
    static final int TABLE_SIZE = 5;

    private NationalHistory() {
    }

    /** @return the page of {@code country} in the career */
    public static Page of(SaveGame game, String country) {
        List<Tournament.Result> editions = new ArrayList<>();
        for (Tournament.Result r : Tournament.all(game)) {
            TournamentState s = TournamentState.find(game, r.competition());
            if (s != null && !s.isSeededModel()) {
                editions.add(r);
            }
        }
        return of(country, NationalRecord.all(game), men(game), editions);
    }

    /** every man of the game's list and of the clubs' books, once */
    private static List<Player> men(SaveGame game) {
        java.util.Set<Player> out = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        if (game == null) {
            return List.of();
        }
        if (game.getAllPlayers() != null) {
            out.addAll(game.getAllPlayers());
        }
        for (com.rndmodgames.futtoboru.data.Club club : com.rndmodgames.futtoboru.engine.contracts.ContractManager
                .uniqueClubs(game)) {
            if (club != null && club.getPlayers() != null) {
                out.addAll(club.getPlayers());
            }
        }
        return new ArrayList<>(out);
    }

    /** @return the page from its parts (tested directly); {@code editions} are those the career played */
    public static Page of(String country, List<NationalRecord.Entry> record, List<Player> players,
            List<Tournament.Result> editions) {
        List<NationalRecord.Entry> results = new ArrayList<>();
        int w = 0;
        int d = 0;
        int l = 0;
        int gf = 0;
        int ga = 0;
        for (NationalRecord.Entry e : record) {
            boolean home = country.equals(e.home());
            if (!home && !country.equals(e.away())) {
                continue;
            }
            results.add(0, e);
            int f = home ? e.homeGoals() : e.awayGoals();
            int a = home ? e.awayGoals() : e.homeGoals();
            gf += f;
            ga += a;
            if (f > a) {
                w++;
            } else if (f == a) {
                d++;
            } else {
                l++;
            }
        }
        List<Man> men = new ArrayList<>();
        for (Player p : players) {
            for (CapRecord r : p.getCapRecords()) {
                if (country.equals(r.getCountry()) && r.getCaps() > 0) {
                    men.add(new Man(name(p.getPerson(), p.getId()), r.getCaps(), r.getGoals()));
                }
            }
        }
        List<Man> leaders = new ArrayList<>(men);
        leaders.sort(Comparator.comparingInt(Man::caps).reversed().thenComparing(Man::name));
        List<Man> scorers = new ArrayList<>();
        for (Man m : men) {
            if (m.goals() > 0) {
                scorers.add(m);
            }
        }
        scorers.sort(Comparator.comparingInt(Man::goals).reversed().thenComparing(Man::name));
        List<Honour> honours = new ArrayList<>();
        for (Tournament.Result r : editions) {
            if (!r.complete()) {
                continue;
            }
            boolean won = country.equals(r.winner());
            if (won || country.equals(r.runnerUp())) {
                honours.add(new Honour(r.name(r.closes()), r.closes().getYear(), won));
            }
        }
        honours.sort(Comparator.comparingInt(Honour::year));
        return new Page(country, results, w, d, l, gf, ga, top(leaders), top(scorers), honours);
    }

    private static List<Man> top(List<Man> men) {
        return men.size() > TABLE_SIZE ? new ArrayList<>(men.subList(0, TABLE_SIZE)) : men;
    }

    private static String name(Person p, Long id) {
        if (p == null) {
            return String.valueOf(id);
        }
        return ((p.getName() == null ? "" : p.getName()) + " " + (p.getLastname() == null ? "" : p.getLastname())).trim();
    }
}
