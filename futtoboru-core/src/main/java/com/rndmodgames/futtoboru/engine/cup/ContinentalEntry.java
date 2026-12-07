package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import com.rndmodgames.futtoboru.system.data.ContinentalCompetitions;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys;
import com.rndmodgames.futtoboru.system.data.ContinentalSeasonKeys.Kind;

/**
 * CONT-05 (CONTINENTAL_CUPS 3.1-3.3): the entry lists of continental editions from the qualification graph
 * ({@link Qualification}, {@code qualification.json}). Each source is read in the season that feeds the edition
 * ({@link ContinentalSeasonKeys}): a domestic league or cup in its feeding season (England 1964-65 and Sweden 1964 into
 * UEFA 1965-66), {@code HOLDER} in the target's previous edition, {@code WINNER_OF} in the edition that feeds it (EC
 * 1965-66 into the Intercontinental 1966).
 *
 * <p>The one-UEFA-cup rule (EC &gt; CWC &gt; Fairs) is data: a later cup's record lists the earlier ones in
 * {@code excludeIfIn}, and {@link #resolve} resolves each record after the ones it excludes, so a champion who also won
 * the cup is in the EC only and the CWC slot falls to the cup's runner-up (the edge's {@code RUNNER_UP} fallback). The
 * player's club and AI clubs pass the same edges (D31): clubs are data ids, nothing here knows which one is the
 * player's.
 *
 * <p>CONT-06: the Fairs Cup is last in that order, so its city invitations ({@code INVITATION} with {@code cities})
 * skip every European Cup and Cup Winners' Cup entrant; the Mitropa Cup's {@code REGIONAL} slots read a country's top
 * flight ({@link History#topFlight}).
 */
public final class ContinentalEntry {

    /** The UEFA cups in collision order (CONTINENTAL_CUPS 3.1): a club plays the first it qualifies for. */
    public static final List<String> UEFA = List.of("european-cup", "cup-winners-cup", "fairs-cup");

    /** CONT-16a: the CONMEBOL cups a career plays (the Libertadores; its entry resolves apart from UEFA's). */
    public static final List<String> CONMEBOL = List.of("copa-libertadores");

    /** CONT-16a: each confederation's cups, entry resolved together within one list. */
    public static final List<List<String>> FAMILIES = List.of(UEFA, CONMEBOL);

    /** What the graph reads, by data id and season key (a save's finished seasons, or history for a start season). */
    public interface History {

        /** A league's final table of {@code seasonKey}, top first (empty: none). A pyramid level is {@code pyramid/level}. */
        List<String> table(String competition, String seasonKey);

        /** A cup's (or a continental edition's) finalists of {@code seasonKey}, winner first (empty: none). */
        List<String> finalists(String competition, String seasonKey);

        /** How a domestic competition keys its seasons (split by default; the Nordics and Argentina calendar). */
        default Kind kind(String competition) {
            return Kind.SPLIT;
        }

        /** A club's town (the Fairs Cup's one club per city), or null. */
        default String town(String club) {
            return null;
        }

        /**
         * CONT-06: a country's top-flight final table of {@code seasonKey}, top first (the Mitropa Cup's national
         * slots for a country whose league is no competition of the game); empty: none.
         */
        default List<String> topFlight(String country, String seasonKey) {
            return List.of();
        }
    }

    /** One entrant: the club's data id and the edge that put it in. */
    public record Entry(String club, Qualification.Edge edge) {
    }

    private ContinentalEntry() {
    }

    /** The records of {@code targets} that cover {@code editionKey} (data, {@link Qualification#at}); missing ones left out. */
    public static List<Qualification.Rule> rules(String editionKey, List<String> targets) {
        int start = ContinentalSeasonKeys.startYear(editionKey);
        List<Qualification.Rule> out = new ArrayList<>();
        for (String t : targets) {
            Qualification.Rule r = Qualification.at(t, start);
            if (r != null) {
                out.add(r);
            }
        }
        return out;
    }

    /**
     * The entry lists of edition {@code editionKey} for each rule's target, in entry order; each rule is resolved after
     * the rules its {@code excludeIfIn} names (the collision order), and in the given order otherwise.
     *
     * @param competitions the continental competitions (each target's and each {@code WINNER_OF} source's calendar;
     *            an unknown one is keyed like {@code editionKey})
     * @param eligible a club that can enter at all (null: every club)
     */
    public static Map<String, List<Entry>> resolve(List<Qualification.Rule> rules, String editionKey,
            ContinentalCompetitions competitions, History history, Predicate<String> eligible) {
        Map<String, List<Entry>> out = new LinkedHashMap<>();
        World world = new World(history, competitions, editionKey);
        for (Qualification.Rule rule : ordered(rules)) {
            world.target = rule.to();
            Predicate<Long> ok = id -> eligible == null || eligible.test(world.name(id));
            Qualification.Result r = Qualification.resolve(rule, world, ContinentalSeasonKeys.startYear(editionKey), ok,
                    0);
            List<Entry> list = new ArrayList<>();
            Set<Long> ids = new HashSet<>();
            r.picks().forEach((id, edge) -> {
                list.add(new Entry(world.name(id), edge));
                ids.add(id);
            });
            world.entered.put(rule.to(), ids);
            out.put(rule.to(), Collections.unmodifiableList(list));
        }
        return out;
    }

    /** The clubs of an entry list, in order. */
    public static List<String> clubs(List<Entry> entries) {
        List<String> out = new ArrayList<>();
        for (Entry e : entries != null ? entries : List.<Entry>of()) {
            out.add(e.club());
        }
        return out;
    }

    /** Rules ordered so each comes after the targets of its {@code excludeIfIn} (a cycle keeps the given order). */
    static List<Qualification.Rule> ordered(List<Qualification.Rule> rules) {
        List<Qualification.Rule> left = new ArrayList<>(rules);
        List<Qualification.Rule> out = new ArrayList<>();
        Set<String> targets = new HashSet<>();
        for (Qualification.Rule r : rules) {
            targets.add(r.to());
        }
        Set<String> done = new HashSet<>();
        while (!left.isEmpty()) {
            Qualification.Rule next = null;
            for (Qualification.Rule r : left) {
                boolean ready = true;
                for (String x : r.excludeIfIn() != null ? r.excludeIfIn() : List.<String>of()) {
                    if (targets.contains(x) && !done.contains(x) && !x.equals(r.to())) {
                        ready = false;
                    }
                }
                if (ready) {
                    next = r;
                    break;
                }
            }
            if (next == null) {
                next = left.get(0);
            }
            left.remove(next);
            out.add(next);
            done.add(next.to());
        }
        return out;
    }

    /** The graph's view of the history for one edition: each source read in its feeding season; ids interned. */
    private static final class World implements Qualification.Outcomes {
        private final History history;
        private final ContinentalCompetitions competitions;
        private final String editionKey;
        private final Map<String, Long> ids = new HashMap<>();
        private final List<String> names = new ArrayList<>();
        final Map<String, Set<Long>> entered = new HashMap<>();
        String target;

        World(History history, ContinentalCompetitions competitions, String editionKey) {
            this.history = history;
            this.competitions = competitions != null ? competitions : ContinentalCompetitions.EMPTY;
            this.editionKey = editionKey;
        }

        Long id(String name) {
            if (name == null) {
                return null;
            }
            return ids.computeIfAbsent(name, n -> {
                names.add(n);
                return (long) names.size();
            });
        }

        String name(Long id) {
            return id == null || id < 1 || id > names.size() ? null : names.get((int) (long) id - 1);
        }

        private List<Long> ids(List<String> list) {
            List<Long> out = new ArrayList<>();
            for (String s : list != null ? list : List.<String>of()) {
                out.add(id(s));
            }
            return out;
        }

        /** A continental competition's calendar, or null when {@code id} is not continental. */
        private Kind continentalKind(String id) {
            ContinentalCompetitions.Competition c = competitions.get(id);
            return c != null ? c.seasonKey() : null;
        }

        private Kind editionKind() {
            Kind k = continentalKind(target);
            return k != null ? k : Kind.of(editionKey);
        }

        /** The domestic season of {@code competition} that feeds this edition. */
        private String feeding(String competition) {
            return ContinentalSeasonKeys.feedingSeason(editionKey, history.kind(competition));
        }

        private static Long first(List<Long> list) {
            return list.isEmpty() ? null : list.get(0);
        }

        @Override
        public Long holder(String competition, LocalDate by) {
            if (competition == null || competition.equals(target)) {
                int previous = ContinentalSeasonKeys.startYear(editionKey) - 1;
                return first(ids(history.finalists(target, ContinentalSeasonKeys.key(previous, editionKind()))));
            }
            Long w = first(finalists(competition, by));
            return w != null ? w : first(table(competition, by));
        }

        @Override
        public Long winnerOf(String competition, LocalDate by) {
            Kind from = continentalKind(competition);
            String key = ContinentalSeasonKeys.feedingEdition(editionKey, from != null ? from : history.kind(competition));
            return first(ids(history.finalists(competition, key)));
        }

        @Override
        public List<Long> finalists(String competition, LocalDate by) {
            return ids(history.finalists(competition, feeding(competition)));
        }

        @Override
        public List<Long> table(String competition, LocalDate by) {
            return competition == null ? List.of() : ids(history.table(competition, feeding(competition)));
        }

        @Override
        public List<Long> table(String pyramid, int level, LocalDate by) {
            return table(pyramid + "/" + level, by);
        }

        @Override
        public List<Long> reached(String competition, String stage, LocalDate by) {
            return List.of();
        }

        @Override
        public Set<Long> entrants(String competition) {
            return entered.getOrDefault(competition, Set.of());
        }

        @Override
        public Long club(String dataId) {
            return id(dataId);
        }

        @Override
        public String town(Long club) {
            return history.town(name(club));
        }

        @Override
        public List<Long> topFlight(String country, LocalDate by) {
            return country == null ? List.of() : ids(history.topFlight(country, feeding(country)));
        }
    }
}
