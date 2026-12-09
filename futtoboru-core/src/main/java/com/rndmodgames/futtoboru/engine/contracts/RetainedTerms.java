package com.rndmodgames.futtoboru.engine.contracts;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.system.SaveGame;

/**
 * RET-02d (docs/design/RETAINED_LIST.md 3.2): one man's place on the open April list, headless. His decision state
 * (undecided, terms drafted, terms sent, accepted, declined, not retained), the presses that state offers (and only
 * those: no disabled control on an open list), the counts of the header, the cost of an offer over the year, the
 * wage bill as the list stands, and his likely answer as a word read from the same {@link ContractTerms#acceptChance}
 * his seeded answer uses. No draws, no UI.
 */
public final class RetainedTerms {

    /** The six decision states of the state table */
    public enum RowState { UNDECIDED, DRAFTED, SENT, ACCEPTED, DECLINED, NOT_RETAINED, /** TRF-05 */ LISTED }

    /** The presses a row can offer */
    public enum Action {
        /** "Offer what he asks": retained at his asking wage and his summer pay, drafted */
        OFFER_ASKING("offer-asking", "retained_act_offer_asking"),
        /** "Offer other terms...": retained at his present terms, drafted, and the terms panel opens on him */
        OFFER_OTHER("offer-other", "retained_act_offer_other"),
        /** "Change terms...": the terms panel opens on him */
        CHANGE_TERMS("change-terms", "retained_act_change_terms"),
        /** "Withdraw": the draft is torn up, he is undecided again */
        WITHDRAW("withdraw", "retained_act_withdraw"),
        /** "Meet his terms": the wage he said he wants more is added, drafted again */
        MEET_TERMS("meet-terms", "retained_act_meet_terms"),
        /** "Let him go": not retained (asks first) */
        LET_GO("let-go", "retained_act_let_go"),
        /** "Keep him after all": retained again, his last terms drafted */
        KEEP_AFTER_ALL("keep-after-all", "retained_act_keep"),
        /** TRF-05 "Put on the transfer list" (after Eastham): held on his present terms until sold */
        LIST("transfer-list", "trf05_act_list");

        private final String id;
        private final String key;

        Action(String id, String key) {
            this.id = id;
            this.key = key;
        }

        /** @return the actor name of the button (headless tests find it by this) */
        public String id() {
            return id;
        }

        /** @return the bundle key of the button's label */
        public String key() {
            return key;
        }
    }

    /** Word bands of the likely answer (placeholder, D30): at least this chance reads as the word */
    static final double CERTAIN = 0.85;
    static final double LIKELY = 0.6;
    static final double DOUBTFUL = 0.3;

    private RetainedTerms() {
    }

    /** @return his state on the list */
    public static RowState stateOf(PlayerContract c) {
        if (c.getAnswer() == PlayerContract.Answer.ACCEPTED) {
            return RowState.ACCEPTED;
        }
        if (c.isTransferListed()) {
            return RowState.LISTED;
        }
        if (c.getRetain() == PlayerContract.Retain.NOT_RETAINED) {
            return RowState.NOT_RETAINED;
        }
        if (c.getRetain() != PlayerContract.Retain.RETAINED) {
            return RowState.UNDECIDED;
        }
        if (ContractManager.isSentAndWaiting(c)) {
            return RowState.SENT;
        }
        return c.getAnswer() == PlayerContract.Answer.DECLINED ? RowState.DECLINED : RowState.DRAFTED;
    }

    /**
     * @param wantsMore the shillings a week a declined man wants more (0: none named, "Meet his terms" is not offered)
     * @return the presses his state offers, in the order drawn; none while the terms are with him or settled
     */
    public static List<Action> actions(PlayerContract c, int wantsMore) {
        return actions(c, wantsMore, false);
    }

    /**
     * TRF-05: the same, under the post-Eastham rule when {@code eastham}: an undecided or declined professional may be
     * put on the transfer list; a listed man may be taken off it (withdraw) or let go.
     */
    public static List<Action> actions(PlayerContract c, int wantsMore, boolean eastham) {
        List<Action> out = new ArrayList<>();
        boolean wage = !c.isAmateur(); // an amateur stays on expenses: there is no wage to change
        switch (stateOf(c)) {
            case UNDECIDED:
                out.add(Action.OFFER_ASKING);
                if (wage) {
                    out.add(Action.OFFER_OTHER);
                }
                if (wage && eastham) {
                    out.add(Action.LIST);
                }
                out.add(Action.LET_GO);
                break;
            case DRAFTED:
                if (wage) {
                    out.add(Action.CHANGE_TERMS);
                }
                out.add(Action.WITHDRAW);
                out.add(Action.LET_GO);
                break;
            case DECLINED:
                if (wage && wantsMore > 0) {
                    out.add(Action.MEET_TERMS);
                }
                if (wage) {
                    out.add(Action.CHANGE_TERMS);
                }
                if (wage && eastham) {
                    out.add(Action.LIST);
                }
                out.add(Action.LET_GO);
                break;
            case LISTED:
                out.add(Action.WITHDRAW);
                out.add(Action.LET_GO);
                break;
            case NOT_RETAINED:
                out.add(Action.KEEP_AFTER_ALL);
                break;
            default:
                break;
        }
        return Collections.unmodifiableList(out);
    }

    /** @return true when the terms panel may change his wage and summer pay (a drafted or declined professional) */
    public static boolean termsEditable(PlayerContract c) {
        RowState s = stateOf(c);
        return !c.isAmateur() && (s == RowState.DRAFTED || s == RowState.DECLINED);
    }

    /** @return true when "Send" would send him terms (retained, no answer, not with him) */
    public static boolean sendable(PlayerContract c) {
        return stateOf(c) == RowState.DRAFTED;
    }

    /** The header counts: still to decide, terms ready to send, terms with the men, settled (accepted or let go) */
    public record Counts(int toDecide, int ready, int sent, int settled) {
    }

    /** @return the header counts for the men of the list */
    public static Counts counts(List<PlayerContract> ending) {
        int decide = 0;
        int ready = 0;
        int sent = 0;
        int settled = 0;
        for (PlayerContract c : ending) {
            switch (stateOf(c)) {
                case UNDECIDED:
                case DECLINED:
                    decide++;
                    break;
                case DRAFTED:
                    ready++;
                    break;
                case SENT:
                    sent++;
                    break;
                default:
                    settled++;
                    break;
            }
        }
        return new Counts(decide, ready, sent, settled);
    }

    /** @return the offer's cost over a year: 35 weeks of wage and expenses, 17 of summer pay */
    public static BigDecimal yearCost(PlayerContract c) {
        BigDecimal season = nz(offeredWage(c)).add(nz(c.getWeeklyExpenses()))
                .multiply(BigDecimal.valueOf(ContractCalendar.SEASON_WEEKS));
        return season.add(nz(offeredSummer(c)).multiply(BigDecimal.valueOf(ContractCalendar.SUMMER_WEEKS)));
    }

    /** @return what the offer changes his weekly season pay by against his terms now (negative: a cut) */
    public static BigDecimal weeklyChange(PlayerContract c) {
        return nz(offeredWage(c)).subtract(nz(c.getWeeklyWage()));
    }

    /**
     * The weekly season bill for next season as the list stands: the men engaged beyond this season at their terms,
     * the men of this season's list retained (or accepted) at the wage offered; the undecided and the men let go
     * count nothing.
     */
    public static BigDecimal billAsListStands(Club club, int runningSeason) {
        BigDecimal total = BigDecimal.ZERO;
        if (club == null) {
            return total;
        }
        for (PlayerContract c : club.getPlayerContracts()) {
            if (c == null || !Boolean.TRUE.equals(c.getIsActive())) {
                continue;
            }
            if (Integer.valueOf(runningSeason).equals(c.getSeason())) {
                if (c.getRetain() == PlayerContract.Retain.RETAINED) {
                    total = total.add(nz(offeredWage(c))).add(nz(c.getWeeklyExpenses()));
                }
            } else {
                total = total.add(nz(c.getWeeklyWage())).add(nz(c.getWeeklyExpenses()));
            }
        }
        return total;
    }

    /** @return the bundle key of his likely answer to {@code chance}: will sign, likely, may refuse, will refuse */
    public static String likelyKey(double chance) {
        return chance >= CERTAIN ? "retained_likely_certain"
                : chance >= LIKELY ? "retained_likely_likely"
                        : chance >= DOUBTFUL ? "retained_likely_doubtful" : "retained_likely_refuse";
    }

    /**
     * @return the chance he takes the terms drafted, as his answer will draw it (RET-02f: the same
     *         {@link ContractTerms#odds(SaveGame, Club, Player, PlayerContract, BigDecimal, LocalDate)}, so his
     *         spirits, place, the crowd and a summer cut move the word as they move the answer)
     */
    public static double chance(SaveGame g, Club club, Player p, PlayerContract c, BigDecimal asking, LocalDate day) {
        return ContractTerms.odds(g, club, p, c, asking, day).chance();
    }

    /** Where the offer and his ask stand in the band, as shares of floor..ceiling (0..1) for the band bar */
    public record BandMarks(int floor, int ceiling, int ask, int offer) {
        public float share(int shillings) {
            return ceiling <= floor ? 1f : Math.max(0f, Math.min(1f, (shillings - floor) / (float) (ceiling - floor)));
        }
    }

    /** @return the band's floor and ceiling, his ask and the wage offered, in shillings a week */
    public static BandMarks marks(ContractBand band, BigDecimal asking, PlayerContract c) {
        int floor = band != null ? ContractBand.shillings(band.getSeasonWageMin()) : 0;
        int ceiling = band != null ? ContractBand.shillings(band.getSeasonWageMax()) : 0;
        return new BandMarks(floor, ceiling, ContractBand.shillings(asking), ContractBand.shillings(offeredWage(c)));
    }

    static BigDecimal offeredWage(PlayerContract c) {
        return c.getOfferedWage() != null ? c.getOfferedWage() : c.getWeeklyWage();
    }

    static BigDecimal offeredSummer(PlayerContract c) {
        return c.getOfferedSummerWage() != null ? c.getOfferedSummerWage() : c.getSummerWage();
    }

    private static BigDecimal nz(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
