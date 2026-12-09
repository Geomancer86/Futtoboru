package com.rndmodgames.futtoboru.engine.era;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.morale.Spirits;
import com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * SCOT-PLAY-2: the "expenses" a strictly amateur Scottish club pays its men (broken time made good, travel) while the
 * SFA allows no wages (to May 1893). A real weekly line in the club's books ({@code ClubExpenses.menExpenses}), paid in
 * the playing season to the men who turn out (at most {@link #MEN_PAID}), at the club's policy:
 * <ul>
 * <li>{@link #STRICT}: true travel only ({@link #STRICT_PENCE} a man). Cheap, but the men grumble a little each week
 * ({@link #STRICT_SPIRITS}) and an English offer tempts them more ({@link #STRICT_FEAR}).</li>
 * <li>{@link #GENEROUS}: lost time paid handsomely ({@link #GENEROUS_PENCE} a man), the open secret of Scottish
 * "shamateurism". Dear, but the men are content ({@link #GENEROUS_SPIRITS}) and a man sought from England refuses more
 * often ({@link #GENEROUS_FEAR}).</li>
 * </ul>
 * The player's club chooses on the Finances screen (saved, strict until it chooses). D31: an AI Scottish club of a
 * league (gates to pay from, men England wants) pays generously while it has the means ({@link #AI_GENEROUS_MEANS} in
 * hand); a club outside any league, or short of money, keeps to true travel (Queen's Park's way); no draw. Any other club pays
 * nothing here, so English (and Argentine) careers are untouched. Every number is a placeholder (D30).
 */
public final class AmateurExpenses {

    public static final String STRICT = "strict";
    public static final String GENEROUS = "generous";

    /** a man's week of true travel: one shilling (placeholder, D30) */
    public static final int STRICT_PENCE = 12;
    /** a man's week of lost time paid handsomely: five shillings (placeholder, D30) */
    public static final int GENEROUS_PENCE = 60;
    /** the men paid each week: those who turn out, the eleven (placeholder) */
    public static final int MEN_PAID = 11;
    /** spirits a week (0..100 scale) for each man paid strictly / generously (placeholders) */
    static final double STRICT_SPIRITS = -0.5;
    static final double GENEROUS_SPIRITS = 1.0;
    /** the change to a sought man's chance of refusing England (placeholders) */
    static final double STRICT_FEAR = -0.05;
    static final double GENEROUS_FEAR = 0.15;
    /** an AI league club pays generously while it has this much in hand (pounds, placeholder) */
    static final BigDecimal AI_GENEROUS_MEANS = new BigDecimal("40");

    private AmateurExpenses() {
    }

    /** @return true when the club pays its men expenses under this rule: a Scottish club whose body is strictly amateur */
    public static boolean applies(SaveGame game, Club club, LocalDate day) {
        return ScotchProfessors.isScottishClub(club) && Amateurism.strict(game, club, day);
    }

    /** @return the club's policy: the player's choice (strict until he chooses), an AI club's by its means */
    public static String policyOf(SaveGame game, Club club) {
        if (club == null) {
            return STRICT;
        }
        if (game != null && Shortlists.isHuman(game, club)) {
            String chosen = club.getId() != null ? game.getExpensesPolicies().get(String.valueOf(club.getId())) : null;
            return GENEROUS.equals(chosen) ? GENEROUS : STRICT;
        }
        BigDecimal balance = club.getClubBalance() != null ? club.getClubBalance() : BigDecimal.ZERO;
        boolean league = game != null && com.rndmodgames.futtoboru.engine.season.Leagues.of(game, club) != null;
        return league && balance.compareTo(AI_GENEROUS_MEANS) >= 0 ? GENEROUS : STRICT;
    }

    /** The player's choice for his club (any other value reads as strict). */
    public static void choose(SaveGame game, Club club, String policy) {
        if (game != null && club != null && club.getId() != null) {
            game.getExpensesPolicies().put(String.valueOf(club.getId()), GENEROUS.equals(policy) ? GENEROUS : STRICT);
        }
    }

    /** @return the bundle key of the policy's words ("true travel only") */
    public static String nameKey(String policy) {
        return GENEROUS.equals(policy) ? "scotplay2_policy_generous" : "scotplay2_policy_strict";
    }

    /** @return the bundle key of what the policy does to the men ("the men grumble and England tempts them more") */
    public static String whyKey(String policy) {
        return GENEROUS.equals(policy) ? "scotplay2_policy_why_generous" : "scotplay2_policy_why_strict";
    }

    /** @return the pence a man gets a week under the policy */
    public static int pencePerMan(String policy) {
        return GENEROUS.equals(policy) ? GENEROUS_PENCE : STRICT_PENCE;
    }

    /** @return the men paid this week: the club's active engagements, at most {@link #MEN_PAID} */
    public static int menPaid(Club club) {
        int n = 0;
        if (club != null && club.getPlayerContracts() != null) {
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c != null && Boolean.TRUE.equals(c.getIsActive())) {
                    n++;
                }
            }
        }
        return Math.min(n, MEN_PAID);
    }

    /**
     * @return the week's men's expenses (pounds) of the club from {@code day}: nothing when the rule does not apply or in
     *         the close season. Pure (the Finances forecast samples it).
     */
    public static BigDecimal weekly(SaveGame game, Club club, LocalDate day) {
        if (day == null || !applies(game, club, day) || ContractCalendar.isCloseSeason(club, day)) {
            return BigDecimal.ZERO;
        }
        int pence = pencePerMan(policyOf(game, club)) * menPaid(club);
        return BigDecimal.valueOf(pence).divide(BigDecimal.valueOf(240), 2, RoundingMode.HALF_UP);
    }

    /** After the week is booked: the club's men feel the policy (strict grumbling, generous content). */
    public static void afterBooking(SaveGame game, Club club, BigDecimal paid) {
        if (club == null || paid == null || paid.signum() <= 0 || club.getPlayers() == null) {
            return;
        }
        double delta = GENEROUS.equals(policyOf(game, club)) ? GENEROUS_SPIRITS : STRICT_SPIRITS;
        for (Player p : club.getPlayers()) {
            if (p != null) {
                Spirits.shift(p, delta);
            }
        }
    }

    /** @return the change to the chance that a man of the club refuses an English offer (0 when the rule does not apply) */
    public static double fearShift(SaveGame game, Club club, LocalDate day) {
        if (!applies(game, club, day)) {
            return 0;
        }
        return GENEROUS.equals(policyOf(game, club)) ? GENEROUS_FEAR : STRICT_FEAR;
    }
}
