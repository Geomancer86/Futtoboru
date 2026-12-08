package com.rndmodgames.futtoboru.engine.era;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.season.Leagues;
import com.rndmodgames.futtoboru.system.Log;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RULE-91: the Football League's levy on its members. On the day {@link EraRules#leagueLevyDuePence} says a levy falls
 * due (the meeting of 19 September 1891: five guineas a club towards the League's expenses, era event
 * {@code press-1891-league-meeting-nets-levy-blackburn-fine}), every club the Football League lists pays it once, the
 * player's club and the AI clubs alike (D31), booked as a one-off in the club's books. The era news tells the secretary.
 */
public final class LeagueLevy {

    private LeagueLevy() {
    }

    /** @return how many clubs paid the levy on {@code day} (0 on every other day) */
    public static int daily(SaveGame game, LocalDate day) {
        int pence = EraRules.leagueLevyDuePence(day);
        if (game == null || pence <= 0) {
            return 0;
        }
        League league = Leagues.topOf(game, Leagues.legacyPyramid());
        if (league == null || league.getLeagueClubs() == null) {
            return 0;
        }
        LocalDateTime now = game.getGameDate() != null ? game.getGameDate() : day.atStartOfDay();
        Set<Long> paid = new HashSet<>();
        for (Club listed : league.getLeagueClubs()) {
            Club club = listed != null && listed.getId() != null ? game.getClubById(listed.getId()) : null;
            if (club != null && paid.add(club.getId())) {
                Shortlists.book(club, pence, now);
            }
        }
        Log.info(Log.ENGINE_GAME, "LeagueLevy", paid.size() + " League clubs levied " + pence + "d on " + day);
        return paid.size();
    }
}
