package com.rndmodgames.futtoboru.engine.internationals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.NationalData;

/**
 * NAT-12 AI-WINDOWS (D88): the national sides nobody manages arrange friendlies and tours inside the dated
 * {@code windows.json} rows. On a day when the window of a side's body (kind {@code friendly} or {@code tour}) is open,
 * the side may arrange a match against another side whose body also has such a window open that day; the match
 * becomes an {@code international_match}-shaped {@link CallUps.Fixture} that {@link CallUps} calls the men up for
 * (NAT-05 away windows apply) and {@link InternationalPlay} plays. A day is a pure function of the game seed, the
 * country and the day (a named fork of its own stream: no club draw moves), so every day of the lookahead sees the same
 * fixtures. A side with a sourced fixture that day arranges nothing (no duplicates). Sides that cannot field a full
 * side simply do not play (InternationalPlay).
 */
public final class AiWindows {

    /** Window kinds a side may arrange matches in; also the fixture's competition. */
    public static final String KIND_FRIENDLY = "friendly";
    public static final String KIND_TOUR = "tour";

    /** Placeholder (D30): matches a side expects per window and year, times the window's {@code maxMatches} (min 1). */
    static final double RATE = 0.6;
    /** Days ahead of today whose fixtures call-ups must already see (notice days plus the longest assemble). */
    static final int LOOKAHEAD_DAYS = CallUps.NOTICE_DAYS + 14;

    /**
     * Placeholders (D30), read from the window row ({@code gapNearDays}, {@code gapFarDays}, {@code freezeDays}) when it
     * names them (FIX-NATREV-B, NATREV-01): days between a side's matches inside its own confederation, days after a
     * trip to another one (a multiple of the near gap), and the days before a tournament match of its own in which a
     * side may not travel (it may still host a warm-up).
     */
    static final int GAP_NEAR_DAYS = 4;
    static final int GAP_FAR_DAYS = 12;
    static final int FREEZE_DAYS = 30;

    private AiWindows() {
    }

    /** @return the AI fixtures of today and the next {@code days} days on the loaded data, sourced ones taking precedence */
    public static List<CallUps.Fixture> upcoming(SaveGame game, LocalDate from, int days, List<CallUps.Fixture> sourced) {
        if (game == null || from == null) {
            return List.of();
        }
        AwayWindows windows = AwayWindows.current();
        if (windows.national() == null) {
            return List.of();
        }
        RandomSource root = RandomSource.seeded(game.getSeed() == null ? 0L : game.getSeed());
        return upcoming(windows, root, from, days, sourced, RATE);
    }

    static List<CallUps.Fixture> upcoming(AwayWindows windows, RandomSource root, LocalDate from, int days,
            List<CallUps.Fixture> sourced, double rate) {
        List<CallUps.Fixture> out = new ArrayList<>();
        for (int i = 0; i <= days; i++) {
            out.addAll(on(windows, root, from.plusDays(i), sourced, rate));
        }
        return out;
    }

    /** The fixtures AI sides arrange for {@code day}. */
    static List<CallUps.Fixture> on(AwayWindows windows, RandomSource root, LocalDate day,
            List<CallUps.Fixture> sourced, double rate) {
        NationalData national = windows.national();
        List<CallUps.Fixture> out = new ArrayList<>();
        if (national == null) {
            return out;
        }
        Set<String> busy = new HashSet<>();
        for (CallUps.Fixture f : sourced) {
            if (f.date().equals(day)) {
                busy.add(f.home());
                busy.add(f.away());
            }
        }
        Map<String, NationalData.Window> open = new TreeMap<>();
        for (String country : windows.windowCountries()) {
            NationalData.Window w = windows.friendlyWindow(country, day);
            NationalData.Side side = national.side(country);
            if (w != null && (side == null || side.existsOn(day))) {
                open.put(country, w);
            }
        }
        int phase = root.fork("ai-grid").nextInt(GAP_FAR_DAYS * 4); // the days a match may fall on, the same for every side
        for (Map.Entry<String, NationalData.Window> side : open.entrySet()) {
            String country = side.getKey();
            if (busy.contains(country)) {
                continue;
            }
            NationalData.Window w = side.getValue();
            if (!onGrid(day, phase, near(w)) || tooCloseToSourced(sourced, country, day, near(w))) {
                continue;
            }
            double p = Math.min(1.0, rate * Math.max(1, w.maxMatches()) / Math.max(1, slotDays(w, day.getYear()) / near(w))); // only every near-gap day may hold a match
            RandomSource r = root.fork("ai-window:" + country + ":" + day);
            if (r.nextDouble() >= p) {
                continue;
            }
            boolean tour = KIND_TOUR.equals(w.kind());
            List<String> partners = new ArrayList<>();
            for (Map.Entry<String, NationalData.Window> o : open.entrySet()) {
                String c = o.getKey();
                if (!c.equals(country) && !busy.contains(c) && onGrid(day, phase, near(o.getValue()))
                        && !tooCloseToSourced(sourced, c, day, near(o.getValue()))
                        && (!tour || sameRegion(windows, country, c, day))) { // a tour stays in one region
                    partners.add(c);
                }
            }
            if (partners.isEmpty()) {
                continue;
            }
            String other = partners.get(r.nextInt(partners.size()));
            boolean hosts = !tour && r.nextBoolean(); // on a tour the arranging side travels to the other
            boolean far = !sameRegion(windows, country, other, day);
            // the travelling side: not inside the freeze before a tournament match of its own, and on the far grid after a far trip
            String traveller = hosts ? other : country;
            NationalData.Window tw = traveller.equals(country) ? w : open.get(traveller);
            if (!tour && frozen(windows, sourced, traveller, day, tw)) {
                hosts = !hosts; // a warm-up at home is allowed: the frozen side hosts
                traveller = hosts ? other : country;
                tw = traveller.equals(country) ? w : open.get(traveller);
            }
            if (frozen(windows, sourced, traveller, day, tw) || (far && !onGrid(day, phase, farGap(tw)))) {
                continue;
            }
            String home = hosts ? country : other;
            String away = hosts ? other : country;
            busy.add(country);
            busy.add(other);
            out.add(new CallUps.Fixture("ai-" + day + "-" + home + "-v-" + away, day, home, away, CallUps.groundOf(home),
                    tour ? KIND_TOUR : KIND_FRIENDLY));
        }
        return out;
    }

    static int nearGap(NationalData.Window w) {
        return near(w);
    }

    private static int near(NationalData.Window w) {
        return w.gapNearDays() > 0 ? w.gapNearDays() : GAP_NEAR_DAYS;
    }

    /** The far gap, a multiple of the near gap so the far grid lies on the near one. */
    static int farGap(NationalData.Window w) {
        int n = near(w);
        int f = w.gapFarDays() > 0 ? w.gapFarDays() : Math.max(GAP_FAR_DAYS, n);
        return Math.max(n, (f + n - 1) / n * n);
    }

    /** True when {@code day} is on the grid of {@code step} days every side shares: a side's matches fall {@code step} apart. */
    private static boolean onGrid(LocalDate day, int phase, int step) {
        return Math.floorMod(day.toEpochDay() - phase, step) == 0;
    }

    /** A sourced or arranged match of {@code country} fewer than {@code gap} days from {@code day}. */
    private static boolean tooCloseToSourced(List<CallUps.Fixture> sourced, String country, LocalDate day, int gap) {
        for (CallUps.Fixture f : sourced) {
            if ((country.equals(f.home()) || country.equals(f.away())) && !f.date().equals(day)
                    && Math.abs(f.date().toEpochDay() - day.toEpochDay()) < gap) {
                return true;
            }
        }
        return false;
    }

    private static boolean sameRegion(AwayWindows windows, String a, String b, LocalDate day) {
        String ra = windows.region(a, day);
        String rb = windows.region(b, day);
        return ra == null || rb == null || ra.equals(rb);
    }

    /** NATREV-01: {@code country} plays a tournament match of its own within the window's freeze days after {@code day}. */
    static boolean frozen(AwayWindows windows, List<CallUps.Fixture> sourced, String country, LocalDate day,
            NationalData.Window w) {
        int days = w != null && w.freezeDays() > 0 ? w.freezeDays() : FREEZE_DAYS;
        LocalDate to = day.plusDays(days);
        if (windows.playsTournamentWithin(country, day, to)) {
            return true;
        }
        for (CallUps.Fixture f : sourced) {
            if ((country.equals(f.home()) || country.equals(f.away())) && !f.date().isBefore(day) && !f.date().isAfter(to)
                    && !KIND_FRIENDLY.equals(f.competition()) && !KIND_TOUR.equals(f.competition())) {
                return true;
            }
        }
        return false;
    }

    /** The days of {@code year} the window's slot is open (at least 1). */
    private static int slotDays(NationalData.Window w, int year) {
        int n = 0;
        for (LocalDate d = LocalDate.of(year, 1, 1); d.getYear() == year; d = d.plusDays(1)) { // SEASON-WINDOW-OK: a calendar-year scan of national windows
            if (w.from() != null && !d.isBefore(w.from()) && (w.until() == null || d.isBefore(w.until()))
                    && AwayWindows.inSlot(w, d)) {
                n++;
            }
        }
        return Math.max(1, n);
    }
}
