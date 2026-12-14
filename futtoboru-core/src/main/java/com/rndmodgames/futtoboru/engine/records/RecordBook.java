package com.rndmodgames.futtoboru.engine.records;

import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubRecords;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * AN-02: every club's record book (biggest win, record gate, most goals in a season, longest unbeaten run), worked out
 * from the matches the game plays, as {@code MatchResultRecorder} records them: league and cup only, never friendlies
 * and never the reference history (D17), so a record is always a moment the secretary lived. AI clubs keep the same
 * book (D31). When a record of the player's club falls, one short letter says so, at most one a month and not before
 * the club has played {@link #SETTLED} matches (the first matches break every "record").
 */
public final class RecordBook {

    public static final String MSG_RECORD = "CLUB_RECORD";
    /** Matches a club must have played before a record is worth a letter. */
    public static final int SETTLED = 5;
    /** The least gap between two record letters, in days. */
    public static final int LETTER_GAP_DAYS = 28;
    /** The least unbeaten run worth a letter. */
    public static final int RUN_WORTH_A_LETTER = 6;

    private RecordBook() {
    }

    /** One record that fell in a match: a message key with its arguments. */
    public static final class Fallen {
        public final String key;
        public final Object[] args;

        Fallen(String key, Object... args) {
            this.key = key;
            this.args = args;
        }
    }

    /** @return true for the matches that count: league and cup, played, with a score */
    public static boolean counts(Match m) {
        return m != null && m.getIsPlayed() != null && m.getIsPlayed() && m.getHomeGoals() != null
                && m.getAwayGoals() != null && m.getHomeClubId() != null && m.getAwayClubId() != null
                && m.getMatchType() != null
                && (m.getMatchType() == Match.LEAGUE_MATCH || m.getMatchType() == Match.CUP_MATCH);
    }

    /**
     * Counts a just-recorded match for both clubs, and writes the letter when a record of the player's club fell.
     * Called once per match by {@code MatchResultRecorder.record}.
     */
    public static void afterMatch(SaveGame game, Match match, MessageManager messages) {
        if (game == null || !counts(match)) {
            return;
        }
        Club home = game.getClubById(match.getHomeClubId());
        Club away = game.getClubById(match.getAwayClubId());
        List<Fallen> mine = new ArrayList<>();
        Club own = game.getCurrentClub();
        for (boolean isHome : new boolean[] { true, false }) {
            Club club = isHome ? home : away;
            Club other = isHome ? away : home;
            if (club == null) {
                continue;
            }
            List<Fallen> fallen = count(club, other, match, isHome, game);
            if (own != null && own == club) {
                mine.addAll(fallen);
            }
        }
        if (!mine.isEmpty()) {
            letter(own, mine, match.getMatchDateTime() != null ? match.getMatchDateTime() : game.getGameDate(),
                    messages);
        }
    }

    /** Adds one match to one club's book. @return the records it broke that are worth a letter, best first */
    static List<Fallen> count(Club club, Club other, Match match, boolean isHome, SaveGame game) {
        List<Fallen> fallen = new ArrayList<>();
        ClubRecords r = club.getRecords();
        if (r == null) {
            r = new ClubRecords();
            club.setRecords(r);
        }
        boolean settled = r.getMatches() >= SETTLED;
        r.setMatches(r.getMatches() + 1);
        int goalsFor = isHome ? match.getHomeGoals() : match.getAwayGoals();
        int goalsAgainst = isHome ? match.getAwayGoals() : match.getHomeGoals();
        LocalDateTime when = match.getMatchDateTime() != null ? match.getMatchDateTime() : game.getGameDate();
        Long otherId = other != null ? other.getId() : null;
        String otherName = other != null ? other.getName() : "";

        // the biggest win
        if (goalsFor > goalsAgainst) {
            int margin = goalsFor - goalsAgainst;
            boolean had = r.getBiggestWinFor() != null;
            int oldMargin = had ? r.getBiggestWinFor() - r.getBiggestWinAgainst() : 0;
            if (!had || margin > oldMargin || (margin == oldMargin && goalsFor > r.getBiggestWinFor())) {
                r.setBiggestWinFor(goalsFor);
                r.setBiggestWinAgainst(goalsAgainst);
                r.setBiggestWinOpponentId(otherId);
                r.setBiggestWinDate(when);
                if (had && settled && margin > oldMargin) {
                    fallen.add(new Fallen("record_fell_win", goalsFor, goalsAgainst, otherName));
                }
            }
        }

        // the record gate, at the club's own ground
        if (isHome && match.getAttendance() != null && match.getAttendance() > 0
                && (r.getRecordGate() == null || match.getAttendance() > r.getRecordGate())) {
            // NAC67-31: a letter only when the crowd it beat was drawn in the same competition (a Nacional night is not
            // a Regional record); the figure itself is kept either way
            boolean had = r.getRecordGate() != null && (r.getRecordGateCompetitionId() == null
                    || java.util.Objects.equals(r.getRecordGateCompetitionId(), match.getCompetitionId()));
            r.setRecordGateCompetitionId(match.getCompetitionId());
            r.setRecordGate(match.getAttendance());
            r.setRecordGateOpponentId(otherId);
            r.setRecordGateDate(when);
            if (had && settled) {
                fallen.add(new Fallen("record_fell_gate", GameFormat.integer(match.getAttendance()), otherName));
            }
        }

        // the most goals in a season
        int year = SeasonCalendar.startYearOf(when.toLocalDate());
        if (r.getSeasonYear() == null || r.getSeasonYear() != year) {
            r.setSeasonYear(year);
            r.setSeasonGoals(0);
        }
        r.setSeasonGoals(r.getSeasonGoals() + goalsFor);
        if (r.getBestSeasonGoals() == null || r.getSeasonGoals() > r.getBestSeasonGoals()) {
            boolean earlierSeason = r.getBestSeasonYear() != null && r.getBestSeasonYear() != year;
            r.setBestSeasonGoals(r.getSeasonGoals());
            r.setBestSeasonYear(year);
            if (earlierSeason && settled) {
                fallen.add(new Fallen("record_fell_goals", r.getSeasonGoals()));
            }
        }

        // the longest run without defeat
        if (goalsFor >= goalsAgainst) {
            r.setUnbeatenNow(r.getUnbeatenNow() + 1);
            if (r.getUnbeatenBest() == null || r.getUnbeatenNow() > r.getUnbeatenBest()) {
                boolean had = r.getUnbeatenBest() != null;
                r.setUnbeatenBest(r.getUnbeatenNow());
                r.setUnbeatenBestEnd(when);
                if (had && r.getUnbeatenNow() >= RUN_WORTH_A_LETTER) {
                    fallen.add(new Fallen("record_fell_run", r.getUnbeatenNow()));
                }
            }
        } else {
            r.setUnbeatenNow(0);
        }
        return fallen;
    }

    private static void letter(Club club, List<Fallen> fallen, LocalDateTime now, MessageManager messages) {
        ClubRecords r = club.getRecords();
        if (messages == null || r == null) {
            return;
        }
        if (r.getLastLetter() != null && now != null && r.getLastLetter().plusDays(LETTER_GAP_DAYS).isAfter(now)) {
            return; // never a flood: one a month
        }
        StringBuilder text = new StringBuilder();
        int lines = 0;
        for (Fallen f : fallen) {
            if (lines++ == 2) {
                break;
            }
            text.append(LanguageModLoader.format(f.key, f.args)).append('\n');
        }
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_RECORD);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("record_fell_title", club.getName(),
                now != null ? GameFormat.mediumDate(now) : ""));
        m.setPlainTextMessage(LetterTokens.tidy(text.toString()));
        m.setActionData(club.getId());
        m.setIsRead(false);
        m.setIsDeleted(false);
        r.setLastLetter(now);
        messages.deliverMessage(m);
    }
}
