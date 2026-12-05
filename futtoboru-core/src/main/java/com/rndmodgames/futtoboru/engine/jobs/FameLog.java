package com.rndmodgames.futtoboru.engine.jobs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.rndmodgames.futtoboru.data.Person;

/**
 * CAREER-02: why a secretary's standing moved. A compact log on {@link Person#getFameLog()}: one string per season or
 * event, {@code "year;change;reason,reason"} (year = the football year, change = the standing actually moved), the
 * last {@value #MAX} kept. Same for the player and every AI secretary (D31). Draw-free.
 */
public final class FameLog {

    /** lines kept */
    public static final int MAX = 12;

    /** the reasons (bundle suffix {@code fame_why_<reason>}) */
    public static final String FINISH_MET = "finish_met";
    public static final String FINISH_MISSED = "finish_missed";
    public static final String TITLE = "title";
    public static final String CUP_MET = "cup_met";
    public static final String CUP_MISSED = "cup_missed";
    public static final String BOOKS_MET = "books_met";
    public static final String BOOKS_MISSED = "books_missed";
    public static final String STEADY = "steady";
    public static final String DISMISSED = "dismissed";
    public static final String REELECTED = "reelected";
    public static final String IDLE = "idle";
    public static final String HISTORY = "history";

    /** one line of the log */
    public record Entry(int year, int change, List<String> reasons) {
    }

    private FameLog() {
    }

    /** appends a line (the oldest beyond {@link #MAX} go); an idle line merges into an idle line of the same year */
    public static void add(Person person, int year, int change, List<String> reasons) {
        if (person == null || reasons == null || reasons.isEmpty()) {
            return;
        }
        com.rndmodgames.futtoboru.engine.career.Spells.noteFame(person, year, reasons); // CAREER-08: honours, dismissal
        List<String> log = person.getFameLog();
        if (reasons.equals(List.of(IDLE)) && !log.isEmpty()) {
            Entry last = parse(log.get(log.size() - 1));
            if (last != null && last.year() == year && last.reasons().equals(reasons)) {
                log.set(log.size() - 1, format(year, last.change() + change, reasons));
                return;
            }
        }
        log.add(format(year, change, reasons));
        while (log.size() > MAX) {
            log.remove(0);
        }
    }

    /** @return his log, oldest first (unreadable lines skipped) */
    public static List<Entry> entries(Person person) {
        List<Entry> out = new ArrayList<>();
        if (person == null) {
            return out;
        }
        for (String s : person.getFameLog()) {
            Entry e = parse(s);
            if (e != null) {
                out.add(e);
            }
        }
        return out;
    }

    static String format(int year, int change, List<String> reasons) {
        return year + ";" + change + ";" + String.join(",", reasons);
    }

    static Entry parse(String s) {
        if (s == null) {
            return null;
        }
        String[] p = s.split(";", 3);
        if (p.length < 3) {
            return null;
        }
        try {
            return new Entry(Integer.parseInt(p[0]), Integer.parseInt(p[1]),
                    p[2].isEmpty() ? List.of() : Arrays.asList(p[2].split(",")));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
