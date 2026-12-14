package com.rndmodgames.futtoboru.engine.committee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.StartingTerms;
import com.rndmodgames.futtoboru.engine.recruitment.Signings;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * G-05 (D28 Q1): what the rest of the game asks a club's committee. The secretary recruits; a weekly wage up to the
 * committee's band ({@link ClubCommittee#getWageBandPence()}, the R-02 band maximum for the club's standing) he may
 * agree alone, above it the committee votes ({@link #approveWage}). For G-04 contracts and recruitment.
 *
 * <p>The vote draws nothing: each member's seeded generosity, the confidence in the secretary, how far the wage is
 * above the band and the balance decide it, so asking twice gives the same answer.
 */
public final class Committee {

    /** Without a committee or band (before the first game day): the R-02 "middling" band maximum, 40s. */
    static final int DEFAULT_BAND_PENCE = 480;
    /** FIX-RED6: the even-handed member of a neutral forecast (generosity is drawn from 0 to 1). */
    static final double NEUTRAL_GENEROSITY = 0.5;
    /** Pence in a pound (pre-decimal). */
    static final BigDecimal PENCE_PER_POUND = BigDecimal.valueOf(240);

    private Committee() {
    }

    /**
     * The committee's answer to a wage; {@code shortOfMoney}: a new man's season of wages is not in hand
     * ({@link #approveSigning}), which put it to the vote or weighed in it.
     */
    public record WageDecision(boolean approved, boolean voted, int yes, int no, BigDecimal bandWeekly,
            boolean shortOfMoney, int shortOfMen) {

        public WageDecision(boolean approved, boolean voted, int yes, int no, BigDecimal bandWeekly) {
            this(approved, voted, yes, no, bandWeekly, false, 0);
        }

        public WageDecision(boolean approved, boolean voted, int yes, int no, BigDecimal bandWeekly,
                boolean shortOfMoney) {
            this(approved, voted, yes, no, bandWeekly, shortOfMoney, 0);
        }

        /** MEANS-01: the committee let it as the club is short of men ({@link #shortOfMen} the men it still may sign) */
        public boolean letShort() {
            return shortOfMen > 0;
        }
    }

    /**
     * May the secretary offer this weekly wage (the club's money, like {@code PlayerContract.getWeeklyWage()}, ECO-11)? With no game:
     * a preview ({@link #previewWage}), the band alone, nothing made or stored.
     *
     * @return approved without a vote when within the band; otherwise the members' vote (a majority approves)
     */
    public static WageDecision approveWage(Club club, BigDecimal weekly) {
        return decide(null, club, weekly, false, false, false);
    }

    /**
     * FIX-STOKE-2: as {@link #approveWage(Club, BigDecimal)}, and a wage that takes the club's bill beyond its means
     * ({@link #meansOf}: the ground's and, FIX-AIMONEY, last year's books) always goes to the vote, the excess over the
     * means counting like the excess over the band (a committee votes down what the gates cannot carry).
     */
    public static WageDecision approveWage(SaveGame game, Club club, BigDecimal weekly) {
        return decide(game, club, weekly, true, true, false);
    }

    /**
     * FIX-DISMISS (D31): a new man's wage, as {@link #approveWage(SaveGame, Club, BigDecimal)}, and the S-02 money rule
     * every AI club already keeps ({@link Signings#affords}: his season's wage in hand on top of a month of the bill)
     * binds the secretary too: a wage the club has not in hand goes to the vote even within the band, the shortfall
     * counting like the excess over the band. Before it a human secretary could engage a man a month on a club
     * outside the League (no ground means) with no gates to pay them, all within the band and never voted on.
     */
    public static WageDecision approveSigning(SaveGame game, Club club, BigDecimal weekly) {
        return decide(game, club, weekly, true, true, true, true);
    }

    /** FIX-DISMISS: the vote {@link #approveSigning} would hold today, for the signing form's forecast. */
    public static WageDecision previewSigning(SaveGame game, Club club, BigDecimal weekly) {
        return decide(game, club, weekly, true, false, true, true);
    }

    /**
     * MEANS-01: paid terms for a man the club already has (AMATEUR-PRO), voted as {@link #approveSigning} but with no
     * short-of-men leave: he adds no man to the side.
     */
    public static WageDecision approveTurn(SaveGame game, Club club, BigDecimal weekly) {
        return decide(game, club, weekly, true, true, true, false);
    }

    /** MEANS-01: the vote {@link #approveTurn} would hold today, for the button's forecast. */
    public static WageDecision previewTurn(SaveGame game, Club club, BigDecimal weekly) {
        return decide(game, club, weekly, true, false, true, false);
    }

    /**
     * FIX-RED6: a staff wage (a trainer) voted on the committee's band alone, not on the players' means; a club
     * without a committee gets it from the game's seed as for {@link #approveWage(SaveGame, Club, BigDecimal)}.
     */
    public static WageDecision approveStaffWage(SaveGame game, Club club, BigDecimal weekly) {
        // ECO-11: a staff wage is reckoned in pounds, the band in the club's own money
        return decide(game, club, com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(club, weekly), false, true,
                false);
    }

    /**
     * FIX-RED6: the vote as it would go today, for a form's forecast: nothing is made, stored or drawn. The members
     * are the committee's, or, when it has none, those {@link CommitteeManager#ensure} would seat from the game's
     * seed (not kept); with no game and no members, a neutral forecast: the vote of an even-handed member.
     *
     * @param meansCap whether the club's means count (as for a player's wage), or the band alone (staff)
     */
    public static WageDecision previewWage(SaveGame game, Club club, BigDecimal weekly, boolean meansCap) {
        return decide(game, club, weekly, meansCap, false, false);
    }

    private static WageDecision decide(SaveGame game, Club club, BigDecimal weekly, boolean meansCap, boolean seat,
            boolean signing) {
        return decide(game, club, weekly, meansCap, seat, signing, false);
    }

    private static WageDecision decide(SaveGame game, Club club, BigDecimal weekly, boolean meansCap, boolean seat,
            boolean signing, boolean newMan) {
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        BigDecimal band = bandWeekly(club);
        BigDecimal means = meansCap && game != null && game.getGameDate() != null && weekly != null
                ? meansOf(game, club) : null;
        double overMeans = 0;
        if (means != null && weekly.signum() > 0) {
            // FIX-AIMONEY: the excess over the means, as a share of the means (or of the wage, when the means are
            // smaller than it: books that carry nothing make any new wage a whole excess)
            BigDecimal over = ContractTerms.wageBill(club, false).add(weekly).subtract(means);
            overMeans = over.signum() > 0
                    ? over.divide(means.max(weekly), 4, RoundingMode.HALF_UP).doubleValue() : 0;
        }
        boolean relief = false;
        int men = 0;
        if (newMan && game != null && game.getGameDate() != null && weekly != null && weekly.signum() > 0
                && com.rndmodgames.futtoboru.engine.contracts.WageRelief.letsSign(game, club, weekly,
                        game.getGameDate().toLocalDate())) {
            // MEANS-01 rule 1: a club short of men may always sign up to its band's minimum, within the band's maximum
            // a man, the wages carried on the overdraft facility: no vote on the means or the money in hand
            men = com.rndmodgames.futtoboru.engine.contracts.WageRelief.menShort(game, club,
                    game.getGameDate().toLocalDate());
            if (weekly.compareTo(band) <= 0) {
                return new WageDecision(true, false, 0, 0, band, false, men);
            }
            overMeans = 0; // above the secretary's band the members still vote, on the band alone
            relief = true;
        }
        double shortfall = signing && !relief && club != null && weekly != null ? Signings.shortfall(club, weekly,
                game != null && game.getGameDate() != null ? game.getGameDate().toLocalDate() : null) : 0;
        boolean shortOfMoney = shortfall > 0;
        if (weekly == null || (weekly.compareTo(band) <= 0 && overMeans <= 0 && !shortOfMoney)) {
            return new WageDecision(true, false, 0, 0, band);
        }
        if (club == null) {
            return new WageDecision(false, false, 0, 0, band);
        }
        boolean empty = committee == null || committee.getMembers().isEmpty();
        List<CommitteeMember> members;
        int confidence;
        if (!empty) {
            members = committee.getMembers();
            confidence = committee.getConfidence();
        } else if (seat) {
            // FIX-RED4: a club reaching its first vote without a committee (a fixture, a club joining mid-career) or
            // with an empty one gets it here, seated from the same seed as at the setup; never an empty vote
            committee = CommitteeManager.seated(game, club);
            members = committee.getMembers();
            confidence = committee.getConfidence();
        } else {
            members = CommitteeManager.previewMembers(game, club); // FIX-RED6: not kept; empty without a game seed
            confidence = committee != null ? committee.getConfidence() : CommitteeManager.START_CONFIDENCE;
        }
        double excess = Math.max(weekly.subtract(band).divide(band, 4, RoundingMode.HALF_UP).doubleValue(), 0)
                + overMeans + shortfall;
        // ECO-11: the wage and the band are in the club's own money, as its books are
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balanceBooks(club);
        // a year of the extra wage the club can carry: easier; a club in debt: harder
        double money = balance.signum() < 0 ? -0.25
                : balance.compareTo(weekly.subtract(band).multiply(BigDecimal.valueOf(52))) >= 0 ? 0.1 : -0.1;
        double mood = (confidence - 50) / 100.0 - excess + money;
        if (members.isEmpty()) {
            return new WageDecision(NEUTRAL_GENEROSITY + mood >= 0.5, true, 0, 0, band, shortOfMoney, men); // FIX-RED6: no one made up
        }
        int yes = 0;
        int no = 0;
        for (CommitteeMember member : members) {
            if (member.getGenerosity() + mood >= 0.5) {
                yes++;
            } else {
                no++;
            }
        }
        return new WageDecision(carried(members, yes, no, mood), true, yes, no, band, shortOfMoney, men);
    }

    /**
     * MGR-04: a majority carries the vote; on a tie the chairman (the president, under every kind of body) gives his
     * casting vote the way he voted. A body with no chairman leaves a tie lost, as before.
     */
    static boolean carried(List<CommitteeMember> members, int yes, int no, double mood) {
        if (yes != no) {
            return yes > no;
        }
        CommitteeMember chair = CommitteeBodies.chair(members);
        return chair != null && chair.getGenerosity() + mood >= 0.5;
    }

    /** MGR-04: true when the vote was tied and the chairman's casting vote decided it. */
    public static boolean castingVote(WageDecision d) {
        return d != null && d.voted() && d.yes() > 0 && d.yes() == d.no();
    }

    /**
     * FIX-AIMONEY (D31): what the club may pay its men a playing week, for a wage vote: the ground's means and what
     * last year's books carry ({@link StartingTerms#engagingMeans}), the lower; null when neither sets a limit. Before
     * it the vote read the ground alone, which sets no limit outside the Football League: an AI club deep in debt
     * turned six amateurs paid in a season, and a player's club could do the same.
     */
    static BigDecimal meansOf(SaveGame game, Club club) {
        java.time.LocalDate day = game.getGameDate().toLocalDate();
        return StartingTerms.engagingMeans(game, club, ContractCalendar.seasonOf(day), day);
    }

    /**
     * @return the weekly wage the secretary may agree without a vote, in the club's own money (pounds for a £ club;
     *         ECO-11: the committee's band is kept in it, the default turned into it)
     */
    public static BigDecimal bandWeekly(Club club) {
        ClubCommittee committee = club != null ? club.getCommittee() : null;
        int pence = committee != null && committee.getWageBandPence() != null ? committee.getWageBandPence()
                : defaultBandPence(club);
        if (com.rndmodgames.futtoboru.engine.grounds.GroundLeases.patronSays(club)) { // GRD-03a: a patron's say in signings
            pence = (int) Math.round(pence * com.rndmodgames.futtoboru.engine.grounds.GroundLeases.SAY_BAND);
        }
        return BigDecimal.valueOf(pence).divide(PENCE_PER_POUND, 2, RoundingMode.HALF_UP);
    }

    private static int defaultBandPence(Club club) {
        BigDecimal rate = com.rndmodgames.futtoboru.engine.finances.BookMoney.rate(club);
        return rate == null ? DEFAULT_BAND_PENCE
                : BigDecimal.valueOf(DEFAULT_BAND_PENCE).multiply(rate).setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    /** @return true when this club's committee dismissed that person (it does not take him back) */
    public static boolean hasDismissed(Club club, Long personId) {
        return club != null && personId != null && club.getCommittee() != null
                && club.getCommittee().getDismissedIds().contains(personId);
    }

    private static final java.util.Map<String, String> ROLE_KEYS = java.util.Map.of(
            CommitteeMember.PRESIDENT, "committee_role_president",
            CommitteeMember.TREASURER, "committee_role_treasurer",
            CommitteeMember.MEMBER, "committee_role_member");

    private static final java.util.Map<String, String> OCCUPATION_KEYS = java.util.Map.ofEntries(
            java.util.Map.entry("mill_owner", "committee_occupation_mill_owner"),
            java.util.Map.entry("publican", "committee_occupation_publican"),
            java.util.Map.entry("brewer", "committee_occupation_brewer"),
            java.util.Map.entry("solicitor", "committee_occupation_solicitor"),
            java.util.Map.entry("schoolmaster", "committee_occupation_schoolmaster"),
            java.util.Map.entry("doctor", "committee_occupation_doctor"),
            java.util.Map.entry("merchant", "committee_occupation_merchant"),
            java.util.Map.entry("manufacturer", "committee_occupation_manufacturer"),
            java.util.Map.entry("clergyman", "committee_occupation_clergyman"),
            java.util.Map.entry("shopkeeper", "committee_occupation_shopkeeper"),
            java.util.Map.entry("colliery_agent", "committee_occupation_colliery_agent"),
            java.util.Map.entry("builder", "committee_occupation_builder"));

    /** @return the bundle key of a member's role */
    public static String roleKey(String role) {
        return ROLE_KEYS.getOrDefault(role, "committee_role_member");
    }

    /** @return the bundle key of a member's occupation ({@code CommitteeManager.OCCUPATIONS}) */
    public static String occupationKey(String occupation) {
        String own = OCCUPATION_KEYS.get(occupation);
        if (own != null) {
            return own;
        }
        // FIX-ARGREV-01: a country's own trade (trades/<country>.json) has its key committee_occupation_<id>
        String key = "committee_occupation_" + occupation;
        return occupation != null && com.rndmodgames.localization.LanguageModLoader.hasValue(key) ? key
                : "committee_occupation_merchant";
    }

    /** @return the bundle key of the confidence in words ({@code committee_confidence_*}) */
    public static String confidenceKey(int confidence) {
        if (confidence >= 80) {
            return "committee_confidence_delighted";
        }
        if (confidence >= 65) {
            return "committee_confidence_pleased";
        }
        if (confidence >= 50) {
            return "committee_confidence_satisfied";
        }
        if (confidence >= 35) {
            return "committee_confidence_uneasy";
        }
        if (confidence >= 20) {
            return "committee_confidence_displeased";
        }
        return "committee_confidence_furious";
    }
}
