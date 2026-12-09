package com.rndmodgames.futtoboru.engine.recruitment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.era.EraRules;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.data.EraProfile;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * RULE-FEE (D61): the Football League's retain-and-transfer system ({@code league.retainAndTransfer}, era event of
 * 1 September 1893) and its transfer fee limit ({@code league.transferFeeCap}: £350 from 1 January 1908, withdrawn
 * 1 January 1909; 0 = no limit), read by date as {@code WageCap} reads the maximum wage.
 * <ul>
 * <li>Before 1893 a man whose engagement ends is free to sign anywhere and there are no transfer fees: a rival's
 * approach ({@link Poaching}) carries a wage only, the man decides (unchanged, R-07).</li>
 * <li>From 1893 a club holds a man's registration: a rival's approach carries a fee for his club
 * ({@link #openingFeePence}); he can only go if his club accepts it (the secretary accepts, asks more, or refuses;
 * an AI club accepts for a man it lists), and the fee passes between the clubs when he moves. A League man retained
 * at the rollover who refuses his terms is held, not freed (ContractManager).</li>
 * <li>In the limit's window no fee may pass it: rivals never offer above it, and an asked fee above it is refused
 * with the rule named ({@link #capLine}).</li>
 * </ul>
 * Placeholders (D30, ACT-01 sources none of these details): the opening fee ({@link #FEE_WEEKS} to
 * {@link #FEE_WEEKS} x (1 + {@link #FEE_SPAN}) weeks of the wage offered), how far a rival stretches to an asked fee
 * ({@link #RIVAL_STRETCH}), the secretary's ask step ({@link #ASK_STEP}), and that a held man signs the terms he
 * refused (the alternative, leaving League football, is not modelled).
 * <p>
 * TRF-02 (D73): the parameter names, the competition they are read for and the opening-fee scale come from the
 * market rows of {@link TransferMarkets} ({@code transfers/markets.json}); the day-only methods read England's (the
 * default market), the club methods the club's country's. England's row points at the same era parameters as before,
 * so every value is unchanged.
 */
public final class TransferFees {

    public static final String PARAM_RETAIN = "league.retainAndTransfer";
    public static final String PARAM_CAP = "league.transferFeeCap";

    /**
     * England's opening fee: this many weeks of the wage the rival offers, up to (1 + span) times it (placeholder);
     * the value in use is the market row's {@code feeWeeks} / {@code feeSpan} (TRF-02)
     */
    static final int FEE_WEEKS = 20;
    static final double FEE_SPAN = 0.5;
    /** a rival pays an asked fee up to this many times its opening offer (placeholder) */
    public static final double RIVAL_STRETCH = 1.5;
    /** the secretary's "ask more" button asks this much over the fee on the table (placeholder) */
    public static final double ASK_STEP = 1.25;

    // results of ask()
    public static final String ASKED = "fee_asked";
    public static final String OVER_CAP = "fee_over_cap";
    public static final String NO_FEE = "fee_none";

    private static final int PENCE_A_POUND = 240;
    private static final Map<EraProfile, Map<String, Map<LocalDate, EraProfile.Resolved>>> CACHE =
            new ConcurrentHashMap<>();

    private TransferFees() {
    }

    /** England's market on {@code day} (TRF-02: the default market; its era scope is the Football League) */
    private static TransferMarkets.Market england(LocalDate day) {
        return TransferMarkets.defaultMarket(day);
    }

    /** @return true when the League holds a man's registration on {@code day} (retain and transfer, 1893) */
    public static boolean retainAndTransfer(LocalDate day) {
        return day != null && holds(england(day), day);
    }

    /** TRF-02: true when {@code market} lets a club hold a man on {@code day} (its pointer, else its system) */
    static boolean holds(TransferMarkets.Market market, LocalDate day) {
        if (!market.holdingSystem()) {
            return false;
        }
        if (market.retainParam() == null) {
            return true;
        }
        EraProfile.Resolved r = era(market, day);
        return r.has(market.retainParam()) && r.getBoolean(market.retainParam());
    }

    /** the era parameters of {@code market}'s competition on {@code day} (cached per profile, competition and day) */
    private static EraProfile.Resolved era(TransferMarkets.Market market, LocalDate day) {
        EraProfile profile = EraRules.profile();
        String competition = market.eraCompetition();
        return CACHE.computeIfAbsent(profile, p -> new ConcurrentHashMap<>())
                .computeIfAbsent(competition == null ? "" : competition, c -> new ConcurrentHashMap<>())
                .computeIfAbsent(day, d -> profile.at(d, null, competition));
    }

    /**
     * ARG-PLAY-3 (D71 Q4): the same for one club: never under a strictly amateur body ({@code Amateurism}), whose men
     * are members free to leave, whatever the English rule of the day says. TRF-02: the rule of the club's country's
     * market (England's where its country has none).
     */
    public static boolean retainAndTransfer(com.rndmodgames.futtoboru.system.SaveGame game, Club club, LocalDate day) {
        return day != null && holds(TransferMarkets.forClub(club, day), day)
                && !com.rndmodgames.futtoboru.engine.era.Amateurism.strict(game, club, day);
    }

    /** ARG-PLAY-3: the rollover rule for one club (never under a strictly amateur body) */
    public static boolean holdsAtRollover(com.rndmodgames.futtoboru.system.SaveGame game, Club club, int season) {
        return retainAndTransfer(game, club, ContractCalendar.seasonEnd(season).toLocalDate().plusDays(1));
    }

    /** @return true when a League man retained at the rollover closing {@code season} is held by his club */
    public static boolean holdsAtRollover(int season) {
        return retainAndTransfer(ContractCalendar.seasonEnd(season).toLocalDate().plusDays(1));
    }

    /** @return the League's transfer fee limit on {@code day} in pence, or null for none */
    public static Integer capPence(LocalDate day) {
        return day == null ? null : capPence(england(day), day);
    }

    /** TRF-02: {@code market}'s transfer fee limit on {@code day} in pence, or null for none */
    static Integer capPence(TransferMarkets.Market market, LocalDate day) {
        String param = market.feeCapParam();
        if (param == null) {
            return null;
        }
        EraProfile.Resolved r = era(market, day);
        if (!r.has(param)) {
            return null;
        }
        double pounds = r.getDouble(param);
        return pounds > 0 ? (int) Math.round(pounds * PENCE_A_POUND) : null;
    }

    /** {@code fee} cut to the day's limit. */
    public static int clamp(int fee, LocalDate day) {
        Integer cap = capPence(day);
        return cap == null ? fee : Math.min(fee, cap);
    }

    /** @return true when {@code fee} is above the day's limit */
    public static boolean overCap(int fee, LocalDate day) {
        Integer cap = capPence(day);
        return cap != null && fee > cap;
    }

    /**
     * TRF-09 (TRANSFERS_ABROAD 2.3): {@link #overCap(int, LocalDate)} for a fee between two clubs. In one money it is
     * exactly the day's test; across moneys each club's market limit is tested in that market's money (the club's
     * book money): the buyer's on what it pays, the seller's on what it receives at the day's rate.
     */
    public static boolean overCap(Club buyer, Club seller, int fee, LocalDate day) {
        if (day == null) {
            return false;
        }
        if (!TransferMoney.crossed(buyer, seller)) {
            return overCap(fee, day);
        }
        TransferMoney.Fee f = TransferMoney.of(buyer, seller, fee, day);
        return overOwnCap(buyer, f, day) || overOwnCap(seller, f, day);
    }

    /** the fee read in {@code owner}'s money against its market's limit (the limit's number is in that money) */
    private static boolean overOwnCap(Club owner, TransferMoney.Fee f, LocalDate day) {
        Integer cap = capPence(TransferMarkets.forClub(owner, day), day);
        return cap != null && TransferMoney.overCap(f,
                com.rndmodgames.futtoboru.engine.finances.BookMoney.ledgerMoney(owner), Shortlists.pounds(cap));
    }

    /**
     * A rival's opening fee for a man it offers {@code weeklyPence}: whole pounds, within the day's limit. The draw is
     * on its own stream {@code recruit:fee:<rival>:<man>:<day>}, so no other stream moves.
     */
    public static int openingFeePence(Club rival, Long man, int weeklyPence, LocalDate day, RandomSource root) {
        RandomSource rng = root.fork("recruit:fee:" + CandidateSources.clubKey(rival) + ":" + man + ":" + day);
        TransferMarkets.Market market = TransferMarkets.forClub(rival, day); // TRF-02: the buyer's fee scale
        double weeks = market.feeWeeks() * (1 + market.feeSpan() * rng.nextDouble());
        int pounds = Math.max(1, (int) Math.round(weeklyPence * weeks / PENCE_A_POUND));
        return clamp(pounds * PENCE_A_POUND, day);
    }

    /** @return the fee the "ask more" button asks: {@link #ASK_STEP} over the fee on the table, whole pounds */
    public static int askStep(int feePence) {
        return (int) Math.ceil(feePence * ASK_STEP / PENCE_A_POUND) * PENCE_A_POUND;
    }

    /**
     * @return true when the rival can pay {@code feePence} (engine pence) on top of the season's wage S-02 asks for
     *         ({@code weeklyPence} in its own money, ECO-11); reckoned in its book money (TRF-09), the same for a £ club
     */
    public static boolean affords(Club rival, int weeklyPence, int feePence) {
        BigDecimal balance = com.rndmodgames.futtoboru.engine.finances.BookMoney.balanceBooks(rival);
        return balance.subtract(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(rival,
                Shortlists.pounds(feePence)))
                .compareTo(Signings.needed(rival, Shortlists.pounds(weeklyPence))) >= 0;
    }

    /** "The League does not allow a transfer fee above £350." */
    public static String capLine(LocalDate day) {
        Integer cap = capPence(day);
        return cap == null ? null : LanguageModLoader.format("fee_cap_line", Signings.money(cap));
    }
}
