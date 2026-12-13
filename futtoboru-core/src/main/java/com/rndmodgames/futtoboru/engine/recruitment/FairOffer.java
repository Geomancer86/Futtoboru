package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Offer;
import com.rndmodgames.futtoboru.engine.career.CareerLanguages;
import com.rndmodgames.futtoboru.engine.contracts.ContractCalendar;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.contracts.ContractTerms;
import com.rndmodgames.futtoboru.engine.contracts.EngagementTerm;
import com.rndmodgames.futtoboru.engine.contracts.TurnProfessional;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.regen.BoyPromotion;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * SIGN-UX-02 (producer 10 Dec): "Make a fair offer" and the likely-acceptance band on the bid and terms forms.
 * <ul>
 * <li>The fair fee is the seller's own asking price ({@link AskingPrice}); the band is {@link OpenBid#haggle} itself
 * (pure, no draw), so "they take it" / "they want more" / "they refuse" is exactly what a bid would get.</li>
 * <li>The fair wage is the engine's own price for him: {@link ContractTerms#askingWage} with the club's standing and a
 * typical man's greed, held to the committee's band (no silent raise), and the engagement length is
 * {@link EngagementTerm#seasonsFor}. The band is {@link Signings#decide}'s formula run at the two ends of his hidden
 * wants (greed 0.9 to 1.3, how he minds a move, a job wished or not): "sure" only when even the hardest man would take
 * the terms, "refuse" only when even the easiest would not. In between it is words, never a hidden number.</li>
 * </ul>
 * Reads only: nothing drawn, nothing stored. Same for every club (D31). The thresholds are placeholders (D30).
 */
public final class FairOffer {

    /** how likely he or his club is to take the offer, with its half stars (D46) */
    public enum Odds {
        SURE(10), LIKELY(8), CLOSE(6), UNLIKELY(4), REFUSE(2);

        private final int halves;

        Odds(int halves) {
            this.halves = halves;
        }

        /** @return half stars, 2 to 10 */
        public int halves() {
            return halves;
        }

        /** @return the bundle key of the word */
        public String wordKey() {
            return "signux02_odds_" + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** the band and the why line */
    public record Read(Odds odds, String why) {
    }

    /** a typical man's greed on his asking wage (the middle of his seeded wants, 0.9 to 1.3) */
    static final double TYPICAL_GREED = 1.1;
    /** the share of cases accepted at which the band reads "likely" (lowest case) */
    static final double LIKELY_FROM = 0.5;

    private FairOffer() {
    }

    // ------------------------------------------------------------------------------------------------ the fee

    /** @return the fee (engine pence) a fair bid names: the seller's asking price; null when no fee is asked or he is not for sale */
    public static Integer fairFee(SaveGame game, Club seller, Player man, LocalDate day) {
        AskingPrice.Ask ask = AskingPrice.of(game, seller, man, day);
        return ask.pence() != null && ask.willSell() ? ask.pence() : null;
    }

    /** @return the band of a bid of {@code offerPence} and why: the seller's haggle as it will answer it */
    public static Read feeRead(SaveGame game, Club buyer, Club seller, Player man, int offerPence, LocalDate day) {
        AskingPrice.Ask ask = AskingPrice.of(game, seller, man, day);
        if (ask.pence() == null) {
            return new Read(Odds.SURE, ask.why());
        }
        if (ask.willNotSell()) {
            return new Read(Odds.REFUSE, ask.why());
        }
        // the gates the bid itself checks, in its order: the era's rules, the window, a side that cannot spare him
        String gate = TransferGates.refusal(man, seller, buyer, day);
        if (gate == null && TransferWindow.closed(game, buyer, seller, day)) {
            gate = LanguageModLoader.getValue(Signings.WHY_WINDOW);
        }
        if (gate != null) {
            return new Read(Odds.REFUSE, gate);
        }
        if (!Poaching.canLose(seller, man) && !Shortlists.isHuman(game, seller)) {
            return new Read(Odds.REFUSE, LanguageModLoader.format("gp01b_cannot_spare", seller.getName()));
        }
        if (TransferFees.overCap(buyer, seller, offerPence, day)) {
            String cap = TransferFees.capLine(day);
            return new Read(Odds.REFUSE, LanguageModLoader.getValue("fee_ask_result_over_cap") + (cap != null ? " " + cap : ""));
        }
        String club = seller.getName();
        String stars = starsText(man);
        OpenBid.Outcome o = OpenBid.haggle(ask.pence(), offerPence, OpenBid.mood(seller, ask.pence(), day), null);
        switch (o) {
            case ACCEPTED:
                return new Read(Odds.SURE, LanguageModLoader.format("signux02_fee_ok", club, stars));
            case COUNTER:
                return new Read(Odds.CLOSE, LanguageModLoader.format("signux02_fee_more", club, stars));
            default:
                return new Read(Odds.REFUSE, LanguageModLoader.format("signux02_fee_refuse", club, stars));
        }
    }

    /** "4 stars": how his own club rates him (it knows its man, D46) */
    public static String starsText(Player man) {
        int halves = com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars
                .exact((float) (ContractTerms.ability(man) * 20 + 3)).lo();
        int whole = Math.max(1, Math.min(5, (halves + 1) / 2));
        return LanguageModLoader.format(whole == 1 ? "signux02_stars_one" : "signux02_stars_many", whole);
    }

    // ------------------------------------------------------------------------------------------------ the terms

    /**
     * Sets {@code draft} to the fair terms: a professional wage at the engine's price for him held to the committee's
     * band (a semi-professional's share of it), or the club's usual expenses for an amateur. The kind stays as it is.
     */
    public static void fairTerms(SaveGame game, Club club, Player man, Offer draft, LocalDate day) {
        if (draft.isPaid()) {
            int ask = fairShillings(game, club, man, day);
            if (draft.isSemiProfessional()) {
                ask = Math.max(1, (int) Math.ceil(ask * TurnProfessional.SEMI_SHARE));
            }
            draft.setWeeklyPence(ask * 12);
        } else {
            ContractBand band = ContractManager.bandOf(game, club, CandidatePools.poolSeason(game, day));
            draft.setExpensesPence(Signings.pence(band.getAmateurExpenses()));
        }
    }

    /** @return his fair weekly wage in whole shillings: his ask for this club times a typical greed, held to the band */
    public static int fairShillings(SaveGame game, Club club, Player man, LocalDate day) {
        int season = CandidatePools.poolSeason(game, day);
        ContractBand band = ContractManager.bandOf(game, club, season);
        int asking = Math.max(Signings.MIN_ASK_SHILLINGS, ContractBand.shillings(ContractTerms.askingWage(man, band, day)));
        int ask = (int) Math.round(asking * Signings.standing(game, club, season) * TYPICAL_GREED);
        int cap = com.rndmodgames.futtoboru.engine.committee.Committee.bandWeekly(club)
                .multiply(java.math.BigDecimal.valueOf(240)).intValue() / 12;
        ask = cap > 0 ? Math.min(ask, cap) : ask;
        java.math.BigDecimal wageCap = Signings.wageCap(game, club, day);
        if (wageCap != null) {
            ask = com.rndmodgames.futtoboru.engine.contracts.WageCap.clampShillings(ask, wageCap);
        }
        return Math.max(1, ask);
    }

    /** @return the engagement length (seasons) the club would give him: {@link EngagementTerm}'s own rule */
    public static int fairSeasons(Club club, Player man, LocalDate day) {
        return EngagementTerm.seasonsFor(club, man, day);
    }

    /**
     * The band of {@code o}: the chance he takes it, from his hidden wants at their two ends.
     *
     * @param root the game's random source (the signing-on sum a man expects is drawn on its own stream)
     */
    public static Read termsRead(SaveGame game, Club club, Player man, Offer o, LocalDate day, RandomSource root) {
        double[] p = chance(game, club, man, o, day, root);
        String name = man.getPerson() != null ? CandidateSources.name(man.getPerson()) : "?";
        Odds odds = p[1] <= 0 ? Odds.REFUSE : p[0] >= 1 ? Odds.SURE : p[0] >= LIKELY_FROM ? Odds.LIKELY
                : p[1] >= LIKELY_FROM ? Odds.CLOSE : Odds.UNLIKELY;
        String key = Signings.gentleman(game, man) && o.isPaid() ? "signux02_terms_gentleman"
                : "signux02_terms_" + odds.name().toLowerCase(java.util.Locale.ROOT);
        return new Read(odds, LanguageModLoader.format(key, name));
    }

    /**
     * @return {lowest, highest} chance (0 to 1) that {@link Signings#decide} accepts {@code o}, over every want he may
     *         hold; both 0 when he cannot take it at all
     */
    static double[] chance(SaveGame game, Club club, Player p, Offer o, LocalDate day, RandomSource root) {
        int season = CandidatePools.poolSeason(game, day);
        if (com.rndmodgames.futtoboru.engine.recruitment.ScotchProfessors.barred(club, p, day)) {
            return new double[] { 0, 0 };
        }
        double talks = CareerLanguages.talksFactor(game, club, p.getPerson(), o.getGoBetween());
        double bonus = BoyPromotion.bonus(Perception.candidateOf(game, p), club);
        boolean gentleman = Signings.gentleman(game, p);
        Signings.Wants easy = new Signings.Wants(0.9, true, 0, 1);
        Signings.Wants hard = new Signings.Wants(1.3, false, 1, 1);
        double lo;
        double hi;
        if (!o.isPaid()) {
            double a = amateurChance(game, club, p, o, day, gentleman, easy, season, bonus, talks);
            double b = amateurChance(game, club, p, o, day, gentleman, hard, season, bonus, talks);
            hi = Math.max(a, b);
            lo = Math.min(a, b);
        } else if (gentleman) {
            return new double[] { 0, 0 };
        } else {
            double rEasy = ratio(game, club, p, o, day, easy, talks, bonus);
            double rHard = ratio(game, club, p, o, day, hard, talks, bonus);
            lo = Math.max(0, Math.min(1, 10 * Math.min(rEasy, rHard) - 9));
            hi = Math.max(0, Math.min(1, 10 * Math.max(rEasy, rHard) - 9));
            // TRF-08: terms that suit him but less on signing than he expects are refused, the sum he wants unknown
            int most = TransferTerms.expectedPence(club, p, day, Signings.wantedShillings(game, club, p, day, hard), root);
            int least = TransferTerms.expectedPence(club, p, day, Signings.wantedShillings(game, club, p, day, easy), root);
            if (o.getSigningOnPence() < Math.max(most, least)) {
                lo = 0;
                if (o.getSigningOnPence() < Math.min(most, least)) {
                    hi = 0;
                }
            }
            if (Registrations.scottishBan(day) && Registrations.isScottish(game, p)) {
                lo = 0; // the SFA's fear may bar him whatever the terms
                hi *= 1 - Signings.SFA_FEAR;
            }
        }
        return new double[] { lo, hi };
    }

    private static double amateurChance(SaveGame game, Club club, Player p, Offer o, LocalDate day, boolean gentleman,
            Signings.Wants w, int season, double bonus, double talks) {
        double dist = Signings.distance(game, club, p, w);
        double chance;
        if (gentleman) {
            chance = Signings.GENTLEMAN_ACCEPTS - (dist - 1) * 2;
            int usual = Signings.pence(ContractManager.bandOf(game, club, season).getAmateurExpenses());
            if (usual > 0 && o.getExpensesPence() < usual) {
                chance -= 0.3 * (usual - o.getExpensesPence()) / (double) usual;
            }
        } else {
            chance = dist <= 1.0 && ContractTerms.age(p, day) < 21 ? Signings.AMATEUR_TERMS_ACCEPTED : 0.05;
        }
        return Math.max(0, Math.min(1, (chance + bonus) * talks));
    }

    /** the worth of the terms against what a man with these wants asks: {@link Signings#decide}'s {@code r} */
    private static double ratio(SaveGame game, Club club, Player p, Offer o, LocalDate day, Signings.Wants w,
            double talks, double bonus) {
        int want = Signings.wantedShillings(game, club, p, day, w);
        if (o.isSemiProfessional()) {
            want = Math.max(1, (int) Math.ceil(want * TurnProfessional.SEMI_SHARE));
        }
        double jobYear = o.getJob() != null
                ? o.getJobPence() / 12.0 * 52 * (w.job() ? Signings.JOB_WORTH_WISHED : Signings.JOB_WORTH) : 0;
        double extras = o.getSummerPence() / 12.0 * ContractCalendar.SUMMER_WEEKS + jobYear + o.getSigningOnPence() / 12.0;
        double worth = o.getWeeklyPence() / 12.0 * ContractCalendar.SEASON_WEEKS + extras;
        return worth / (want * (double) ContractCalendar.SEASON_WEEKS) * talks + bonus;
    }
}
