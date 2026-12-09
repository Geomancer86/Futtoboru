package com.rndmodgames.futtoboru.engine.discipline;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;
import com.rndmodgames.futtoboru.engine.contracts.SeasonWindow;

/**
 * ALL-01e (DIS-02 path): the Alliance's fixture-clash fine. A member that books a friendly on the day of one of its
 * Alliance fixtures, the fixture list already out (the friendly's id is newer than the fixture's), plays its friendly;
 * the Alliance puts its match back to the first Saturday both clubs are free before its season ends and fines the
 * member {@link #CLASH_FINE}, as it fined Stoke in 1891 ([A] https://en.wikipedia.org/wiki/Football_Alliance). A
 * friendly agreed before the fixture list came out is called off as any clash ({@code FriendlyArranger.cancelClashes}),
 * and so is one when no free Saturday is left. AI clubs never book over a fixture (their seekers skip engaged days);
 * the rule is the same for every club (D31). The member's secretary gets the Alliance's letter.
 */
public final class AllianceFines {

    /** The fine for a friendly over an Alliance fixture: £10, sourced (Stoke, 1891 [A]) */
    public static final BigDecimal CLASH_FINE = new BigDecimal("10");
    public static final String MSG_FINE = "ALLIANCE_FINE";
    public static final String SENDER = "alliance";

    private AllianceFines() {
    }

    /** @return true when {@code m} is an unplayed match of a league below the Football League (an Alliance fixture) */
    public static boolean isAllianceFixture(SaveGame game, Match m) {
        if (m == null || m.getMatchType() == null || m.getMatchType() != Match.LEAGUE_MATCH
                || Boolean.TRUE.equals(m.getIsPlayed())) {
            return false;
        }
        League league = Leagues.ofMatchCompetition(game, m.getCompetitionId());
        return league != null && !Leagues.isTopOf(game, league, Leagues.legacyPyramid());
    }

    /** @return the club's own Alliance fixture on {@code day} (it is one of its two clubs), or null */
    public static Match fixtureOn(SaveGame game, Club club, LocalDate day) {
        if (club == null || club.getId() == null || club.getScheduledMatches() == null || day == null) {
            return null;
        }
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getMatchDateTime() != null && day.equals(m.getMatchDateTime().toLocalDate())
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))
                    && isAllianceFixture(game, m)) {
                return m;
            }
        }
        return null;
    }

    /**
     * @return true when every unplayed match of the club on {@code day} other than {@code except} is one of its own
     *         Alliance fixtures (and there is at least one): the day a secretary may still book a friendly, fined
     */
    public static boolean onlyAllianceFixturesOn(SaveGame game, Club club, LocalDate day, Match except) {
        if (club == null || club.getScheduledMatches() == null || day == null) {
            return false;
        }
        boolean any = false;
        for (Match m : club.getScheduledMatches()) {
            if (m == null || m == except || (except != null && except.getId() != null
                    && except.getId().equals(m.getId())) || Boolean.TRUE.equals(m.getIsPlayed())
                    || m.getMatchDateTime() == null || !day.equals(m.getMatchDateTime().toLocalDate())) {
                continue;
            }
            boolean own = club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId());
            if (!own && m.getHomeClubId() != null && m.getAwayClubId() != null) {
                continue; // another club's match in the list
            }
            if (!own || !isAllianceFixture(game, m)) {
                return false;
            }
            any = true;
        }
        return any;
    }

    /**
     * The clash of {@code member}'s Alliance {@code fixture} with {@code friendly} on the same day, settled by the
     * Alliance: when the friendly was booked over the published fixture and a free Saturday is left, the fixture is
     * put back to it and the member fined once (a letter to its secretary).
     *
     * @return true when the friendly stands (fixture moved, fine booked); false when it is to be called off
     */
    public static boolean settle(SaveGame game, Club member, Match friendly, Match fixture, MessageManager messages) {
        if (game == null || member == null || friendly == null || fixture == null || friendly.getId() == null
                || fixture.getId() == null || friendly.getId() < fixture.getId()) {
            return false; // agreed before the fixture list: no fault, the friendly is called off
        }
        Club home = game.getClubById(fixture.getHomeClubId());
        Club away = game.getClubById(fixture.getAwayClubId());
        LocalDate from = fixture.getMatchDateTime().toLocalDate();
        LocalDate to = putBackTo(game, fixture, home, away, from);
        if (to == null) {
            return false;
        }
        LocalDateTime when = to.atTime(fixture.getMatchDateTime().toLocalTime());
        fixture.setMatchDateTime(when);
        LocalDateTime now = game.getGameDate() != null ? game.getGameDate() : when;
        Shortlists.book(member, CLASH_FINE.multiply(BigDecimal.valueOf(240)).intValue(), now);
        Log.info(Log.ENGINE_SCHEDULING, "AllianceFines", member.getName() + " fined " + Money.format(CLASH_FINE)
                + " for friendly " + friendly.getId() + " over Alliance match " + fixture.getId() + ", put back to " + to);
        if (messages != null && TeamSheets.isManaged(member, game)) {
            Club opponent = game.getClubById(member.getId().equals(friendly.getHomeClubId())
                    ? friendly.getAwayClubId() : friendly.getHomeClubId());
            Club rival = member.getId().equals(fixture.getHomeClubId()) ? away : home;
            messages.deliverMessage(letter(member, opponent, rival, from, to, now));
        }
        return true;
    }

    /** The first Saturday after {@code from} both clubs are free, up to the end of the fixture's season; else null. */
    static LocalDate putBackTo(SaveGame game, Match fixture, Club home, Club away, LocalDate from) {
        if (home == null || away == null) {
            return null;
        }
        LocalDate last = seasonEnd(game, fixture, from);
        LocalDate day = from.plusDays(1);
        while (day.getDayOfWeek() != DayOfWeek.SATURDAY) {
            day = day.plusDays(1);
        }
        for (; !day.isAfter(last); day = day.plusWeeks(1)) {
            if (free(home, day, fixture) && free(away, day, fixture)) {
                return day;
            }
        }
        return null;
    }

    private static boolean free(Club club, LocalDate day, Match except) {
        if (club.getScheduledMatches() != null) {
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m != except && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null
                        && day.equals(m.getMatchDateTime().toLocalDate())) {
                    return false;
                }
            }
        }
        if (club.getProposedMatches() != null) {
            for (Match m : club.getProposedMatches()) {
                if (m != null && m.getMatchDateTime() != null && day.equals(m.getMatchDateTime().toLocalDate())) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The last day of the fixture's league season (its edition), else the end of April of the football year. */
    static LocalDate seasonEnd(SaveGame game, Match fixture, LocalDate from) {
        League league = Leagues.ofMatchCompetition(game, fixture.getCompetitionId());
        if (league != null && league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && e.getStartDate() != null && e.getEndDate() != null
                        && !from.isBefore(e.getStartDate().toLocalDate()) && !from.isAfter(e.getEndDate().toLocalDate())) {
                    return e.getEndDate().toLocalDate();
                }
            }
        }
        return SeasonWindow.leagueMonthsEnd(from); // ARG-PLAY-2
    }

    private static Message letter(Club member, Club opponent, Club rival, LocalDate from, LocalDate to,
            LocalDateTime when) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(MSG_FINE);
        m.setSender(SENDER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(LanguageModLoader.format("alliance_fine_title", Money.format(CLASH_FINE)));
        m.setPlainTextMessage(LanguageModLoader.format("alliance_fine_body",
                opponent != null ? opponent.getName() : "?", GameFormat.mediumDate(from),
                rival != null ? rival.getName() : "?", GameFormat.mediumDate(to), Money.format(CLASH_FINE)));
        m.setMessageTime(when);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
