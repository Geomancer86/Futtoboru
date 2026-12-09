package com.rndmodgames.futtoboru.engine.foreign;

import java.util.List;
import java.util.function.BiFunction;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.temporal.SeasonCalendar;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * LD-04 (LEAGUE_DETAIL, D73): a league at {@link LeagueDepth#QUICK} depth plays its AI-v-AI matches on the instant
 * result ({@code MatchSimulator} with the instant engine), whatever engine the world plays on: scores, scorers and
 * the table are saved, no event log. A match of the player's club, a cup tie, a friendly and every match of a
 * {@link LeagueDepth#FULL} league play as before.
 */
public final class QuickLeagues {

    /** The depth of a league data id in a season (start year); {@link LeagueDepth#of} unless a test swaps it. */
    private static volatile BiFunction<String, Integer, LeagueDepth> depth = LeagueDepth::of;

    private QuickLeagues() {
    }

    /** Test hook: the depth function used from now on; null goes back to {@link LeagueDepth#of}. */
    public static void useDepth(BiFunction<String, Integer, LeagueDepth> f) {
        depth = f != null ? f : LeagueDepth::of;
    }

    /** @return true when {@code match} is an AI-v-AI league match of a league at quick depth in its season */
    public static boolean playsQuick(SaveGame game, Match match) {
        if (game == null || match == null || match.getMatchType() == null
                || match.getMatchType() != Match.LEAGUE_MATCH) {
            return false;
        }
        Club mine = game.getCurrentClub();
        if (mine != null && mine.getId() != null
                && (mine.getId().equals(match.getHomeClubId()) || mine.getId().equals(match.getAwayClubId()))) {
            return false;
        }
        Competition league = leagueOf(game.getAllLeagues(), match.getCompetitionId());
        if (league == null || league.getDataId() == null) {
            return false;
        }
        Integer season = seasonOf(league, match);
        return season != null && depth.apply(league.getDataId(), season) == LeagueDepth.QUICK;
    }

    private static Competition leagueOf(List<Competition> leagues, Long id) {
        if (leagues == null || id == null) {
            return null;
        }
        for (Competition c : leagues) {
            if (c != null && id.equals(c.getId())) {
                return c;
            }
        }
        return null;
    }

    /** The start year of the match's season: its edition's start, else its date's season; null when neither is known. */
    private static Integer seasonOf(Competition league, Match match) {
        Long editionId = match.getCompetitionEditionId();
        if (editionId != null && league.getEditions() != null) {
            for (CompetitionEdition e : league.getEditions()) {
                if (e != null && editionId.equals(e.getId()) && e.getStartDate() != null) {
                    return e.getStartDate().getYear();
                }
            }
        }
        return match.getMatchDateTime() != null
                ? SeasonCalendar.startYearOf(match.getMatchDateTime().toLocalDate(), null) : null;
    }
}
