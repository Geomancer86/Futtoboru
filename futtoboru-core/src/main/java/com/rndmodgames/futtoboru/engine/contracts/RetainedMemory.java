package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMover;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.data.RetainedWatch;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Advice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.TrainerFacts;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RET-02g (docs/design/RETAINED_LIST.md section 4, "Going against the advice has a visible price"): the committee
 * remembers a retained-list decision the secretary took against the advice when it turned out badly, as a mover
 * (WHY-01a) that lowers its confidence and stays named on the Committee screen for a season:
 * <ul>
 * <li>he kept a man the committee would have let go, and the man declined all the same (decided at the 1 May
 * rollover);</li>
 * <li>he let go a man the trainer or the committee would have kept, and the man did well at another club (watched
 * weekly until the next list opens: picked often and among the best by the trainer's own form rule).</li>
 * </ul>
 * A decision with the advice, or one the committee itself took for a man left undecided, never counts. Sizes are
 * placeholder (D30). No draws.
 */
public final class RetainedMemory {

    /** The confidence a regret costs (placeholder, D30) */
    public static final int REGRET_WEIGHT = 2;
    /** Matches at his new club before "he did well" can be said (placeholder) */
    public static final int DID_WELL_MIN_PICKED = 5;

    private RetainedMemory() {
    }

    /** @return true when keeping him went against the advice: the committee would have let him go */
    public static boolean keptAgainstAdvice(Advice a) {
        return a.committee().verdict() == Verdict.LET_GO;
    }

    /** @return true when letting him go went against the advice: the trainer or the committee would keep him */
    public static boolean letGoAgainstAdvice(Advice a) {
        return a.trainer().verdict() == Verdict.KEEP || a.committee().verdict() == Verdict.KEEP;
    }

    /**
     * At the 1 May rollover, once every man of the player's club has answered: a regret for each man kept against the
     * advice who declined, a watch on each man let go against it.
     *
     * @param advice      the advice on the list as the secretary left it (read before the committee settled the rest)
     * @param byCommittee the men the secretary left undecided (the committee's own choices: never held against him)
     * @param watchUntil  the next list's opening (the watch ends then)
     * @return the regrets recorded now
     */
    public static List<CommitteeMover> atRollover(ClubCommittee committee, List<Advice> advice,
            Set<PlayerContract> byCommittee, LocalDateTime now, LocalDateTime watchUntil) {
        List<CommitteeMover> regrets = new ArrayList<>();
        if (committee == null || advice == null) {
            return regrets;
        }
        for (Advice a : advice) {
            PlayerContract c = a.contract();
            if (c == null || byCommittee.contains(c)) {
                continue;
            }
            String name = ContractManager.nameOf(a.player());
            if (c.getRetain() == PlayerContract.Retain.RETAINED && c.getAnswer() == PlayerContract.Answer.DECLINED
                    && keptAgainstAdvice(a)) {
                regrets.add(new CommitteeMover(now, CommitteeMover.RETAINED_KEPT_DECLINED, REGRET_WEIGHT, name, null));
            } else if (c.getRetain() == PlayerContract.Retain.NOT_RETAINED && letGoAgainstAdvice(a)
                    && c.getPlayerId() != null) {
                committee.getRetainedWatch().add(new RetainedWatch(c.getPlayerId(), name, watchUntil));
            }
        }
        remember(committee, regrets);
        return regrets;
    }

    /**
     * The weekly judgement: a watched man who has done well at another club becomes a regret (added to the week's
     * {@code movers}); watches past their day end.
     *
     * @return the confidence the regrets cost this week
     */
    public static int weekly(SaveGame g, Club club, ClubCommittee committee, LocalDateTime today,
            List<CommitteeMover> movers) {
        if (committee == null || committee.getRetainedWatch().isEmpty()) {
            return 0;
        }
        int cost = 0;
        Map<String, Double> w = RetainedAdvice.rules();
        for (Iterator<RetainedWatch> it = committee.getRetainedWatch().iterator(); it.hasNext();) {
            RetainedWatch watch = it.next();
            if (watch.getUntil() == null || today.isAfter(watch.getUntil())) {
                it.remove();
                continue;
            }
            Club other = clubOf(g, watch.getPlayerId());
            if (other == null || other == club || (club.getId() != null && club.getId().equals(other.getId()))) {
                continue; // still free, or back with us
            }
            Player p = playerOf(other, watch.getPlayerId());
            LocalDate day = today.toLocalDate();
            if (p != null && didWell(RetainedAdvice.trainerFacts(other, p, day), w)) {
                CommitteeMover regret = new CommitteeMover(today, CommitteeMover.RETAINED_LET_GO_DID_WELL,
                        REGRET_WEIGHT, watch.getName(), other.getName());
                if (movers != null) {
                    movers.add(regret);
                }
                committee.addRetainedRegret(regret);
                cost += REGRET_WEIGHT;
                it.remove();
            }
        }
        return cost;
    }

    /** @return true when the trainer's own rule would call him one of the best: picked often, good form */
    public static boolean didWell(TrainerFacts f, Map<String, Double> w) {
        return f != null && f.picked() >= DID_WELL_MIN_PICKED && f.formAverage() > 0
                && f.formAverage() >= w.get("form-good-from");
    }

    /** Keeps the regrets (newest first) and lowers the confidence by their weight */
    static void remember(ClubCommittee committee, List<CommitteeMover> regrets) {
        if (regrets.isEmpty()) {
            return;
        }
        int cost = 0;
        for (int i = regrets.size() - 1; i >= 0; i--) {
            committee.addRetainedRegret(regrets.get(i));
            cost += regrets.get(i).getWeight();
        }
        committee.addMovers(regrets);
        committee.setConfidence(Math.max(0, Math.min(100, committee.getConfidence() - cost)));
    }

    private static Club clubOf(SaveGame g, Long playerId) {
        for (Club club : ContractManager.uniqueClubs(g)) {
            if (playerOf(club, playerId) != null) {
                return club;
            }
        }
        return null;
    }

    private static Player playerOf(Club club, Long playerId) {
        for (Player p : club.getPlayers()) {
            if (p != null && playerId.equals(ContractManager.idOf(p))) {
                return p;
            }
        }
        return null;
    }
}
