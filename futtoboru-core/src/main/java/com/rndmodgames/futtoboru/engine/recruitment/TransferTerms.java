package com.rndmodgames.futtoboru.engine.recruitment;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.Player;
import com.rndmodgames.futtoboru.data.PlayerContract;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * TRF-08 (D73, docs/design/TRANSFERS_ABROAD.md 5.6): the signing-on fee as a term of an offer and the man's share of a
 * transfer fee, both read from the club's market row ({@link TransferMarkets}: {@code signingOnMax},
 * {@code playerShare}). Every club alike (D31).
 * <ul>
 * <li>Signing-on: a row that names {@code signingOnMax} makes it a term. Above a limit (more than 0) no offer is sent
 * ({@link Signings#SIGNING_ON_OVER_CAP}); each man expects a seeded sum ({@link #expectedPence}: half the limit to all
 * of it, or with no limit a few weeks of the wage he wants) and refuses terms that would otherwise suit him when the
 * money on signing falls short, with the sum named ({@link Signings#REASON_SIGNING_ON}). AI clubs put what he expects,
 * within the limit. The money is booked by {@link Signings} at signing, as before.</li>
 * <li>Share: a man moved for a fee is paid {@code playerShare} of it by the buying club ({@link #book}), booked on its
 * ledger in its own money and kept on his new engagement as signing money.</li>
 * </ul>
 * A row without either field changes nothing (every row before 1901). All numbers are placeholders (D30).
 * <p>
 * Randomness: {@code fork("recruit:signon:<man>")}, its own stream, so no other draw moves.
 */
public final class TransferTerms {

    /** with a limit, a man expects at least this share of it (placeholder) */
    static final double CAPPED_LOW = 0.5;
    /** with no limit, he expects from this many weeks of the wage he wants ... (placeholder) */
    static final int FREE_WEEKS_MIN = 2;
    /** ... to this many (placeholder) */
    static final int FREE_WEEKS_MAX = 8;

    private static final int PENCE_A_POUND = 240;

    private TransferTerms() {
    }

    /** @return the club's market on {@code day} */
    static TransferMarkets.Market market(Club club, LocalDate day) {
        return TransferMarkets.forClub(club, day);
    }

    /** @return true when the club's offers on {@code day} carry a signing-on term */
    public static boolean signingOnTerm(Club club, LocalDate day) {
        return club != null && day != null && market(club, day).signingOnTerm();
    }

    /** @return the signing-on limit binding the club on {@code day} in pence; 0 for none (or no term) */
    public static int capPence(Club club, LocalDate day) {
        return club == null || day == null ? 0 : market(club, day).signingOnCapPence();
    }

    /** @return true when {@code pence} on signing is above the limit binding the club on {@code day} */
    public static boolean overCap(Club club, LocalDate day, int pence) {
        int cap = capPence(club, day);
        return cap > 0 && pence > cap;
    }

    /** @return {@code pence} cut to the limit binding the club (unchanged when there is none) */
    public static int clamp(Club club, LocalDate day, int pence) {
        int cap = capPence(club, day);
        return cap > 0 ? Math.min(pence, cap) : pence;
    }

    /**
     * What the man expects on signing with the club, whole pounds in pence; 0 when the club's market has no term.
     * With a limit: from {@link #CAPPED_LOW} of it to all of it; with none: {@link #FREE_WEEKS_MIN} to
     * {@link #FREE_WEEKS_MAX} weeks of {@code wantedShillings}.
     */
    public static int expectedPence(Club club, Player p, LocalDate day, int wantedShillings, RandomSource root) {
        if (!signingOnTerm(club, day) || p == null || root == null) {
            return 0;
        }
        double u = root.fork("recruit:signon:" + p.getId()).nextDouble();
        int cap = capPence(club, day);
        double pence = cap > 0 ? cap * (CAPPED_LOW + (1 - CAPPED_LOW) * u)
                : wantedShillings * 12.0 * (FREE_WEEKS_MIN + (FREE_WEEKS_MAX - FREE_WEEKS_MIN) * u);
        int pounds = Math.max(1, (int) Math.round(pence / PENCE_A_POUND));
        return clamp(club, day, pounds * PENCE_A_POUND);
    }

    /** The limit line of the offer form: "The League allows at most £10 on signing." / "No limit on signing-on money." */
    public static String capLine(Club club, LocalDate day) {
        if (!signingOnTerm(club, day)) {
            return null;
        }
        int cap = capPence(club, day);
        return cap > 0 ? LanguageModLoader.format("trf08_cap_line", Signings.money(cap))
                : LanguageModLoader.getValue("trf08_no_cap_line");
    }

    // ------------------------------------------------------------------------------------------------ the share

    /** @return the man's share of {@code feePence} under the buyer's market on {@code day}, whole pence; 0 for none */
    public static int sharePence(Club buyer, LocalDate day, int feePence) {
        if (buyer == null || day == null || feePence <= 0) {
            return 0;
        }
        double share = market(buyer, day).playerShare();
        return share <= 0 ? 0 : (int) Math.round(feePence * Math.min(1, share));
    }

    /**
     * The buyer pays the man his share of the fee: a record on its ledger (its own money) and the sum kept on his new
     * engagement ({@code c}) as signing money.
     *
     * @return the share paid in pence (0 for none)
     */
    public static int book(Club buyer, Player p, PlayerContract c, int feePence, LocalDateTime now) {
        int share = now == null ? 0 : sharePence(buyer, now.toLocalDate(), feePence);
        if (share <= 0 || p == null) {
            return 0;
        }
        Shortlists.book(buyer, share, now);
        if (c != null) {
            java.math.BigDecimal before = c.getSigningBonus() != null ? c.getSigningBonus() : java.math.BigDecimal.ZERO;
            // TRF-09: his terms are in the buyer's money (ECO-11); the same pounds for a £ club
            c.setSigningBonus(before.add(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(buyer,
                    Shortlists.pounds(share))));
        }
        return share;
    }

    /** "He gets £25 of it, his share." for a fee letter, or null when there is no share */
    public static String shareLine(Club buyer, LocalDate day, int feePence) {
        int share = sharePence(buyer, day, feePence);
        return share > 0 ? LanguageModLoader.format("trf08_share_line", Signings.money(share), buyer.getName()) : null;
    }

    // ------------------------------------------------------------------------------------------- ARGD-07: who pays

    /** ARGD-07: the club that pays the man his share of a fee and how much (pence of the fee), or none */
    public record Share(Club payer, int pence) {
    }

    /**
     * ARGD-07 (Ley 20.160 Art. 14, 1973: the man gets 10% of any transfer, paid by the selling club): a seller whose
     * market says {@code playerSharePaidBy: SELLER} pays its {@code playerShare}; otherwise the buyer pays its own
     * market's share (TRF-08), unless the buyer's market leaves the share to the seller.
     */
    public static Share share(Club buyer, Club seller, LocalDate day, int feePence) {
        if (buyer == null || day == null || feePence <= 0) {
            return new Share(null, 0);
        }
        if (seller != null) {
            TransferMarkets.Market s = market(seller, day);
            if (s.sellerPaysShare() && s.playerShare() > 0) {
                return new Share(seller, (int) Math.round(feePence * Math.min(1, s.playerShare())));
            }
        }
        if (market(buyer, day).sellerPaysShare()) {
            return new Share(null, 0);
        }
        return new Share(buyer, sharePence(buyer, day, feePence));
    }

    /**
     * {@link #book(Club, Player, PlayerContract, int, LocalDateTime)} with the seller known: the payer of
     * {@link #share} books it on its ledger, and the sum is kept on his new engagement ({@code c}, the buyer's money).
     *
     * @return the share paid in pence (0 for none)
     */
    public static int book(Club buyer, Club seller, Player p, PlayerContract c, int feePence, LocalDateTime now) {
        Share s = now == null ? new Share(null, 0) : share(buyer, seller, now.toLocalDate(), feePence);
        if (s.pence() <= 0 || s.payer() == null || p == null) {
            return 0;
        }
        Shortlists.book(s.payer(), s.pence(), now);
        if (c != null) {
            java.math.BigDecimal before = c.getSigningBonus() != null ? c.getSigningBonus() : java.math.BigDecimal.ZERO;
            c.setSigningBonus(before.add(com.rndmodgames.futtoboru.engine.finances.BookMoney.toBooks(buyer,
                    Shortlists.pounds(s.pence()))));
        }
        return s.pence();
    }

    /** {@link #shareLine(Club, LocalDate, int)} with the seller known: names the club that pays it */
    public static String shareLine(Club buyer, Club seller, LocalDate day, int feePence) {
        Share s = share(buyer, seller, day, feePence);
        return s.pence() > 0 && s.payer() != null
                ? LanguageModLoader.format("trf08_share_line", Signings.money(s.pence()), s.payer().getName())
                : null;
    }
}
