package com.rndmodgames.futtoboru.autotest;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Competition;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.Match;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.engine.FuttoboruGameEngine;
import com.rndmodgames.futtoboru.engine.simulation.MatchResultRecorder;

/**
 * REV-NAC67-IN (D85): a reusable seam to see the 1967 Nacional from an interior club that took its Regional route.
 * Starts a 1967 Argentina career on the instant result and presses Continue day by day (mandatory letters read, the
 * day's match played from its preview) until the Nacional's edition exists (the Regional is done, its group winners
 * seated by the data's {@code STAGE GW} edge). So nobody waits for luck: the player's club's own Regional group matches
 * are given as wins (2-0) the day they fall due, the only thing the seam fakes; everything else is the game's own day.
 * Test code only; a run to the Nacional's eve is a few minutes on the instant result.
 */
public final class Nac67Seam {

    /** Group A of the 1967 Regional (qualification.json, argentine-torneo-regional): the interior club of the seam */
    public static final String INTERIOR_CLUB = "gimnasia-y-esgrima-de-jujuy";
    public static final String REGIONAL = "argentine-torneo-regional";

    public final Career1965 run;

    private Nac67Seam(Career1965 run) {
        this.run = run;
    }

    /** a 1967 Argentina career as {@code clubDataId}'s manager on the instant result */
    public static Nac67Seam start(String clubDataId) {
        return new Nac67Seam(Career1965.start("1967", "argentina", clubDataId, List.of("argentina"), false));
    }

    public void finish() {
        Career1965.finish();
        com.rndmodgames.futtoboru.engine.finances.CareerCurrency.useGame(null);
    }

    /** @return the 1967 edition of {@code competition}, or null */
    public CompetitionEdition edition(String competition) {
        for (Competition c : run.game.getAllLeagues()) {
            if (c != null && competition.equals(c.getDataId()) && c.getEditions() != null) {
                for (CompetitionEdition e : c.getEditions()) {
                    if (e != null && e.getStartDate() != null && e.getStartDate().getYear() == 1967) {
                        return e;
                    }
                }
            }
        }
        return null;
    }

    /** presses Continue until the Nacional's edition exists (its first day is still to come) or {@code limit} passes */
    public CompetitionEdition seatNacional(LocalDate limit) {
        while (!today().isAfter(limit)) {
            CompetitionEdition nac = edition("argentine-nacional");
            if (nac != null) {
                return nac;
            }
            day(true);
        }
        return null;
    }

    public LocalDate today() {
        return run.game.getGameDate().toLocalDate();
    }

    /** one day as the Continue button plays it; {@code rig}: the player's Regional group matches due are 2-0 wins */
    public void day(boolean rig) {
        FuttoboruGameEngine engine = run.engine;
        LocalDateTime before = run.game.getGameDate();
        for (int press = 0; press < 8 && !run.game.getGameDate().isAfter(before); press++) {
            for (Message m : run.game.getAllMessages()) {
                if (m != null && Boolean.TRUE.equals(m.getIsMandatory()) && !Boolean.TRUE.equals(m.getIsRead())) {
                    m.setIsRead(true);
                    m.setIsMandatory(false);
                }
            }
            if (rig) {
                rigRegional();
            }
            if (engine.getNextGameAction() == FuttoboruGameEngine.MATCH_PREVIEW_ACTION) {
                engine.playMatchAndContinue();
            } else {
                engine.continueGame();
            }
        }
    }

    /** the player's own Regional matches of today: 2-0 to his club, recorded the way a played match is */
    private void rigRegional() {
        Club mine = run.game.getCurrentClub();
        CompetitionEdition regional = edition(REGIONAL);
        if (mine == null || regional == null || mine.getScheduledMatches() == null) {
            return;
        }
        for (Match m : new ArrayList<>(mine.getScheduledMatches())) {
            if (m != null && regional.getId().equals(m.getCompetitionEditionId()) && !Boolean.TRUE.equals(m.getIsPlayed())
                    && m.getMatchDateTime() != null && !m.getMatchDateTime().toLocalDate().isAfter(today())) {
                boolean home = mine.getId().equals(m.getHomeClubId());
                m.setHomeGoals(home ? 2 : 0);
                m.setAwayGoals(home ? 0 : 2);
                m.setIsPlayed(Boolean.TRUE);
                new MatchResultRecorder(run.app, run.engine.getMessageManager()).record(m);
            }
        }
    }

    /** a convenience for tests: has the SplitYear Nacional of 1967 been opened by the game itself */
    public static boolean opened(CompetitionEdition nacional) {
        return nacional != null && !nacional.getParticipantClubsIds().isEmpty();
    }
}
