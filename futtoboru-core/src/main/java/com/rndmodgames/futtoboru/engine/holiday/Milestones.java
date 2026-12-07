package com.rndmodgames.futtoboru.engine.holiday;

import java.time.LocalDate;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.system.data.FoundedLeague;

/**
 * ARG-PLAY-8 (D71 Q5, "jump ahead"): the next milestone of a career, the day the committee runs the club to when the
 * secretary jumps ahead: the founding day of a league this career founds by its data (the Argentine Association
 * Football League of 7 March 1891 in an Argentina 1890 start; the league of 21 February 1893 after the 1891 one
 * lapsed; a league of his club's country only), else his club's next League match. A career with neither (a club
 * in a league whose fixtures are not drawn yet) has none, and the dialog does not offer it. Reads the game and the data only; draws nothing.
 */
public final class Milestones {

    /** What a milestone is. */
    public enum Kind {
        /** a league founded by its data */
        LEAGUE_FOUNDED,
        /** the club's next League match */
        LEAGUE_MATCH
    }

    /**
     * A milestone: its day, its kind and the name it is told by (the league's).
     *
     * @param day  the morning the jump ends on
     * @param kind what happens that day
     * @param name the league's name, or null when unknown
     */
    public record Milestone(LocalDate day, Kind kind, String name) {
    }

    private Milestones() {
    }

    /**
     * The next milestone after {@code today}, or null.
     *
     * @param game    the game being played (its club, its leagues)
     * @param founded the leagues the data founds in this career ({@code DatabaseLoader.getFoundedLeagues()})
     * @param names   the competition records by data id, for the league's name (may be null)
     * @param today   the game's day
     */
    public static Milestone next(SaveGame game, List<FoundedLeague> founded,
            java.util.function.Function<String, Competition> names, LocalDate today) {
        if (game == null || today == null) {
            return null;
        }
        Milestone best = null;
        Club club = game.getCurrentClub();
        String country = club != null && club.getCountry() != null ? club.getCountry().getDataId() : null;
        for (FoundedLeague f : founded == null ? List.<FoundedLeague>of() : founded) {
            LocalDate day = f.founded() == null ? null : f.founded().toLocalDate();
            if (day == null || !day.isAfter(today) || Leagues.byDataId(game, f.competitionDataId()) != null) {
                continue;
            }
            if (country != null && f.countryDataId() != null && !country.equals(f.countryDataId())) {
                continue; // the Irish League of an Argentine career is the world's news, not his milestone
            }
            if (game.getGameStartDate() != null && !f.founded().isAfter(game.getGameStartDate())) {
                continue; // founded at the start (LeagueFoundingDay.atStart), never a day of play
            }
            Competition c = names == null ? null : names.apply(f.competitionDataId());
            Milestone m = new Milestone(day, Kind.LEAGUE_FOUNDED, c != null ? c.getName() : f.competitionDataId());
            if (best == null || m.day().isBefore(best.day())) {
                best = m;
            }
        }
        if (club != null) {
            for (Match match : club.getScheduledMatches()) {
                if (match == null || match.getMatchType() == null || match.getMatchType() != Match.LEAGUE_MATCH
                        || Boolean.TRUE.equals(match.getIsPlayed()) || match.getMatchDateTime() == null) {
                    continue;
                }
                LocalDate day = match.getMatchDateTime().toLocalDate();
                if (day.isAfter(today) && (best == null || day.isBefore(best.day()))) {
                    var league = Leagues.of(game, club);
                    best = new Milestone(day, Kind.LEAGUE_MATCH, league != null ? league.getName() : null);
                }
            }
        }
        return best;
    }
}
