package com.rndmodgames.futtoboru.tables.schedule;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.SpecialTrainingWeek;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * F-15: the month grid of the Calendar screen, headless. A month is whole weeks Monday to Sunday ({@link Cell}s of
 * the days around the month included, flagged {@code inMonth = false}); a cell lists the club's fixtures, the days of
 * a training week away and the scheduled authority messages (AGM, circulars) of that day.
 */
public final class CalendarData {

    /** What an entry is. */
    public enum Kind {
        LEAGUE, FA_CUP, COUNTY_CUP, TEST_MATCH, FRIENDLY, TRAINING, MESSAGE,
        /** CONT-07: a tie of a continental club competition (European Cup, Libertadores) */
        CONTINENTAL,
        /** QOL-05: deadlines: the retained list opens / closes, a draw, a letter's reply-by day */
        RETAINED_OPENS, RETAINED_CLOSES, DRAW, REPLY_DUE,
        /** POL-05: the league's transfer deadline (registrations close); the entry's opponent holds the why line */
        TRANSFER_DEADLINE,
        /** TS-02a: the club's August trial match, First XI v Reserves (own: First XI goals, other: Reserves goals) */
        TRIAL_MATCH
    }

    /** QOL-05: the mandatory draw letters (their day is a draw day on the calendar). */
    static final java.util.Set<String> DRAW_TYPES = java.util.Set.of("LEAGUE_DRAW", "CUP_DRAW", "FIXTURE_DRAW");

    /** The colour class of a played fixture, from the club's side. */
    public enum Outcome { WIN, DRAW, LOSS }

    /**
     * One chip.
     *
     * @param kind     what it is
     * @param match    the fixture ({@code null} for training and messages)
     * @param home     true when the club plays at home
     * @param opponent the opponent's short name ({@code null} when not decided), the week's id for training, or the
     *                 title of a message
     * @param played   true for a played fixture
     * @param outcome  win/draw/loss of a played fixture, else {@code null}
     * @param own      the club's goals (played fixtures)
     * @param other    the opponent's goals (played fixtures)
     */
    public record Entry(Kind kind, Match match, boolean home, String opponent, boolean played, Outcome outcome,
            int own, int other) {
    }

    /** One day of the grid. */
    public record Cell(LocalDate date, boolean inMonth, boolean today, List<Entry> entries) {
    }

    private CalendarData() {
    }

    /** @return the Monday-first cells of {@code month} for the game's current club (empty without a club) */
    public static List<Cell> forGame(SaveGame game, YearMonth month) {
        if (game == null || game.getCurrentClub() == null || game.getGameDate() == null) {
            return Collections.emptyList();
        }
        LocalDate today = game.getGameDate().toLocalDate();
        List<Dated> deadlines = deadlines(game.getContractsSeason(), today, game.getAllMessages(),
                game.getScheduledMessages(),
                m -> com.rndmodgames.futtoboru.engine.messages.ReplyMarks.awaiting(game, m, today));
        deadlines = new ArrayList<>(deadlines);
        deadlines.addAll(transferDeadlines(com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.markers(game,
                game.getCurrentClub(), today)));
        deadlines.addAll(trialMatches(game.getTrialMatches(), game.getCurrentClub()));
        return cells(month, today, game.getCurrentClub(), competitionsOf(game), clubNames(game),
                game.getScheduledMessages(), deadlines);
    }

    /**
     * QOL-05: the obligations with a date: the retained list's opening and closing days (this season and the next),
     * the days of the scheduled mandatory draws, and the reply-by day of each letter still awaiting an answer.
     *
     * @param contractsSeason the season of the engagements running (null: the season of {@code today})
     * @param delivered       the letters in the inbox, may be null
     * @param scheduled       the letters not delivered yet, may be null
     * @param awaiting        whether a marked letter still waits for its answer
     */
    public static List<Dated> deadlines(Integer contractsSeason, LocalDate today, List<Message> delivered,
            List<Message> scheduled, java.util.function.Predicate<Message> awaiting) {
        List<Dated> out = new ArrayList<>();
        int season = contractsSeason != null ? contractsSeason
                : com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonOf(today);
        for (int s = season; s <= season + 1; s++) {
            out.add(new Dated(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.retainedListOpens(s),
                    deadline(Kind.RETAINED_OPENS, null)));
            out.add(new Dated(com.rndmodgames.futtoboru.engine.contracts.ContractCalendar.seasonEnd(s).toLocalDate(),
                    deadline(Kind.RETAINED_CLOSES, null)));
        }
        if (scheduled != null) {
            for (Message m : scheduled) {
                if (isDraw(m) && m.getScheduledDate() != null) {
                    out.add(new Dated(m.getScheduledDate().toLocalDate(), deadline(Kind.DRAW, m.getTitle())));
                }
            }
        }
        if (delivered != null) {
            for (Message m : delivered) {
                if (m != null && m.getReplyBy() != null && awaiting.test(m)) {
                    out.add(new Dated(m.getReplyBy().toLocalDate(), deadline(Kind.REPLY_DUE, m.getTitle())));
                }
            }
        }
        return out;
    }

    /** POL-05: the transfer deadline days of the club's league on the calendar, each with its why line. */
    public static List<Dated> transferDeadlines(
            List<com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.Marker> markers) {
        List<Dated> out = new ArrayList<>();
        for (com.rndmodgames.futtoboru.engine.recruitment.TransferDeadline.Marker m : markers) {
            out.add(new Dated(m.date(), deadline(Kind.TRANSFER_DEADLINE, m.why())));
        }
        return out;
    }

    /** TS-02a: the club's trial matches held or played, on their days. */
    public static List<Dated> trialMatches(List<com.rndmodgames.futtoboru.data.recruitment.TrialMatch> all, Club club) {
        List<Dated> out = new ArrayList<>();
        if (all == null || club == null || club.getId() == null) {
            return out;
        }
        for (com.rndmodgames.futtoboru.data.recruitment.TrialMatch t : all) {
            if (t != null && club.getId().equals(t.getClub()) && t.getDate() != null
                    && (t.isArranged() || t.isPlayed())) {
                out.add(new Dated(t.getDate().toLocalDate(), new Entry(Kind.TRIAL_MATCH, null, true, null,
                        t.isPlayed(), null, t.getFirstGoals(), t.getReserveGoals())));
            }
        }
        return out;
    }

    private static Entry deadline(Kind kind, String subject) {
        return new Entry(kind, null, false, subject, false, null, 0, 0);
    }

    static boolean isDraw(Message m) {
        return m != null && Boolean.TRUE.equals(m.getIsMandatory()) && m.getMessageType() != null
                && DRAW_TYPES.contains(m.getMessageType());
    }

    /** @return true for a deadline entry (QOL-05) */
    public static boolean isDeadline(Kind kind) {
        return kind == Kind.RETAINED_OPENS || kind == Kind.RETAINED_CLOSES || kind == Kind.DRAW
                || kind == Kind.REPLY_DUE || kind == Kind.TRANSFER_DEADLINE;
    }

    /**
     * QOL-05: a day a friendly may be arranged for from the calendar: far enough ahead for an invitation
     * ({@link FriendlyArranger#MIN_NOTICE_DAYS}) and without a fixture of the club (FriendlyArranger.check decides).
     */
    public static boolean isFreeDay(Cell cell, LocalDate today) {
        if (cell == null || today == null || cell.date().isBefore(today.plusDays(FriendlyArranger.MIN_NOTICE_DAYS))) {
            return false;
        }
        for (Entry e : cell.entries()) {
            if (e.match() != null || e.kind() == Kind.TRIAL_MATCH) {
                return false;
            }
        }
        return true;
    }

    /**
     * @param month        the month to show
     * @param today        the game's current date
     * @param club         the club whose calendar it is
     * @param competitions leagues and cups, to tell a county cup from the FA Cup
     * @param clubName     opponent id to short name
     * @param scheduled    scheduled (not yet delivered) messages, may be null
     */
    public static List<Cell> cells(YearMonth month, LocalDate today, Club club, List<Competition> competitions,
            Function<Long, String> clubName, List<Message> scheduled) {
        return cells(month, today, club, competitions, clubName, scheduled, List.of());
    }

    /** As {@link #cells(YearMonth, LocalDate, Club, List, Function, List)}, with the deadlines on their days (QOL-05). */
    public static List<Cell> cells(YearMonth month, LocalDate today, Club club, List<Competition> competitions,
            Function<Long, String> clubName, List<Message> scheduled, List<Dated> deadlines) {
        LocalDate first = month.atDay(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate last = month.atEndOfMonth().with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
        List<Match> fixtures = fixtures(club);
        List<Cell> cells = new ArrayList<>();
        for (LocalDate day = first; !day.isAfter(last); day = day.plusDays(1)) {
            List<Entry> entries = new ArrayList<>();
            for (Match m : fixtures) {
                if (m.getMatchDateTime().toLocalDate().equals(day)) {
                    entries.add(fixtureEntry(m, club, competitions, clubName));
                }
            }
            if (club.getTraining() != null) {
                for (SpecialTrainingWeek week : club.getTraining().getWeeks()) {
                    if (week != null && week.covers(day)) {
                        entries.add(new Entry(Kind.TRAINING, null, false, week.getWeek(), false, null, 0, 0));
                    }
                }
            }
            if (scheduled != null) {
                for (Message message : scheduled) {
                    if (isOfficial(message) && !isDraw(message) && message.getScheduledDate().toLocalDate().equals(day)) {
                        entries.add(new Entry(Kind.MESSAGE, null, false, message.getTitle(), false, null, 0, 0));
                    }
                }
            }
            for (Dated d : deadlines) {
                if (d.date().equals(day)) {
                    entries.add(d.entry());
                }
            }
            cells.add(new Cell(day, YearMonth.from(day).equals(month), day.equals(today), entries));
        }
        return cells;
    }

    /** U-21: a fixture with its day, for the list of upcoming fixtures. */
    public record Dated(LocalDate date, Entry entry) {
    }

    /** U-21: the game's current club's next {@code limit} fixtures not played yet (empty without a club) */
    public static List<Dated> upcomingForGame(SaveGame game, int limit) {
        if (game == null || game.getCurrentClub() == null || game.getGameDate() == null) {
            return Collections.emptyList();
        }
        return upcoming(game.getGameDate().toLocalDate(), game.getCurrentClub(), competitionsOf(game),
                clubNames(game), limit);
    }

    /**
     * U-21: the club's fixtures not played yet from {@code today} on (fixed or waiting for an answer), soonest first,
     * at most {@code limit}.
     */
    public static List<Dated> upcoming(LocalDate today, Club club, List<Competition> competitions,
            Function<Long, String> clubName, int limit) {
        List<Match> next = new ArrayList<>();
        for (Match m : fixtures(club)) {
            if (!Boolean.TRUE.equals(m.getIsPlayed()) && !m.getMatchDateTime().toLocalDate().isBefore(today)) {
                next.add(m);
            }
        }
        next.sort((a, b) -> a.getMatchDateTime().compareTo(b.getMatchDateTime()));
        List<Dated> out = new ArrayList<>();
        for (Match m : next) {
            if (out.size() >= limit) {
                break;
            }
            out.add(new Dated(m.getMatchDateTime().toLocalDate(), fixtureEntry(m, club, competitions, clubName)));
        }
        return out;
    }

    /** U-21: the theme colour token of an entry's kind (the competition colour of a fixture) */
    public static String colorToken(Kind kind) {
        switch (kind) {
        case LEAGUE:
            return "category.league";
        case FA_CUP:
            return "category.cup";
        case CONTINENTAL:
            return "category.continental";
        case COUNTY_CUP:
            return "category.recruitment";
        case TEST_MATCH:
            return "category.authority";
        case TRIAL_MATCH:
            return "category.recruitment";
        case TRAINING:
            return "state.warning";
        case MESSAGE:
        case DRAW:
            return "category.authority";
        case RETAINED_OPENS:
        case RETAINED_CLOSES:
        case REPLY_DUE:
        case TRANSFER_DEADLINE:
            return "state.critical";
        default:
            return "text.secondary";
        }
    }

    private static List<Competition> competitionsOf(SaveGame game) {
        List<Competition> competitions = new ArrayList<>();
        if (game.getAllLeagues() != null) {
            competitions.addAll(game.getAllLeagues());
        }
        if (game.getAllCups() != null) {
            competitions.addAll(game.getAllCups());
        }
        return competitions;
    }

    private static Function<Long, String> clubNames(SaveGame game) {
        return id -> {
            Club c = game.getClubById(id);
            return c == null ? null : c.getShortName() != null ? c.getShortName() : c.getName();
        };
    }

    private static boolean isOfficial(Message m) {
        return m != null && m.getScheduledDate() != null
                && (m.getCategory() == MessageCategory.AUTHORITY || m.getSender() != null
                        || (m.getMessageType() != null && m.getMessageType().toUpperCase(Locale.ROOT).contains("AGM")));
    }

    private static List<Match> fixtures(Club club) {
        List<Match> found = new ArrayList<>();
        for (List<Match> list : Arrays.asList(club.getPlayedMatches(), club.getScheduledMatches(),
                club.getProposedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && m.getMatchDateTime() != null && FriendlyArranger.isClubFixture(club, m)
                        && !found.contains(m)) {
                    found.add(m);
                }
            }
        }
        return found;
    }

    private static Entry fixtureEntry(Match m, Club club, List<Competition> competitions,
            Function<Long, String> clubName) {
        boolean home = club.getId().equals(m.getHomeClubId());
        boolean away = club.getId().equals(m.getAwayClubId());
        Long opponentId = home ? m.getAwayClubId() : away ? m.getHomeClubId() : null;
        String opponent = opponentId != null ? clubName.apply(opponentId) : null;
        boolean played = Boolean.TRUE.equals(m.getIsPlayed());
        int own = 0;
        int other = 0;
        Outcome outcome = null;
        if (played) {
            own = value(home ? m.getHomeGoals() : m.getAwayGoals());
            other = value(home ? m.getAwayGoals() : m.getHomeGoals());
            outcome = own > other ? Outcome.WIN : own < other ? Outcome.LOSS : Outcome.DRAW;
        }
        return new Entry(kindOf(m, competitions), m, home, opponent, played, outcome, own, other);
    }

    private static int value(Integer goals) {
        return goals != null ? goals : 0;
    }

    static Kind kindOf(Match m, List<Competition> competitions) {
        Integer type = m.getMatchType();
        if (type != null && type == Match.LEAGUE_MATCH) {
            return Kind.LEAGUE;
        }
        if (m.isTestMatch()) { // LG-1892g: not a cup tie
            return Kind.TEST_MATCH;
        }
        if (m.isContinental()) { // CONT-07: never shown as a domestic cup tie
            return Kind.CONTINENTAL;
        }
        if (type != null && type == Match.CUP_MATCH) {
            for (Competition c : competitions) {
                if (c != null && c.getId() != null && c.getId().equals(m.getCompetitionId())
                        && c.getName() != null && c.getName().toLowerCase(Locale.ROOT).contains("county")) {
                    return Kind.COUNTY_CUP;
                }
            }
            return Kind.FA_CUP;
        }
        return Kind.FRIENDLY;
    }
}
