package com.rndmodgames.futtoboru.engine.career;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice;
import com.rndmodgames.futtoboru.engine.discipline.DisciplineCases;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * CAREER-08 (SECRETARY_CAREER.md 3.1): his men's view of the secretary, {@link Person#getDressingRoom()}, -100..+100
 * (neutral 0, the audience "his players"). Small placeholder numbers (D30), draw-free, the same functions for the
 * player's man and every AI secretary (D31) because they work on the club's secretary ({@link StaffRoles#secretaryOf}).
 *
 * <p><b>Sources</b>, each writing a why line ({@link #entries}): a promise kept or broken (per event, {@code Words});
 * fair dealing at the retained list (per event, the close-season rollover: fair terms, a low offer, a regular let go);
 * discipline he imposed (per case, {@code DisciplineCases.answer}: fair, harsh, lax); and, once a week for every club
 * in AGGREGATE form (no per-event tracking, one pass over the week's matches): selection (regulars dropped, men never
 * picked), training load (the club's intensity) and results. The AI side uses the very same events and the same weekly
 * pass.
 *
 * <p><b>Readers</b>: {@link #contractTerm} (a man's willingness at the retained list), {@link #lossFactor} (how hard a
 * defeat falls on spirits), {@link #adherenceShift} (the captain's faithfulness to the book).
 */
public final class DressingRoom {

    public static final double MAX = 100;

    /** the sources (bundle suffix {@code dr_why_<source>}) */
    public static final String PROMISE_KEPT = "promise_kept";
    public static final String PROMISE_BROKEN = "promise_broken";
    public static final String RETAINED_FAIR = "retained_fair";
    public static final String RETAINED_LOWBALL = "retained_lowball";
    public static final String RETAINED_REGULAR = "retained_regular";
    public static final String DISCIPLINE_FAIR = "discipline_fair";
    public static final String DISCIPLINE_HARSH = "discipline_harsh";
    public static final String DISCIPLINE_LAX = "discipline_lax";
    public static final String DROPPED_REGULAR = "dropped_regular";
    public static final String NEVER_PICKED = "never_picked";
    public static final String TRAINING_HARD = "training_hard";
    public static final String TRAINING_LIGHT = "training_light";
    public static final String RESULTS = "results";

    /** per-event moves (placeholders) */
    static final double KEPT = 2, BROKEN = -5, FAIR = 0.5, LOWBALL = -0.8, REGULAR_LET_GO = -2;
    static final double D_FAIR = 0.5, D_HARSH = -2, D_LAX = -0.5;
    /** weekly moves (placeholders): per match won/lost, per regular dropped (cap), per man never picked (cap) */
    static final double WIN = 0.4, LOSS = -0.4, DROPPED = -0.4, DROPPED_CAP = -2, NEVER = -0.05, NEVER_CAP = -0.5;
    static final double HARD_WEEK = -0.3, LIGHT_WEEK = 0.1;
    /** the share a week's drift takes back toward neutral */
    static final double DRIFT = 0.015;
    /** a regular: picked at least this share of at least this many matches (the trainer's first-eleven share) */
    public static final double REGULAR_SHARE = 0.6;
    public static final int REGULAR_MIN_MATCHES = 5;
    /** a week's line is written from this size */
    static final double LINE_MIN = 0.25;
    static final int KEPT_LINES = 8;

    /** readers (placeholders): chance added at +100, the share a defeat's fall changes at +100, shares added at +100 */
    public static final double CONTRACT_WEIGHT = 0.08;
    public static final double LOSS_WEIGHT = 0.25;
    public static final double ADHERENCE_WEIGHT = 0.05;

    /** one line of the why log: the football year, the change, the source */
    public record Entry(int year, double change, String source) {
    }

    private DressingRoom() {
    }

    // ------------------------------------------------------------------------------------------------ the value

    /** @return his men's view of him, -100..+100 (0 for nobody) */
    public static double of(Person p) {
        return p == null ? 0 : p.getDressingRoom();
    }

    /** @return the football year of a day (the season's first year, from 1 August) */
    public static int yearOf(LocalDate day) {
        return SeasonWindow.yearOf(day, java.time.Month.AUGUST); // ARG-PLAY-2
    }

    /** Moves his dressing room by {@code delta} (kept within the range) and says why; a move of nothing says nothing. */
    public static void move(Person man, String source, double delta, LocalDate day) {
        if (man == null || delta == 0 || Double.isNaN(delta) || day == null) {
            return;
        }
        delta *= com.rndmodgames.futtoboru.system.newgame.RpgPicks.swingFactor(man); // DIFF-04: Short temper
        man.setDressingRoom(Math.max(-MAX, Math.min(MAX, of(man) + delta)));
        say(man, yearOf(day), delta, source);
    }

    private static void say(Person man, int year, double delta, String source) {
        List<String> log = man.getDressingRoomWhy();
        if (!log.isEmpty()) {
            Entry last = parse(log.get(log.size() - 1));
            if (last != null && last.year() == year && last.source().equals(source)
                    && Math.signum(last.change()) == Math.signum(delta)) {
                log.set(log.size() - 1, format(year, last.change() + delta, source)); // the same cause again: one line
                return;
            }
        }
        log.add(format(year, delta, source));
        while (log.size() > KEPT_LINES) {
            log.remove(0);
        }
    }

    /** @return his why lines, newest first (unreadable lines skipped) */
    public static List<Entry> entries(Person man) {
        List<Entry> out = new ArrayList<>();
        if (man == null) {
            return out;
        }
        List<String> log = man.getDressingRoomWhy();
        for (int i = log.size() - 1; i >= 0; i--) {
            Entry e = parse(log.get(i));
            if (e != null) {
                out.add(e);
            }
        }
        return out;
    }

    static String format(int year, double change, String source) {
        return year + ";" + Math.round(change * 10) + ";" + source;
    }

    static Entry parse(String s) {
        String[] p = s == null ? new String[0] : s.split(";", 3);
        if (p.length < 3) {
            return null;
        }
        try {
            return new Entry(Integer.parseInt(p[0]), Integer.parseInt(p[1]) / 10.0, p[2]);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ----------------------------------------------------------------------------------------------- the readers

    /** @return the chance his men's view adds to a man's acceptance of terms (ContractTerms) */
    public static double contractTerm(Person secretary) {
        return of(secretary) / MAX * CONTRACT_WEIGHT;
    }

    /** @return what a defeat's fall on a man's spirits is multiplied by: his men in his corner feel it less */
    public static double lossFactor(Person secretary) {
        return 1 - of(secretary) / MAX * LOSS_WEIGHT;
    }

    /** @return the share added to the captain's leadership and sense when he carries the secretary's book out */
    public static double adherenceShift(Person secretary) {
        return of(secretary) / MAX * ADHERENCE_WEIGHT;
    }

    // ------------------------------------------------------------------------------------------ per-event sources

    /** A promise of a place kept or broken (the club's secretary of the day). */
    public static void promise(Person secretary, boolean kept, LocalDate day) {
        move(secretary, kept ? PROMISE_KEPT : PROMISE_BROKEN, kept ? KEPT : BROKEN, day);
    }

    /**
     * One man's close-season retained-list outcome, as the secretary dealt with him: re-engaged on fair terms (the
     * offer at or above his asking) is fair dealing; a below-asking offer he turned down is a low offer; a regular of
     * the side let go is felt by the others. Anything else moves nothing.
     */
    public static void retained(Person secretary, boolean retained, boolean fairOffer, boolean accepted,
            boolean regular, LocalDate day) {
        if (retained && accepted && fairOffer) {
            move(secretary, RETAINED_FAIR, FAIR, day);
        } else if (retained && !accepted && !fairOffer) {
            move(secretary, RETAINED_LOWBALL, LOWBALL, day);
        } else if (!retained && regular) {
            move(secretary, RETAINED_REGULAR, REGULAR_LET_GO, day);
        }
    }

    /**
     * A discipline case answered: a fine, or a man left out for a repeat offence, is fair; leaving out or releasing a
     * man for a first offence is harsh; letting a repeat offender off is lax. Accepting a first offence moves nothing.
     */
    public static void discipline(Person secretary, DisciplineCases.Answer a, boolean repeat, LocalDate day) {
        if (a == null) {
            return;
        }
        switch (a) {
            case FINE, PLEDGE, RETREAT -> move(secretary, DISCIPLINE_FAIR, D_FAIR, day);
            case LEAVE_OUT, RELEASE -> move(secretary, repeat ? DISCIPLINE_FAIR : DISCIPLINE_HARSH,
                    repeat ? D_FAIR : D_HARSH, day);
            case ACCEPT -> {
                if (repeat) {
                    move(secretary, DISCIPLINE_LAX, D_LAX, day);
                }
            }
            default -> {
            }
        }
    }

    // --------------------------------------------------------------------------------- the weekly (aggregate) pass

    /** Mondays, once per club (called from {@code Spirits.weekly}): the week's selection, training and results. */
    public static void weekly(SaveGame game, Club club, LocalDateTime today) {
        Person secretary = game == null || club == null || today == null ? null : StaffRoles.secretaryOf(game, club);
        if (secretary == null) {
            return;
        }
        LocalDate day = today.toLocalDate();
        Spells.observe(club, secretary, day);
        weekly(secretary, club, today, TrainingRules.of(DatabaseLoader.getInstance()));
    }

    /** The week for one secretary and his club (pure on the state; a drift back to neutral, then the week's moves). */
    static void weekly(Person secretary, Club club, LocalDateTime today, TrainingRules rules) {
        LocalDate day = today.toLocalDate();
        secretary.setDressingRoom(of(secretary) * (1 - DRIFT));
        for (Map.Entry<String, Double> e : weekOf(club, today, rules).entrySet()) {
            if (Math.abs(e.getValue()) >= LINE_MIN) {
                move(secretary, e.getKey(), e.getValue(), day);
            } else if (e.getValue() != 0) { // too small for a line of its own: it still counts
                secretary.setDressingRoom(Math.max(-MAX, Math.min(MAX, of(secretary) + e.getValue())));
            }
        }
    }

    /** The week's moves by source (the seven days before {@code today}); draw-free. */
    static Map<String, Double> weekOf(Club club, LocalDateTime today, TrainingRules rules) {
        Map<String, Double> out = new LinkedHashMap<>();
        LocalDateTime from = today.toLocalDate().minusDays(7).atStartOfDay();
        LocalDateTime to = today.toLocalDate().atStartOfDay();
        Map<Long, double[]> shares = new HashMap<>();
        double results = 0;
        double dropped = 0;
        double never = 0;
        if (club.getPlayedMatches() != null && club.getId() != null && club.getPlayers() != null) {
            for (Match m : club.getPlayedMatches()) {
                if (m == null || m.getMatchDateTime() == null || m.getMatchDateTime().isBefore(from)
                        || !m.getMatchDateTime().isBefore(to)) {
                    continue;
                }
                boolean home = club.getId().equals(m.getHomeClubId());
                TeamSheet sheet = home ? m.getHomeSheet() : m.getAwaySheet();
                if (sheet == null) {
                    continue;
                }
                int mine = goals(home ? m.getHomeGoals() : m.getAwayGoals());
                int theirs = goals(home ? m.getAwayGoals() : m.getHomeGoals());
                results += mine > theirs ? WIN : mine < theirs ? LOSS : 0;
                for (Player p : club.getPlayers()) {
                    if (p == null || p.getId() == null || !Spirits.wasLeftOut(club, p, m)) {
                        continue;
                    }
                    double[] s = shares.computeIfAbsent(p.getId(), id -> {
                        RetainedAdvice.TrainerFacts f = RetainedAdvice.trainerFacts(club, p, today.toLocalDate());
                        return new double[] { f.picked(), f.clubMatches() };
                    });
                    if (s[1] >= REGULAR_MIN_MATCHES) {
                        if (s[0] / s[1] >= REGULAR_SHARE) {
                            dropped += DROPPED;
                        } else if (s[0] == 0) {
                            never += NEVER;
                        }
                    }
                }
            }
        }
        out.put(RESULTS, results);
        out.put(DROPPED_REGULAR, Math.max(DROPPED_CAP, dropped));
        out.put(NEVER_PICKED, Math.max(NEVER_CAP, never));
        double load = rules == null ? 1
                : rules.intensity(Training.intensityOf(club, yearOf(today.toLocalDate()), rules)).condition();
        if (load > 1.0001) {
            out.put(TRAINING_HARD, HARD_WEEK * (load - 1) / 0.3);
        } else if (load < 0.9999) {
            out.put(TRAINING_LIGHT, LIGHT_WEEK);
        }
        return out;
    }

    private static int goals(Integer g) {
        return g == null ? 0 : g;
    }
}
