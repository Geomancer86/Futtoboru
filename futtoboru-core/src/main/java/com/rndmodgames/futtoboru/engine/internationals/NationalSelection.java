package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.Position;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.recruitment.Bars;
import com.rndmodgames.futtoboru.engine.recruitment.Registrations;
import com.rndmodgames.futtoboru.engine.recruitment.StateFootball;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-04 (D88): the one selector of every national side, for a Home Championship match as for a tournament, for every
 * country and every club alike (D31). The squad size N, the per-club cap, the quota by line, the amateur favour and the
 * SFA ban come from the dated {@code national_selection} row ({@link NationalData.SelectionRules}) through
 * {@link Params}; the XI is the best of the squad ({@link Squad#xi}). It draws no random numbers: the same world gives
 * the same men.
 */
public final class NationalSelection {

    /** Placeholder (D30): reputation (0..100) standing weight in the score. */
    static final double REPUTATION_WEIGHT = 0.15;

    /** Placeholder (D30): the default line shape of an XI (keeper, backs, halves, forwards) when a row names no quota. */
    static final int[] DEFAULT_SHAPE = { 1, 4, 3, 3 };

    /** Largest squad that gets a default quota (a "wide" pool of every eligible man has none). */
    static final int DEFAULT_QUOTA_MAX = 40;

    private NationalSelection() {
    }

    /**
     * NATREV-07: {@code men} (best first) with the best balanced XI of {@code n} moved to the front, so the first
     * {@code n} are one keeper, backs, halves and forwards, not the three best keepers.
     */
    static List<Chosen> balanced(List<Chosen> men, int n) {
        if (men.size() <= n) {
            return men;
        }
        int[] cap = defaultQuota(n);
        int[] by = new int[cap.length];
        List<Chosen> front = new ArrayList<>();
        for (Chosen c : men) {
            int l = Math.min(line(c.player()), cap.length - 1);
            if (front.size() < n && by[l] < cap[l]) {
                by[l]++;
                front.add(c);
            }
        }
        for (Chosen c : men) {
            if (front.size() >= n) {
                break;
            }
            if (!front.contains(c)) {
                front.add(c);
            }
        }
        List<Chosen> out = new ArrayList<>(front);
        for (Chosen c : men) {
            if (!front.contains(c)) {
                out.add(c);
            }
        }
        return out;
    }

    /** NATREV-07: the most men by line (GOAL, BACK, HALF, FORWARD) a side of {@code size} may hold: the XI shape scaled. */
    static int[] defaultQuota(int size) {
        double scale = size / 11.0;
        int[] q = new int[DEFAULT_SHAPE.length];
        for (int i = 0; i < q.length; i++) {
            q[i] = Math.max(1, (int) Math.ceil(DEFAULT_SHAPE[i] * scale - 1e-9));
        }
        return q;
    }

    /**
     * What to choose: {@code size} men, at most {@code perClub} of one club (0 = no cap), {@code quota} by line (null =
     * none; taken first), men scoring at least {@code minScore}, and the row's rules (amateur favour, SFA ban).
     */
    public record Params(int size, int perClub, int[] quota, double minScore, NationalData.SelectionRules rules) {

        /**
         * The params of one match kind: the row's squad size for {@code kind} (else {@code fallbackSize}); the row's
         * per-club cap when it names the kind or the caller keeps a cap of its own, else {@code fallbackPerClub}.
         */
        public static Params of(NationalData.SelectionRules rules, String kind, int fallbackSize, int fallbackPerClub,
                int[] quota, double minScore) {
            if (rules == null) {
                return new Params(fallbackSize, fallbackPerClub, quota, minScore, null);
            }
            boolean named = rules.squads().containsKey(kind);
            int perClub = rules.perClub() > 0 && (named || fallbackPerClub > 0) ? rules.perClub() : fallbackPerClub;
            int[] q = quota != null ? quota : rules.quota();
            return new Params(rules.squad(kind, fallbackSize), perClub, q, minScore, rules);
        }
    }

    /** A man chosen and the club he plays for. */
    public record Chosen(Player player, Club club) {
    }

    /** The squad, best first (score, then id); the XI is its first men. */
    public record Squad(List<Chosen> men) {

        /** @return the first {@code n} men of the squad: the XI ({@link #balanced} puts a balanced XI first) */
        public List<Chosen> xi(int n) {
            return men.subList(0, Math.min(n, men.size()));
        }
    }

    /** The country he can play for: his birth country's id (null when unknown). */
    public static String nationality(Player p) {
        Person person = p.getPerson();
        return person != null && person.getCountry() != null ? person.getCountry().getDataId() : null;
    }

    /** The selectors' score: ability (0..1), standing, and the row's amateur favour for a gentleman amateur. */
    public static double score(Player p, NationalData.SelectionRules rules) {
        Integer rep = p.getPerson() != null ? p.getPerson().getReputation() : null;
        double s = ContractTerms.ability(p) + ((rep != null ? rep : 50) - 50) / 50.0 * REPUTATION_WEIGHT;
        if (rules != null && p.isGentlemanAmateur()) {
            s += rules.amateurBonus();
        }
        return s;
    }

    /**
     * Chooses {@code country}'s squad on {@code day} from the men of {@code clubs}: of that nationality, available,
     * not barred or lost to the side, scoring {@code minScore}. {@code away} marks men already away that day (they
     * count against their club's cap and are not chosen again).
     */
    public static Squad choose(List<Club> clubs, String country, LocalDate day, Params params, Predicate<Player> away) {
        return choose(clubs, country, day, params, away, null);
    }

    /**
     * As above with the manager's nudge (NAT-13): a trait adds to the score of each candidate ({@code null} = none),
     * so the same world gives other men under another manager.
     */
    public static Squad choose(List<Club> clubs, String country, LocalDate day, Params params, Predicate<Player> away,
            ToDoubleFunction<Chosen> nudge) {
        LocalDateTime when = day.atStartOfDay();
        List<Chosen> cands = new ArrayList<>();
        Map<Club, Integer> used = new IdentityHashMap<>();
        Map<Player, Double> scores = new IdentityHashMap<>();
        Set<Player> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        NationalData.SelectionRules rules = params.rules();
        Set<String> sourced = NationalCapped.pooled(country, day); // NAT-ARG67: the men the sourced line-ups name
        for (Club club : clubs) {
            if (club == null || club.getPlayers() == null) {
                continue;
            }
            for (Player p : club.getPlayers()) {
                if (p == null || !seen.add(p)) {
                    continue;
                }
                if (away.test(p)) {
                    used.merge(club, 1, Integer::sum);
                    continue;
                }
                if (!country.equals(nationality(p)) || !Availability.of(p, when).isAvailable()) {
                    continue;
                }
                if (rules != null && rules.sfaBan() && Bars.sfaBarred(p, day) && Registrations.scottishBan(day)) {
                    continue; // SCOT-PRO: a man the SFA barred for going south is never capped while barred
                }
                if (StateFootball.lostTo(p, country)) {
                    continue; // TRF-15: a strict amateur who turned professional abroad is lost to his side
                }
                double s = score(p, rules) + (nudge == null ? 0 : nudge.applyAsDouble(new Chosen(p, club)))
                        + (sourced.contains(p.getPerson() == null ? null : p.getPerson().getDataId())
                                ? NationalCapped.SOURCED_BONUS : 0);
                if (s >= params.minScore()) {
                    scores.put(p, s);
                    cands.add(new Chosen(p, club));
                }
            }
        }
        cands.sort(Comparator.comparingDouble((Chosen c) -> -scores.get(c.player()))
                .thenComparing(c -> c.player().getId() != null ? c.player().getId() : Long.MAX_VALUE));
        List<Chosen> out = new ArrayList<>();
        Set<Player> taken = Collections.newSetFromMap(new IdentityHashMap<>());
        int[] quota = params.quota();
        if (quota == null && params.size() > 0 && params.size() <= DEFAULT_QUOTA_MAX) {
            quota = defaultQuota(params.size()); // NATREV-07: every side, player and AI, is balanced by line
        }
        if (quota != null) {
            int[] byLine = new int[quota.length];
            for (Chosen c : cands) {
                int line = Math.min(line(c.player()), quota.length - 1);
                if (out.size() < params.size() && byLine[line] < quota[line] && room(used, c.club(), params)) {
                    byLine[line]++;
                    used.merge(c.club(), 1, Integer::sum);
                    taken.add(c.player());
                    out.add(c);
                }
            }
        }
        for (Chosen c : cands) {
            if (out.size() >= params.size()) {
                break;
            }
            if (!taken.contains(c.player()) && room(used, c.club(), params)) {
                used.merge(c.club(), 1, Integer::sum);
                out.add(c);
            }
        }
        out.sort(Comparator.comparingDouble((Chosen c) -> -scores.get(c.player()))
                .thenComparing(c -> c.player().getId() != null ? c.player().getId() : Long.MAX_VALUE));
        if (params.size() <= DEFAULT_QUOTA_MAX) {
            out = balanced(out, 11);
        }
        return new Squad(out);
    }

    private static boolean room(Map<Club, Integer> used, Club club, Params params) {
        // NAT-ARG67: the sourced capped men of no club are not one club: no per-club cap on them
        return params.perClub() < 1 || NationalCapped.isHolder(club) || used.getOrDefault(club, 0) < params.perClub();
    }

    private static int line(Player p) {
        Position pos = p.getPosition();
        return pos == null ? 2 : pos.getLine().ordinal();
    }
}
