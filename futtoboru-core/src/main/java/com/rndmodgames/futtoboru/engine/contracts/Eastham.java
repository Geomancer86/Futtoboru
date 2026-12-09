package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.TransferMarkets;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * TRF-05 (D73, TRANSFERS_ABROAD 4 and 5.2): the holding system after the Eastham judgment (4 July 1963),
 * {@code RETAIN_1963} on the club's market row. At the rollover closing a season under it, for every club alike (D31):
 * <ul>
 * <li>a retained man must be offered terms <b>no worse</b> than his present ones ({@link #noWorse}); terms below them
 * are lifted to them ({@link #floor}), and the retained list says why;</li>
 * <li>a man neither retained nor transfer-listed is free (as a man let go always was);</li>
 * <li>a man the club puts on the transfer list ({@link #list}) is held on his present terms, open to offers, at the
 * fee the club asks ({@link #askingFeePence}); he may appeal (a seeded draw, stream
 * {@code trf05:appeal:<season>:<man>}), and a tribunal 2 to 4 weeks later fixes the fee (stream
 * {@code trf05:tribunal:<man>:<hearing day>}). A rival's fee for him is then the tribunal's.</li>
 * </ul>
 * An AI club lists a professional it would let go who is younger than {@link #AI_LIST_UNDER_AGE} instead of giving him
 * away. Before the judgment ({@code RETAIN_1893}) nothing here applies. Every number is a placeholder (D30).
 */
public final class Eastham {

    /** the market row's holding system after the judgment */
    public static final String SYSTEM = "RETAIN_1963";
    /** a listed man appeals against the fee with this chance (placeholder, D30) */
    public static final double APPEAL_CHANCE = 0.5;
    /** the tribunal sits this many days after the rollover, plus up to {@link #HEARING_SPAN_DAYS} (placeholder) */
    public static final int HEARING_MIN_DAYS = 14;
    public static final int HEARING_SPAN_DAYS = 14;
    /** the tribunal fixes a fee of this share of the asked one, up to {@link #TRIBUNAL_MAX} (placeholder) */
    public static final double TRIBUNAL_MIN = 0.5;
    public static final double TRIBUNAL_MAX = 1.1;
    /** an AI club lists, rather than frees, a professional it lets go who is younger than this (placeholder) */
    public static final int AI_LIST_UNDER_AGE = 28;

    private static final int PENCE_A_POUND = 240;

    private Eastham() {
    }

    /** One tribunal decision, for the club's letter. */
    public record Hearing(Club club, Player player, PlayerContract contract, int askedPence, int fixedPence) {
    }

    /** @return true when {@code club}'s market on {@code day} holds men under the post-Eastham rule */
    public static boolean system(Club club, LocalDate day) {
        TransferMarkets.Market m = day != null ? TransferMarkets.forClub(club, day) : null;
        return m != null && SYSTEM.equals(m.system());
    }

    /**
     * @return true when {@code club} settles the engagements of {@code season} under {@code RETAIN_1963}: a club
     *         that holds its men at that rollover ({@link ContractManager#retainsAtRollover}) whose market has the
     *         post-Eastham rule on the rollover day
     */
    public static boolean atRollover(SaveGame g, Club club, int season) {
        return club != null && system(club, ContractCalendar.seasonEnd(club, season).toLocalDate().plusDays(1))
                && ContractManager.retainsAtRollover(g, club, season);
    }

    /** @return true when the terms offered are no worse than his present ones (an amateur's always are) */
    public static boolean noWorse(PlayerContract c) {
        if (c == null || c.isAmateur()) {
            return true;
        }
        return amount(offered(c)).compareTo(amount(c.getWeeklyWage())) >= 0
                && amount(offeredSummer(c)).compareTo(amount(c.getSummerWage())) >= 0;
    }

    /**
     * The terms offered lifted to his present ones where they are below them.
     *
     * @return true when they changed
     */
    public static boolean floor(PlayerContract c) {
        if (c == null || c.isAmateur() || noWorse(c)) {
            return false;
        }
        if (amount(offered(c)).compareTo(amount(c.getWeeklyWage())) < 0) {
            c.setOfferedWage(c.getWeeklyWage());
        }
        if (amount(offeredSummer(c)).compareTo(amount(c.getSummerWage())) < 0) {
            c.setOfferedSummerWage(c.getSummerWage());
        }
        return true;
    }

    /**
     * The fee {@code club} asks for a listed man: the middle of its market's opening-fee scale times his present
     * wage, whole pounds, at least £1. No draw.
     */
    public static int askingFeePence(Club club, PlayerContract c, LocalDate day) {
        TransferMarkets.Market m = TransferMarkets.forClub(club, day);
        double weeks = m.feeWeeks() * (1 + m.feeSpan() / 2);
        int weeklyPence = amount(c.getWeeklyWage()).multiply(BigDecimal.valueOf(PENCE_A_POUND)).intValue();
        int pounds = Math.max(1, (int) Math.round(weeklyPence * weeks / PENCE_A_POUND));
        return pounds * PENCE_A_POUND;
    }

    /**
     * Puts him on the transfer list at the retained list: held on his present terms (no worse by construction),
     * nothing to send, the fee asked set. Not an amateur, not once he accepted terms.
     *
     * @return true when he is listed
     */
    public static boolean list(Club club, PlayerContract c, LocalDate day) {
        if (c == null || c.isAmateur() || c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
            return false;
        }
        c.setRetain(PlayerContract.Retain.RETAINED);
        c.setOfferedWage(c.getWeeklyWage());
        c.setOfferedSummerWage(c.getSummerWage());
        c.setOfferedSeasons(null); // held for the era's term for him, as a retained man (TRF-04)
        c.setAnswer(null);
        c.setOfferSentDate(null);
        c.setRefusalReason(null);
        c.setRefusalShillings(null);
        c.setRefusalClub(null);
        c.setTransferListed(true);
        c.setListedFeePence(askingFeePence(club, c, day));
        return true;
    }

    /**
     * The AI side (D31): of the men {@code club} let go, the professionals younger than {@link #AI_LIST_UNDER_AGE}
     * are listed instead (a club does not give away a young man for nothing). No draw.
     *
     * @return the men listed
     */
    public static List<PlayerContract> aiLists(Club club, List<PlayerContract> ending, LocalDate day) {
        List<PlayerContract> listed = new ArrayList<>();
        for (PlayerContract c : ending) {
            if (c.getRetain() != PlayerContract.Retain.NOT_RETAINED || c.isAmateur()) {
                continue;
            }
            Player p = ContractManager.playerOf(club, c);
            if (p == null || p.getPerson() == null || p.getPerson().getBirthDate() == null
                    || ContractTerms.age(p, day) >= AI_LIST_UNDER_AGE) {
                continue;
            }
            c.setRetain(null);
            if (list(club, c, day)) {
                listed.add(c);
            }
        }
        return listed;
    }

    /**
     * The listed man's renewed engagement: open to offers at the fee asked, and his seeded appeal (the tribunal's day
     * when he appeals). The renewal itself is the ordinary one on his present terms.
     *
     * @return true when he appeals
     */
    public static boolean afterListedRenewal(PlayerContract renewed, PlayerContract listed, int season,
            LocalDateTime start, RandomSource root) {
        renewed.setOpenToOffers(true);
        renewed.setListedFeePence(listed.getListedFeePence());
        RandomSource rng = root.fork("trf05:appeal:" + season + ":" + listed.getPlayerId());
        if (rng.nextDouble() >= APPEAL_CHANCE) {
            return false;
        }
        renewed.setAppealHearing(start.toLocalDate().plusDays(HEARING_MIN_DAYS + rng.nextInt(HEARING_SPAN_DAYS + 1))
                .atTime(12, 0));
        return true;
    }

    /** @return the fee the tribunal fixes for {@code c} (seeded by the man and the hearing day), whole pounds */
    public static int tribunalFeePence(PlayerContract c, RandomSource root) {
        int asked = c.getListedFeePence() != null ? c.getListedFeePence() : 0;
        RandomSource rng = root.fork("trf05:tribunal:" + c.getPlayerId() + ":"
                + (c.getAppealHearing() != null ? c.getAppealHearing().toLocalDate() : ""));
        double share = TRIBUNAL_MIN + (TRIBUNAL_MAX - TRIBUNAL_MIN) * rng.nextDouble();
        return Math.max(1, (int) Math.round(asked * share / PENCE_A_POUND)) * PENCE_A_POUND;
    }

    /**
     * Every appeal due by {@code today} is heard, every club alike: the tribunal fixes the fee.
     *
     * @return the hearings held today
     */
    public static List<Hearing> hear(SaveGame g, RandomSource root, LocalDate today) {
        List<Hearing> out = new ArrayList<>();
        if (g == null || today == null) {
            return out;
        }
        for (Club club : ContractManager.uniqueClubs(g)) {
            for (PlayerContract c : club.getPlayerContracts()) {
                if (c == null || c.getAppealHearing() == null || c.getTribunalFeePence() != null
                        || c.getAppealHearing().toLocalDate().isAfter(today)) {
                    continue;
                }
                int fixed = tribunalFeePence(c, root);
                c.setTribunalFeePence(fixed);
                out.add(new Hearing(club, ContractManager.playerOf(club, c), c,
                        c.getListedFeePence() != null ? c.getListedFeePence() : 0, fixed));
            }
        }
        return out;
    }

    private static BigDecimal offered(PlayerContract c) {
        return c.getOfferedWage() != null ? c.getOfferedWage() : c.getWeeklyWage();
    }

    private static BigDecimal offeredSummer(PlayerContract c) {
        return c.getOfferedSummerWage() != null ? c.getOfferedSummerWage() : c.getSummerWage();
    }

    private static BigDecimal amount(BigDecimal b) {
        return b != null ? b : BigDecimal.ZERO;
    }
}
