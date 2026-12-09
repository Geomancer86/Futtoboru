package com.rndmodgames.futtoboru.engine.cup;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * PT-B02: a cup edition is drawn exactly once. The state is the saved fixtures themselves (a tie of the edition in
 * some club's scheduled or played list, or a champion), so it survives leaving the screen and save/load.
 */
public final class CupDrawGuard {

    private CupDrawGuard() {
    }

    /** True when the edition was drawn already: it has a tie scheduled or played, or a winner. */
    public static boolean isDrawn(SaveGame game, CompetitionEdition edition) {
        if (edition == null || game == null) {
            return false;
        }
        if (edition.getChampionsId() != null) {
            return true;
        }
        for (Club club : game.getAllClubs()) {
            if (club == null) {
                continue;
            }
            for (List<Match> list : Arrays.asList(club.getScheduledMatches(), club.getPlayedMatches())) {
                if (list == null) {
                    continue;
                }
                for (Match m : list) {
                    if (m != null && m.getCompetitionEditionId() != null
                            && m.getCompetitionEditionId().equals(edition.getId())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /** The ties of the edition still in the clubs' fixtures (each once) */
    public static List<Match> existingTies(SaveGame game, CompetitionEdition edition) {
        List<Match> ties = new ArrayList<>();
        for (Club club : game.getAllClubs()) {
            if (club == null || club.getScheduledMatches() == null) {
                continue;
            }
            for (Match m : club.getScheduledMatches()) {
                if (m != null && m.getCompetitionEditionId() != null
                        && m.getCompetitionEditionId().equals(edition.getId()) && !ties.contains(m)) {
                    ties.add(m);
                }
            }
        }
        return ties;
    }

    /**
     * Draws the cup once: builds the bracket and adds it to the clubs. Idempotent: an edition already drawn is left
     * untouched and its existing ties are returned.
     */
    public static List<Match> draw(SaveGame game, Competition cup, CompetitionEdition edition, LocalDateTime firstRound,
            int weeksBetweenRounds, RandomSource rng) {
        if (isDrawn(game, edition)) {
            return existingTies(game, edition);
        }
        if (cup == null || edition == null || edition.getParticipantClubsIds() == null
                || edition.getParticipantClubsIds().isEmpty()) {
            return new ArrayList<>();
        }
        List<Match> all = new CupBracketGenerator(game.getIdAllocator(), rng).generateCompleteBracket(
                edition.getParticipantClubsIds(), cup.getId(), edition.getId(), firstRound, weeksBetweenRounds);
        if (all == null) {
            return new ArrayList<>();
        }
        for (Match match : all) {
            if (match == null || match.getRound() == null) {
                continue;
            }
            if (match.getRound() == 1) {
                if (match.getHomeClubId() != null && match.getAwayClubId() != null) {
                    addTo(game.getClubById(match.getHomeClubId()), match);
                    addTo(game.getClubById(match.getAwayClubId()), match);
                }
            } else if (match.getRound() > 1) {
                for (Long clubId : edition.getParticipantClubsIds()) {
                    addTo(game.getClubById(clubId), match);
                }
            }
        }
        edition.setParticipantClubs(edition.getParticipantClubsIds().size());
        return all;
    }

    private static void addTo(Club club, Match match) {
        if (club == null) {
            return;
        }
        if (club.getScheduledMatches() == null) {
            club.setScheduledMatches(new ArrayList<>());
        }
        for (Match m : club.getScheduledMatches()) {
            if (m != null && m.getId() != null && m.getId().equals(match.getId())) {
                return;
            }
        }
        club.getScheduledMatches().add(match);
    }
}
