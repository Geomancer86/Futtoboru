package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.messages.LetterTokens;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.committee.Committee;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.WageCap;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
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
    /** RULE-WAGE: the raise would pass the League's maximum wage */
    public static final String OVER_CAP = "terms_wage_cap";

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

    /**
     * RULE-WAGE: {@link #whyNot(Club, Player, LocalDate)}, and {@link #OVER_CAP} when the standard raise would pass
     * the League's maximum wage (a man paid the maximum cannot be raised).
     */
    public static String whyNot(SaveGame game, Club club, Player p, LocalDate day) {
        String why = whyNot(club, p, day);
        if (why != null || game == null || day == null) {
            return why;
        }
        PlayerContract c = club.getContractForPlayer(p.getId());
        return WageCap.over(Shortlists.pounds(proposedPence(c)), Signings.wageCap(game, club, day)) ? OVER_CAP : null;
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
        if (WageCap.over(Shortlists.pounds(weeklyPence), Signings.wageCap(game, club, now.toLocalDate()))) {
            return OVER_CAP; // RULE-WAGE: the League's maximum wage (every club, D31)
        }
        Committee.WageDecision vote = Committee.approveWage(game, club, Shortlists.pounds(weeklyPence));
        if (vote.voted() && Shortlists.isHuman(game, club)) {
            Signings.post(game, club, now, Signings.MSG_VOTE,
                    LanguageModLoader.format("signing_vote_title", CandidateSources.name(p.getPerson())),
                    LanguageModLoader.format(vote.approved() ? "signing_vote_yes_body" : "signing_vote_no_body",
                            LetterTokens.player(p, CandidateSources.name(p.getPerson())), Signings.money(club.getId(), weeklyPence),
                            com.rndmodgames.futtoboru.engine.finances.BookMoney.text(club, vote.bandWeekly()), vote.yes(), vote.no()));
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

    /** AIP-03: an AI club considers a reward this often a week (placeholder, D30) */
    static final double AI_REWARD_A_WEEK = 0.15;
    /** AIP-03: a regular must be at least this high in spirits to be rewarded (placeholder; level is 50) */
    static final double REWARD_SPIRITS = 58.0;

    /**
     * AIP-03 (D31), Mondays: an AI club rewards one of its men by the same {@link #raise} the player's club uses. The man
     * is one of its best eleven (its judges' reading, {@link ClubJudges}), high in spirits, rated above the eleven's mean
     * and paid no more than the eleven's mean wage (under his worth). The club must carry the new wage like any AI wage
     * ({@link Poaching#canPay}: its band plus the stretch, a season of it in hand, a wage its committee would pass),
     * so a raise never takes a club into debt; the raise itself still goes to {@link Committee#approveWage}.
     * Stream {@code recruit:reward:<club>:<day>}.
     *
     * @return how many men were raised
     */
    public static int aiDaily(SaveGame game, LocalDateTime now, RandomSource root) {
        if (game == null || now == null || root == null || now.getDayOfWeek() != DayOfWeek.MONDAY) {
            return 0;
        }
        LocalDate day = now.toLocalDate();
        int raised = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getId() == null || Shortlists.isHuman(game, club) || club.getPlayers().size() < 11) {
                continue;
            }
            RandomSource rng = root.fork("recruit:reward:" + CandidateSources.clubKey(club) + ":" + day);
            if (rng.nextDouble() >= AI_REWARD_A_WEEK) {
                continue;
            }
            Player p = deserving(game, club, root, day);
            if (p == null) {
                continue;
            }
            PlayerContract c = club.getContractForPlayer(p.getId());
            int pence = proposedPence(c);
            if (Poaching.canPay(game, club, pence / 12, day) && RAISED.equals(raise(game, club, p, pence, now))) {
                raised++;
            }
        }
        return raised;
    }

    /** @return the club's best man who is high in spirits, above the eleven's mean and under its mean wage; or null */
    static Player deserving(SaveGame game, Club club, RandomSource root, LocalDate day) {
        ClubJudges judges = ClubJudges.of(game, club, root);
        List<Player> men = new ArrayList<>();
        for (Player p : club.getPlayers()) {
            PlayerContract c = p.getId() != null ? club.getContractForPlayer(p.getId()) : null;
            if (c != null && !c.isAmateur()) {
                men.add(p);
            }
        }
        men.sort(Comparator.comparingDouble((Player p) -> -judges.ability(p)).thenComparing(Player::getId));
        List<Player> eleven = men.subList(0, Math.min(11, men.size()));
        if (eleven.size() < 11) {
            return null;
        }
        double meanAbility = 0;
        double meanWage = 0;
        for (Player p : eleven) {
            meanAbility += judges.ability(p) / eleven.size();
            meanWage += ContractBand.shillings(club.getContractForPlayer(p.getId()).getWeeklyWage())
                    / (double) eleven.size();
        }
        for (Player p : eleven) {
            if (Spirits.of(p) >= REWARD_SPIRITS && judges.ability(p) >= meanAbility
                    && ContractBand.shillings(club.getContractForPlayer(p.getId()).getWeeklyWage()) <= meanWage + 1e-6
                    && whyNot(club, p, day) == null) {
                return p;
            }
        }
        return null;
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
