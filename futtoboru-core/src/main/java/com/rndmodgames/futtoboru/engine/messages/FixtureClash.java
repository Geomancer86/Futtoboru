package com.rndmodgames.futtoboru.engine.messages;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.engine.temporal.FriendlyArranger;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * CUP65-05: a note to the secretary when his club has two competitive matches within {@link #CLASH_DAYS} days of each
 * other (a League Cup replay on Tuesday and a European away leg on Wednesday): the men play both. The scheduler is
 * not touched (the dates are the competitions'); the inbox line tells him in time ({@link #LOOKAHEAD_DAYS} days) to
 * rest or rotate. A friendly never counts. One letter per pair, however many days it is looked at.
 */
public final class FixtureClash {

    public static final String MSG_TYPE = "FIXTURE_CLASH";
    /** Two matches this many days apart or fewer clash (placeholder, D30). */
    public static final int CLASH_DAYS = 2;
    /** How far ahead the club's fixtures are looked at (placeholder, D30). */
    public static final int LOOKAHEAD_DAYS = 14;

    private FixtureClash() {
    }

    /** The pairs of the club's unplayed competitive matches in {@code [from, from + LOOKAHEAD_DAYS]} that clash. */
    public static List<Match[]> clashes(Club club, LocalDate from) {
        List<Match> upcoming = new ArrayList<>();
        for (Match m : club == null || club.getScheduledMatches() == null ? List.<Match>of() : club.getScheduledMatches()) {
            if (m != null && !Boolean.TRUE.equals(m.getIsPlayed()) && m.getMatchDateTime() != null && m.getMatchType() != null
                    && m.getMatchType() != Match.FRIENDLY_MATCH && !m.getMatchDateTime().toLocalDate().isBefore(from)
                    && !m.getMatchDateTime().toLocalDate().isAfter(from.plusDays(LOOKAHEAD_DAYS))
                    && !upcoming.contains(m) && club.getId() != null
                    && (club.getId().equals(m.getHomeClubId()) || club.getId().equals(m.getAwayClubId()))) {
                // CUP65-06: a cup's future-round slots sit in every entrant's list until the draw: only his own ties count
                upcoming.add(m);
            }
        }
        upcoming.sort(Comparator.comparing(Match::getMatchDateTime));
        List<Match[]> out = new ArrayList<>();
        for (int i = 0; i + 1 < upcoming.size(); i++) {
            long days = ChronoUnit.DAYS.between(upcoming.get(i).getMatchDateTime().toLocalDate(),
                    upcoming.get(i + 1).getMatchDateTime().toLocalDate());
            if (days <= CLASH_DAYS) {
                out.add(new Match[] { upcoming.get(i), upcoming.get(i + 1) });
            }
        }
        return out;
    }

    /** The day's step: a letter for each new clash of the player's club; returns the letters sent. */
    public static List<Message> daily(SaveGame game, MessageManager messages, LocalDateTime today) {
        List<Message> sent = new ArrayList<>();
        Club own = game != null ? game.getCurrentClub() : null;
        if (own == null || messages == null || today == null) {
            return sent;
        }
        for (Match[] pair : clashes(own, today.toLocalDate())) {
            Message m = letter(game, own, pair[0], pair[1]);
            if (!already(game, m)) {
                messages.deliverMessage(m);
                sent.add(m);
            }
        }
        return sent;
    }

    /** The letter: both matches, their days, and what it asks of him. */
    public static Message letter(SaveGame game, Club own, Match first, Match second) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MSG_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        String a = describe(game, own, first);
        String b = describe(game, own, second);
        m.setTitle(LanguageModLoader.format("fix_cup65_clash_title", a, b));
        String bodyKey = substitutes(game, first) ? "fix_cup65_clash_body" : "fix_r88_clash_body_rest"; // R88-02
        m.setPlainTextMessage(LanguageModLoader.format(bodyKey, a, b, own.getName(),
                String.valueOf(ChronoUnit.DAYS.between(first.getMatchDateTime().toLocalDate(),
                        second.getMatchDateTime().toLocalDate()))));
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }

    /** R88-02: true where the rules of the day allow substitutes (rotation is then a plan), else the men are rested */
    public static boolean substitutes(SaveGame game, Match match) {
        if (match.getMatchDateTime() == null) {
            return true;
        }
        return com.rndmodgames.futtoboru.engine.simulation.InstantSubstitutes
                .rule(match.getMatchDateTime().toLocalDate(),
                        com.rndmodgames.futtoboru.engine.era.EraRules.competitionOf(game, match),
                        com.rndmodgames.futtoboru.engine.era.EraRules.homeCountryOf(game, match))
                .allows();
    }

    private static String describe(SaveGame game, Club own, Match match) {
        Club home = game.getClubById(match.getHomeClubId());
        Club away = game.getClubById(match.getAwayClubId());
        Club opponent = own.getId() != null && own.getId().equals(match.getHomeClubId()) ? away : home;
        return MessageManager.competitionNameOf(game, match) + " "
                + LanguageModLoader.format(own.getId() != null && own.getId().equals(match.getHomeClubId())
                        ? "fix_cup65_clash_home" : "fix_cup65_clash_away", opponent != null ? opponent.getName() : "?")
                + " (" + FriendlyArranger.formatDate(match.getMatchDateTime()) + ")";
    }

    private static boolean already(SaveGame game, Message m) {
        for (Message old : game.getAllMessages() == null ? List.<Message>of() : game.getAllMessages()) {
            if (old != null && MSG_TYPE.equals(old.getMessageType()) && m.getTitle().equals(old.getTitle())) {
                return true;
            }
        }
        return false;
    }
}
