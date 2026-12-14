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
    public record Man(String name, int caps, int goals, Player player) {
        public Man(String name, int caps, int goals) {
            this(name, caps, goals, null);
        }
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

    /** NAT-ARG67: a printed line-up as history: the day, the opponent, the competition as printed, the XI and the bench. */
    public record Printed(java.time.LocalDate date, String opponent, String competition, List<String> xi,
            List<String> subs) {
    }

    /** NAT-ARG67: how many printed line-ups the page lists. */
    public static final int PRINTED_SHOWN = 8;

    /**
     * NAT-ARG67 (D88, read-only): the latest sourced line-ups of {@code country} up to {@code day}, newest first, with
     * the men's names from their own records. History only: no result is kept and nothing here is replayed (D17).
     */
    public static List<Printed> printed(String country, java.time.LocalDate day) {
        com.rndmodgames.futtoboru.system.data.NationalData nat = CallUps.national();
        com.rndmodgames.futtoboru.system.DatabaseLoader db = com.rndmodgames.futtoboru.system.DatabaseLoader.loadedOrNull();
        List<Printed> out = new ArrayList<>();
        if (nat == null || country == null) {
            return out;
        }
        java.util.Map<String, String> names = new java.util.HashMap<>();
        for (com.rndmodgames.futtoboru.system.data.NationalData.Capped c : nat.capped(country)) {
            Person p = db == null ? null : db.getPersonByDataId(c.person());
            names.put(c.id(), p == null ? c.id() : name(p, null));
        }
        for (com.rndmodgames.futtoboru.system.data.NationalData.Lineup l : nat.lineupsUpTo(country, day)) {
            if (out.size() >= PRINTED_SHOWN) {
                break;
            }
            out.add(new Printed(l.date(), l.opponent(), l.competition(), named(names, l.xi()), named(names, l.subs())));
        }
        return out;
    }

    private static List<String> named(java.util.Map<String, String> names, List<String> ids) {
        List<String> out = new ArrayList<>();
        for (String id : ids) {
            out.add(names.getOrDefault(id, id));
        }
        return out;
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
                    men.add(new Man(name(p.getPerson(), p.getId()), r.getCaps(), r.getGoals(), p));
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
        // FIX-NATREV-B (NATREV-04): the record keeps every scorer's name, so a man the lists do not hold (a generated
        // man, a substitute, a club outside the lists) still counts: tally the entries' scorers not already listed
        java.util.Map<String, int[]> tally = new java.util.TreeMap<>();
        for (NationalRecord.Entry e : record) {
            boolean home = country.equals(e.home());
            if (!home && !country.equals(e.away())) {
                continue;
            }
            java.util.Set<String> inMatch = new java.util.HashSet<>();
            for (String name : home ? e.homeScorers() : e.awayScorers()) {
                if (name != null && !name.isBlank() && !name.equals(InternationalPlay.ownGoal()) && !listed(men, name)) {
                    tally.computeIfAbsent(name, k -> new int[2])[0]++;
                    inMatch.add(name);
                }
            }
            for (String name : inMatch) {
                tally.get(name)[1]++;
            }
        }
        for (java.util.Map.Entry<String, int[]> t : tally.entrySet()) {
            scorers.add(new Man(t.getKey(), t.getValue()[1], t.getValue()[0]));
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

    /** A man of the lists whose full or last name is {@code name}. */
    private static boolean listed(List<Man> men, String name) {
        for (Man m : men) {
            Person person = m.player() == null ? null : m.player().getPerson();
            if (name.equalsIgnoreCase(m.name()) || (person != null && name.equalsIgnoreCase(person.getLastname()))) {
                return true;
            }
        }
        return false;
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
