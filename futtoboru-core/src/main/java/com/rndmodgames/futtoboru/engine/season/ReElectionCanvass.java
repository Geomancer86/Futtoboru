package com.rndmodgames.futtoboru.engine.season;

import java.time.LocalDateTime;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.CompetitionEdition;
import com.rndmodgames.futtoboru.data.League;
import com.rndmodgames.futtoboru.data.ReElection;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.CandidateSources;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.game.Futtoboru;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RE-01: the canvass before the re-election vote. A club standing for re-election (or applying) can write to the
 * member clubs, travel to see them (it costs money), promise them fixtures, or do nothing; each choice adds a small
 * bonus to the candidate's standing in {@link ReElectionManager#hold}. The player's club chooses by letter
 * ({@link #choose}); AI candidates that have not canvassed by the meeting choose through the same function on their
 * own seeded stream ({@link #canvassAi}). The numbers are placeholders (D30).
 */
public final class ReElectionCanvass {

    public static final String WRITE = "write";
    public static final String TRAVEL = "travel";
    public static final String PROMISE = "promise";
    public static final String NONE = "none";

    /** Travel to the member clubs: five pounds in 1889 (D30: placeholder). */
    public static final int TRAVEL_PENCE = 1200;
    /** A letter to every member club: stamps and paper, 10s. */
    public static final int WRITE_PENCE = 120;

    static final double BONUS_WRITE = 0.03;
    static final double BONUS_TRAVEL = 0.10;
    static final double BONUS_PROMISE = 0.06;

    private ReElectionCanvass() {
    }

    /** The choices, in the order the letter offers them. */
    public static List<String> choices() {
        return List.of(WRITE, TRAVEL, PROMISE, NONE);
    }

    public static int costPence(String choice) {
        return TRAVEL.equals(choice) ? TRAVEL_PENCE : WRITE.equals(choice) ? WRITE_PENCE : 0;
    }

    /** What a choice adds to a candidate's standing (null or none: nothing). */
    public static double bonus(String choice) {
        return TRAVEL.equals(choice) ? BONUS_TRAVEL : PROMISE.equals(choice) ? BONUS_PROMISE
                : WRITE.equals(choice) ? BONUS_WRITE : 0.0;
    }

    /** @return the vote not yet held that {@code club} stands in (retiring or applicant), or null */
    public static ReElection pendingFor(SaveGame game, Club club) {
        if (game == null || club == null || game.getMainAuthority() == null
                || game.getMainAuthority().getLeagues() == null) {
            return null;
        }
        for (League league : com.rndmodgames.futtoboru.engine.season.Leagues.all(game)) {
            if (league == null || league.getEditions() == null) {
                continue;
            }
            for (CompetitionEdition e : league.getEditions()) {
                ReElection vote = e != null ? e.getReElection() : null;
                if (vote != null && !vote.isHeld() && vote.candidates().contains(club.getId())) {
                    return vote;
                }
            }
        }
        return null;
    }

    /** @return true when the player's club has nothing left to decide: it chose, or no vote waits for it */
    public static boolean answered(SaveGame game) {
        Club own = game != null ? game.getCurrentClub() : null;
        ReElection vote = pendingFor(game, own);
        return vote == null || vote.canvassOf(own.getId()) != null;
    }

    /** @return true when the club can take this choice now: a vote waits, it has not canvassed yet and can pay */
    public static boolean canChoose(SaveGame game, Club club, String choice) {
        ReElection vote = pendingFor(game, club);
        return vote != null && choices().contains(choice) && vote.canvassOf(club.getId()) == null
                && (costPence(choice) == 0 || CandidateSources.canAfford(club, costPence(choice)));
    }

    /**
     * The club's canvass: books the cost once and records the choice.
     *
     * @return true when it was recorded (false: no vote waits, already chosen, unknown choice, cannot pay)
     */
    public static boolean choose(SaveGame game, Club club, String choice, LocalDateTime now) {
        if (!canChoose(game, club, choice)) {
            return false;
        }
        Shortlists.book(club, costPence(choice), now);
        pendingFor(game, club).setCanvass(club.getId(), choice);
        return true;
    }

    /**
     * Every AI candidate that has not canvassed chooses now (draw on {@code reelection:canvass:<season>:<club>}):
     * travel when it can pay, else a promise or a letter. The player's club is never chosen for: no answer is "none".
     */
    static void canvassAi(Futtoboru game, ReElection vote, Long seasonId, Long ownClubId, LocalDateTime now) {
        for (Long id : vote.candidates()) {
            if (vote.canvassOf(id) != null) {
                continue;
            }
            if (id.equals(ownClubId)) {
                vote.setCanvass(id, NONE);
                continue;
            }
            Club club = game.getCurrentGame().getClubById(id);
            if (club == null) {
                continue;
            }
            RandomSource dice = game.random().fork("reelection:canvass:" + seasonId + ":" + id);
            double r = dice.nextDouble();
            String pick = r < 0.25 ? TRAVEL : r < 0.50 ? PROMISE : r < 0.80 ? WRITE : NONE;
            if (!choose(game.getCurrentGame(), club, pick, now)) {
                vote.setCanvass(id, pick.equals(TRAVEL) ? PROMISE : NONE); // could not pay: a promise costs nothing
            }
        }
    }
}
