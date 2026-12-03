package com.rndmodgames.futtoboru.autotest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.rndmodgames.futtoboru.autotest.LoopProbe.Event;
import com.rndmodgames.futtoboru.autotest.LoopProbe.Kind;

/** LP-01: the loop probe over a hand-made list of events. */
class LoopProbeTest {

    private static void decide(List<Event> out, LocalDate d, String type) {
        out.add(new Event(d, Kind.OFFERED, type));
        out.add(new Event(d, Kind.TAKEN, type));
    }

    @Test
    void countsDeadRunsAndWeeks() {
        // 1888-09-03 is a Monday; four whole weeks to 09-30
        LocalDate from = LocalDate.of(1888, 9, 3);
        LocalDate to = LocalDate.of(1888, 9, 30);
        List<Event> ev = new ArrayList<>();
        decide(ev, from, "draw");
        decide(ev, from, "teamsheet");
        ev.add(new Event(from.plusDays(1), Kind.INFO, "letter"));
        decide(ev, from.plusDays(2), "offer");
        decide(ev, from.plusDays(20), "teamsheet"); // 09-23
        Map<LocalDate, Long> ms = Map.of(from, 70L, from.plusDays(1), 30L);

        LoopProbe.Result r = LoopProbe.analyse("1888-89", ev, from, to, ms);
        assertEquals(28, r.days);
        assertEquals(4, r.offered);
        assertEquals(4, r.taken);
        assertEquals(1, r.info);
        assertEquals(25, r.deadDays); // an informational letter is not a decision
        assertEquals(4, r.weeks.size());
        assertEquals(3, r.weeks.get(0).offered());
        assertEquals(1, r.weeks.get(2).offered());
        assertEquals(100, r.weeks.get(0).millis());
        assertEquals(0, r.min);
        assertEquals(3, r.max);
        assertEquals(1.0, r.mean, 1e-9);
        assertEquals(from, r.busiest.monday());
        assertEquals(Map.of("draw", 1, "teamsheet", 2, "offer", 1), r.offeredByType);
        assertNotNull(r.longestDeadRun);
        assertEquals(LocalDate.of(1888, 9, 6), r.longestDeadRun.from());
        assertEquals(LocalDate.of(1888, 9, 22), r.longestDeadRun.to());
        assertEquals(17, r.longestDeadRun.days());
        assertTrue(r.flags.stream().anyMatch(f -> f.contains("longest dead run 17")), r.flags.toString());
        assertTrue(r.flags.stream().noneMatch(f -> f.contains("week of")));
        assertTrue(r.lines().stream().allMatch(l -> l.startsWith("loop 1888-89")));
    }

    @Test
    void flagsBusyWeekAndEmptyMonth() {
        LocalDate from = LocalDate.of(1888, 10, 1); // a Monday
        LocalDate to = LocalDate.of(1888, 10, 31); // a whole month
        List<Event> ev = new ArrayList<>();
        for (int i = 0; i < LoopProbe.MAX_DECISIONS_PER_WEEK + 1; i++) {
            decide(ev, from.plusDays(i % 7), "offer");
        }
        LoopProbe.Result busy = LoopProbe.analyse("busy", ev, from, to, Map.of());
        assertTrue(busy.flags.stream().anyMatch(f -> f.contains("week of 1888-10-01")), busy.flags.toString());
        assertTrue(busy.flags.stream().noneMatch(f -> f.contains("month")));

        LoopProbe.Result empty = LoopProbe.analyse("empty", List.of(new Event(from, Kind.OFFERED, "draw")), from, to,
                Map.of());
        assertTrue(empty.flags.stream().anyMatch(f -> f.contains("month 1888-10 has 1 decisions")),
                empty.flags.toString());
        assertEquals(30, empty.longestDeadRun.days());
    }

    @Test
    void noEventsIsOneDeadRun() {
        LocalDate from = LocalDate.of(1888, 9, 3);
        LoopProbe.Result r = LoopProbe.analyse("none", List.of(), from, from.plusDays(6), Map.of());
        assertEquals(7, r.deadDays);
        assertEquals(7, r.longestDeadRun.days());
        assertEquals(1, r.weeks.size());
        assertTrue(r.flags.isEmpty()); // a short run and no whole month
    }

    @Test
    void aPresentedAugustHasNoDeadRunOverTwoWeeks() {
        // FS-01: the pre-season items (register, training, friendlies, candidates, team sheet, reminder) are decisions
        LocalDate from = LocalDate.of(1888, 8, 1);
        LocalDate to = LocalDate.of(1888, 9, 1);
        List<Event> ev = new ArrayList<>();
        int[] days = { 1, 3, 5, 8, 11, 18, 24 };
        String[] types = { "register", "training", "friendlies", "candidates", "teamsheet", "friendlies", "reminder" };
        for (int i = 0; i < days.length; i++) {
            decide(ev, from.plusDays(days[i]), types[i]);
        }
        LoopProbe.Result r = LoopProbe.analyse("august", ev, from, to, Map.of());
        assertTrue(r.longestDeadRun.days() <= LoopProbe.MAX_DEAD_RUN_DAYS, r.longestDeadRun.toString());
        assertTrue(r.flags.stream().noneMatch(f -> f.contains("dead run")), r.flags.toString());
    }

    @Test
    void firstKickOffLine() {
        LocalDate from = LocalDate.of(1888, 8, 1);
        assertEquals("loop first kick-off: 38 days, 45 presses (1888-08-01..1888-09-08)",
                LoopProbe.firstKickOffLine(from, LocalDate.of(1888, 9, 8), 45));
        assertTrue(LoopProbe.firstKickOffLine(from, null, 3).contains("not reached"));
    }

    @Test
    void summaryCountsStopsAndReplyLettersInLeagueWeeks() {
        LocalDate from = LocalDate.of(1888, 9, 3); // a Monday; three whole weeks
        LocalDate to = LocalDate.of(1888, 9, 23);
        List<Event> ev = new ArrayList<>();
        decide(ev, from, "gate-price");
        decide(ev, from.plusDays(5), "match-sheet");
        ev.add(new Event(from.plusDays(5), Kind.STOP, "match_day"));
        ev.add(new Event(from.plusDays(2), Kind.STOP, "reply_needed"));
        ev.add(new Event(from.plusDays(2), Kind.REPLY, "injury"));
        ev.add(new Event(from.plusDays(3), Kind.INFO, "letter"));
        ev.add(new Event(from.plusDays(9), Kind.STOP, "important")); // week 2: no League match
        ev.add(new Event(from.plusDays(19), Kind.STOP, "match_day")); // week 3
        LoopProbe.Result r = LoopProbe.analyse("1888-89", ev, from, to, Map.of());
        assertEquals(4, r.stops);
        assertEquals(1, r.reply);
        assertEquals(Map.of("match_day", 2, "reply_needed", 1, "important", 1), r.stopsByKind);
        assertEquals(Map.of("injury", 1), r.replyByType);
        assertEquals(2, r.weeks.get(0).stops());
        assertEquals(1, r.weeks.get(0).reply());
        assertEquals(19, r.deadDays, "decisions on two days only; stops and letters are not decisions");

        LoopProbe.Summary s = LoopProbe.summary("default", r, List.of(from.plusDays(5), from.plusDays(19)));
        assertEquals(2, s.weeks());
        assertEquals(1.0, s.decisions(), 1e-9); // 2 then 0
        assertEquals(0, s.minDecisions());
        assertEquals(2, s.maxDecisions());
        assertEquals(1.5, s.stops(), 1e-9);
        assertEquals(1, s.minStops());
        assertEquals(1, s.replyTotal());
        assertEquals(0, s.emptyWeeks());
        assertEquals("| default | 2 | 1.0 | 0 | 2 | 1.5 | 1-2 | 0.5 | 0-1 | 0.5 |", s.row());
        assertEquals(0, LoopProbe.summary("none", r, List.of()).weeks());
    }

    @Test
    void decisionsPerWeekLine() {
        LocalDate from = LocalDate.of(1888, 9, 3); // a Monday; four whole weeks
        LocalDate to = LocalDate.of(1888, 9, 30);
        List<Event> ev = new ArrayList<>();
        decide(ev, from, "teamsheet");
        decide(ev, from.plusDays(1), "offer");
        decide(ev, from.plusDays(2), "friendlies");
        decide(ev, from.plusDays(8), "teamsheet"); // week 2: no League match
        decide(ev, from.plusDays(14), "teamsheet");
        LoopProbe.Result r = LoopProbe.analyse("1888-89", ev, from, to, Map.of());
        // League matches on the Saturdays of weeks 1 and 3
        String line = LoopProbe.decisionsPerWeekLine(r, List.of(from.plusDays(5), from.plusDays(19)));
        assertEquals("loop 1888-89: decisions per League week mean 2.0 min 1 max 3 over 2 weeks", line);
        assertTrue(LoopProbe.decisionsPerWeekLine(r, List.of()).contains("no League week"));
    }
}
