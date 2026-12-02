package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Advice;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Verdict;
import com.rndmodgames.futtoboru.engine.contracts.RetainedAdvice.Voice;

/**
 * RET-02c (RETAINED_LIST.md 3.2, "Bulk"): "Follow the trainer" / "Follow the committee" fill every undecided man's
 * choice from one voice's advice. Drafts only: nothing is sent, a man the secretary already decided (or one with terms
 * out or settled) is left alone.
 * <ul>
 * <li>Keep: retained at what he asks (the trainer) or at the committee's offer.</li>
 * <li>Keep if cheap: retained at the wage the voice names ("keep at 25s or under").</li>
 * <li>Let go: not retained.</li>
 * </ul>
 * Summer pay (the trainer): the band's share of the wage when he has summer pay now, else none (an amateur keeps
 * his terms). The committee's press is {@link #applyCommittee}: the 1 May rule itself.
 */
public final class FollowAdvice {

    /** What one press changed: the men now retained (at their offer) and the men now let go, in list order */
    public record Result(List<Player> kept, List<Player> letGo) {
        public Result {
            kept = Collections.unmodifiableList(new ArrayList<>(kept));
            letGo = Collections.unmodifiableList(new ArrayList<>(letGo));
        }

        /** @return how many men changed */
        public int changed() {
            return kept.size() + letGo.size();
        }
    }

    private FollowAdvice() {
    }

    /** @return true when the secretary has not decided the man and no terms are out or settled */
    public static boolean undecided(PlayerContract c) {
        return c != null && c.getRetain() == null && c.getAnswer() == null && c.getOfferSentDate() == null;
    }

    /**
     * Applies one voice to every undecided man of the advice.
     *
     * @param trainer  true = the trainer's voice, false = the committee's
     * @param nextBand next season's band (his asking wage, summer pay); may be null (wages left as they are)
     * @param day      the day of the press (his age for the ask)
     */
    public static Result apply(List<Advice> advice, boolean trainer, ContractBand nextBand, LocalDate day) {
        List<Player> kept = new ArrayList<>();
        List<Player> letGo = new ArrayList<>();
        for (Advice a : advice) {
            PlayerContract c = a.contract();
            if (!undecided(c)) {
                continue;
            }
            Voice voice = trainer ? a.trainer() : a.committee();
            if (voice.verdict() == Verdict.LET_GO) {
                c.setRetain(PlayerContract.Retain.NOT_RETAINED);
                letGo.add(a.player());
                continue;
            }
            c.setRetain(PlayerContract.Retain.RETAINED);
            BigDecimal wage = wageFor(a, voice, nextBand, day);
            if (c.isAmateur() || wage == null) {
                if (c.getOfferedWage() == null) {
                    c.setOfferedWage(c.getWeeklyWage());
                    c.setOfferedSummerWage(c.getSummerWage());
                }
            } else {
                c.setOfferedWage(wage);
                c.setOfferedSummerWage(c.hasSummerPay() && nextBand != null ? ContractTerms.summerFor(wage, nextBand)
                        : BigDecimal.ZERO);
            }
            kept.add(a.player());
        }
        return new Result(kept, letGo);
    }

    /**
     * The committee's voice, exactly as the 1 May rollover would decide an undecided man ({@link CommitteeView}: its
     * offer and its summer pay after the means cut), so following the committee is the promise kept early.
     */
    public static Result applyCommittee(CommitteeView view) {
        List<Player> kept = new ArrayList<>();
        List<Player> letGo = new ArrayList<>();
        for (CommitteeView.Choice choice : view.choices()) {
            PlayerContract c = choice.contract();
            if (!undecided(c)) {
                continue;
            }
            (applyCommittee(choice) ? kept : letGo).add(choice.player());
        }
        return new Result(kept, letGo);
    }

    /**
     * The committee's choice for one man (RET-02g: an AI club following its trainer still lets the committee settle
     * some men).
     *
     * @return true when it keeps him
     */
    static boolean applyCommittee(CommitteeView.Choice choice) {
        PlayerContract c = choice.contract();
        if (!choice.keep()) {
            c.setRetain(PlayerContract.Retain.NOT_RETAINED);
            return false;
        }
        c.setRetain(PlayerContract.Retain.RETAINED);
        if (choice.wage() != null) {
            c.setOfferedWage(choice.wage());
            c.setOfferedSummerWage(choice.summer());
        } else if (c.getOfferedWage() == null) {
            c.setOfferedWage(c.getWeeklyWage());
            c.setOfferedSummerWage(c.getSummerWage());
        }
        return true;
    }

    /** The wage a keeping voice offers: the named wage (keep if cheap, the committee's offer), else what he asks */
    static BigDecimal wageFor(Advice a, Voice voice, ContractBand nextBand, LocalDate day) {
        if (voice.wage() != null && voice.wage().signum() > 0) {
            return voice.wage();
        }
        if (nextBand == null || a.player() == null) {
            return null;
        }
        BigDecimal asking = ContractTerms.askingWage(a.player(), nextBand, day);
        return asking != null && asking.signum() > 0 ? asking : null;
    }
}
