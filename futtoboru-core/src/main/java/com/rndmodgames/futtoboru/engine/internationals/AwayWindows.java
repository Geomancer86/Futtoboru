package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.data.DataRecord;
import com.rndmodgames.futtoboru.system.data.GameData;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-05 AWAY-WINDOW (docs/design/NATIONAL_SIDES.md 3, D88): how long a called-up man is away from his club, and the
 * days a stopping league keeps free, both read from data, every country alike (D80: no country or year in this code).
 *
 * <ul>
 * <li><b>Away window.</b> A man chosen for an international is away from {@code date - assemble} to
 * {@code date + release}. The days come from the match row ({@code assemble}/{@code release}, NAT-01), else from the
 * {@code windows.json} row of his country's body that covers the day (same kind first, {@code assembleDays}/
 * {@code releaseDays}, NAT-02), else from the placeholder defaults below (the match day alone, as before NAT-05).</li>
 * <li><b>League stops.</b> When the country's selection row on the match day stops the league for the match's kind
 * ({@code leagueStopKinds}; without them, {@code leagueStops}), the country's league keeps the away days free
 * ({@link #leagueStops}, read by {@code SeasonCalendar.leagueBlockedDates}). A country with no stopping row blocks
 * nothing, so its seeded schedules never move.</li>
 * </ul>
 */
public final class AwayWindows {

    /**
     * Placeholder (D30): assemble days when neither the match row nor a window row names them. Zero keeps the
     * pre-NAT-05 one-day call-up (and every seeded schedule) until research gives a body's real days (NAT-D-*).
     */
    static final int DEFAULT_ASSEMBLE_DAYS = 0;
    /** Placeholder (D30): release days when no row names them (see {@link #DEFAULT_ASSEMBLE_DAYS}). */
    static final int DEFAULT_RELEASE_DAYS = 0;

    /** The match kind of a row without a known {@code stage}: the international_match file is a championship. */
    static final String KIND_CHAMPIONSHIP = "home-championship";
    /** The match kind of a tournament fixture without a known {@code stage}. */
    static final String KIND_FINALS = "finals";

    /** A man's away days for one international: the first and last day he is with his country. */
    public record Span(LocalDate assemble, LocalDate release) {

        public boolean covers(LocalDate day) {
            return day != null && !day.isBefore(assemble) && !day.isAfter(release);
        }
    }

    /** One international as the windows see it: day, sides, kind and the match row's own days (null = not given). */
    record Match(LocalDate date, String home, String away, String kind, Integer assemble, Integer release) {
    }

    public static final AwayWindows NONE = new AwayWindows(null, Map.of(), List.of());

    private static Object cachedFor; // GameData.keyOf: never the data itself
    private static AwayWindows cached = NONE;
    private static AwayWindows override;

    private final NationalData national;
    private final Map<String, String> bodyCountry;
    private final List<Match> matches;
    private final Map<String, Set<LocalDate>> stops = new HashMap<>();

    private AwayWindows(NationalData national, Map<String, String> bodyCountry, List<Match> matches) {
        this.national = national;
        this.bodyCountry = bodyCountry;
        this.matches = matches;
    }

    /** Tests only: the windows {@link #current} returns instead of the loaded data's (null: back to the data). */
    public static synchronized void override(AwayWindows windows) {
        override = windows;
    }

    /** The windows of the loaded game data ({@link #NONE} when nothing is loaded). */
    public static synchronized AwayWindows current() {
        if (override != null) {
            return override;
        }
        DatabaseLoader db = DatabaseLoader.getInstance();
        GameData data = db != null ? db.getGameData() : null;
        if (data == null) {
            return NONE;
        }
        if (GameData.keyOf(data) != cachedFor) {
            cached = of(data);
            cachedFor = GameData.keyOf(data);
        }
        return cached;
    }

    /** @return the windows of a game data: its selection and window rows, bodies and internationals */
    public static AwayWindows of(GameData data) {
        Map<String, String> bodies = new TreeMap<>();
        for (DataRecord r : data.records("authority", null)) {
            if (r.str("id") != null && r.str("country") != null) {
                bodies.put(r.str("id"), r.str("country"));
            }
        }
        Set<String> kinds = GameData.enumValues("national_match_kind");
        List<Match> list = new ArrayList<>();
        for (DataRecord r : data.records("international_match", null)) {
            add(list, r, kinds, KIND_CHAMPIONSHIP);
        }
        for (DataRecord r : data.records("tournament_fixture", null)) {
            NationalData.Competition meta = r.str("competition") == null ? null : Tournament.meta(data, r.str("competition"));
            // NAT66B-07: a round-robin (the Home Championship) is a championship match, as its sibling rows are
            add(list, r, kinds, meta != null && "round-robin".equals(meta.kind()) ? KIND_CHAMPIONSHIP : KIND_FINALS);
        }
        return new AwayWindows(NationalData.of(data), bodies, Collections.unmodifiableList(list));
    }

    private static void add(List<Match> out, DataRecord r, Set<String> kinds, String fallbackKind) {
        String date = r.str("date");
        if (date == null || date.length() != 10 || r.str("home") == null || r.str("away") == null) {
            return; // a knockout slot row names no side until it is drawn: it stops no league by itself
        }
        String stage = r.str("stage");
        String kind = stage != null && kinds.contains(stage) ? stage : fallbackKind;
        out.add(new Match(LocalDate.parse(date), r.str("home"), r.str("away"), kind, r.integer("assemble"),
                r.integer("release")));
    }

    /** NAT-22: the match kind of a fixture (its row's stage; a friendly or tour by its competition; else a championship). */
    public String kindOf(CallUps.Fixture f) {
        Match m = match(f);
        if (m != null) {
            return m.kind();
        }
        String c = f.competition();
        return AiWindows.KIND_FRIENDLY.equals(c) || AiWindows.KIND_TOUR.equals(c) ? c : KIND_CHAMPIONSHIP;
    }

    /** @return the away days of {@code country}'s men for a fixture of {@code CallUps} (kind from its row) */
    public Span span(CallUps.Fixture f, String country) {
        Match m = match(f);
        return span(f.date(), country, m != null ? m.kind() : KIND_CHAMPIONSHIP, m != null ? m.assemble() : null,
                m != null ? m.release() : null);
    }

    /** @return the away days of {@code country}'s men for a match on {@code date} of {@code kind} */
    Span span(LocalDate date, String country, String kind, Integer assemble, Integer release) {
        NationalData.Window w = window(country, date, kind);
        int a = assemble != null ? assemble : w != null ? w.assembleDays() : DEFAULT_ASSEMBLE_DAYS;
        int r = release != null ? release : w != null ? w.releaseDays() : DEFAULT_RELEASE_DAYS;
        return new Span(date.minusDays(Math.max(0, a)), date.plusDays(Math.max(0, r)));
    }

    /** NAT-12: the national data of these windows (null for {@link #NONE}). */
    public NationalData national() {
        return national;
    }

    /** NAT-12: body id to country id. */
    public Map<String, String> bodyCountry() {
        return bodyCountry;
    }

    /** NAT-14b: body id to country id, for the job offers (empty when nothing is loaded). */
    public Map<String, String> bodyCountryMap() {
        return bodyCountry == null ? Map.of() : bodyCountry;
    }

    private Match match(CallUps.Fixture f) {
        for (Match m : matches) {
            if (m.date().equals(f.date()) && m.home().equals(f.home()) && m.away().equals(f.away())) {
                return m;
            }
        }
        return null;
    }

    /**
     * The window row of a body of {@code country} that covers the day (its {@code from}/{@code until}, and its
     * {@code months} or {@code dates}): one of the match's kind first, else the first in file order; null if none.
     */
    NationalData.Window window(String country, LocalDate day, String kind) {
        if (national == null || country == null) {
            return null;
        }
        NationalData.Window any = null;
        for (Map.Entry<String, String> body : bodyCountry.entrySet()) {
            if (!country.equals(body.getValue())) {
                continue;
            }
            for (NationalData.Window w : national.windows(body.getKey(), day)) {
                if (!inSlot(w, day)) {
                    continue;
                }
                if (w.kind() != null && w.kind().equals(kind)) {
                    return w;
                }
                if (any == null || w.id().compareTo(any.id()) < 0) {
                    any = w;
                }
            }
        }
        return any != null ? any : confederationWindow(country, day, kind);
    }

    /**
     * Q-NAT-9 A (D30): the default window of the side's confederation for a day (same kind first); only for a country
     * with no window row of its own, so a body's researched rows always win. Null when there is none.
     */
    NationalData.Window confederationWindow(String country, LocalDate day, String kind) {
        if (national == null || country == null || hasOwnFriendlyRows(country, day) && !sparseOwnRows(country, day)) {
            return null;
        }
        NationalData.Side side = national.side(country);
        String confederation = side == null || !side.existsOn(day) ? null : side.confederationOn(day);
        if (confederation == null) {
            return null; // no confederation that day (e.g. Israel 1974-94): no default windows
        }
        NationalData.Window any = null;
        for (NationalData.Window w : national.confederationWindows(confederation, day)) {
            if (!inSlot(w, day)) {
                continue;
            }
            if (w.kind() != null && w.kind().equals(kind)) {
                return w;
            }
            if (any == null || w.id().compareTo(any.id()) < 0) {
                any = w;
            }
        }
        return any;
    }

    /** NATARG-08 placeholder (D30): a year whose own window rows allow fewer matches than this is filled from the confederation. */
    static final int MIN_OWN_MATCHES = 6;

    /**
     * NATARG-08: whether the own friendly and tour rows of {@code country}'s bodies allow fewer than
     * {@link #MIN_OWN_MATCHES} matches in the year of {@code day}: the confederation's default window then also
     * fills the days outside its own rows, so a side with a few sourced dates still plays a year of friendlies.
     */
    boolean sparseOwnRows(String country, LocalDate day) {
        int n = 0;
        for (Map.Entry<String, String> body : bodyCountry.entrySet()) {
            if (country.equals(body.getValue())) {
                n += national.ownMatchesInYear(body.getKey(), day);
            }
        }
        return n < MIN_OWN_MATCHES;
    }

    /** Whether a body of {@code country} has a friendly or tour window row of its own that covers {@code day}. */
    boolean hasOwnFriendlyRows(String country, LocalDate day) {
        for (Map.Entry<String, String> body : bodyCountry.entrySet()) {
            if (country.equals(body.getValue()) && (national.hasWindows(body.getKey(), AiWindows.KIND_FRIENDLY, day)
                    || national.hasWindows(body.getKey(), AiWindows.KIND_TOUR, day))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The friendly or tour window open for {@code country} on {@code day}: the first of its own bodies' rows (lowest
     * id), else its confederation's default; null when none is open.
     */
    public NationalData.Window friendlyWindow(String country, LocalDate day) {
        if (national == null || country == null || day == null) {
            return null;
        }
        NationalData.Window held = null;
        for (Map.Entry<String, String> body : bodyCountry.entrySet()) {
            if (!country.equals(body.getValue())) {
                continue;
            }
            for (NationalData.Window w : national.windows(body.getKey(), day)) {
                if ((AiWindows.KIND_FRIENDLY.equals(w.kind()) || AiWindows.KIND_TOUR.equals(w.kind())) && inSlot(w, day)
                        && (held == null || w.id().compareTo(held.id()) < 0)) {
                    held = w;
                }
            }
        }
        if (held != null || hasOwnFriendlyRows(country, day) && !sparseOwnRows(country, day)) {
            return held;
        }
        NationalData.Window w = confederationWindow(country, day, AiWindows.KIND_FRIENDLY);
        return w != null && (AiWindows.KIND_FRIENDLY.equals(w.kind()) || AiWindows.KIND_TOUR.equals(w.kind())) ? w : null;
    }

    /**
     * FIX-NATREV-B (NATREV-01): whether {@code country} plays a sourced match that is no friendly or tour (a
     * championship, qualifier or finals match, from {@code international_match} or {@code tournament_fixture}) on a
     * day of {@code from} to {@code to}, both included.
     */
    public boolean playsTournamentWithin(String country, LocalDate from, LocalDate to) {
        for (Match m : matches) {
            if ((country.equals(m.home()) || country.equals(m.away())) && !m.date().isBefore(from) && !m.date().isAfter(to)
                    && !AiWindows.KIND_FRIENDLY.equals(m.kind()) && !AiWindows.KIND_TOUR.equals(m.kind())) {
                return true;
            }
        }
        return false;
    }

    /** FIX-NATREV-B: the confederation of {@code country}'s side on {@code day} (its region), null when none is known. */
    public String region(String country, LocalDate day) {
        NationalData.Side side = national == null || country == null ? null : national.side(country);
        return side == null || !side.existsOn(day) ? null : side.confederationOn(day);
    }

    /** Every country that can have a window: those of a body and those with a national side. */
    public Set<String> windowCountries() {
        Set<String> out = new TreeSet<>(bodyCountry.values());
        if (national != null) {
            for (NationalData.Side side : national.sides()) {
                out.add(side.country());
            }
        }
        return out;
    }

    static boolean inSlot(NationalData.Window w, LocalDate day) {
        if (w.months() != null && !w.months().isEmpty()) {
            return w.months().contains(day.getMonthValue());
        }
        return w.dates() != null && w.dates().contains(day.toString());
    }

    /**
     * @return the days {@code country}'s league keeps free for its side's internationals: the away days of each
     *         match whose selection row stops the league for its kind; empty for a country with no stopping row
     */
    public synchronized Set<LocalDate> leagueStops(String country) {
        if (country == null || national == null) {
            return Set.of();
        }
        Set<LocalDate> out = stops.get(country);
        if (out != null) {
            return out;
        }
        Set<LocalDate> days = new TreeSet<>();
        for (Match m : matches) {
            if (!country.equals(m.home()) && !country.equals(m.away())) {
                continue;
            }
            if (!stops(national.selection(country, m.date()), m.kind())) {
                continue;
            }
            Span s = span(m.date(), country, m.kind(), m.assemble(), m.release());
            for (LocalDate d = s.assemble(); !d.isAfter(s.release()); d = d.plusDays(1)) {
                days.add(d);
            }
        }
        out = Collections.unmodifiableSet(days);
        stops.put(country, out);
        return out;
    }

    /** Whether a selection row stops the league for a match kind: by its kinds when it lists any, else its flag. */
    static boolean stops(NationalData.Selection row, String kind) {
        if (row == null) {
            return false;
        }
        List<String> stopKinds = row.rules() != null ? row.rules().leagueStopKinds() : List.of();
        return stopKinds != null && !stopKinds.isEmpty() ? stopKinds.contains(kind) : row.leagueStops();
    }
}
