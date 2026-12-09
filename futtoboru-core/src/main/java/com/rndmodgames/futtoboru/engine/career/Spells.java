package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.engine.jobs.FameLog;

/**
 * CAREER-08: a secretary's spells in posts, kept on {@link Person#getSpells()} for every secretary (the player and
 * the AI men alike, D31): one string per spell, {@code "clubId;club;from;to;end;honours"} (years are football years;
 * {@code to} 0 while it runs; {@code end} empty while it runs, else {@link #DISMISSED} or {@link #LEFT}). A spell is
 * opened when the weekly pass first sees him at a club ({@link #observe}) and closed when he is seen elsewhere or
 * dismissed ({@link #noteFame}, the one place {@code FameLog} reports to); a title adds an honour. Draw-free.
 */
public final class Spells {

    public static final String DISMISSED = "dismissed";
    public static final String LEFT = "left";
    public static final int MAX = 20;

    /** one spell; {@code end} is "" while it runs */
    public record Spell(Long clubId, String club, int from, int to, String end, int honours) {
        public boolean running() {
            return end.isEmpty();
        }
    }

    private Spells() {
    }

    /** Opens his spell at {@code club} the first time he is seen there, closing the one before it. */
    public static void observe(Club club, Person man, LocalDate day) {
        if (club == null || club.getId() == null || man == null || day == null) {
            return;
        }
        int year = DressingRoom.yearOf(day);
        List<String> log = man.getSpells();
        Spell open = running(man);
        if (open != null && club.getId().equals(open.clubId())) {
            return;
        }
        if (open != null) {
            log.set(log.size() - 1, format(new Spell(open.clubId(), open.club(), open.from(), year, LEFT,
                    open.honours())));
        }
        log.add(format(new Spell(club.getId(), club.getName() == null ? "" : club.getName(), year, 0, "", 0)));
        while (log.size() > MAX) {
            log.remove(0);
        }
    }

    /** What the fame log reports: a title is an honour of the running spell; a dismissal ends it. */
    public static void noteFame(Person man, int year, List<String> reasons) {
        Spell open = man == null ? null : running(man);
        if (open == null || reasons == null) {
            return;
        }
        List<String> log = man.getSpells();
        if (reasons.contains(FameLog.TITLE)) {
            open = new Spell(open.clubId(), open.club(), open.from(), open.to(), open.end(), open.honours() + 1);
            Honours.titleWon(man, year, open.clubId(), open.club()); // CAREER-10
            log.set(log.size() - 1, format(open));
        }
        if (reasons.contains(FameLog.DISMISSED)) {
            log.set(log.size() - 1, format(new Spell(open.clubId(), open.club(), open.from(), year, DISMISSED,
                    open.honours())));
        }
    }

    /**
     * @return his spells, newest first; a spell still marked running while he is at another club (or none) reads as
     *         left, so the table is right between two weekly passes
     */
    public static List<Spell> rows(Person man, Long currentClubId) {
        List<Spell> out = new ArrayList<>();
        if (man == null) {
            return out;
        }
        List<String> log = man.getSpells();
        for (int i = log.size() - 1; i >= 0; i--) {
            Spell s = parse(log.get(i));
            if (s == null) {
                continue;
            }
            if (s.running() && (currentClubId == null || !currentClubId.equals(s.clubId()))) {
                s = new Spell(s.clubId(), s.club(), s.from(), s.to() == 0 ? s.from() : s.to(), LEFT, s.honours());
            }
            out.add(s);
        }
        return out;
    }

    private static Spell running(Person man) {
        List<String> log = man.getSpells();
        if (log.isEmpty()) {
            return null;
        }
        Spell last = parse(log.get(log.size() - 1));
        return last != null && last.running() ? last : null;
    }

    static String format(Spell s) {
        return s.clubId() + ";" + s.club().replace(";", ",") + ";" + s.from() + ";" + s.to() + ";" + s.end() + ";"
                + s.honours();
    }

    static Spell parse(String s) {
        String[] p = s == null ? new String[0] : s.split(";", -1);
        if (p.length < 6) {
            return null;
        }
        try {
            return new Spell(Long.valueOf(p[0]), p[1], Integer.parseInt(p[2]), Integer.parseInt(p[3]), p[4],
                    Integer.parseInt(p[5]));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
