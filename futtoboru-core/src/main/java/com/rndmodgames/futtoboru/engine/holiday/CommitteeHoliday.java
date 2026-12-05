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
        DATE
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
        this.seasonStart = SeasonCalendar.forSeason(SeasonCalendar.startYearOf(this.until) - 1).rolloverDay();
        Club c = g.getCurrentClub();
        this.club = c != null ? c.getId() : null;
        this.desk = new CommitteeDesk(app, Futtoboru.randomOf(app).fork("committee-holiday"));
        desk.skipExisting();
        this.summary = new HolidaySummary(g);
        this.rolloversBefore = rollovers();
        this.totalDays = (int) Math.max(0, this.until.toEpochDay() - today.toEpochDay());
        Log.info(Log.ENGINE_GAME, "CommitteeHoliday", "The committee runs the club from " + today + " until "
                + this.until + " (" + kind + ")");
    }

    // ------------------------------------------------------------------------------------------------ the dialog's days

    /** The day each choice means from {@code today}; {@code picked} is used for {@link Until#DATE}. */
    public static LocalDate dateFor(LocalDate today, Until kind, LocalDate picked) {
        SeasonCalendar cal = SeasonCalendar.forDate(today);
        switch (kind) {
        case SEASON_END: {
            // ROLL-FLOW: the calendar's season turns on 1 April but the rollover is 1 May, so in April the season
            // "of today" is the next one: the coming rollover is the season before's (an April holiday ran 13 months,
            // and a carry-on from an April save had the committee play a whole extra season)
            LocalDate before = SeasonCalendar.forSeason(cal.getStartYear() - 1).rolloverDay();
            if (before.isAfter(today)) {
                return before;
            }
            LocalDate day = cal.rolloverDay();
            return day.isAfter(today) ? day : SeasonCalendar.forSeason(cal.getStartYear() + 1).rolloverDay();
        }
        case LEAGUE_OPENING: {
            LocalDate day = cal.leagueOpening();
            return day.isAfter(today) ? day : SeasonCalendar.forSeason(cal.getStartYear() + 1).leagueOpening();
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
        if (end != null) {
            return end;
        }
        SaveGame g = app.getCurrentGame();
        Club c = g.getCurrentClub();
        if (c == null || club == null || !club.equals(c.getId())) {
            return stopWith(End.DISMISSED);
        }
        if (reached(g, c)) {
            desk.answerLetters();
            desk.manageClub(); // he finds a valid sheet on the morning he is back
            return stopWith(End.REACHED);
        }
        if (stopRequested) {
            return stopWith(End.STOPPED);
        }
        if (days >= MAX_DAYS) {
            return stopWith(End.DAY_CAP);
        }
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime before = g.getGameDate();
        for (int press = 0; press < 8; press++) {
            desk.answerLetters();
            desk.manageClub();
            if (g.getCurrentClub() == null) {
                return stopWith(End.DISMISSED);
            }
            int action = engine.getNextGameAction();
            if (action == FuttoboruGameEngine.DRAW_ACTION) {
                desk.openDraws();
                continue;
            }
            if (action == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                desk.prepareMatch();
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
            if (!g.getGameDate().equals(before)) {
                days++;
                summary.note(g);
                return null;
            }
        }
        return stopWith(End.STUCK);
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
