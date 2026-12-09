package com.rndmodgames.futtoboru.engine.holiday;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * S2-HOLIDAY: "Let the committee run the club until...". The day loop runs on as it does for Continue, the player's
 * club decided by the same paths the AI clubs use ({@link CommitteeDesk}): letters answered by each system's advice,
 * the sheet auto-picked, the AI week of training, the retained list by the voice the committee trusts, friendly offers
 * as the AI clubs judge them, his matches played on the standing order. It ends on the morning of the chosen day (or
 * on the club's first League match of the target season), when he loses his post, when a day will not move on, or
 * when he stops it (between days); then one "While you were away" letter and an autosave.
 *
 * <p>Drive it with {@link #step()} one day at a time (the top bar does, so the screen stays alive and Stop works), or
 * {@link #run()} to the end; {@link #finish()} writes the letter and the autosave once.
 */
public final class CommitteeHoliday {

    /** What the secretary picked in the dialog. */
    public enum Until {
        /** the 1 May rollover of the running season */
        SEASON_END,
        /** the first League Saturday of the next League season */
        LEAGUE_OPENING,
        /** a day he picked */
        DATE,
        /** ARG-PLAY-8 (D71 Q5): jump ahead to the next milestone ({@link Milestones#next}), its day passed as picked */
        MILESTONE
    }

    /** Why the holiday ended. */
    public enum End {
        REACHED, STOPPED, DISMISSED, STUCK, DAY_CAP
    }

    /** A guard: two seasons are far shorter. */
    public static final int MAX_DAYS = 800;

    private final Futtoboru app;
    private final Until kind;
    private final LocalDate until;
    /** the day the target League season begins (the rollover before it): its League matches come after */
    private final LocalDate seasonStart;
    private final Long club;
    private final CommitteeDesk desk;
    private final HolidaySummary summary;
    private final int rolloversBefore;
    private final int totalDays;
    private int days;
    private End end;
    private volatile boolean stopRequested;
    private Message letter;

    public CommitteeHoliday(Futtoboru app, Until kind, LocalDate until) {
        this.app = app;
        this.kind = kind;
        SaveGame g = app.getCurrentGame();
        LocalDate today = g.getGameDate().toLocalDate();
        this.until = until != null ? until : today;
        this.seasonStart = SeasonCalendar.rolloverOf(SeasonCalendar.startYearOf(this.until) - 1); // ARG-PLAY-2b
        Club c = g.getCurrentClub();
        this.club = c != null ? c.getId() : null;
        this.desk = new CommitteeDesk(app, Futtoboru.randomOf(app).fork("committee-holiday"));
        desk.skipExisting();
        this.summary = new HolidaySummary(g);
        if (kind == Until.MILESTONE) { // ARG-PLAY-8b: the digest letter names the milestone the jump runs to
            com.rndmodgames.futtoboru.system.DatabaseLoader db = app.getSession() == null ? null
                    : app.getSession().database();
            Milestones.Milestone m = db == null ? null : Milestones.next(g, db.getFoundedLeagues(),
                    db::getCompetitionByDataId, today);
            summary.milestone = m != null && m.day().equals(this.until) ? m : null;
        }
        this.rolloversBefore = rollovers();
        this.totalDays = (int) Math.max(0, this.until.toEpochDay() - today.toEpochDay());
        Log.info(Log.ENGINE_GAME, "CommitteeHoliday", "The committee runs the club from " + today + " until "
                + this.until + " (" + kind + ")");
    }

    // ------------------------------------------------------------------------------------------------ the dialog's days

    /** The day each choice means from {@code today}; {@code picked} is used for {@link Until#DATE} and MILESTONE. */
    public static LocalDate dateFor(LocalDate today, Until kind, LocalDate picked) {
        SeasonCalendar cal = SeasonCalendar.forDate(today);
        switch (kind) {
        case SEASON_END: {
            // ROLL-FLOW: the calendar's season turns on 1 April but the rollover is 1 May, so in April the season
            // "of today" is the next one: the coming rollover is the season before's (an April holiday ran 13 months,
            // and a carry-on from an April save had the committee play a whole extra season)
            LocalDate before = SeasonCalendar.rolloverOf(cal.getStartYear() - 1); // ARG-PLAY-2b: the career's calendar
            if (before.isAfter(today)) {
                return before;
            }
            LocalDate day = cal.rolloverDay();
            return day.isAfter(today) ? day : SeasonCalendar.rolloverOf(cal.getStartYear() + 1);
        }
        case LEAGUE_OPENING: {
            LocalDate day = cal.leagueOpening();
            return day.isAfter(today) ? day
                    : SeasonCalendar.forSeason(cal.getStartYear() + 1, cal.getCountry()).leagueOpening();
        }
        default:
            return picked;
        }
    }

    /** True when {@code picked} can be a holiday's end from {@code today}: after today and within the guard. */
    public static boolean validDate(LocalDate today, LocalDate picked) {
        return picked != null && picked.isAfter(today) && picked.toEpochDay() - today.toEpochDay() <= MAX_DAYS;
    }

    // ------------------------------------------------------------------------------------------------ the days

    /** Asks the holiday to end before the next day (the Stop button, Esc). */
    public void stop() {
        stopRequested = true;
    }

    public End end() {
        return end;
    }

    public boolean finished() {
        return end != null;
    }

    public int days() {
        return days;
    }

    /** The days from the start to the chosen day (for the progress bar). */
    public int totalDays() {
        return totalDays;
    }

    public LocalDate until() {
        return until;
    }

    public Until kind() {
        return kind;
    }

    /** Season rollovers the holiday passed. */
    public int rolloversPassed() {
        return rollovers() - rolloversBefore;
    }

    /** The summary letter once {@link #finish()} ran, else null. */
    public Message letter() {
        return letter;
    }

    private int rollovers() {
        FuttoboruGameEngine engine = app.getGameEngine();
        return engine != null && engine.getAuthorityManager() != null
                ? engine.getAuthorityManager().getSeasonRollovers() : 0;
    }

    private End stopWith(End why) {
        end = why;
        Log.info(Log.ENGINE_GAME, "CommitteeHoliday", "Holiday over after " + days + " days: " + why);
        return why;
    }

    /**
     * One day under the committee.
     *
     * @return null while the holiday goes on, else why it ended
     */
    public End step() {
        while (true) {
            Press press = begin();
            if (press == null) {
                return end;
            }
            finish(press, press.needsCompute() ? press.compute() : java.util.List.of());
            if (press.dayMoved) {
                return end;
            }
        }
    }

    /**
     * PACE-2: one press of a holiday day split as the top bar's Continue is ({@link FuttoboruGameEngine#startDay}):
     * its matches' outcomes come from {@link #compute()}, which may run on another thread (the ECS engine, seconds), and
     * {@link CommitteeHoliday#finish(Press, java.util.List)} applies them on the render thread. Split or not
     * ({@link #step()}), the same seed plays the same days.
     */
    public static final class Press {
        private final FuttoboruGameEngine.DayAdvance day;
        private boolean dayMoved;

        private Press(FuttoboruGameEngine.DayAdvance day) {
            this.day = day;
        }

        /** True when the day's matches wait for {@link #compute()}. */
        public boolean needsCompute() {
            return !day.blocked() && day.needsCompute();
        }

        /** The day's match outcomes (any thread; reads only the readied fixtures). */
        public java.util.List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> compute() {
            return day.compute();
        }

        /** True once finished, when the press moved the game to the next day. */
        public boolean dayMoved() {
            return dayMoved;
        }
    }

    /** Presses made on the current holiday day (0: the day's checks come first); the date the day began on. */
    private int pressInDay;
    private LocalDateTime dayBefore;

    /**
     * PACE-2: begins the next press (render thread): the day's checks on its first press, the desk's letters and sheet,
     * a draw opened, then the engine's day started. Null when the holiday is over ({@link #end()}).
     */
    public Press begin() {
        // FIX-SAVE-RACE (D31): the desk's letters and sheet change the game: never while a save (the month's autosave
        // of the day before) is still reading it on the save worker (the window's loop skips the frame instead)
        com.rndmodgames.futtoboru.system.save.SaveJob.awaitIdle(
                com.rndmodgames.futtoboru.system.save.SaveJob.DAY_WAIT_MILLIS);
        while (true) {
            if (end != null) {
                return null;
            }
            SaveGame g = app.getCurrentGame();
            if (pressInDay == 0) {
                Club c = g.getCurrentClub();
                if (c == null || club == null || !club.equals(c.getId())) {
                    stopWith(End.DISMISSED);
                    return null;
                }
                if (reached(g, c)) {
                    desk.answerLetters();
                    desk.manageClub(); // he finds a valid sheet on the morning he is back
                    stopWith(End.REACHED);
                    return null;
                }
                if (stopRequested) {
                    stopWith(End.STOPPED);
                    return null;
                }
                if (days >= MAX_DAYS) {
                    stopWith(End.DAY_CAP);
                    return null;
                }
                dayBefore = g.getGameDate();
            }
            if (pressInDay >= 8) {
                pressInDay = 0;
                stopWith(End.STUCK);
                return null;
            }
            pressInDay++;
            desk.answerLetters();
            desk.manageClub();
            if (g.getCurrentClub() == null) {
                pressInDay = 0;
                stopWith(End.DISMISSED);
                return null;
            }
            FuttoboruGameEngine engine = app.getGameEngine();
            int action = engine.getNextGameAction();
            if (action == FuttoboruGameEngine.SUCCESSION_ACTION || action == FuttoboruGameEngine.NATIONAL_MATCH_ACTION) {
                stopWith(End.STUCK); // FIX-SUCCESSION-CHOICE: the holiday never chooses a successor for him
                return null;
            }
            if (action == FuttoboruGameEngine.DRAW_ACTION) {
                desk.openDraws();
                continue;
            }
            if (action == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                desk.prepareMatch();
                // as FuttoboruGameEngine.playMatchAndContinue: the player's match computed with the day's
                return new Press(engine.startDay(engine.startMatchResult()));
            }
            return new Press(engine.startDay()); // as FuttoboruGameEngine.continueGame
        }
    }

    /**
     * PACE-2: ends a press begun by {@link #begin()} with its {@link Press#compute()} outcomes (empty when it needed
     * none), render thread: the engine's day finished, and the holiday's day counted when the date moved.
     *
     * @return null while the holiday goes on, else why it ended
     */
    public End finish(Press press, java.util.List<com.rndmodgames.futtoboru.engine.simulation.MatchOutcome> outcomes) {
        if (!press.day.blocked()) {
            app.getGameEngine().finishDay(press.day, outcomes);
        }
        SaveGame g = app.getCurrentGame();
        if (!g.getGameDate().equals(dayBefore)) {
            press.dayMoved = true;
            pressInDay = 0;
            days++;
            summary.note(g);
        }
        return end;
    }

    /** True on the morning of the chosen day, or of the club's first League match of the target League season. */
    private boolean reached(SaveGame g, Club c) {
        LocalDate today = g.getGameDate().toLocalDate();
        if (!today.isBefore(until)) {
            return true;
        }
        if (kind != Until.LEAGUE_OPENING) {
            return false;
        }
        for (Match m : c.getScheduledMatches()) {
            if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                    && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                    && m.getMatchDateTime().toLocalDate().equals(today)
                    && !today.isBefore(seasonStart)) {
                return true;
            }
        }
        return false;
    }

    /** Runs the days to the end and finishes (tests, tools). */
    public End run() {
        End why = null;
        while (why == null) {
            why = step();
        }
        finish();
        return why;
    }

    /** Once, after the last day: the "While you were away" letter in the inbox and an autosave. */
    public Message finish() {
        if (letter != null) {
            return letter;
        }
        if (end == null) {
            stopWith(End.STOPPED);
        }
        SaveGame g = app.getCurrentGame();
        summary.rollovers = rolloversPassed();
        summary.note(g);
        letter = summary.letter(g, end);
        FuttoboruGameEngine engine = app.getGameEngine();
        engine.getMessageManager().deliverMessage(letter);
        Log.info(Log.ENGINE_GAME, "CommitteeHoliday", letter.getTitle() + ":\n" + letter.getPlainTextMessage());
        engine.getAutosave().saveNow(g);
        return letter;
    }
}
