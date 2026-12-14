package com.rndmodgames.futtoboru.system.newgame;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.GroundWork;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.Person;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.committee.CommitteeManager;
import com.rndmodgames.futtoboru.engine.grounds.GroundWorks;
import com.rndmodgames.futtoboru.engine.injuries.Availability;
import com.rndmodgames.futtoboru.engine.recruitment.StaffRoles;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.menu.GameScreenId;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * START-AUG (D57 Q-G6): an August start. The world plays the close season from the season's start (1 April 1888) to
 * the desk day (1 August) through the ordinary day loop while the committee runs the player's club
 * ({@link SaveGame#setCommitteeInCharge}): every system then treats it as an AI club, so its squad is signed and
 * registered, the retained list kept, friendlies arranged, a trainer engaged and any ground works decided the way the
 * AI does them for every other club (AI clubs are unaffected: they run their own close season either way). The
 * letters of those months went to nobody (the secretary was not there) and are dropped, except the draws, which stay
 * read. Then the career begins on the desk day and one committee letter says what was done and why.
 */
public final class AugustStart {

    private static final String TAG = "AugustStart";

    /** the inbox type of the committee's summary letter */
    public static final String MSG_SUMMARY = "START_AUGUST_SUMMARY";

    /** what the close season did for the club, for the letter and the tests */
    public record Summary(LocalDateTime from, LocalDateTime to, int men, int fit, int signed, int released,
            int friendlies, Person trainer, List<GroundWork> works, String meetingLeague, LocalDateTime meetingDay,
            LocalDateTime firstLeagueMatch) {
    }

    private AugustStart() {
    }

    /**
     * Plays the days from the game's date to {@code deskDay} with the committee in charge of the player's club, then
     * moves the game's start to {@code deskDay}. Autosave is off meanwhile (no slot written before the career begins).
     *
     * @return what was done for the club (null when the player has no club: the world only moves on)
     */
    public static Summary playCloseSeason(Futtoboru app, SaveGame game, LocalDateTime deskDay) {
        return playCloseSeason(app, game, deskDay, StartProgress.NONE);
    }

    /**
     * As {@link #playCloseSeason(Futtoboru, SaveGame, LocalDateTime)}, telling {@code progress} each day (FIX-START-HOLIDAY):
     * while the committee is in charge the world's matches play on the instant result and the Monday talk and
     * open-market bids wait for the desk (D31: a 1965 start took minutes); a cancel stops the days, the career then
     * beginning on the day reached.
     */
    public static Summary playCloseSeason(Futtoboru app, SaveGame game, LocalDateTime deskDay, StartProgress progress) {
        StartProgress told = progress != null ? progress : StartProgress.NONE;
        FuttoboruGameEngine engine = app.getGameEngine();
        LocalDateTime from = game.getGameDate();
        if (engine == null || from == null || deskDay == null || !deskDay.isAfter(from)) {
            return null;
        }
        Club club = game.getCurrentClub();
        Set<Long> before = playerIds(club);
        Map<Message, Boolean> kept = new IdentityHashMap<>();
        for (Message m : game.getAllMessages()) {
            kept.put(m, Boolean.TRUE);
        }
        int works = club != null && club.getCommittee() != null ? club.getCommittee().getGroundWorks().size() : 0;

        boolean autosave = engine.getAutosave().isEnabled();
        engine.getAutosave().setEnabled(false);
        game.setCommitteeInCharge(true);
        int total = (int) java.time.temporal.ChronoUnit.DAYS.between(from.toLocalDate(), deskDay.toLocalDate());
        int guard = total * 2 + 8;
        try {
            told.day(0, total, game.getGameDate().toLocalDate());
            while (game.getGameDate().toLocalDate().isBefore(deskDay.toLocalDate()) && guard-- > 0
                    && !told.cancelled()) {
                readDraws(app, game);
                engine.continueGame();
                told.day((int) java.time.temporal.ChronoUnit.DAYS.between(from.toLocalDate(),
                        game.getGameDate().toLocalDate()), total, game.getGameDate().toLocalDate());
            }
        } finally {
            game.setCommitteeInCharge(false);
            engine.getAutosave().setEnabled(autosave);
        }
        if (game.getGameDate().toLocalDate().isBefore(deskDay.toLocalDate()) && told.cancelled()) {
            Log.info(Log.UI_MENU, TAG + ": the start run was cancelled on " + game.getGameDate().toLocalDate());
        } else if (game.getGameDate().toLocalDate().isBefore(deskDay.toLocalDate())) {
            Log.warn(Log.UI_MENU, TAG + ": the close season stopped on " + game.getGameDate().toLocalDate());
        }
        // the months' letters went to nobody: dropped, except the draws (read)
        game.getAllMessages().removeIf(m -> m != null && !kept.containsKey(m) && !Boolean.TRUE.equals(m.getIsMandatory()));
        game.setGameStartDate(game.getGameDate());
        Log.info(Log.UI_MENU, TAG + ": close season played " + from.toLocalDate() + " to " + game.getGameDate().toLocalDate());
        if (club == null) {
            return null;
        }

        Set<Long> after = playerIds(club);
        int signed = 0;
        for (Long id : after) {
            if (!before.contains(id)) {
                signed++;
            }
        }
        int released = 0;
        for (Long id : before) {
            if (!after.contains(id)) {
                released++;
            }
        }
        int fit = 0;
        for (Player p : club.getPlayers()) {
            if (p != null && Availability.isAvailable(p, game.getGameDate())) {
                fit++;
            }
        }
        List<GroundWork> newWorks = new ArrayList<>();
        if (club.getCommittee() != null) {
            List<GroundWork> all = club.getCommittee().getGroundWorks();
            for (int i = Math.min(works, all.size()); i < all.size(); i++) {
                newWorks.add(all.get(i));
            }
        }
        LocalDateTime firstLeague = firstLeagueMatch(club);
        String meetingLeague = null;
        LocalDateTime meetingDay = null;
        League league = CommitteeManager.leagueOf(game, club);
        if (league != null && league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                LocalDateTime day = e != null && e.getReElection() != null ? e.getReElection().getMeeting() : null;
                if (day != null && !day.isBefore(from) && day.isBefore(game.getGameDate())) {
                    meetingLeague = league.getName();
                    meetingDay = day;
                }
            }
        }
        return new Summary(from, game.getGameDate(), after.size(), fit, signed, released,
                friendlies(club, firstLeague), StaffRoles.trainerOf(game, club), newWorks, meetingLeague, meetingDay,
                firstLeague);
    }

    /** As the player does at the Draw button: a pending draw is delivered and read (time stops at an unread one). */
    private static void readDraws(Futtoboru app, SaveGame game) {
        if (game.getScheduledMessages() != null) {
            for (Message m : new ArrayList<>(game.getScheduledMessages())) {
                // a scheduled draw blocks whatever its date (MatchResultRecorder.hasMandatoryDrawBlocker)
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                    app.getGameEngine().getMessageManager().deliverMessage(m);
                }
            }
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && Boolean.TRUE.equals(m.getIsMandatory())) {
                m.setIsRead(true);
            }
        }
    }

    private static Set<Long> playerIds(Club club) {
        if (club == null || club.getPlayers() == null) {
            return Collections.emptySet();
        }
        Set<Long> ids = new HashSet<>();
        for (Player p : club.getPlayers()) {
            if (p != null && p.getPerson() != null && p.getPerson().getId() != null) {
                ids.add(p.getPerson().getId());
            }
        }
        return ids;
    }

    /** the club's first League match still to come, or null */
    static LocalDateTime firstLeagueMatch(Club club) {
        LocalDateTime first = null;
        for (List<Match> list : List.of(club.getScheduledMatches(), club.getProposedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && m.getMatchType() != null && m.getMatchType() == Match.LEAGUE_MATCH
                        && m.getMatchDateTime() != null && (first == null || m.getMatchDateTime().isBefore(first))) {
                    first = m.getMatchDateTime();
                }
            }
        }
        return first;
    }

    /** friendlies proposed, fixed or played since the start, up to the first League match (all when none is fixed) */
    static int friendlies(Club club, LocalDateTime firstLeague) {
        int n = 0;
        for (List<Match> list : List.of(club.getProposedMatches(), club.getScheduledMatches(), club.getPlayedMatches())) {
            if (list == null) {
                continue;
            }
            for (Match m : list) {
                if (m != null && FriendlyArranger.isFriendly(m) && (firstLeague == null || m.getMatchDateTime() == null
                        || m.getMatchDateTime().isBefore(firstLeague))) {
                    n++;
                }
            }
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ the letter

    /** The committee's letter: what was done in the close season and why (null without a committee). */
    public static Message letter(SaveGame game, Club club, Summary s) {
        if (game == null || club == null || s == null || club.getCommittee() == null) {
            return null;
        }
        StringBuilder lines = new StringBuilder();
        line(lines, LanguageModLoader.format("start_aug_squad", s.men(), s.fit(), s.signed()));
        line(lines, LanguageModLoader.format("start_aug_retained", s.men() - s.signed(), s.released()));
        line(lines, s.firstLeagueMatch() != null
                ? LanguageModLoader.format("start_aug_friendlies", s.friendlies(),
                        GameFormat.mediumDate(s.firstLeagueMatch().toLocalDate()))
                : LanguageModLoader.format("start_aug_friendlies_nofixtures", s.friendlies()));
        Person t = s.trainer();
        line(lines, t != null ? LanguageModLoader.format("start_aug_trainer", fullName(t))
                : LanguageModLoader.getValue("start_aug_trainer_none"));
        if (s.works().isEmpty()) {
            line(lines, LanguageModLoader.getValue("start_aug_ground_none"));
        } else {
            for (GroundWork w : s.works()) {
                line(lines, LanguageModLoader.format("start_aug_ground",
                        LanguageModLoader.getValue(GroundWorks.nameKey(w.getKind())),
                        w.getReadyOn() != null ? GameFormat.mediumDate(w.getReadyOn().toLocalDate()) : ""));
            }
        }
        line(lines, s.meetingDay() != null
                ? LanguageModLoader.format("start_aug_meeting", s.meetingLeague(),
                        GameFormat.mediumDate(s.meetingDay().toLocalDate()))
                : LanguageModLoader.getValue("start_aug_meeting_none"));
        Message m = CommitteeManager.letter(game, club, club.getCommittee(), MSG_SUMMARY, s.to(),
                "msg_start_aug_title", "msg_start_aug_text", fullName(game.getOwner()),
                GameFormat.mediumDate(s.from().toLocalDate()), lines.toString().strip());
        m.setActionScreen(GameScreenId.MAIN_SQUAD);
        return m;
    }

    private static void line(StringBuilder out, String text) {
        out.append("- ").append(text).append('\n');
    }

    private static String fullName(Person p) {
        if (p == null) {
            return "";
        }
        return ((p.getName() != null ? p.getName() : "") + " " + (p.getLastname() != null ? p.getLastname() : ""))
                .trim();
    }
}
