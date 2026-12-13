package com.rndmodgames.futtoboru.engine.messages;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.system.GameOptions;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * QOL-INBOX: the other grounds' results no longer arrive as one letter each. They are filed into one "Back numbers"
 * item per week (Monday to Sunday) that lists every result of the week under its day, as the papers printed them.
 * The player's own club's results still arrive as letters, and so does everything else; the Settings toggle
 * {@link GameOptions#resultsDigest()} (on by default) brings the old letter per result back.
 * <p>
 * The item's {@code actionData} is the ISO date of its week's Monday. Only the player's desk has letters: no AI side.
 */
public final class ResultsDigest {

    public static final String MSG_TYPE = "RESULTS_DIGEST";

    /** The key suffix of a week's second sheet (the other countries' results) */
    static final String ELSEWHERE = "|elsewhere";

    private ResultsDigest() {
    }

    /** True when this match's result goes to the week's digest instead of a letter of its own. */
    public static boolean files(SaveGame game, Match match) {
        if (!GameOptions.resultsDigest() || game == null || match == null) {
            return false;
        }
        Long own = ownClubId(game);
        return own == null || (!own.equals(match.getHomeClubId()) && !own.equals(match.getAwayClubId()));
    }

    /** The player's club, also while the committee runs it before he arrives (START-AUG); null when unemployed. */
    static Long ownClubId(SaveGame game) {
        Club club = game.getCurrentClub();
        if (club != null) {
            return club.getId();
        }
        return game.getOwner() != null ? game.getOwner().getCurrentClubId() : null;
    }

    /**
     * Files one result into its week's digest (made the first time a result of that week is filed); the digest comes
     * back to the top of the tray, unread.
     *
     * @return the digest
     */
    public static Message file(SaveGame game, Match match, Club home, Club away) {
        LocalDateTime when = match.getMatchDateTime() != null ? match.getMatchDateTime()
                : game.getGameDate() != null ? game.getGameDate() : LocalDateTime.of(1888, 9, 8, 15, 0);
        LocalDate day = when.toLocalDate();
        Message digest = digestOf(game, InboxBudget.weekStart(day), when, elsewhere(game, match));
        String header = GameFormat.longDate(day);
        String old = digest.getPlainTextMessage() != null ? digest.getPlainTextMessage() : "";
        // LINK-ALL-01: the line names its competition and clubs as tokens; the digest keeps the spans of earlier lines
        LetterTokens.append(digest, (old.contains(header) ? "" : "\n\n" + header) + "\n"
                + markedLine(game, match, home, away));
        if (digest.getMessageTime() == null || when.isAfter(digest.getMessageTime())) {
            digest.setMessageTime(when);
        }
        digest.setIsRead(false);
        digest.setIsDeleted(false);
        return digest;
    }

    /** "FA Cup: Preston North End 3, Bolton Wanderers 1" */
    static String line(SaveGame game, Match match, Club home, Club away) {
        if (match.getWalkoverClubId() != null) { // FIX-LINDEBT3: "FA Cup: Linfield scratched: ... could not meet the fare"
            boolean homeThrough = home != null && match.getWalkoverClubId().equals(home.getId());
            return com.rndmodgames.futtoboru.engine.cup.CupScratch.line(competitionName(game, match),
                    homeThrough ? home : away, homeThrough ? away : home);
        }
        return LanguageModLoader.format("results_digest_line", competitionName(game, match), nameOf(home),
                match.getHomeGoals(), nameOf(away), match.getAwayGoals());
    }

    /** LINK-ALL-01: {@link #line} with the competition and the two clubs as {@link LetterTokens} (a scratched tie stays plain) */
    public static String markedLine(SaveGame game, Match match, Club home, Club away) {
        if (match.getWalkoverClubId() != null) {
            return line(game, match, home, away);
        }
        String comp = competitionName(game, match);
        String compT = comp;
        Long cid = match.getCompetitionId();
        if (cid != null) {
            com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues
                    .ofMatchCompetition(game, cid);
            if (league != null && orEmpty(game.getAllLeagues()).stream().anyMatch(c -> c != null && cid.equals(c.getId()))) {
                compT = LetterTokens.league(league, comp);
            } else {
                for (Competition c : orEmpty(game.getAllCups())) {
                    if (c != null && cid.equals(c.getId())) {
                        compT = LetterTokens.cup(c, comp);
                    }
                }
            }
        }
        return LanguageModLoader.format("results_digest_line", compT, LetterTokens.club(home, nameOf(home)), match.getHomeGoals(),
                LetterTokens.club(away, nameOf(away)), match.getAwayGoals());
    }

    /** The week's digest, the one whose Monday is {@code monday}; made when the week has none yet. */
    public static Message digestOf(SaveGame game, LocalDate monday, LocalDateTime when) {
        return digestOf(game, monday, when, false);
    }

    /**
     * FIX-SCO65-B (SCO65-07): the career's own country's results are the week's first sheet; the other countries'
     * leagues and cups go to a second sheet ("elsewhere") that follows it, as the press-abroad section does.
     */
    public static Message digestOf(SaveGame game, LocalDate monday, LocalDateTime when, boolean elsewhere) {
        String key = elsewhere ? monday + ELSEWHERE : monday.toString();
        for (Message m : game.getAllMessages()) {
            if (m != null && MSG_TYPE.equals(m.getMessageType()) && key.equals(m.getActionData())) {
                return m;
            }
        }
        Message digest = new Message();
        digest.setId(game.nextLetterId());
        digest.setCategory(MessageCategory.MATCH);
        digest.setMessageType(MSG_TYPE);
        digest.setPriority(MessagePriority.LOW);
        if (elsewhere) {
            digest.setTitle(LanguageModLoader.format("results_digest_title_elsewhere", GameFormat.mediumDate(monday)));
            digest.setPlainTextMessage(LanguageModLoader.getValue("results_digest_intro_elsewhere"));
        } else {
            digest.setTitle(LanguageModLoader.format("results_digest_title", GameFormat.mediumDate(monday)));
            digest.setPlainTextMessage(LanguageModLoader.getValue("results_digest_intro"));
        }
        digest.setActionData(key);
        digest.setMessageTime(when);
        digest.setIsRead(false);
        digest.setIsDeleted(false);
        game.getAllMessages().add(digest);
        return digest;
    }

    /** True for a weekly results digest. */
    public static boolean isDigest(Message m) {
        return m != null && MSG_TYPE.equals(m.getMessageType());
    }

    /** True when the match's competition belongs to another country than the career's own (SCO65-07). */
    public static boolean elsewhere(SaveGame game, Match match) {
        if (game == null || match == null || match.getCompetitionId() == null) {
            return false;
        }
        Long cid = match.getCompetitionId();
        String country = null;
        com.rndmodgames.futtoboru.data.League league = com.rndmodgames.futtoboru.engine.season.Leagues
                .ofMatchCompetition(game, cid);
        if (league != null) {
            country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(league);
        } else {
            for (Competition c : orEmpty(game.getAllCups())) {
                if (c != null && cid.equals(c.getId())) {
                    country = com.rndmodgames.futtoboru.engine.country.CountryContext.of(c);
                }
            }
        }
        return country != null && !country.equals(com.rndmodgames.futtoboru.engine.country.CountryContext.home(game));
    }

    private static String competitionName(SaveGame game, Match match) {
        if (match.getCompetitionId() != null) {
            for (Competition c : orEmpty(game.getAllLeagues())) {
                if (c != null && match.getCompetitionId().equals(c.getId()) && c.getName() != null) {
                    return c.getName();
                }
            }
            for (Competition c : orEmpty(game.getAllCups())) {
                if (c != null && match.getCompetitionId().equals(c.getId()) && c.getName() != null) {
                    return c.getName();
                }
            }
        }
        return MessageManager.matchTypeName(match);
    }

    private static java.util.List<Competition> orEmpty(java.util.List<Competition> list) {
        return list != null ? list : java.util.List.of();
    }

    private static String nameOf(Club club) {
        return club != null && club.getName() != null ? club.getName() : "";
    }
}
