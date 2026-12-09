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
        for (Map.Entry<String, String> body : windows.bodyCountry().entrySet()) {
            for (NationalData.Window w : national.windows(body.getKey(), day)) {
                if (!(KIND_FRIENDLY.equals(w.kind()) || KIND_TOUR.equals(w.kind())) || !AwayWindows.inSlot(w, day)) {
                    continue;
                }
                NationalData.Window held = open.get(body.getValue());
                if (held == null || w.id().compareTo(held.id()) < 0) {
                    open.put(body.getValue(), w);
                }
            }
        }
        for (Map.Entry<String, NationalData.Window> side : open.entrySet()) {
            String country = side.getKey();
            if (busy.contains(country)) {
                continue;
            }
            NationalData.Window w = side.getValue();
            double p = Math.min(1.0, rate * Math.max(1, w.maxMatches()) / slotDays(w, day.getYear()));
            RandomSource r = root.fork("ai-window:" + country + ":" + day);
            if (r.nextDouble() >= p) {
                continue;
            }
            List<String> partners = new ArrayList<>();
            for (String other : open.keySet()) {
                if (!other.equals(country) && !busy.contains(other)) {
                    partners.add(other);
                }
            }
            if (partners.isEmpty()) {
                continue;
            }
            String other = partners.get(r.nextInt(partners.size()));
            boolean tour = KIND_TOUR.equals(w.kind());
            boolean hosts = !tour && r.nextBoolean(); // on a tour the arranging side travels to the other
            String home = hosts ? country : other;
            String away = hosts ? other : country;
            busy.add(country);
            busy.add(other);
            out.add(new CallUps.Fixture("ai-" + day + "-" + home + "-v-" + away, day, home, away, "",
                    tour ? KIND_TOUR : KIND_FRIENDLY));
        }
        return out;
    }

    /** The days of {@code year} the window's slot is open (at least 1). */
    private static int slotDays(NationalData.Window w, int year) {
        int n = 0;
        for (LocalDate d = LocalDate.of(year, 1, 1); d.getYear() == year; d = d.plusDays(1)) {
            if (w.from() != null && !d.isBefore(w.from()) && (w.until() == null || d.isBefore(w.until()))
                    && AwayWindows.inSlot(w, d)) {
                n++;
            }
        }
        return Math.max(1, n);
    }
}
