package com.rndmodgames.futtoboru.system.data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.badlogic.gdx.utils.JsonValue;

/**
 * NAT-01 (docs/design/NATIONAL_SIDES.md §6): the national-side data of {@code internationals/}: the tournaments
 * ({@code competitions.json}), who selects a country's side by date ({@code selection.json}) and the sides themselves
 * ({@code sides.json}). Data only for now: NAT-02 (call-up windows) and NAT-03 (selection by era) read it. The
 * fixtures stay in {@code home_championship.json} ({@code CallUps} reads them); the checks are validate.py's.
 */
public final class NationalData {

    /** A tournament shape: {@code kind} round-robin, tournament or knockout; {@code until} 0 = still running. */
    public record Competition(String id, String name, String kind, int from, int until, int sides, int groups,
            int pointsForWin, List<String> tieBreaks, List<CountryName> nameHistory, Rules rules, String body,
            List<Block> format, List<Block> entry) {

        /** H-14d: the name the competition bore on a day (the period name; {@code name} when no dated name covers it). */
        public String nameOn(LocalDate day) {
            return day == null ? name : CountryName.nameOn(nameHistory, day.toString(), name);
        }
    }

    /**
     * H-14d: a tournament's call-up and format rules, from its competition record (a missing field takes the
     * placeholder default, D30): days of notice before the opening day, men in a squad, men who play, men by line
     * (goal, back, half, forward), reputation gain on return by finish (winners, finalists, semi-finalists,
     * quarter-finalists, others), and whether a level final is replayed.
     */
    public record Rules(int noticeDays, int squad, int players, int[] quota, int[] gain, boolean finalReplay,
            boolean knockoutReplay) {

        /** the rules without a knock-out replay (NATARG-16: a level tie goes to lots unless the data says replay) */
        public Rules(int noticeDays, int squad, int players, int[] quota, int[] gain, boolean finalReplay) {
            this(noticeDays, squad, players, quota, gain, finalReplay, false);
        }

        /** NATARG-16: true when a tie level after extra time at {@code stage} is played again before lots are drawn. */
        public boolean replays(String stage) {
            return knockoutReplay || finalReplay && "final".equals(stage);
        }

        public static final Rules DEFAULT = new Rules(7, 22, 11, new int[] { 3, 7, 6, 6 }, new int[] { 8, 6, 4, 3, 2 },
                false);
    }

    /**
     * NAT-02: a dated {@code format} or {@code entry} block of a tournament ({@code from} inclusive, {@code until}
     * exclusive, null = open); {@code fields} holds the block as written (sides, groups, slots, ...), read by NAT-11.
     */
    public record Block(LocalDate from, LocalDate until, JsonValue fields) {
    }

    /** NAT-02: one edition: a sourced draw ({@code finals}: group to sides) or slots by body + a seeded draw. */
    public record Edition(String id, String tournament, List<String> hosts, LocalDate opens, LocalDate closes,
            Map<String, Integer> qualifying, Map<String, List<String>> finals, boolean seeded, Integer seed) {
    }

    /** NAT-02: a dated slot in which a body may play friendlies or tour; empty {@code months} = {@code dates} apply. */
    public record Window(String id, String body, LocalDate from, LocalDate until, String kind, List<Integer> months,
            List<String> dates, int assembleDays, int releaseDays, int maxMatches, String confederation,
            int gapNearDays, int gapFarDays, int freezeDays) {

        /** The window without travel numbers (they take the placeholder defaults of {@code AiWindows}). */
        public Window(String id, String body, LocalDate from, LocalDate until, String kind, List<Integer> months,
                List<String> dates, int assembleDays, int releaseDays, int maxMatches, String confederation) {
            this(id, body, from, until, kind, months, dates, assembleDays, releaseDays, maxMatches, confederation, 0, 0, 0);
        }

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (until == null || day.isBefore(until));
        }
    }

    /** NAT-02: one national post of a body: role, how many, who appoints, contract length (0 = none given). */
    public record Post(String role, int count, String appointedBy, int contractMonths) {
    }

    /** NAT-02: a body's national job from a day: posts, budget per year ({@code currency} null = none), the rules. */
    public record Posts(String id, String body, LocalDate from, LocalDate until, List<Post> posts, String currency,
            double perYear, List<String> covers, String dualRole, String friendlyRule, double travelNear,
            double travelFar, List<String> conflicts) {

        /** the row without the ASM-11 office conflicts */
        public Posts(String id, String body, LocalDate from, LocalDate until, List<Post> posts, String currency,
                double perYear, List<String> covers, String dualRole, String friendlyRule, double travelNear,
                double travelFar) {
            this(id, body, from, until, posts, currency, perYear, covers, dualRole, friendlyRule, travelNear,
                    travelFar, List.of());
        }

        /** the row without travel costs (NAT-02 shape) */
        public Posts(String id, String body, LocalDate from, LocalDate until, List<Post> posts, String currency,
                double perYear, List<String> covers, String dualRole, String friendlyRule) {
            this(id, body, from, until, posts, currency, perYear, covers, dualRole, friendlyRule, 0, 0);
        }

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (until == null || day.isBefore(until));
        }
    }

    /**
     * NAT-02: the selection rule fields: league stops by match kind, per-club cap (0 = none), squad size by kind,
     * quota by line (null = none), eligibility, may-refuse, match fee ({@code feeCurrency} null = none), amateurs only.
     */
    public record SelectionRules(List<String> leagueStopKinds, int perClub, Map<String, Integer> squads, int[] quota,
            List<String> eligibility, boolean playerMayRefuse, double matchFee, String feeCurrency,
            boolean amateurOnly, double amateurBonus, boolean sfaBan) {

        public static final SelectionRules NONE = new SelectionRules(List.of(), 0, Map.of(), null, List.of(), false,
                0, null, false, 0, false);

        /** @return the side size for this match kind, or {@code fallback} when the row names none */
        public int squad(String kind, int fallback) {
            return squads.getOrDefault(kind, fallback);
        }
    }

    /** Who selects a country's side from {@code from} (inclusive) to {@code until} (exclusive, null = open). */
    public record Selection(String id, String country, LocalDate from, LocalDate until, String mode, String person,
            boolean clubMustRelease, boolean leagueStops, boolean picksAbroad, SelectionRules rules) {

        boolean covers(LocalDate day) {
            return !day.isBefore(from) && (until == null || day.isBefore(until));
        }
    }

    /** NAT-D-CONF: a spell of a side in a confederation; no {@code from} = since the side began, no {@code until} = open. */
    public record Membership(String id, LocalDate from, LocalDate until) {
    }

    /** A side: {@code tier} 1 to 4, {@code strength} 0 to 1, the T4 standing squad as person ids. */
    public record Side(String id, String country, int tier, double strength, List<String> colours,
            List<String> homeGrounds, List<String> standingSquad, List<CountryName> nameHistory, LocalDate from,
            List<Membership> confederations) {

        /** The confederation the side belonged to on a day (dated rows, `until` exclusive); null when it had none. */
        public String confederationOn(LocalDate day) {
            if (confederations == null || day == null) {
                return null;
            }
            for (Membership m : confederations) {
                if ((m.from() == null || !day.isBefore(m.from())) && (m.until() == null || day.isBefore(m.until()))) {
                    return m.id();
                }
            }
            return null;
        }

        /** NAT-24b: true when the side had played its first international by {@code day} (no `from`: always). */
        public boolean existsOn(LocalDate day) {
            return from == null || day == null || !day.isBefore(from);
        }

        /** NAT-D-ROI: the name the side bore on a day; null when the record carries no dated names. */
        public String nameOn(LocalDate day) {
            return nameHistory == null || nameHistory.isEmpty() || day == null ? null
                    : CountryName.nameOn(nameHistory, day.toString(), null);
        }
    }

    /**
     * NAT-ARG67: a man the sourced line-ups of a side printed. {@code person} is his own record; {@code link} (may be
     * null) the club man's data id the research LINKED him to by a printed link (never by name). He is in the call-up
     * pool from {@code from} to {@code until}; {@code firstCap}/{@code lastCap} are the printed caps.
     */
    public record Capped(String id, String country, String person, String link, String club, LocalDate from,
            LocalDate until, int caps, LocalDate firstCap, LocalDate lastCap) {

        public boolean activeOn(LocalDate day) {
            return day != null && !day.isBefore(from) && !day.isAfter(until);
        }
    }

    /** NAT-ARG67: a printed line-up, history only (no result is kept, D17): its men are {@link Capped} ids. */
    public record Lineup(String id, String country, LocalDate date, String opponent, String competition, String venue,
            List<String> xi, List<String> subs) {
    }

    private final Map<String, List<Capped>> capped = new LinkedHashMap<>();
    private final Map<String, List<Lineup>> lineups = new LinkedHashMap<>();
    private final Map<String, Competition> competitions = new LinkedHashMap<>();
    private final Map<String, List<Selection>> selections = new LinkedHashMap<>();
    private final Map<String, Side> sides = new LinkedHashMap<>();
    private final Map<String, Edition> editions = new LinkedHashMap<>();
    private final Map<String, List<Window>> windows = new LinkedHashMap<>();
    private final Map<String, List<Window>> confederationWindows = new LinkedHashMap<>();
    private final Map<String, List<Posts>> posts = new LinkedHashMap<>();

    private NationalData() {
    }

    /** The last data read and what it gave; {@link GameData#keyOf}: never the data itself. */
    private record Read(Object key, NationalData national) {
    }

    private static volatile Read last;

    /**
     * @return the national-side data of every loaded pack (a later pack's record with the same id is a second row),
     *         read once per loaded data: the tournaments ask for it several times a day, and each time read every record
     */
    public static NationalData of(GameData data) {
        Read r = last;
        Object key = GameData.keyOf(data);
        if (r == null || key == null || r.key() != key) {
            r = new Read(key, read(data));
            last = r;
        }
        return r.national();
    }

    private static NationalData read(GameData data) {
        NationalData out = new NationalData();
        for (DataRecord r : data.records("international_competition", null)) {
            out.competitions.put(r.str("id"), new Competition(r.str("id"), r.str("name", r.str("id")), r.str("kind", ""),
                    r.integer("from") == null ? 0 : r.integer("from"),
                    r.integer("until") == null ? 0 : r.integer("until"),
                    r.integer("sides") == null ? 0 : r.integer("sides"),
                    r.integer("groups") == null ? 1 : r.integer("groups"),
                    r.integer("pointsForWin") == null ? 2 : r.integer("pointsForWin"), r.strs("tieBreaks"),
                    data.countryNames(r), rules(r), r.str("body"), blocks(r.raw("format")), blocks(r.raw("entry"))));
        }
        for (DataRecord r : data.records("national_selection", null)) {
            String until = r.str("until");
            out.selections.computeIfAbsent(r.str("country"), k -> new ArrayList<>()).add(new Selection(r.str("id"),
                    r.str("country"), day(r.str("from")), until == null ? null : day(until), r.str("mode", ""),
                    r.str("person"), r.bool("clubMustRelease", false), r.bool("leagueStops", false),
                    r.bool("picksAbroad", true), selectionRules(r)));
        }
        for (DataRecord r : data.records("tournament_edition", null)) {
            Map<String, Integer> qualifying = new LinkedHashMap<>();
            for (JsonValue x = child(r.raw("qualifying")); x != null; x = x.next) {
                qualifying.put(x.getString("body"), x.getInt("count", 0));
            }
            Map<String, List<String>> finals = new LinkedHashMap<>();
            for (JsonValue x = child(r.raw("finals")); x != null; x = x.next) {
                List<String> teams = new ArrayList<>();
                for (JsonValue t = child(x.get("teams")); t != null; t = t.next) {
                    teams.add(t.asString());
                }
                finals.put(x.getString("group"), teams);
            }
            out.editions.put(r.str("id"), new Edition(r.str("id"), r.str("tournament"), r.strs("hosts"),
                    day(r.str("opens")), day(r.str("closes")), qualifying, finals, r.bool("seeded", false),
                    r.integer("seed")));
        }
        for (DataRecord r : data.records("national_window", null)) {
            List<Integer> months = new ArrayList<>();
            for (JsonValue m = child(r.raw("months")); m != null; m = m.next) {
                months.add(m.asInt());
            }
            String until = r.str("until");
            Window row = new Window(r.str("id"),
                    r.str("body"), day(r.str("from")), until == null ? null : day(until), r.str("kind"), months,
                    r.strs("dates"), r.integer("assembleDays"), r.integer("releaseDays"),
                    r.integer("maxMatches") == null ? 0 : r.integer("maxMatches"), r.str("confederation"),
                    r.integer("gapNearDays") == null ? 0 : r.integer("gapNearDays"),
                    r.integer("gapFarDays") == null ? 0 : r.integer("gapFarDays"),
                    r.integer("freezeDays") == null ? 0 : r.integer("freezeDays"));
            if (row.body() != null) {
                out.windows.computeIfAbsent(row.body(), k -> new ArrayList<>()).add(row);
            }
            if (row.confederation() != null) { // Q-NAT-9 A: a confederation's default window, for a side with none of its own
                out.confederationWindows.computeIfAbsent(row.confederation(), k -> new ArrayList<>()).add(row);
            }
        }
        for (DataRecord r : data.records("national_posts", null)) {
            List<Post> list = new ArrayList<>();
            for (JsonValue x = child(r.raw("posts")); x != null; x = x.next) {
                list.add(new Post(x.getString("id"), x.getInt("count", 1), x.getString("appointedBy"),
                        x.getInt("contractMonths", 0)));
            }
            JsonValue b = r.raw("budget");
            List<String> covers = new ArrayList<>();
            if (b != null) {
                for (JsonValue c = child(b.get("covers")); c != null; c = c.next) {
                    covers.add(c.asString());
                }
            }
            String until = r.str("until");
            out.posts.computeIfAbsent(r.str("body"), k -> new ArrayList<>()).add(new Posts(r.str("id"),
                    r.str("body"), day(r.str("from")), until == null ? null : day(until), list,
                    b == null ? null : b.getString("currency"), b == null ? 0 : b.getDouble("perYear", 0), covers,
                    r.str("dualRole"), r.str("friendlyRule"), b == null ? 0 : b.getDouble("travelNear", 0),
                    b == null ? 0 : b.getDouble("travelFar", 0), r.strs("conflicts")));
        }
        for (DataRecord r : data.records("national_side", null)) {
            out.sides.put(r.str("country"), new Side(r.str("id"), r.str("country"),
                    r.integer("tier") == null ? 0 : r.integer("tier"),
                    r.decimal("strength") == null ? 0 : r.decimal("strength").doubleValue(), r.strs("colours"),
                    r.strs("homeGrounds"), r.strs("standingSquad"), data.countryNames(r),
                    r.str("from") == null ? null : day(r.str("from")), memberships(r)));
        }
        for (DataRecord r : data.records("national_capped", null)) {
            out.capped.computeIfAbsent(r.str("country"), k -> new ArrayList<>()).add(new Capped(r.str("id"),
                    r.str("country"), r.ref("person"), linked(data, r.str("link")), r.str("club"), day(r.str("from")),
                    day(r.str("until")), r.integer("caps") == null ? 0 : r.integer("caps"), day(r.str("firstCap")),
                    day(r.str("lastCap"))));
        }
        for (DataRecord r : data.records("national_lineup", null)) {
            out.lineups.computeIfAbsent(r.str("country"), k -> new ArrayList<>()).add(new Lineup(r.str("id"),
                    r.str("country"), day(r.str("date")), r.str("opponent"), r.str("competition"), r.str("venue"),
                    r.strs("xi"), r.strs("subs")));
        }
        return out;
    }

    /** NAT-ARG67: the men of {@code country}'s sourced line-ups in the pool on {@code day} (empty when none). */
    public List<Capped> cappedOn(String country, LocalDate day) {
        List<Capped> out = new ArrayList<>();
        for (Capped c : capped.getOrDefault(country, List.of())) {
            if (c.activeOn(day)) {
                out.add(c);
            }
        }
        return out;
    }

    /** NAT-ARG67: the countries with sourced capped men. */
    public java.util.Set<String> cappedCountries() {
        return Collections.unmodifiableSet(capped.keySet());
    }

    /** NAT-ARG67: every sourced capped man of {@code country} (the data order). */
    public List<Capped> capped(String country) {
        return Collections.unmodifiableList(capped.getOrDefault(country, List.of()));
    }

    /**
     * NAT-ARG67b: how many printed line-ups (eleven and subs) up to and including {@code day} name the man with this
     * data id, as his own capped record ({@code person}) or as the club man a record links to ({@code link}); 0 for
     * any other man. Counted from the line-ups' dates only: a later cap is never shown.
     */
    public int sourcedCapsUpTo(String dataId, LocalDate day) {
        if (dataId == null || day == null) {
            return 0;
        }
        int n = 0;
        for (LocalDate d : capDates().getOrDefault(dataId, List.of())) {
            if (!d.isAfter(day)) {
                n++;
            }
        }
        return n;
    }

    private Map<String, List<LocalDate>> capDatesIndex;

    private synchronized Map<String, List<LocalDate>> capDates() {
        if (capDatesIndex == null) {
            Map<String, Capped> byId = new java.util.HashMap<>();
            for (List<Capped> list : capped.values()) {
                for (Capped c : list) {
                    byId.put(c.id(), c);
                }
            }
            // NATARG-10: one man may own several rows (a batch each): a match two batches print is one cap
            Map<String, java.util.TreeSet<LocalDate>> idx = new java.util.HashMap<>();
            for (List<Lineup> list : lineups.values()) {
                for (Lineup l : list) {
                    List<String> all = new ArrayList<>(l.xi());
                    all.addAll(l.subs());
                    for (String capId : new java.util.LinkedHashSet<>(all)) {
                        Capped c = byId.get(capId);
                        if (c == null) {
                            continue;
                        }
                        idx.computeIfAbsent(c.person(), k -> new java.util.TreeSet<>()).add(l.date());
                        if (c.link() != null) {
                            idx.computeIfAbsent(c.link(), k -> new java.util.TreeSet<>()).add(l.date());
                        }
                    }
                }
            }
            Map<String, List<LocalDate>> out = new java.util.HashMap<>();
            idx.forEach((man, days) -> out.put(man, List.copyOf(days)));
            capDatesIndex = out;
        }
        return capDatesIndex;
    }

    /** NAT-ARG67: the printed line-ups of {@code country} up to and including {@code day}, newest first. */
    public List<Lineup> lineupsUpTo(String country, LocalDate day) {
        List<Lineup> out = new ArrayList<>();
        for (Lineup l : lineups.getOrDefault(country, List.of())) {
            if (day == null || !l.date().isAfter(day)) {
                out.add(l);
            }
        }
        out.sort((a, b) -> b.date().compareTo(a.date()));
        return out;
    }

    private static JsonValue child(JsonValue array) {
        return array == null || !array.isArray() ? null : array.child;
    }

    private static List<Block> blocks(JsonValue array) {
        List<Block> out = new ArrayList<>();
        for (JsonValue b = child(array); b != null; b = b.next) {
            String until = b.getString("until", null);
            out.add(new Block(day(b.getString("from")), until == null ? null : day(until), b));
        }
        return Collections.unmodifiableList(out);
    }

    private static SelectionRules selectionRules(DataRecord r) {
        Map<String, Integer> squads = new LinkedHashMap<>();
        for (JsonValue x = child(r.raw("squads")); x != null; x = x.next) {
            squads.put(x.getString("kind"), x.getInt("size", 0));
        }
        JsonValue q = r.raw("quota");
        int[] quota = null;
        if (q != null && q.isArray()) {
            quota = new int[q.size];
            int i = 0;
            for (JsonValue x = q.child; x != null; x = x.next) {
                quota[i++] = x.asInt();
            }
        }
        return new SelectionRules(r.strs("leagueStopKinds"), r.integer("perClub") == null ? 0 : r.integer("perClub"),
                squads, quota, r.strs("eligibility"), r.bool("playerMayRefuse", false),
                r.decimal("matchFee") == null ? 0 : r.decimal("matchFee").doubleValue(), r.str("matchFeeCurrency"),
                r.bool("amateurOnly", false),
                r.decimal("amateurBonus") == null ? 0 : r.decimal("amateurBonus").doubleValue(),
                r.bool("sfaBan", false));
    }

    private static Rules rules(DataRecord r) {
        Rules d = Rules.DEFAULT;
        return new Rules(r.integer("noticeDays") == null ? d.noticeDays() : r.integer("noticeDays"),
                r.integer("squad") == null ? d.squad() : r.integer("squad"),
                r.integer("players") == null ? d.players() : r.integer("players"), ints(r, "quota", d.quota()),
                ints(r, "gain", d.gain()), r.bool("finalReplay", false), r.bool("knockoutReplay", false));
    }

    private static int[] ints(DataRecord r, String field, int[] fallback) {
        com.badlogic.gdx.utils.JsonValue v = r.raw(field);
        if (v == null || !v.isArray() || v.size != fallback.length) {
            return fallback;
        }
        int[] out = new int[v.size];
        int i = 0;
        for (com.badlogic.gdx.utils.JsonValue x = v.child; x != null; x = x.next) {
            out[i++] = x.asInt();
        }
        return out;
    }

    /** NATARG-10: a capped row's link as the man it is today (D108 links and aliases followed), else as printed */
    private static String linked(GameData data, String link) {
        String man = link == null ? null : data.resolve(GameData.PERSON, link);
        return man != null ? man : link;
    }

    /** yyyy, yyyy-mm or yyyy-mm-dd as the first day it names */
    private static LocalDate day(String s) {
        String[] p = s.split("-");
        return LocalDate.of(Integer.parseInt(p[0]), p.length > 1 ? Integer.parseInt(p[1]) : 1,
                p.length > 2 ? Integer.parseInt(p[2]) : 1);
    }

    public List<Competition> competitions() {
        return Collections.unmodifiableList(new ArrayList<>(competitions.values()));
    }

    /** @return the competition with this id, or null */
    public Competition competition(String id) {
        return competitions.get(id);
    }

    /** @return the selection row of this country that covers the day, or null (the caller's default applies) */
    public Selection selection(String country, LocalDate day) {
        for (Selection s : selections.getOrDefault(country, Collections.emptyList())) {
            if (s.covers(day)) {
                return s;
            }
        }
        return null;
    }

    /** @return the edition with this id, or null (NAT-02) */
    public Edition edition(String id) {
        return editions.get(id);
    }

    /** @return the editions of a tournament, in file order (NAT-02) */
    public List<Edition> editions(String tournament) {
        List<Edition> out = new ArrayList<>();
        for (Edition e : editions.values()) {
            if (e.tournament().equals(tournament)) {
                out.add(e);
            }
        }
        return out;
    }

    /** @return the windows of a body that cover the day (NAT-02) */
    public List<Window> windows(String body, LocalDate day) {
        List<Window> out = new ArrayList<>();
        for (Window w : windows.getOrDefault(body, Collections.emptyList())) {
            if (w.covers(day)) {
                out.add(w);
            }
        }
        return out;
    }

    private static List<Membership> memberships(DataRecord r) {
        List<Membership> out = new ArrayList<>();
        for (JsonValue m = child(r.raw("confederations")); m != null; m = m.next) {
            String from = m.getString("from", null);
            String until = m.getString("until", null);
            out.add(new Membership(m.getString("id"), from == null ? null : day(from), until == null ? null : day(until)));
        }
        return out;
    }

    /**
     * @return whether the body has a window row of {@code kind} in the calendar year of {@code day}: its own rows win
     *         over the defaults for every year they span (a year with rows but none open that day has no defaults)
     */
    public boolean hasWindows(String body, String kind, LocalDate day) {
        for (Window w : windows.getOrDefault(body, Collections.emptyList())) {
            if (kind.equals(w.kind()) && w.from().getYear() <= day.getYear()
                    && (w.until() == null || w.until().getYear() >= day.getYear())) {
                return true;
            }
        }
        return false;
    }

    /**
     * NATARG-08: the matches a body's own friendly and tour window rows allow in the calendar year of {@code day}
     * (the sum of their {@code maxMatches}).
     */
    public int ownMatchesInYear(String body, LocalDate day) {
        int n = 0;
        for (Window w : windows.getOrDefault(body, Collections.emptyList())) {
            if (("friendly".equals(w.kind()) || "tour".equals(w.kind())) && w.from().getYear() <= day.getYear()
                    && (w.until() == null || w.until().getYear() >= day.getYear())) {
                n += Math.max(1, w.maxMatches());
            }
        }
        return n;
    }

    /** @return the confederation's default windows that cover the day (Q-NAT-9 A, placeholder rows) */
    public List<Window> confederationWindows(String confederation, LocalDate day) {
        List<Window> out = new ArrayList<>();
        for (Window w : confederationWindows.getOrDefault(confederation, Collections.emptyList())) {
            if (w.covers(day)) {
                out.add(w);
            }
        }
        return out;
    }

    /** @return the body's national job row that covers the day, or null (NAT-02) */
    public Posts posts(String body, LocalDate day) {
        for (Posts p : posts.getOrDefault(body, Collections.emptyList())) {
            if (p.covers(day)) {
                return p;
            }
        }
        return null;
    }

    /** @return the country's side, or null */
    public Side side(String country) {
        return sides.get(country);
    }

    public List<Side> sides() {
        return Collections.unmodifiableList(new ArrayList<>(sides.values()));
    }
}
