package com.rndmodgames.futtoboru.engine.simulation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.HurtCall;
import com.rndmodgames.futtoboru.data.IntervalWord;
import com.rndmodgames.futtoboru.data.MatchInjury;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.StandingOrder;
import com.rndmodgames.futtoboru.data.TeamSheet;
import com.rndmodgames.futtoboru.engine.injuries.HurtMen;
import com.rndmodgames.futtoboru.engine.training.Training;
import com.rndmodgames.futtoboru.system.DatabaseLoader;
import com.rndmodgames.futtoboru.engine.training.TrainingRules;

/**
 * MATCH-02: who says which word at the change of ends, pure and without draws (D31: one function for every club).
 * The secretary's side says the word he chose at the interval, or else his captain applies the standing order on the
 * sheet ({@link StandingOrder#resolve}); an AI side's captain reads the score ({@link #aiWord}): behind, he throws men
 * forward; ahead, he keeps it tight; level, he says nothing (the two meet halfway, so the goals a game stay inside the
 * CAL-00 bands). The rule is a <b>placeholder</b> (D30). MATCH-03: each man hurt in the first half who can stand is
 * kept on, sent to the wing or taken off by the secretary's call, else by the trainer's advice ({@link #callsFor}).
 */
public final class IntervalWords {

    private IntervalWords() {
    }

    /** Every side an AI captain (the calibration sample with AI words on). */
    public static final IntervalHook AI = hook(null, null);

    /**
     * The word an AI captain says at the change.
     *
     * @param goalsFor     his side's goals at half time
     * @param goalsAgainst the other side's
     * @return the word, or null (nothing said: level)
     */
    public static IntervalWord aiWord(int goalsFor, int goalsAgainst) {
        int lead = goalsFor - goalsAgainst;
        if (lead < 0) {
            return IntervalWord.ATTACK;
        }
        return lead > 0 ? IntervalWord.TIGHT : null;
    }

    /**
     * The word one side carries into the second half.
     *
     * @param state        the match at the change of ends
     * @param home         the home side, else the away side
     * @param playerClubId the secretary's club (null: every side is an AI side)
     * @param said         the word the secretary chose at the interval for his side, null to leave it to the standing
     *                     order
     */
    public static IntervalWord wordFor(HalfTime state, boolean home, Long playerClubId, IntervalWord said) {
        int goalsFor = home ? state.homeGoals() : state.awayGoals();
        int goalsAgainst = home ? state.awayGoals() : state.homeGoals();
        Club club = home ? state.fixture().home() : state.fixture().away();
        if (playerClubId != null && club != null && playerClubId.equals(club.getId())) {
            if (said != null) {
                return said;
            }
            TeamSheet sheet = home ? state.fixture().homeSheet() : state.fixture().awaySheet();
            return sheet != null ? sheet.getStandingOrder().resolve(goalsFor, goalsAgainst) : null;
        }
        return aiWord(goalsFor, goalsAgainst);
    }

    /**
     * The hook of the game's instant result: both sides' words by {@link #wordFor}.
     *
     * @param playerClubId the secretary's club, null when he has none (all sides AI)
     * @param said         the word he chose at the interval, null for his standing order
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said) {
        return hook(playerClubId, said, Map.of());
    }

    /**
     * MATCH-03: the hook with the secretary's calls on his hurt men ({@code calls} by person id; a man not named gets
     * the trainer's advice, as every man of an AI side does, {@link #callsFor}).
     */
    public static IntervalHook hook(Long playerClubId, IntervalWord said, Map<Long, HurtCall> calls) {
        return state -> new IntervalDecisions(wordFor(state, true, playerClubId, said),
                wordFor(state, false, playerClubId, said), callsFor(state, true, playerClubId, calls),
                callsFor(state, false, playerClubId, calls));
    }

    /**
     * MATCH-03: what becomes of each of one side's men hurt in the first half who can still stand
     * ({@link HurtMen#standingAtInterval}): the secretary's call for a man of his side when he made one, else the
     * trainer's advice from the man's condition ({@link #trainerCall}); the same function for every club (D31). Empty
     * when nobody is hurt (the second half is then MATCH-02's bit for bit).
     */
    public static Map<Long, HurtCall> callsFor(HalfTime state, boolean home, Long playerClubId,
            Map<Long, HurtCall> said) {
        List<MatchInjury> hurt = home ? state.homeHurt() : state.awayHurt();
        List<MatchInjury> standing = HurtMen.standingAtInterval(hurt);
        if (standing.isEmpty()) {
            return Map.of();
        }
        Club club = home ? state.fixture().home() : state.fixture().away();
        boolean mine = playerClubId != null && club != null && playerClubId.equals(club.getId());
        Map<Long, HurtCall> out = new LinkedHashMap<>();
        for (MatchInjury i : standing) {
            HurtCall call = mine && said != null ? said.get(i.getPersonId()) : null;
            out.put(i.getPersonId(), call != null ? call : trainerCall(club, i.getPersonId()));
        }
        return out;
    }

    /** MATCH-03: the trainer's advice for a man of the club, from his condition ({@link HurtMen#advice}). */
    public static HurtCall trainerCall(Club club, Long personId) {
        Player p = playerOf(club, personId);
        return HurtMen.advice(p != null ? Training.conditionOf(p, TrainingRules.of(DatabaseLoader.getInstance())) : HurtMen.ADVICE_KEEP_FROM);
    }

    /** The club's man with that person id, or null. */
    public static Player playerOf(Club club, Long personId) {
        if (club != null && club.getPlayers() != null && personId != null) {
            for (Player p : club.getPlayers()) {
                if (p != null && p.getPerson() != null && personId.equals(p.getPerson().getId())) {
                    return p;
                }
            }
        }
        return null;
    }

    /**
     * MATCH-02: did the word work, for the captain's full-time line. Keep it tight works when nothing was let in after
     * the change; Go at them when the side won the second half; Steady on when it did not lose it.
     *
     * @return true / false, or null when there is nothing to say (no word, Say nothing)
     */
    public static Boolean worked(IntervalWord word, int secondFor, int secondAgainst) {
        if (word == null) {
            return null;
        }
        return switch (word) {
            case TIGHT -> secondAgainst == 0;
            case ATTACK -> secondFor > secondAgainst;
            case STEADY -> secondFor >= secondAgainst;
            case SILENT -> null;
        };
    }
}
