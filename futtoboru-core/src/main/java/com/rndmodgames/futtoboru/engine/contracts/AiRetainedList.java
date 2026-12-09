package com.rndmodgames.futtoboru.engine.contracts;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Advice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Reason;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Voice;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RET-02g (docs/design/RETAINED_LIST.md section 6, D31): an AI club's April list, decided through the same
 * {@link RetainedAdvice} the player reads and the same {@link FollowAdvice} presses his bulk buttons make. An AI
 * secretary the committee trusts ({@link #TRUST_FROM}) follows his trainer; one it doubts does as the committee says
 * (the 1 May rule itself, {@link FollowAdvice#applyCommittee}). Following the trainer, the committee still holds the
 * numbers: a man it lets go because the squad is full stays let go, and a man the trainer has nothing to say of
 * (no reason either way) is the committee's. Every choice keeps the voice followed and its
 * reason codes, so any AI list can be read in the same words as the player's ("let go: his pace is going").
 * No draws of its own (the view's seeded whim is the only one).
 */
public final class AiRetainedList {

    /** The committee's confidence from which an AI secretary follows his trainer (placeholder, D30) */
    public static final int TRUST_FROM = 55;

    /** The voice an AI club followed for a man */
    public enum Followed { TRAINER, COMMITTEE }

    /** One man's fate on an AI list, and why: the voice followed, its verdict and reasons */
    public record Choice(Advice advice, Followed followed, Voice voice) {
        public boolean letGo() {
            return voice.verdict() == Verdict.LET_GO;
        }

        public List<Reason> reasons() {
            return voice.reasons();
        }
    }

    /** The club's list: the voice it followed and every man it decided, in the committee's rank order */
    public record Decision(Followed followed, List<Choice> choices) {
        public Decision {
            choices = Collections.unmodifiableList(new ArrayList<>(choices));
        }

        /** The men it let go */
        public List<Choice> letGo() {
            List<Choice> out = new ArrayList<>();
            for (Choice c : choices) {
                if (c.letGo()) {
                    out.add(c);
                }
            }
            return out;
        }
    }

    private AiRetainedList() {
    }

    /** FIX-LINDEBT2: the log line when the committee's own view keeps professionals on expenses only */
    private static void logOnExpenses(Club club, CommitteeView view) {
        int n = 0;
        for (CommitteeView.Choice c : view.choices()) {
            if (c.undecided() && c.onExpenses()) {
                n++;
            }
        }
        if (n > 0) {
            com.rndmodgames.futtoboru.system.Log.info(com.rndmodgames.futtoboru.system.Log.ENGINE_GAME, "AiRetainedList",
                    club.getName() + "'s committee keeps " + n
                            + " professionals on expenses only: last year's books carry no wage");
        }
    }

    /** @return true when the committee trusts its secretary enough for him to follow the trainer */
    public static boolean followsTrainer(ClubCommittee committee) {
        return committee != null && committee.getConfidence() >= TRUST_FROM;
    }

    /**
     * Decides every undecided man of {@code ending} (all of them at an AI club, whose marks were cleared).
     *
     * @param day the rollover day (ages, asks)
     */
    public static Decision decide(SaveGame g, RandomSource root, Club club, List<PlayerContract> ending, int season,
            LocalDate day) {
        CommitteeView view = CommitteeView.of(g, root, club, ending, season, day);
        List<Advice> advice = RetainedAdvice.of(club, view, day);
        boolean trainer = followsTrainer(club.getCommittee());
        List<Choice> out = new ArrayList<>();
        if (!trainer) {
            for (Advice a : advice) {
                if (FollowAdvice.undecided(a.contract())) {
                    out.add(new Choice(a, Followed.COMMITTEE, a.committee()));
                }
            }
            FollowAdvice.applyCommittee(view);
            logOnExpenses(club, view);
            return new Decision(Followed.COMMITTEE, out);
        }
        for (Advice a : advice) {
            if (!FollowAdvice.undecided(a.contract())) {
                continue;
            }
            CommitteeView.Choice c = view.of(a.contract());
            if (c != null && (c.release() == CommitteeView.Release.SQUAD_FULL || a.trainer().reasons().isEmpty())) {
                FollowAdvice.applyCommittee(c); // the numbers, or a man the trainer has nothing to say of
                out.add(new Choice(a, Followed.COMMITTEE, a.committee()));
            } else {
                out.add(new Choice(a, Followed.TRAINER, a.trainer()));
            }
        }
        FollowAdvice.Result followed = FollowAdvice.apply(advice, true, view.band(), day);
        // FIX-DEBT (D31): the committee still holds the purse: the trainer's offers fit the club's means
        List<PlayerContract> offers = new ArrayList<>();
        for (Advice a : advice) {
            if (followed.kept().contains(a.player())) {
                offers.add(a.contract());
            }
        }
        if (StartingTerms.booksBare(club, season + 1, day)) {
            // FIX-LINDEBT2 (D31): last year's books carry no wage: the trainer's men are kept on expenses only
            int turned = CommitteeView.toExpenses(offers);
            if (turned > 0) {
                com.rndmodgames.futtoboru.system.Log.info(com.rndmodgames.futtoboru.system.Log.ENGINE_GAME,
                        "AiRetainedList", club.getName() + "'s committee keeps " + turned
                                + " professionals on expenses only: last year's books carry no wage");
            }
        } else {
            CommitteeView.trimOffers(club, offers, view.means());
        }
        return new Decision(Followed.TRAINER, out);
    }
}
