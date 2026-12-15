package com.rndmodgames.futtoboru.system.data;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * W-05 (WORLD_SETTINGS 4.2 and 4.4): the bodies that vote V-class era events in Living History ({@code
 * era/bodies.json}, every pack, a later pack replaces a body by id) and the meeting constants ({@code
 * era/livinghistory.json}, the last pack's wins). Pure data; {@code engine.era.Meetings} reads it. Schema checked by
 * {@code tools/data/validate.py}.
 */
public final class LivingHistoryData {

    /** One listed seat of a body and its weight; {@code from}/{@code until} (GBH-02) date the seat, null = always. */
    public record Member(String id, double weight, LocalDate from, LocalDate until) {

        public Member(String id, double weight) {
            this(id, weight, null, null);
        }

        /** True when the seat exists on {@code date}. */
        public boolean on(LocalDate date) {
            return (from == null || !date.isBefore(from)) && (until == null || date.isBefore(until));
        }
    }

    /** GBH-02: a parent body from a date (until null = still), e.g. the FA under the IFAB from 1886. */
    public record Parent(String id, LocalDate from, LocalDate until) {

        public boolean on(LocalDate date) {
            return (from == null || !date.isBefore(from)) && (until == null || date.isBefore(until));
        }
    }

    /** GBH-02: a power from the fixed vocabulary (GOVERNING_BODIES 2.3) held from a date until another (null = still). */
    public record Power(String power, LocalDate from, LocalDate until, String note) {

        public boolean on(LocalDate date) {
            return (from == null || !date.isBefore(from)) && (until == null || date.isBefore(until));
        }
    }

    /** GBH-02: a seat a person can hold in the body ({@code seats} 0 = as many as the body has members). */
    public record Office(String id, int seats, List<Electorate> electorate, List<Term> terms, List<String> mayHoldWith,
            LocalDate generatedHolderFrom, List<Holder> holders) {

        public Office(String id, int seats) {
            this(id, seats, List.of(), List.of(), List.of(), null, List.of());
        }

        public Office(String id, int seats, List<Electorate> electorate, List<Term> terms, List<String> mayHoldWith,
                LocalDate generatedHolderFrom) {
            this(id, seats, electorate, terms, mayHoldWith, generatedHolderFrom, List.of());
        }

        /** ASM-02: the sourced holder row in force on a day (null = none), never one from the generated-holder date on. */
        public Holder holderOn(LocalDate day) {
            if (generatedOn(day)) {
                return null;
            }
            for (Holder h : holders) {
                if ((h.from() == null || !day.isBefore(h.from())) && (h.until() == null || day.isBefore(h.until()))) {
                    return h;
                }
            }
            return null;
        }

        /** ASM-02: the term row in force on a day (null = none dated). */
        public Term termOn(LocalDate day) {
            for (Term t : terms) {
                if ((t.from() == null || !day.isBefore(t.from())) && (t.until() == null || day.isBefore(t.until()))) {
                    return t;
                }
            }
            return null;
        }

        /** ASM-01: the electorate row in force on a day (null = none dated), no behaviour yet. */
        public Electorate electorateOn(LocalDate day) {
            for (Electorate e : electorate) {
                if ((e.from() == null || !day.isBefore(e.from())) && (e.until() == null || day.isBefore(e.until()))) {
                    return e;
                }
            }
            return null;
        }

        /** ASM-01: from this date holders are generated, never named (D89 Q5); null = no date given. */
        public boolean generatedOn(LocalDate day) {
            return generatedHolderFrom != null && !day.isBefore(generatedHolderFrom);
        }
    }

    /** ASM-01: one voter group of an electorate ({@code kind} club/league/region/union/delegate/council, {@code of} a ref or null). */
    public record Voter(String kind, String of, double weight) {
    }

    /** ASM-01: who votes for an office between two dates (D89, AUTHORITY_POLITICS 3); majority and quorum 0 = the body's. */
    public record Electorate(LocalDate from, LocalDate until, List<Voter> voters, double majority, double quorum) {
    }

    /** ASM-02: a sourced office-holder (a historical figure, older eras only) between two dates; never tied to corruption. */
    public record Holder(String name, LocalDate from, LocalDate until, String person) {
    }

    /** ASM-01: a term length in years between two dates (null until = still). */
    public record Term(LocalDate from, LocalDate until, int years) {
    }

    /** GBH-02: how the body came about (read only in Living History); {@code pressure} null = none. */
    public record Founding(LocalDate anchor, String by, String pressure) {
    }

    /**
     * One body. {@code memberClubs}: its members are the clubs of the competitions whose data id starts with it ({@code *}
     * every club); {@code seats}: equal anonymous votes when neither members nor clubs can be found.
     * <p>
     * GBH-02 (all optional, absent = the old behaviour): {@code kind} (national, league...), {@code authority} (the
     * authorities.json id), {@code parents}, {@code powers}, {@code offices}, {@code dissolved}, {@code founding} and
     * {@code majorityByPower} ({@code "majority": {"default": 0.5, "laws": 0.667}} in the file). A body with no
     * {@code meets} has no yearly meeting ({@code month} 0): it never sits and {@link #meeting(int)} is null.
     */
    public record Body(String id, String name, int month, int day, LocalDate from, List<Member> members,
            String memberClubs, int seats, double majority, String country, String kind, String authority,
            List<Parent> parents, List<Power> powers, List<Office> offices, LocalDate dissolved, Founding founding,
            Map<String, Double> majorityByPower) {

        /** The body of the first version of the file: no GBH-02 fields. */
        public Body(String id, String name, int month, int day, LocalDate from, List<Member> members,
                String memberClubs, int seats, double majority, String country) {
            this(id, name, month, day, from, members, memberClubs, seats, majority, country, null, null, List.of(),
                    List.of(), List.of(), null, null, Map.of());
        }

        /** A body with no country scope (every club of the world for {@code *}). */
        public Body(String id, String name, int month, int day, LocalDate from, List<Member> members,
                String memberClubs, int seats, double majority) {
            this(id, name, month, day, from, members, memberClubs, seats, majority, null);
        }

        /** True when the body sits once a year. */
        public boolean meets() {
            return month > 0;
        }

        /** This body's meeting day in {@code year}, or null when it has no yearly meeting. */
        public LocalDate meeting(int year) {
            return meets() ? LocalDate.of(year, month, day) : null;
        }

        /** True from its founding until it is dissolved. */
        public boolean alive(LocalDate date) {
            return !date.isBefore(from) && (dissolved == null || date.isBefore(dissolved));
        }

        /** The seats that exist on {@code date}. */
        public List<Member> membersOn(LocalDate date) {
            List<Member> out = new ArrayList<>();
            for (Member m : members) {
                if (m.on(date)) {
                    out.add(m);
                }
            }
            return out;
        }

        /** The powers held on {@code date}. */
        public List<String> powersOn(LocalDate date) {
            List<String> out = new ArrayList<>();
            for (Power p : powers) {
                if (p.on(date) && alive(date) && !out.contains(p.power())) {
                    out.add(p.power());
                }
            }
            return out;
        }

        /** The share that carries a vote on {@code power} (the default {@link #majority()} when it has no own). */
        public double majority(String power) {
            Double m = power == null ? null : majorityByPower.get(power);
            return m == null ? majority : m;
        }

        /** W65-04: every parent body id on {@code date}, in file order (the IFAB, FIFA and UEFA for the FA in 1965). */
        public List<String> parentsOn(LocalDate date) {
            List<String> out = new ArrayList<>();
            for (Parent p : parents) {
                if (p.on(date) && !out.contains(p.id())) {
                    out.add(p.id());
                }
            }
            return out;
        }

        /** The parent body id on {@code date}, or null. */
        public String parentOn(LocalDate date) {
            for (Parent p : parents) {
                if (p.on(date)) {
                    return p.id();
                }
            }
            return null;
        }
    }

    /** The meeting constants (all placeholder, D30). Levels 0..1, 0.5 = the era baseline. */
    public record Constants(double formation, double urgent, int streakMonths, int streakWindow,
            int streakWindowMonths, int boundSeasons, int lawsPerBodyYear, double returnBonus, double voteBand,
            double ownState, double conservatism, double narrowly) {
    }

    /**
     * W-07 stance and adaptation numbers (placeholder, D30): {@code outlook}: association seat id to pressure word to the
     * seat's lean (+ favours a law on that pressure, - resists it); {@code purchaseLagMonths}: the longest a poorest
     * club waits to buy a T invention; {@code roughPlayEase}: how much rougher play eases once a keeper-charge law holds.
     */
    public record Tuning(Map<String, Map<String, Double>> outlook, int purchaseLagMonths, double roughPlayEase) {

        public double outlook(String seat, String word) {
            Map<String, Double> m = outlook.get(seat);
            Double v = m == null ? null : m.get(word);
            return v == null ? 0 : v;
        }
    }

    public static final Tuning NO_TUNING = new Tuning(Map.of(), 24, 0.5);

    /** The design's numbers (WORLD_SETTINGS 4.4, D63 Q3), used when no file is loaded. */
    public static final Constants DEFAULTS = new Constants(0.60, 0.80, 3, 12, 10, 8, 3, 0.05, 0.25, 0.10, 0.05, 0.05);

    public static final String BODIES = "gamedata/core/era/bodies.json";
    public static final String CONSTANTS = "gamedata/core/era/livinghistory.json";

    private static volatile LivingHistoryData shipped;

    private final Map<String, Body> bodies;
    private final Constants constants;
    private final Tuning tuning;
    /** W65-04: the dated names of the bodies that have a {@code nameHistory}, by body id. */
    private final Map<String, List<CountryName>> names;

    public LivingHistoryData(Map<String, Body> bodies, Constants constants) {
        this(bodies, constants, null);
    }

    public LivingHistoryData(Map<String, Body> bodies, Constants constants, Tuning tuning) {
        this(bodies, constants, tuning, Map.of());
    }

    public LivingHistoryData(Map<String, Body> bodies, Constants constants, Tuning tuning,
            Map<String, List<CountryName>> names) {
        this.tuning = tuning == null ? NO_TUNING : tuning;
        this.bodies = Collections.unmodifiableMap(new LinkedHashMap<>(bodies));
        this.constants = constants == null ? DEFAULTS : constants;
        this.names = names == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(names));
    }

    /**
     * W65-04 (D73, WORLD_1965 4.2): the name body {@code id} bore on {@code date} (its {@code nameHistory}, same rule
     * as a country's: the AAFL of 1893 is the Asociacion del Futbol Argentino from 1934), else its {@code name}; null
     * for an unknown body. Nothing in gameplay reads it yet.
     */
    public String nameOn(String id, LocalDate date) {
        Body b = body(id);
        if (b == null) {
            return null;
        }
        List<CountryName> dated = names.get(id);
        return dated == null || date == null ? b.name() : CountryName.nameOn(dated, date.toString(), b.name());
    }

    /** FIX-REV3-ARG: whether body {@code id} has a {@code nameHistory} (its dated names are real names, not a label) */
    public boolean hasDatedNames(String id) {
        return id != null && names.containsKey(id);
    }

    /** The body that decides events of {@code authority}, or null (that authority decides on its dates). */
    public Body body(String authority) {
        return authority == null ? null : bodies.get(authority);
    }

    /** Every body, in file order. */
    public List<Body> bodies() {
        return new ArrayList<>(bodies.values());
    }

    /** The bodies that sit once a year (GBH-02: a body with no {@code meets} never holds a meeting). */
    public List<Body> meetingBodies() {
        List<Body> out = new ArrayList<>();
        for (Body b : bodies.values()) {
            if (b.meets()) {
                out.add(b);
            }
        }
        return out;
    }

    /** The body that holds {@code power} in {@code country} on {@code date}: the first alive one (file order), or null. */
    public Body owner(String power, String country, LocalDate date) {
        return owner(power, country, date, id -> com.rndmodgames.futtoboru.system.DatabaseLoader.getInstance().getCountryByDataId(id));
    }

    /** FU-SUCCESSOR: {@link #owner(String, String, LocalDate)} where a body of an ended state reads as its successor ({@link StatesByDate#countryIdOn}). */
    public Body owner(String power, String country, LocalDate date,
            java.util.function.Function<String, com.rndmodgames.futtoboru.data.Country> lookup) {
        for (Body b : bodies.values()) {
            if ((country == null || b.country() == null || country.equals(StatesByDate.countryIdOn(b.country(), date, lookup)))
                    && b.powersOn(date).contains(power)) {
                return b;
            }
        }
        return null;
    }

    /**
     * GBH-04, the power router: the body that decides {@code e} on {@code date}: the holder of the event's {@code power}
     * in its country, else (no power, or no holder) the body of its {@code authority}, which stays the sourced owner.
     */
    public Body ownerOf(EraProfile.Event e, LocalDate date) {
        if (e.power() != null) {
            // FIX-RED502: an event without a country list stays in its own authority's country (W65-04 gave foreign
            // associations powers; "any holder" handed English events to the KNVB)
            Body own = body(e.authority());
            String country = e.countries().size() == 1 ? e.countries().get(0) : own == null ? null : own.country();
            Body b = owner(e.power(), country, date);
            if (b != null) {
                return b;
            }
        }
        return body(e.authority());
    }

    public Constants constants() {
        return constants;
    }

    public Tuning tuning() {
        return tuning;
    }

    /** The shipped core files from the classpath (once). */
    public static LivingHistoryData loadDefault() {
        LivingHistoryData d = shipped;
        if (d == null) {
            String b = read(BODIES);
            String c = read(CONSTANTS);
            d = parse(b == null ? List.of() : List.of(b), c);
            shipped = d;
        }
        return d;
    }

    /**
     * @param bodiesJson    every {@code era/bodies.json}, in pack order
     * @param constantsJson the last {@code era/livinghistory.json}, or null for {@link #DEFAULTS}
     */
    public static LivingHistoryData parse(List<String> bodiesJson, String constantsJson) {
        Map<String, Body> out = new LinkedHashMap<>();
        Map<String, List<CountryName>> names = new LinkedHashMap<>();
        for (String text : bodiesJson) {
            JsonValue root = new JsonReader().parse(text);
            for (JsonValue b = root.get("bodies").child; b != null; b = b.next) {
                Body body = body(b);
                out.put(body.id(), body);
                names.remove(body.id()); // a later pack's body replaces the names too
                if (b.has("nameHistory")) {
                    List<CountryName> dated = new ArrayList<>();
                    for (JsonValue n = b.get("nameHistory").child; n != null; n = n.next) {
                        dated.add(new CountryName(n.getString("from"), n.getString("until", null), n.getString("name")));
                    }
                    names.put(body.id(), Collections.unmodifiableList(dated));
                }
            }
        }
        JsonValue c = constantsJson == null ? null : new JsonReader().parse(constantsJson);
        return new LivingHistoryData(out, c == null ? null : constants(c), c == null ? null : tuning(c), names);
    }

    private static LocalDate date(JsonValue v, String key) {
        String s = v.getString(key, null);
        return s == null || s.isBlank() ? null : LocalDate.parse(s);
    }

    /** ASM-01: an office row with its optional electorate, terms, mayHoldWith and generatedHolderFrom. */
    private static Office office(JsonValue o) {
        List<Electorate> electorate = new ArrayList<>();
        if (o.has("electorate")) {
            for (JsonValue e = o.get("electorate").child; e != null; e = e.next) {
                List<Voter> voters = new ArrayList<>();
                for (JsonValue v = e.get("voters").child; v != null; v = v.next) {
                    voters.add(new Voter(v.getString("kind"), v.getString("of", null), v.getDouble("weight", 1)));
                }
                electorate.add(new Electorate(date(e, "from"), date(e, "until"), voters, e.getDouble("majority", 0),
                        e.getDouble("quorum", 0)));
            }
        }
        List<Term> terms = new ArrayList<>();
        if (o.has("terms")) {
            for (JsonValue t = o.get("terms").child; t != null; t = t.next) {
                terms.add(new Term(date(t, "from"), date(t, "until"), t.getInt("years")));
            }
        }
        List<String> with = new ArrayList<>();
        if (o.has("mayHoldWith")) {
            for (JsonValue w = o.get("mayHoldWith").child; w != null; w = w.next) {
                with.add(w.asString());
            }
        }
        List<Holder> holders = new ArrayList<>();
        if (o.has("holders")) {
            for (JsonValue h = o.get("holders").child; h != null; h = h.next) {
                holders.add(new Holder(h.getString("name"), date(h, "from"), date(h, "until"),
                        h.getString("person", null)));
            }
        }
        return new Office(o.getString("id"), o.getInt("seats", 0), electorate, terms, with,
                date(o, "generatedHolderFrom"), holders);
    }

    private static Body body(JsonValue b) {
        String meets = b.getString("meets", null);
        List<Member> members = new ArrayList<>();
        if (b.has("members")) {
            for (JsonValue m = b.get("members").child; m != null; m = m.next) {
                members.add(new Member(m.getString("id"), m.getDouble("weight", 1), date(m, "from"), date(m, "until")));
            }
        }
        List<Parent> parents = new ArrayList<>();
        if (b.has("parents")) {
            for (JsonValue p = b.get("parents").child; p != null; p = p.next) {
                parents.add(new Parent(p.getString("id"), date(p, "from"), date(p, "until")));
            }
        }
        List<Power> powers = new ArrayList<>();
        if (b.has("powers")) {
            for (JsonValue p = b.get("powers").child; p != null; p = p.next) {
                powers.add(new Power(p.getString("power"), date(p, "from"), date(p, "until"),
                        p.getString("note", null)));
            }
        }
        List<Office> offices = new ArrayList<>();
        if (b.has("offices")) {
            for (JsonValue o = b.get("offices").child; o != null; o = o.next) {
                offices.add(office(o));
            }
        }
        Founding founding = null;
        if (b.has("founding")) {
            JsonValue f = b.get("founding");
            founding = new Founding(date(f, "anchor"), f.getString("by", null), f.getString("pressure", null));
        }
        // "majority": a share, or {"default": share, "<power>": share...} (GOVERNING_BODIES 5.1)
        double majority;
        Map<String, Double> byPower = new LinkedHashMap<>();
        JsonValue mj = b.get("majority");
        if (mj != null && mj.isObject()) {
            majority = mj.getDouble("default");
            for (JsonValue e = mj.child; e != null; e = e.next) {
                if (!"default".equals(e.name())) {
                    byPower.put(e.name(), e.asDouble());
                }
            }
        } else {
            majority = b.getDouble("majority");
        }
        return new Body(b.getString("id"), b.getString("name"),
                meets == null ? 0 : Integer.parseInt(meets.substring(0, 2)),
                meets == null ? 0 : Integer.parseInt(meets.substring(3, 5)), LocalDate.parse(b.getString("from")),
                Collections.unmodifiableList(members), b.getString("memberClubs", null), b.getInt("seats", 1),
                majority, b.getString("country", null), b.getString("kind", null), b.getString("authority", null),
                Collections.unmodifiableList(parents), Collections.unmodifiableList(powers),
                Collections.unmodifiableList(offices), date(b, "dissolved"), founding,
                Collections.unmodifiableMap(byPower));
    }

    private static Tuning tuning(JsonValue c) {
        Map<String, Map<String, Double>> outlook = new LinkedHashMap<>();
        if (c.has("outlook")) {
            for (JsonValue a = c.get("outlook").child; a != null; a = a.next) {
                Map<String, Double> words = new LinkedHashMap<>();
                for (JsonValue w = a.child; w != null; w = w.next) {
                    words.put(w.name(), w.asDouble());
                }
                outlook.put(a.name(), words);
            }
        }
        return new Tuning(outlook, c.getInt("purchaseLagMonths", NO_TUNING.purchaseLagMonths()),
                c.getDouble("roughPlayEase", NO_TUNING.roughPlayEase()));
    }

    private static Constants constants(JsonValue c) {
        Constants d = DEFAULTS;
        return new Constants(c.getDouble("formation", d.formation()), c.getDouble("urgent", d.urgent()),
                c.getInt("streakMonths", d.streakMonths()), c.getInt("streakWindow", d.streakWindow()),
                c.getInt("streakWindowMonths", d.streakWindowMonths()), c.getInt("boundSeasons", d.boundSeasons()),
                c.getInt("lawsPerBodyYear", d.lawsPerBodyYear()), c.getDouble("returnBonus", d.returnBonus()),
                c.getDouble("voteBand", d.voteBand()), c.getDouble("ownState", d.ownState()),
                c.getDouble("conservatism", d.conservatism()), c.getDouble("narrowly", d.narrowly()));
    }

    private static String read(String path) {
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        if (cl == null) {
            cl = LivingHistoryData.class.getClassLoader();
        }
        try (InputStream in = cl.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }
}
