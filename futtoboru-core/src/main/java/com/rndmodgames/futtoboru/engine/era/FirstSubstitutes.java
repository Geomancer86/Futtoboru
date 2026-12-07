package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Substitution;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SUB-06 (D73, docs/design/ERA_RULES_1946_1966.md 6.5): the first substitute is news. The first man to come on in a
 * country's game (England: the League's rule of 21 August 1965; in real history Keith Peacock of Charlton Athletic was
 * the first) is told to the secretary as a press item with a why line, and so is his own club's first substitute.
 * <p>
 * Every club's first is counted alike (D31): the save keeps one id per country ({@code sub06-first:<country>}) and per
 * club ({@code sub06-first-club:<club id>}) in its announced list, so each is told once (a reload sends none again).
 * When the rule was already in force on the day before the game began, the real first came before the game and the
 * game does not claim one: the ids are kept, nothing is sent. Every match before 1965 has no substitution and sends
 * nothing.
 */
public final class FirstSubstitutes {

    public static final String MESSAGE_TYPE = "FIRST_SUBSTITUTE";
    static final String COUNTRY_PREFIX = "sub06-first:";
    static final String CLUB_PREFIX = "sub06-first-club:";

    private FirstSubstitutes() {
    }

    /**
     * Counts a just-recorded match's substitutions; the news of a first goes to the inbox (the country's first to every
     * secretary, a club's first to its own).
     *
     * @return the messages written (delivered when {@code messages} is not null), in the order of the substitutions
     */
    public static List<Message> afterMatch(SaveGame game, Match match, MessageManager messages) {
        List<Message> out = new ArrayList<>();
        if (game == null || match == null || match.getSubstitutions().isEmpty()) {
            return out;
        }
        String competition = EraRules.competitionOf(game, match);
        boolean before = ruledBeforeTheGame(game, competition, EraRules.homeCountryOf(game, match));
        Club own = game.getCurrentClub();
        for (Substitution s : match.getSubstitutions()) {
            Club club = s == null || s.getClubId() == null ? null : game.getClubById(s.getClubId());
            if (club == null) {
                continue;
            }
            String country = club.getCountry() != null && club.getCountry().getDataId() != null
                    ? club.getCountry().getDataId() : "unknown";
            boolean countryFirst = mark(game, COUNTRY_PREFIX + country);
            boolean clubFirst = mark(game, CLUB_PREFIX + club.getId());
            if (before) {
                continue; // the real firsts came before the game began
            }
            Message m = null;
            if (countryFirst) {
                m = countryNews(game, match, s, club, country);
            } else if (clubFirst && own != null && own == club) {
                m = clubNews(game, match, s, club);
            }
            if (m != null) {
                out.add(m);
                if (messages != null) {
                    messages.deliverMessage(m);
                }
            }
        }
        return out;
    }

    /** @return true when substitutes were already allowed in the competition on the day before the game began */
    static boolean ruledBeforeTheGame(SaveGame game, String competition, String homeCountry) {
        LocalDateTime start = game.getGameStartDate();
        if (start == null) {
            return false;
        }
        LocalDate dayBefore = start.toLocalDate().minusDays(1);
        return PostwarRules.substitutesAllowed(EraRules.matchAt(dayBefore, competition, homeCountry));
    }

    /** @return true when the id was not yet in the save's announced list (it is now) */
    private static boolean mark(SaveGame game, String id) {
        if (game.getAnnouncedEraEvents().contains(id)) {
            return false;
        }
        game.getAnnouncedEraEvents().add(id);
        return true;
    }

    static Message countryNews(SaveGame game, Match match, Substitution s, Club club, String country) {
        String competition = competitionName(game, match);
        String body = LanguageModLoader.format("sub_news_first_body", name(club, s.getOnId()), club.getName(),
                name(club, s.getOffId()), s.getMinute(), opponent(game, match, club), competition)
                + "\n" + LanguageModLoader.getValue(whyKey(s));
        String historyKey = historyKey(country);
        if (historyKey != null) {
            body += "\n" + LanguageModLoader.getValue(historyKey);
        }
        return message(LanguageModLoader.format("sub_news_first_title", competition), body, match, club);
    }

    static Message clubNews(SaveGame game, Match match, Substitution s, Club club) {
        String body = LanguageModLoader.format("sub_news_club_first_body", name(club, s.getOnId()),
                name(club, s.getOffId()), s.getMinute(), opponent(game, match, club))
                + "\n" + LanguageModLoader.getValue(whyKey(s));
        return message(LanguageModLoader.format("sub_news_club_first_title", club.getName()), body, match, club);
    }

    /** the real first in the country's history, where the game knows it (England: Keith Peacock, 1965); else null */
    static String historyKey(String country) {
        return "england".equals(country) ? "sub_news_first_history_england" : null;
    }

    /** the why line: the rule of the day that let him on */
    static String whyKey(Substitution s) {
        return s.getReason() == Substitution.Reason.KEEPER ? "sub_news_why_keeper"
                : s.getReason() == Substitution.Reason.TACTICAL ? "sub_news_why_any" : "sub_news_why_injury";
    }

    private static Message message(String title, String body, Match match, Club club) {
        Message m = new Message();
        m.setCategory(MessageCategory.MATCH);
        m.setMessageType(MESSAGE_TYPE);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setActionData(club.getId());
        m.setMessageTime(match.getMatchDateTime());
        m.setIsRead(false);
        m.setIsDeleted(false);
        m.setIsMandatory(false);
        return m;
    }

    private static String competitionName(SaveGame game, Match match) {
        Long id = match.getCompetitionId();
        if (id != null) {
            for (List<? extends Competition> list : java.util.Arrays.asList(game.getAllLeagues(), game.getAllCups())) {
                if (list == null) {
                    continue;
                }
                for (Competition c : list) {
                    if (c != null && id.equals(c.getId()) && c.getName() != null) {
                        return c.getName();
                    }
                }
            }
        }
        return LanguageModLoader.getValue("sub_news_the_game");
    }

    private static String opponent(SaveGame game, Match match, Club club) {
        Long other = club.getId().equals(match.getHomeClubId()) ? match.getAwayClubId() : match.getHomeClubId();
        Club c = other != null ? game.getClubById(other) : null;
        return c != null ? c.getName() : "?";
    }

    private static String name(Club club, Long playerId) {
        if (club.getPlayers() != null && playerId != null) {
            for (com.rndmodgames.futtoboru.data.Player p : club.getPlayers()) {
                if (p != null && playerId.equals(p.getId()) && p.getPerson() != null) {
                    String full = ((p.getPerson().getName() == null ? "" : p.getPerson().getName()) + " "
                            + (p.getPerson().getLastname() == null ? "" : p.getPerson().getLastname())).trim();
                    return full.isEmpty() ? "?" : full;
                }
            }
        }
        return "?";
    }
}
