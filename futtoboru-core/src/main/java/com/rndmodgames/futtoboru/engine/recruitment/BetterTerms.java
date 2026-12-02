package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SQD-02: better terms in any month. A club raises a man's weekly wage to keep him when another club calls
 * ({@link Poaching}'s approach already weighs his current wage against the rival's) or as a reward. One function,
 * {@link #raise}, for the player's club and for AI clubs (D31): the wage goes through
 * {@link Committee#approveWage(SaveGame, Club, BigDecimal)} (over the band or the club's means it is voted on, the
 * player's club gets the vote by letter), the engagement keeps its end date, his spirits lift
 * ({@link #SPIRITS_LIFT}) and he is not raised again for {@link #COOLDOWN_DAYS} days.
 *
 * <p>An AI club answers a rival's approach ({@link Poaching}, SQD-03) with {@link #answerCall}; every number here is a
 * placeholder (D30).
 */
public final class BetterTerms {

    public static final String RAISED = "raised";
    public static final String VOTED_DOWN = Signings.VOTED_DOWN;
    public static final String NOT_HIS = "terms_not_ours";
    public static final String AMATEUR = "terms_amateur";
    public static final String TOO_SOON = "terms_too_soon";

    /** the raise offered: his wage times this (placeholder) */
    static final double RAISE = 1.15;
    /** days before the same man may be raised again (placeholder) */
    public static final int COOLDOWN_DAYS = 60;
    /** a raise lifts his spirits by this (placeholder; MOR-01a scale 0..100) */
    static final double SPIRITS_LIFT = 4.0;

    private BetterTerms() {
    }

    /** @return the weekly wage offered, in pence: his wage plus a raise, at least a shilling more, whole shillings */
    public static int proposedPence(PlayerContract c) {
        int now = c != null ? ContractBand.shillings(c.getWeeklyWage()) : 0;
        int raised = Math.max(now + 1, (int) Math.ceil(now * RAISE));
        return raised * 12;
    }

    /** @return the bundle key saying why he cannot be raised now, or null when he can */
    public static String whyNot(Club club, Player p, LocalDate day) {
        if (club == null || p == null || p.getId() == null || !club.getPlayers().contains(p)) {
            return NOT_HIS;
        }
        PlayerContract c = club.getContractForPlayer(p.getId());
        if (c == null || c.isAmateur()) {
            return AMATEUR;
        }
        if (c.getTermsRaised() != null && day != null
                && ChronoUnit.DAYS.between(c.getTermsRaised().toLocalDate(), day) < COOLDOWN_DAYS) {
            return TOO_SOON;
        }
        return null;
    }

    /** The committee's answer to the standard raise, without changing anything (for the button and its question). */
    public static Committee.WageDecision forecast(SaveGame game, Club club, Player p) {
        PlayerContract c = club != null && p != null ? club.getContractForPlayer(p.getId()) : null;
        return Committee.previewWage(game, club, Shortlists.pounds(proposedPence(c)), true); // FIX-RED6: a preview
    }

    /** {@link #raise(SaveGame, Club, Player, int, LocalDateTime)} at the standard raise. */
    public static String raise(SaveGame game, Club club, Player p, LocalDateTime now) {
        PlayerContract c = club != null && p != null ? club.getContractForPlayer(p.getId()) : null;
        return raise(game, club, p, proposedPence(c), now);
    }

    /**
     * Raises his weekly wage to {@code weeklyPence} (above his present wage).
     *
     * @return {@link #RAISED}; {@link #VOTED_DOWN} (nothing changed); or why not ({@link #NOT_HIS},
     *         {@link #AMATEUR}, {@link #TOO_SOON})
     */
    public static String raise(SaveGame game, Club club, Player p, int weeklyPence, LocalDateTime now) {
        String why = game != null && now != null ? whyNot(club, p, now.toLocalDate()) : NOT_HIS;
        if (why != null) {
            return why;
        }
        PlayerContract c = club.getContractForPlayer(p.getId());
        if (weeklyPence <= Signings.pence(c.getWeeklyWage())) {
            return NOT_HIS;
        }
        Committee.WageDecision vote = Committee.approveWage(game, club, Shortlists.pounds(weeklyPence));
        if (vote.voted() && Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, Signings.MSG_VOTE,
                    LanguageModLoader.format("signing_vote_title", CandidateSources.name(p.getPerson())),
                    LanguageModLoader.format(vote.approved() ? "signing_vote_yes_body" : "signing_vote_no_body",
                            CandidateSources.name(p.getPerson()), Signings.money(weeklyPence),
                            Money.format(vote.bandWeekly()), vote.yes(), vote.no()));
        }
        if (!vote.approved()) {
            return VOTED_DOWN;
        }
        c.setWeeklyWage(Shortlists.pounds(weeklyPence));
        c.setTermsRaised(now);
        Spirits.shift(p, SPIRITS_LIFT);
        return RAISED;
    }

    /** The answer in words (what the toast says). */
    public static String answer(String result, int weeklyPence) {
        if (RAISED.equals(result)) {
            return LanguageModLoader.format("terms_result_raised", Signings.money(weeklyPence));
        }
        if (VOTED_DOWN.equals(result)) {
            return LanguageModLoader.format("terms_result_voted_down", Signings.money(weeklyPence));
        }
        return LanguageModLoader.getValue(result);
    }

    /**
     * A rival offers {@code rivalPence} a week for the man: his club raises him (the standard raise, never past the
     * rival's offer) when it can carry it and the committee agrees.
     *
     * @return true when his wage was raised
     */
    static boolean answerCall(SaveGame game, Club club, Player p, int rivalPence, LocalDateTime now) {
        PlayerContract c = club.getContractForPlayer(p.getId());
        int pence = Math.min(proposedPence(c), rivalPence / 12 * 12);
        if (c == null || pence <= Signings.pence(c.getWeeklyWage()) || !Signings.affords(club, pence)) {
            return false;
        }
        return RAISED.equals(raise(game, club, p, pence, now));
    }
}
