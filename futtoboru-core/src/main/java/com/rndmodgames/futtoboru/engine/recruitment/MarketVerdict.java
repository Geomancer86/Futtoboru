package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ContractBand;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.recruitment.Approach;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-18 (D73, D46, TRANSFERS_ABROAD 8): the market's verdicts on one man in words. <b>Eligibility</b>: may he move,
 * read from the three gates ({@link TransferGates}): a home move, "May come", or the gate that refuses ("Cannot leave",
 * "Barred", "Not eligible"), its why line kept. <b>Willingness</b>: how keen he is to go, the chance of his answer
 * (the wage weighed as for any approach, {@link Poaching#goes(int, int)}, and abroad the language and distance of
 * {@link ForeignAnswer}) cut into five words, "Will not leave home" to "Keen"; the screens draw it as stars as precise
 * as the club's knowledge of him ({@link #spread}). Pure: no draw, nothing changed. AI clubs read the same verdicts
 * ({@link #eligible}, {@link #wontLeave}) where they choose a man, the player's screens show them (D31).
 */
public final class MarketVerdict {

    /** what the gates say of a move */
    public enum Eligibility {
        /** no border crossed: no gate */
        HOME,
        /** every gate passes */
        MAY_COME,
        /** the exit gate refuses */
        CANNOT_LEAVE,
        /** the clearance gate refuses (a bar on the man, or no clearance) */
        BARRED,
        /** the entry gate refuses */
        NOT_ELIGIBLE;

        /** @return true when the move may go */
        public boolean allowed() {
            return this == HOME || this == MAY_COME;
        }
    }

    /** the four cuts of the willingness chance between its five words: placeholders (D30) */
    public static final double[] WILLING_CUTS = { 0.15, 0.3, 0.5, 0.7 };
    /** the doubt (attribute points either side) of a man the club has never seen: about a star either way */
    public static final double SPREAD_UNSEEN = 4.0;
    /** minutes of watching that make the club sure of him (a full match) */
    public static final float SURE_MINUTES = Perception.MATCH_MINUTES;

    static final String KEY = "trf18_";

    /**
     * One man's verdict.
     *
     * @param eligibility what the gates say
     * @param why         the first refusing gate's why line, else the last gate's (null for a home move)
     * @param willingness the chance he goes (0..1)
     * @param band        the willingness word's band, 1 (will not leave) .. 5 (keen)
     * @param willWhy     the line naming what weighs on him (abroad), or null
     */
    public record Verdict(Eligibility eligibility, String why, double willingness, int band, String willWhy) {

        /** @return the eligibility as a short word */
        public String eligibilityWord() {
            return MarketVerdict.eligibilityWord(eligibility);
        }

        /** @return the willingness as a short word */
        public String willingnessWord() {
            return MarketVerdict.willingnessWord(band);
        }
    }

    private MarketVerdict() {
    }

    // ------------------------------------------------------------------------------------------------ eligibility

    /** @return the eligibility of a gates' answer */
    public static Eligibility eligibility(TransferGates.Result r) {
        if (r == null || r.domestic()) {
            return Eligibility.HOME;
        }
        TransferGates.Gate g = r.refusal();
        if (g == null) {
            return Eligibility.MAY_COME;
        }
        switch (g.gate()) {
        case TransferGates.EXIT:
            return Eligibility.CANNOT_LEAVE;
        case TransferGates.CLEARANCE:
            return Eligibility.BARRED;
        default:
            return Eligibility.NOT_ELIGIBLE;
        }
    }

    /** @return true when {@code man} may move from {@code from} to {@code to} on {@code day}: the verdict AI clubs read */
    public static boolean eligible(Player man, Club from, Club to, LocalDate day) {
        return eligibility(TransferGates.check(man, from, to, day)).allowed();
    }

    /** @return the eligibility as a short word ("May come", "Not eligible") */
    public static String eligibilityWord(Eligibility e) {
        return LanguageModLoader.getValue(KEY + "elig_" + e.name().toLowerCase(java.util.Locale.ROOT));
    }

    /** @return the why line of a gates' answer: the refusal, else the entry gate's (null for a home move) */
    static String why(TransferGates.Result r) {
        if (r == null || r.domestic() || r.gates().isEmpty()) {
            return null;
        }
        String refused = r.why();
        return refused != null ? refused : r.gates().get(r.gates().size() - 1).why();
    }

    // ------------------------------------------------------------------------------------------------ willingness

    /** @return the band (1..5) of a willingness chance: the index of its word */
    public static int band(double willingness) {
        int band = 1;
        for (double c : WILLING_CUTS) {
            if (willingness >= c) {
                band++;
            }
        }
        return band;
    }

    /** @return the willingness band as a short word ("Will not leave home" .. "Keen") */
    public static String willingnessWord(int band) {
        return LanguageModLoader.getValue(KEY + "will_" + Math.max(1, Math.min(5, band)));
    }

    /**
     * @return the chance he goes: the wage chance, abroad weighed by language and distance ({@code abroad} null for a
     *         home move)
     */
    public static double willingness(double wageChance, ForeignAnswer.Answer abroad) {
        return abroad == null ? wageChance : abroad.weigh(wageChance);
    }

    /**
     * The stars' doubt for an observer that has watched him {@code minutes}: {@link #SPREAD_UNSEEN} unseen, none from
     * {@link #SURE_MINUTES} (straight between). The club's own man is known: pass {@link #SURE_MINUTES}.
     */
    public static double spread(float minutes) {
        if (minutes >= SURE_MINUTES) {
            return 0;
        }
        return SPREAD_UNSEEN * (1 - Math.max(0f, minutes) / SURE_MINUTES);
    }

    /** @return the minutes the club's observers have watched him (summed; the club's own man counts as sure) */
    public static float seenMinutes(SaveGame game, Club club, Player man, RandomSource root) {
        if (game == null || club == null || man == null || man.getId() == null) {
            return 0f;
        }
        for (Player q : club.getPlayers()) {
            if (q != null && man.getId().equals(q.getId())) {
                return SURE_MINUTES;
            }
        }
        float m = 0f;
        for (Observers.Observer o : Observers.of(game, club, root)) {
            m += Perception.minutes(game, o, man, null);
        }
        return m;
    }

    // ------------------------------------------------------------------------------------------------ verdicts

    /**
     * The verdict on {@code man} of {@code seller} as {@code buyer} would approach him: his wage times
     * {@link Poaching#RAISE_MIN} offered (in his money), what he keeps by staying his wage.
     */
    public static Verdict target(Player man, Club seller, Club buyer, LocalDate day) {
        int wage = Math.max(1, ContractBand.shillings(seller.getContractForPlayer(man.getId()).getWeeklyWage()));
        int offer = (int) Math.ceil(wage * Poaching.RAISE_MIN) * 12;
        return of(man, seller, buyer, offer, wage * 12, day);
    }

    /** The verdict on approach {@code a} (a rival's offer for one of {@code own}'s men), read as it stands. */
    public static Verdict approach(SaveGame game, Approach a, LocalDate day) {
        Club rival = game.getClubById(a.getClub());
        Club own = game.getClubById(a.getOwnClub());
        Player man = Registrations.findMan(game, a.getPlayer());
        if (rival == null || own == null || man == null || own.getContractForPlayer(man.getId()) == null) {
            return null;
        }
        int current = Signings.pence(own.getContractForPlayer(man.getId()).getWeeklyWage());
        int offered = TransferMoney.pence(rival, own, a.getOfferedPence());
        if (a.isReleased()) {
            return verdict(TransferGates.check(man, own, rival, day), 1.0, null);
        }
        return of(man, own, rival, offered, Poaching.keep(a, current), day);
    }

    /**
     * @param offeredPence the buyer's weekly offer read in his club's money
     * @param keepPence    what he keeps by staying
     */
    public static Verdict of(Player man, Club seller, Club buyer, int offeredPence, int keepPence, LocalDate day) {
        TransferGates.Result gates = TransferGates.check(man, seller, buyer, day);
        double chance = Poaching.goes(offeredPence, keepPence);
        ForeignAnswer.Answer abroad = TransferGates.crossBorder(seller, buyer)
                ? ForeignAnswer.of(man, buyer, seller, offeredPence, keepPence, day) : null;
        return verdict(gates, willingness(chance, abroad), abroad != null ? abroad.why() : null);
    }

    private static Verdict verdict(TransferGates.Result gates, double willingness, String willWhy) {
        return new Verdict(eligibility(gates), why(gates), willingness, band(willingness), willWhy);
    }

    /** @return true when the verdict reads "Will not leave home": AI clubs do not send such an approach (D31) */
    public static boolean wontLeave(Verdict v) {
        return v != null && v.band() <= 1;
    }
}
