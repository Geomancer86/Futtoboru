package com.rndmodgames.futtoboru.engine.report;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * AI-LEDGER-1 (D31: AI clubs get every system the player's club has, and we must SEE they use them): a per-club tally
 * of what AI clubs actually do. Off by default, never saved, no draw, nothing read back by the game: a hook is a
 * no-op unless a review (or a test) switches it on. Every club is recorded; the printer leaves the player's out.
 */
public final class AiLedger {

    /** what is tallied (the columns of the printed table) */
    public enum Kind {
        /** a kick-off eleven fielded */
        ELEVEN,
        /** ... of those, differing from the club's previous eleven */
        CHANGED,
        /** a transfer bid made (AiOffers) */
        BID,
        /** a transfer settled between AI clubs */
        DEAL,
        /** the committee trimmed the wage bill */
        TRIM,
        /** a mid-match order: shape, style, instruction, plan or step (the captain's book included) */
        RESHAPE,
        /** a substitute brought on */
        SUB,
        /** a board ask, a tabled motion or a wage claim answered at once on an AI desk */
        LETTER,
        /** a trainer engaged */
        TRAINER
    }

    private static volatile boolean on;
    private static final Map<Long, EnumMap<Kind, Integer>> COUNTS = new HashMap<>();
    private static final Map<Long, Set<Long>> LAST_ELEVEN = new HashMap<>();

    private AiLedger() {
    }

    /** switches counting on (clearing the tally) or off */
    public static synchronized void enable(boolean enabled) {
        on = enabled;
        COUNTS.clear();
        LAST_ELEVEN.clear();
    }

    public static boolean on() {
        return on;
    }

    /** one more of {@code kind} for the club */
    public static void hit(Club club, Kind kind) {
        if (on && club != null) {
            hit(club.getId(), kind, 1);
        }
    }

    public static synchronized void hit(Long clubId, Kind kind, int n) {
        if (on && clubId != null && n > 0) {
            COUNTS.computeIfAbsent(clubId, k -> new EnumMap<>(Kind.class)).merge(kind, n, Integer::sum);
        }
    }

    /** a kick-off eleven (player ids): counts ELEVEN, and CHANGED when it differs from the club's last one seen */
    public static synchronized void eleven(Club club, Collection<Long> ids) {
        if (!on || club == null || club.getId() == null || ids == null) {
            return;
        }
        Set<Long> now = new HashSet<>(ids);
        Set<Long> before = LAST_ELEVEN.put(club.getId(), now);
        hit(club.getId(), Kind.ELEVEN, 1);
        if (before != null && !before.equals(now)) {
            hit(club.getId(), Kind.CHANGED, 1);
        }
    }

    public static synchronized int count(Long clubId, Kind kind) {
        EnumMap<Kind, Integer> m = COUNTS.get(clubId);
        return m == null ? 0 : m.getOrDefault(kind, 0);
    }

    /**
     * One table per league (kinds as columns, clubs as rows), then "ZERO ROWS FIRST": the clubs with a 0 in any kind.
     *
     * @param skip clubs left out (the player's own), may be null
     */
    public static synchronized String print(SaveGame game, Predicate<Club> skip) {
        StringBuilder o = new StringBuilder();
        Map<String, List<Club>> leagues = new TreeMap<>();
        int offStage = 0;
        if (game != null) {
            for (Club c : ContractManager.uniqueClubs(game)) {
                if (c == null || c.getId() == null || (skip != null && skip.test(c))) {
                    continue;
                }
                String l = com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.leagueOf(game, c);
                if (l == null) {
                    // A club in no league this season (another era's or country's record) never plays: count it, do not list it.
                    offStage++;
                    continue;
                }
                leagues.computeIfAbsent(l, k -> new ArrayList<>()).add(c);
            }
        }
        Map<String, List<String>> zeros = new LinkedHashMap<>();
        for (var e : leagues.entrySet()) {
            o.append("AILEDGER ").append(e.getKey()).append('\n').append(header());
            for (Club c : e.getValue()) {
                o.append(row(c));
                List<String> z = new ArrayList<>();
                for (Kind k : Kind.values()) {
                    if (count(c.getId(), k) == 0) {
                        z.add(k.name());
                    }
                }
                if (!z.isEmpty()) {
                    zeros.put(c.getName() + " (" + e.getKey() + ")", z);
                }
            }
            o.append('\n');
        }
        o.append("AILEDGER clubs in no league this season (left out): ").append(offStage).append('\n');
        o.append("AILEDGER ZERO ROWS FIRST: ").append(zeros.size()).append(" clubs with a 0 in some kind\n");
        for (var z : zeros.entrySet()) {
            o.append("  ").append(z.getKey()).append(" 0: ").append(String.join(",", z.getValue())).append('\n');
        }
        return o.toString();
    }

    private static String header() {
        StringBuilder h = new StringBuilder(String.format("  %-28s", "club"));
        for (Kind k : Kind.values()) {
            h.append(String.format(" %8s", k.name()));
        }
        return h.append('\n').toString();
    }

    private static String row(Club c) {
        StringBuilder r = new StringBuilder(String.format("  %-28s", c.getName()));
        for (Kind k : Kind.values()) {
            r.append(String.format(" %8d", count(c.getId(), k)));
        }
        return r.append('\n').toString();
    }
}
