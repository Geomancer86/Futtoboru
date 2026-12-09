package com.rndmodgames.futtoboru.engine.cup;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * START65-11: the clash check of the cups. The League keeps every cup's round days free when it is generated
 * ({@code SeasonCalendar.leagueBlockedDates}); this is the second look when a round is drawn: a tie whose club has a
 * League fixture that day moves to the next free midweek day (the League fixture never moves, D74). Only League
 * fixtures count: a friendly gives way to a cup tie on its own.
 */
public final class CupClashes {

    /** The midweek days a moved tie goes to, in order of preference, looked for in the four weeks after its day. */
    private static final DayOfWeek[] MIDWEEK = { DayOfWeek.WEDNESDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY };

    private CupClashes() {
    }

    /** True when the club has a League match on the day (scheduled or played) */
    public static boolean leagueMatchOn(SaveGame game, Long clubId, LocalDate day) {
        Club club = clubId != null && game != null ? game.getClubById(clubId) : null;
        return club != null && (leagueOn(club.getScheduledMatches(), clubId, day)
                || leagueOn(club.getPlayedMatches(), clubId, day));
    }

    private static boolean leagueOn(List<Match> matches, Long clubId, LocalDate day) {
        if (matches != null) {
            for (Match m : matches) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && m.getMatchDateTime() != null && m.getMatchDateTime().toLocalDate().equals(day)
                        && (clubId.equals(m.getHomeClubId()) || clubId.equals(m.getAwayClubId()))) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The ties (clubs known) that have a League fixture of either club on their day */
    public static List<Match> clashing(SaveGame game, Collection<Match> ties) {
        List<Match> out = new ArrayList<>();
        for (Match t : ties) {
            if (t != null && t.getMatchDateTime() != null) {
                LocalDate day = t.getMatchDateTime().toLocalDate();
                if (leagueMatchOn(game, t.getHomeClubId(), day) || leagueMatchOn(game, t.getAwayClubId(), day)) {
                    out.add(t);
                }
            }
        }
        return out;
    }

    /**
     * Moves every clashing tie to the next free midweek day (Wednesday first, then Tuesday, Thursday) on which neither club has a League
     * match or another match. Returns the ties moved. A tie with no free day stays (reported).
     */
    public static List<Match> resolve(SaveGame game, Collection<Match> ties) {
        List<Match> moved = new ArrayList<>();
        for (Match t : clashing(game, ties)) {
            LocalDate day = t.getMatchDateTime().toLocalDate();
            boolean done = false;
            for (DayOfWeek weekday : MIDWEEK) {
                for (LocalDate d = day.plusDays(1); !done && d.isBefore(day.plusDays(29)); d = d.plusDays(1)) {
                    if (d.getDayOfWeek() == weekday && otherFree(game, t, d)) {
                        t.setMatchDateTime(d.atTime(SeasonCalendar.KICK_OFF));
                        moved.add(t);
                        done = true;
                    }
                }
            }
            if (!done) {
                Log.warn(Log.ENGINE_SCHEDULING, "CupClashes", "No free midweek for the tie " + t.getBracketPath()
                        + " on " + day + ": it stays");
            }
        }
        return moved;
    }

    /**
     * FIX-LONG1: a round drawn after its own day (the round before ran late: postponed ties, replays) would keep
     * a date already gone and never be played. Each such tie moves to the first Saturday from {@code today + 2} on
     * which both clubs are free (four weeks looked at), else the first free day, else a week on. Returns the ties moved.
     */
    public static List<Match> redateLate(SaveGame game, Collection<Match> ties, LocalDate today) {
        List<Match> moved = new ArrayList<>();
        if (today == null) {
            return moved;
        }
        for (Match t : ties) {
            if (t == null || t.getMatchDateTime() != null && !t.getMatchDateTime().toLocalDate().isBefore(today)) {
                continue;
            }
            LocalDate when = null;
            LocalDate firstFree = null;
            for (LocalDate d = today.plusDays(2); when == null && d.isBefore(today.plusDays(30)); d = d.plusDays(1)) {
                if (otherFree(game, t, d)) {
                    if (d.getDayOfWeek() == DayOfWeek.SATURDAY) {
                        when = d;
                    } else if (firstFree == null) {
                        firstFree = d;
                    }
                }
            }
            LocalDate day = when != null ? when : firstFree != null ? firstFree : today.plusDays(7);
            Log.info(Log.ENGINE_SCHEDULING, "CupClashes", "The tie " + t.getBracketPath() + " was drawn after its day ("
                    + (t.getMatchDateTime() != null ? t.getMatchDateTime().toLocalDate() : null) + "): moved to " + day);
            t.setMatchDateTime(day.atTime(SeasonCalendar.KICK_OFF));
            moved.add(t);
        }
        return moved;
    }

    /** Neither club has any other match that day (the tie itself aside) */
    private static boolean otherFree(SaveGame game, Match tie, LocalDate d) {
        Set<Long> ids = new LinkedHashSet<>();
        ids.add(tie.getHomeClubId());
        ids.add(tie.getAwayClubId());
        for (Long id : ids) {
            Club c = id != null ? game.getClubById(id) : null;
            if (c == null) {
                continue;
            }
            for (List<Match> list : Arrays.asList(c.getScheduledMatches(), c.getPlayedMatches())) {
                if (list == null) {
                    continue;
                }
                for (Match m : list) {
                    if (m != null && m != tie && m.getMatchDateTime() != null
                            && m.getMatchDateTime().toLocalDate().equals(d)
                            && (id.equals(m.getHomeClubId()) || id.equals(m.getAwayClubId()))) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
