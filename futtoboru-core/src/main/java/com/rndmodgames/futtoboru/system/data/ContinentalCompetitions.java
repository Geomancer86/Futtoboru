package com.rndmodgames.futtoboru.system.data;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * CONT-01 (CONTINENTAL_CUPS 2.1, D75): the cross-border club competitions, one {@code continental/<id>.json} per
 * competition in every pack (a later pack's file of the same id replaces it). History only: each edition may hold its
 * final (winner, runner-up, score, venue); no entries, no fixtures yet. CONT-03: {@link #organiser} resolves the
 * organising body (a confederation such as UEFA or CONMEBOL) through the era bodies. Schema checked by
 * {@code tools/data/validate.py}. CONT-09: a playable competition's calendar and tie blocks build its editions
 * ({@code engine/cup/ContinentalCups}).
 */
public final class ContinentalCompetitions {

    /** The final of an edition, as history: names as printed, the winner's goals first. */
    public record Final(LocalDate date, String winner, String runnerUp, String score, boolean extraTime, String venue,
            String city) {
    }

    /**
     * CONT-11: one staged entrant of an edition ({@code entries[]}): a club named as printed (or by data id), its
     * country (the slot it fills), and its strength for the background tie model (null: the field's default).
     */
    public record Entrant(String club, String country, Double rating) {
    }

    /**
     * One edition, keyed by the competition's own season ({@code 1965-66} for UEFA, {@code 1966} for CONMEBOL).
     * CONT-11: {@code entries} the staged entrants beyond the qualification graph's (empty: none staged).
     */
    public record Edition(String season, Final fin, String confidence, List<String> sources, List<Entrant> entries) {
    }

    /** CONT-11: one country's place in a field, with the strength (Elo-style points) of its placeholder entrant. */
    public record Slot(String country, double rating) {
    }

    /**
     * CONT-11 (placeholder, D30): the field of the editions from {@code from} on: one entrant per country slot that
     * neither the qualification graph nor the edition's staged {@code entries} fill, named by {@code placeholderName}
     * ({@code {0}} the country's name); {@code rating} the strength of an entrant with none of its own.
     */
    public record Field(String from, List<Slot> slots, String placeholderName, double rating, String confidence) {
    }

    /** CONT-08: one round's reserved weeks: each month-day names the week of one leg (or match day) of the round. */
    public record RoundWeeks(String round, List<MonthDay> weeks) {
    }

    /**
     * CONT-08 (CONTINENTAL_CUPS 4): the competition's round windows, placeholder dates (D30) until the record lands.
     * Each leg's week is the one holding the first {@code weekday} on or after its month-day in the edition's season
     * ({@link com.rndmodgames.futtoboru.engine.temporal.ContinentalCalendar}).
     */
    public record Calendar(DayOfWeek weekday, List<RoundWeeks> rounds, String confidence) {
    }

    /**
     * One competition. Scope is one of {@code continents}, {@code countries} (ids) or {@code holdersOf} (competition
     * ids); the other two are empty. {@code kind}: playable, ai or news. CONT-04: {@code seasonKey} says how its
     * editions are keyed (split {@code 1965-66} or calendar {@code 1966}), see {@link ContinentalSeasonKeys}. CONT-09:
     * {@code ties} the dated tie blocks ({@code TieRules} shape: legs, aggregate, away goals, play-off, coin), or null.
     * CONT-12: {@code rules} the dated match-rule blocks ({@code from} a season key, {@code set} era parameter values
     * that hold in this competition whatever the clubs' countries allow, e.g. no substitutes in UEFA cups 1965-66);
     * empty when none ({@code engine/era/CompetitionRules}).
     * CONT-14: {@code gate} the gate rule (organiser's {@code levy}, {@code neutral} split), or null
     * ({@code engine/cup/ContinentalGate}).
     * CONT-16a: {@code stages} the dated stage blocks of a groups format (the Libertadores 1966: groups, semi-final
     * groups, a final; the competitions.json {@code stage_block} shape), or null for a knockout cup
     * ({@code engine/cup/ContinentalGroups}).
     */
    public record Competition(String id, String name, String organiser, List<String> continents,
            List<String> countries, List<String> holdersOf, String kind, String from,
            ContinentalSeasonKeys.Kind seasonKey, List<Edition> editions, String confidence, Calendar calendar,
            JsonValue ties, List<Field> fields, List<RuleBlock> rules, JsonValue gate, JsonValue stages,
            List<NameBlock> names) {

        /** A competition with no dated names (one name and organiser throughout). */
        public Competition(String id, String name, String organiser, List<String> continents,
                List<String> countries, List<String> holdersOf, String kind, String from,
                ContinentalSeasonKeys.Kind seasonKey, List<Edition> editions, String confidence, Calendar calendar,
                JsonValue ties, List<Field> fields, List<RuleBlock> rules, JsonValue gate, JsonValue stages) {
            this(id, name, organiser, continents, countries, holdersOf, kind, from, seasonKey, editions, confidence,
                    calendar, ties, fields, rules, gate, stages, List.of());
        }

        /**
         * ER66-04: this competition as it is called and run in edition {@code key}: the latest {@code names} block
         * from before it puts its name (and organiser, when it has one) over the record's. {@code this} when none.
         */
        public Competition at(String key) {
            NameBlock b = key == null ? null : block(ContinentalSeasonKeys.startYear(key));
            if (b == null) {
                return this;
            }
            return new Competition(id, b.name(), b.organiser() != null ? b.organiser() : organiser, continents,
                    countries, holdersOf, kind, from, seasonKey, editions, confidence, calendar, ties, fields, rules,
                    gate, stages, names);
        }

        /** ER66-04: the name the competition had before the block that starts in edition {@code key}, or null. */
        public String renamedFrom(String key) {
            int start = key == null ? Integer.MIN_VALUE : ContinentalSeasonKeys.startYear(key);
            for (NameBlock b : names) {
                if (b.fromStart() == start) {
                    NameBlock before = block(start - 1);
                    return before != null ? before.name() : name;
                }
            }
            return null;
        }

        private NameBlock block(int startYear) {
            NameBlock out = null;
            for (NameBlock b : names) {
                if (b.fromStart() <= startYear) {
                    out = b;
                }
            }
            return out;
        }

        /** CONT-11: the field block of the edition starting in {@code startYear} (the latest one from before), or null. */
        public Field field(int startYear) {
            Field out = null;
            for (Field f : fields) {
                if (ContinentalSeasonKeys.startYear(f.from()) <= startYear) {
                    out = f;
                }
            }
            return out;
        }

        /** The edition of {@code season}, or null. */
        public Edition edition(String season) {
            for (Edition e : editions) {
                if (e.season().equals(season)) {
                    return e;
                }
            }
            return null;
        }
    }

    /**
     * CONT-12: one dated rule block: from season {@code from} (the competition's own key) the era parameters of
     * {@code set} hold in the competition's matches (numbers as Double, words as String, true/false as Boolean).
     */
    public record RuleBlock(String from, int fromStart, Map<String, Object> set, String confidence) {
    }

    /**
     * ER66-04: one dated name block: from season {@code from} (the competition's own key) the competition is called
     * {@code name} and, when {@code organiser} is set, run by that body (the Fairs Cup became the UEFA Cup in 1971-72
     * under UEFA). The record's own name and organiser hold before the first block.
     */
    public record NameBlock(String from, int fromStart, String name, String organiser, String confidence) {
    }

    public static final ContinentalCompetitions EMPTY = new ContinentalCompetitions(Map.of(), Map.of());

    private final Map<String, Competition> byId;
    private final Map<String, List<Star>> starsByClub;

    private ContinentalCompetitions(Map<String, Competition> byId, Map<String, List<Star>> starsByClub) {
        this.byId = byId;
        this.starsByClub = starsByClub;
    }

    /**
     * GP-12: a named man of a foreign entrant's squad (a sourced star), from {@code stars[]} of a continental file.
     * {@code position} is the {@code Position} constant's name; {@code from} the first edition (season key) the man is
     * with the club; {@code confidence} how sure the record is (the rest of a squad is generated).
     */
    public record Star(String club, String from, String name, String lastname, String position, LocalDate born,
            String confidence) {
    }

    /** GP-12: the club's named stars from edition {@code key} on (empty: none sourced, the squad is all generated). */
    public List<Star> stars(String club, String key) {
        List<Star> out = new ArrayList<>();
        int start = key == null ? Integer.MAX_VALUE : ContinentalSeasonKeys.startYear(key);
        for (Star s : starsByClub.getOrDefault(club, List.of())) {
            if (ContinentalSeasonKeys.startYear(s.from()) <= start) {
                out.add(s);
            }
        }
        return out;
    }

    /** GP-12: the club ids that have named stars. */
    public java.util.Set<String> starClubs() {
        return starsByClub.keySet();
    }

    /** Every competition, in load order (a replaced one keeps its first place). */
    public List<Competition> all() {
        return new ArrayList<>(byId.values());
    }

    /** The competition {@code id}, or null. */
    public Competition get(String id) {
        return id == null ? null : byId.get(id);
    }

    /**
     * CONT-03: the body that organises competition {@code id} (era/bodies.json, e.g. {@code uefa} of kind
     * {@code confederation}), or null when the competition, the bodies or the body are missing.
     */
    public LivingHistoryData.Body organiser(String id, LivingHistoryData bodies) {
        Competition c = get(id);
        return c == null || bodies == null ? null : bodies.body(c.organiser());
    }

    /** ER66-04: {@link #organiser(String, LivingHistoryData)} in edition {@code key} (a dated organiser change). */
    public LivingHistoryData.Body organiser(String id, LivingHistoryData bodies, String key) {
        Competition c = get(id);
        return c == null || bodies == null ? null : bodies.body(c.at(key).organiser());
    }

    /** Parses the continental files in load order; throws on a malformed file (GameData reports it). */
    public static ContinentalCompetitions parse(List<String> files) {
        Map<String, Competition> out = new LinkedHashMap<>();
        Map<String, List<Star>> stars = new LinkedHashMap<>();
        for (String text : files) {
            JsonValue root = new JsonReader().parse(text);
            Competition c = competition(root);
            out.put(c.id(), c);
            readStars(root.get("stars"), stars);
        }
        return new ContinentalCompetitions(Collections.unmodifiableMap(out), Collections.unmodifiableMap(stars));
    }

    /** GP-12: {@code stars[]}: {@code {club, from, confidence, players: [{name, lastname, position, born}]}}. */
    private static void readStars(JsonValue list, Map<String, List<Star>> into) {
        for (JsonValue b = list == null ? null : list.child; b != null; b = b.next) {
            String club = b.getString("club");
            String from = b.getString("from");
            JsonValue players = b.get("players");
            for (JsonValue p = players == null ? null : players.child; p != null; p = p.next) {
                into.computeIfAbsent(club, k -> new ArrayList<>()).add(new Star(club, from, p.getString("name"),
                        p.getString("lastname"), p.getString("position"), LocalDate.parse(p.getString("born")),
                        b.getString("confidence", null)));
            }
        }
    }

    private static Competition competition(JsonValue v) {
        String id = v.getString("id");
        JsonValue scope = v.get("scope");
        List<Edition> editions = new ArrayList<>();
        JsonValue eds = v.get("editions");
        for (JsonValue e = eds == null ? null : eds.child; e != null; e = e.next) {
            JsonValue f = e.get("final");
            Final fin = f == null ? null
                    : new Final(LocalDate.parse(f.getString("date")), f.getString("winner"), f.getString("runnerUp"),
                            f.getString("score"), f.getBoolean("extraTime", false), f.getString("venue", null),
                            f.getString("city", null));
            editions.add(new Edition(e.getString("season"), fin, e.getString("confidence", null),
                    strings(e.get("sources")), entrants(e.get("entries"))));
        }
        return new Competition(id, v.getString("name"), v.getString("organiser"),
                strings(scope == null ? null : scope.get("continents")),
                strings(scope == null ? null : scope.get("countries")),
                strings(scope == null ? null : scope.get("holdersOf")), v.getString("kind"), v.getString("from"),
                ContinentalSeasonKeys.Kind.parse(v.getString("seasonKey", null), v.getString("from")),
                Collections.unmodifiableList(editions), v.getString("confidence", null), calendar(v.get("calendar")),
                v.get("ties"), fields(v.get("field")), rules(v.get("rules")), v.get("gate"), v.get("stages"),
                names(v.get("names")));
    }

    /** ER66-04: the {@code names} blocks in file order (empty when the file has none). */
    private static List<NameBlock> names(JsonValue list) {
        List<NameBlock> out = new ArrayList<>();
        for (JsonValue b = list == null ? null : list.child; b != null; b = b.next) {
            String from = b.getString("from");
            out.add(new NameBlock(from, ContinentalSeasonKeys.startYear(from), b.getString("name"),
                    b.getString("organiser", null), b.getString("confidence", null)));
        }
        return Collections.unmodifiableList(out);
    }

    /** CONT-11: an edition's staged entrants: each a club name (string) or {@code {club, country, rating}}. */
    private static List<Entrant> entrants(JsonValue list) {
        List<Entrant> out = new ArrayList<>();
        for (JsonValue x = list == null ? null : list.child; x != null; x = x.next) {
            if (x.isString()) {
                out.add(new Entrant(x.asString(), null, null));
            } else if (x.has("club")) {
                out.add(new Entrant(x.getString("club"), x.getString("country", null),
                        x.has("rating") ? (double) x.getFloat("rating") : null));
            }
        }
        return Collections.unmodifiableList(out);
    }

    /** CONT-11: the {@code field} blocks, in file order (empty when the file has none). */
    private static List<Field> fields(JsonValue list) {
        List<Field> out = new ArrayList<>();
        for (JsonValue f = list == null ? null : list.child; f != null; f = f.next) {
            List<Slot> slots = new ArrayList<>();
            JsonValue ss = f.get("slots");
            for (JsonValue x = ss == null ? null : ss.child; x != null; x = x.next) {
                slots.add(new Slot(x.getString("country"), x.getFloat("rating", f.getFloat("rating", 1500f))));
            }
            out.add(new Field(f.getString("from"), Collections.unmodifiableList(slots),
                    f.getString("placeholderName", "{0}"), f.getFloat("rating", 1500f), f.getString("confidence", null)));
        }
        return Collections.unmodifiableList(out);
    }

    /** CONT-12: the {@code rules} blocks in file order (empty when the file has none). */
    private static List<RuleBlock> rules(JsonValue list) {
        List<RuleBlock> out = new ArrayList<>();
        for (JsonValue b = list == null ? null : list.child; b != null; b = b.next) {
            Map<String, Object> set = new LinkedHashMap<>();
            JsonValue s = b.get("set");
            for (JsonValue p = s == null ? null : s.child; p != null; p = p.next) {
                set.put(p.name, p.isNumber() ? (Object) p.asDouble() : p.isBoolean() ? (Object) p.asBoolean()
                        : p.asString());
            }
            String from = b.getString("from");
            out.add(new RuleBlock(from, ContinentalSeasonKeys.startYear(from), Collections.unmodifiableMap(set),
                    b.getString("confidence", null)));
        }
        return Collections.unmodifiableList(out);
    }

    /** CONT-08: the {@code calendar} block, or null when the file has none. */
    private static Calendar calendar(JsonValue c) {
        if (c == null) {
            return null;
        }
        List<RoundWeeks> rounds = new ArrayList<>();
        JsonValue rs = c.get("rounds");
        for (JsonValue r = rs == null ? null : rs.child; r != null; r = r.next) {
            List<MonthDay> weeks = new ArrayList<>();
            for (String w : strings(r.get("weeks"))) {
                weeks.add(MonthDay.parse("--" + w));
            }
            rounds.add(new RoundWeeks(r.getString("round"), Collections.unmodifiableList(weeks)));
        }
        return new Calendar(DayOfWeek.valueOf(c.getString("weekday", "wednesday").toUpperCase(java.util.Locale.ROOT)),
                Collections.unmodifiableList(rounds), c.getString("confidence", null));
    }

    private static List<String> strings(JsonValue list) {
        List<String> out = new ArrayList<>();
        for (JsonValue x = list == null ? null : list.child; x != null; x = x.next) {
            out.add(x.asString());
        }
        return Collections.unmodifiableList(out);
    }
}
