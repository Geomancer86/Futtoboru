package com.rndmodgames.futtoboru.tables.main;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * UXP-09: the "Lately" lines of Home: the club's last few results and the newest letters, read only (no UI code).
 */
public final class HomeNews {

    /** one played match of the club, with the club of the other side (null when unknown) for the link */
    public record Played(Match match, Club opponent, boolean home, int goalsFor, int goalsAgainst, String competition) {
    }

    private HomeNews() {
    }

    /** the club's last {@code n} played matches, newest first */
    public static List<Played> recentResults(SaveGame game, Club club, int n) {
        List<Played> out = new ArrayList<>();
        if (game == null || club == null) {
            return out;
        }
        List<Match> matches = new ArrayList<>();
        if (club.getPlayedMatches() != null) {
            matches.addAll(club.getPlayedMatches());
        }
        if (club.getScheduledMatches() != null) {
            matches.addAll(club.getScheduledMatches());
        }
        matches.removeIf(m -> m == null || !Boolean.TRUE.equals(m.getIsPlayed()) || m.getMatchDateTime() == null
                || m.getHomeGoals() == null || m.getAwayGoals() == null);
        matches.sort(Comparator.comparing(Match::getMatchDateTime).reversed());
        java.util.Set<Object> seen = new java.util.HashSet<>();
        for (Match m : matches) {
            if (out.size() >= n) {
                break;
            }
            if (m.getId() != null && !seen.add(m.getId())) {
                continue;
            }
            boolean home = Objects.equals(club.getId(), m.getHomeClubId());
            Club opponent = game.getClubById(home ? m.getAwayClubId() : m.getHomeClubId());
            String competition = m.isTestMatch() ? LanguageModLoader.getValue("test_match_name")
                    : HomeDashboard.competitionName(game, m.getCompetitionId());
            out.add(new Played(m, opponent, home, home ? m.getHomeGoals() : m.getAwayGoals(),
                    home ? m.getAwayGoals() : m.getHomeGoals(), competition));
        }
        return out;
    }

    /** the titles of the {@code n} newest letters that are in the tray (not filed, not deleted), newest first */
    public static List<Message> newestLetters(SaveGame game, LocalDateTime today, int n) {
        List<Message> out = new ArrayList<>();
        if (game == null) {
            return out;
        }
        for (Message m : game.getAllMessages()) {
            if (m != null && m.getTitle() != null && !Boolean.TRUE.equals(m.getIsFiled())
                    && !Boolean.TRUE.equals(m.getIsDeleted()) && m.getMessageTime() != null
                    && (today == null || !m.getMessageTime().toLocalDate().isAfter(today.toLocalDate()))) {
                out.add(m);
            }
        }
        out.sort(Comparator.comparing(Message::getMessageTime).reversed());
        return out.size() > n ? new ArrayList<>(out.subList(0, n)) : out;
    }
}
