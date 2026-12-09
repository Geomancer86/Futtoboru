package com.rndmodgames.futtoboru.engine.grounds;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.GroundLease;
import com.rndmodgames.futtoboru.data.Message;
import com.rndmodgames.futtoboru.data.MessageCategory;
import com.rndmodgames.futtoboru.data.MessagePriority;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.random.RandomSource;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-03a: who owns the ground. A rented ground has a landlord (a brewer, a publican, a landowner or a committee man;
 * a placeholder drawn once from the club's key, D30) and a lease that comes up for renewal each June. At renewal the
 * landlord asks a higher rent, more when the gates are good (the gates of the last year against the rent), less from a
 * publican (he sells to the crowd) or a friend on the committee. The secretary may pay, negotiate (the committee's
 * confidence and the club's standing decide, no draw: {@link #leaning}), buy the freehold (the price in years of rent,
 * from the purse or with a patron's loan that carries strings) or look for another ground (a search that can fail; a
 * move itself is a later card). Unanswered, the notice is paid when its days run out. AI clubs face the same landlords
 * and choose by their own rule ({@link #aiChoose}: money, then standing; D31). The Everton rent dispute of 1891-92 is
 * a placeholder hook ({@link #DISPUTE_CLUB}), not forced history (D17). Every number is a placeholder.
 */
public final class GroundLeases {

    /** a landlord asks this much over the rent at least (placeholder) */
    public static final double BASE_RISE = 0.01;
    /** gates of a year over the rent: below this ratio they add nothing to the ask; each point above adds {@link #RISE_PER_RATIO} */
    public static final double GATE_RATIO_FLOOR = 6;
    public static final double RISE_PER_RATIO = 0.005;
    /** the most the gates add (placeholder) */
    public static final double MAX_GATE_RISE = 0.06;
    /** how hard each landlord asks, against a brewer at 1.0 (a publican profits on match days, a friend is kind) */
    public static final double PUBLICAN_ASKS = 0.5;
    public static final double LANDOWNER_ASKS = 1.2;
    public static final double FRIEND_ASKS = 0.6;
    /** 1891: the Everton landlord's demand, the share of the rent asked over it (a placeholder hook, no history forced) */
    public static final String DISPUTE_CLUB = "everton";
    public static int disputeYear() {
        return com.rndmodgames.futtoboru.engine.era.EraRules.on(null, null).getInt("league.groundDisputeYear");
    }
    public static final double DISPUTE_RISE = 0.5;
    /** the freehold costs this many years of the rent (placeholder) */
    public static final int FREEHOLD_YEARS = 20;
    /** a landowner sells dear, a friend sells fair */
    public static final double LANDOWNER_PRICE = 1.2;
    public static final double FRIEND_PRICE = 0.8;
    /** the most a patron lends, in pounds, and the share of the price he adds as a purse (placeholders) */
    public static final int PATRON_CAP_POUNDS = 1500;
    public static final double PATRON_RESERVE = 0.1;
    /** the share of each home gate that repays a patron (no interest) */
    public static final double PATRON_GATE_SHARE = 0.25;
    /** with the patron's say in signings the committee's wage band is this share of itself */
    public static final double SAY_BAND = 0.8;
    public static final String TIE_SEAT = "seat";
    public static final String TIE_SAY = "say";
    /** a search for another ground: days, cost in pence (placeholder) */
    public static final int SEARCH_DAYS = 28;
    public static final int SEARCH_PENCE = 2 * 240;
    /** a club that searched may search again after this many days */
    public static final int SEARCH_AGAIN_DAYS = 365;
    /** an AI club buys only with this many times the price in hand (the AI debt guard) */
    static final int AI_PRICE_TIMES = 3;
    /** an AI club looks elsewhere when the rise is at least this and the landlord will not yield */
    static final double AI_SEEK_RISE = 0.10;
    /** the landlord's leaning, cut into the five words/stars (placeholder) */
    public static final double[] LEAN_CUTS = { -0.2, 0.0, 0.15, 0.35 };
    /** the secretary's doubt about a landlord's mind, in attribute points either side */
    static final double LANDLORD_SPREAD = 2.0;

    public static final String MSG_NOTICE = "GROUND_RENT_NOTICE";
    public static final String MSG_SEARCH = "GROUND_SEARCH";
    public static final String SENDER = "committee";

    private static final String[] SURNAMES = { "Ashworth", "Brindle", "Catterall", "Duckworth", "Entwistle", "Fairclough",
            "Greenhalgh", "Holroyd", "Ingham", "Jessop", "Kershaw", "Lonsdale", "Marsden", "Naylor", "Openshaw", "Pickles" };

    private GroundLeases() {
    }

    private static String key(Club club) {
        return club.getDataId() != null ? club.getDataId() : String.valueOf(club.getId());
    }

    private static int hash(Club club) {
        return Math.abs(key(club).hashCode() % 1_000_000);
    }

    private static BigDecimal balance(Club club) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club) /* ECO-06: weighed against pounds */;
    }

    private static BigDecimal pounds(double v) {
        return BigDecimal.valueOf(v).setScale(0, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------------------------------------ the lease

    /**
     * @return the club's lease, made from its key on first use (null without a committee or a ground). A ground the
     *         club owns has the club as landlord. Idempotent; the same club always draws the same landlord.
     */
    public static GroundLease ensure(Club club, LocalDateTime now) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        Stadium ground = club != null ? club.getStadium() : null;
        if (c == null || ground == null || now == null) {
            return null;
        }
        GroundLease lease = c.getGroundLease();
        if (lease == null) {
            lease = new GroundLease();
            int h = hash(club);
            int pick = h % 10;
            lease.setLandlordKind(DISPUTE_CLUB.equals(club.getDataId()) ? GroundLease.BREWER
                    : pick < 3 ? GroundLease.BREWER : pick < 6 ? GroundLease.PUBLICAN
                            : pick < 9 ? GroundLease.LANDOWNER : GroundLease.COMMITTEE_MAN);
            String name = SURNAMES[(h / 10) % SURNAMES.length];
            if (GroundLease.COMMITTEE_MAN.equals(lease.getLandlordKind()) && !c.getMembers().isEmpty()) {
                name = c.getMembers().get((h / 10) % c.getMembers().size()).getFullName();
            }
            lease.setLandlordName(name);
            c.setGroundLease(lease);
        }
        if (ground.isOwned() && !GroundLease.CLUB.equals(lease.getLandlordKind())) {
            lease.setLandlordKind(GroundLease.CLUB);
            lease.setLandlordName(null);
            lease.setRenewalOn(null);
        }
        if (!GroundLease.CLUB.equals(lease.getLandlordKind()) && lease.getRenewalOn() == null) {
            int day = 1 + (hash(club) / 100) % 28;
            LocalDateTime first = LocalDateTime.of(now.getYear(), 6, day, 4, 0); // SEASON-WINDOW-OK: English midsummer leases
            lease.setRenewalOn(first.isBefore(now) ? first.plusYears(1) : first);
        }
        return lease;
    }

    public static boolean owned(Club club) {
        return club != null && club.getStadium() != null && club.getStadium().isOwned();
    }

    /** @return the rent now paid a year, in pounds (0 for an owner or a free ground) */
    public static BigDecimal rent(Club club) {
        Stadium ground = club != null ? club.getStadium() : null;
        return ground == null || ground.isOwned() ? BigDecimal.ZERO : ground.getAnnualRent();
    }

    // ------------------------------------------------------------------------------------------------ the ask

    /** What the landlord asks at renewal and why (a bundle key). */
    public record Ask(BigDecimal rent, String why) {
    }

    private static double kindFactor(String kind) {
        return GroundLease.PUBLICAN.equals(kind) ? PUBLICAN_ASKS : GroundLease.LANDOWNER.equals(kind) ? LANDOWNER_ASKS
                : GroundLease.COMMITTEE_MAN.equals(kind) ? FRIEND_ASKS : 1.0;
    }

    /** @return the share of the rent the landlord asks over it now (0.08 = eight per cent) */
    public static double riseShare(Club club, GroundLease lease, LocalDateTime now) {
        BigDecimal rent = rent(club);
        if (rent.signum() <= 0 || lease == null) {
            return 0;
        }
        double ratio = GroundWorks.gatesLastYear(club, now).divide(rent, 4, RoundingMode.HALF_UP).doubleValue();
        double gates = Math.max(0, Math.min(MAX_GATE_RISE, (ratio - GATE_RATIO_FLOOR) * RISE_PER_RATIO));
        double rise = (BASE_RISE + gates) * kindFactor(lease.getLandlordKind());
        if (lease.getLeverage() > 0) {
            rise *= 0.5;
        } else if (lease.getLeverage() < 0) {
            rise *= 1.5;
        }
        if (DISPUTE_CLUB.equals(club.getDataId()) && now.getYear() == disputeYear()) {
            rise = Math.max(rise, DISPUTE_RISE);
        }
        return rise;
    }

    /** @return what the landlord asks at renewal now, with the bundle key of his reason */
    public static Ask ask(Club club, GroundLease lease, LocalDateTime now) {
        BigDecimal rent = rent(club);
        double rise = riseShare(club, lease, now);
        BigDecimal asked = rent.multiply(BigDecimal.valueOf(1 + rise)).setScale(0, RoundingMode.HALF_UP).max(rent);
        if (rise > 0 && asked.compareTo(rent) == 0) {
            asked = rent.add(BigDecimal.ONE); // never a rise of nothing
        }
        String why;
        if (DISPUTE_CLUB.equals(club.getDataId()) && now.getYear() == disputeYear()) {
            why = "ground_rent_why_dispute";
        } else if (lease.getLeverage() > 0) {
            why = "ground_rent_why_found";
        } else if (lease.getLeverage() < 0) {
            why = "ground_rent_why_failed";
        } else {
            double ratio = GroundWorks.gatesLastYear(club, now).divide(rent, 4, RoundingMode.HALF_UP).doubleValue();
            why = ratio >= GATE_RATIO_FLOOR + 4 ? "ground_rent_why_gates" : "ground_rent_why_steady";
        }
        return new Ask(asked, why);
    }

    // ------------------------------------------------------------------------------------------- negotiating

    /**
     * How far the landlord will yield, a score (no draw, the player can read it first): the committee's confidence
     * in the secretary, the club's standing, a president at the table, the purse, the landlord's own kind and a found
     * ground or a failed search. {@code >= 0.35} he waives the rise, {@code >= 0.1} he halves it, {@code >= -0.1} he
     * takes a quarter off, below he refuses.
     */
    public static double leaning(Club club, GroundLease lease) {
        ClubCommittee c = club.getCommittee();
        double score = (c.getConfidence() - 50) / 100.0;
        String standing = c.getStanding();
        score += "leading".equals(standing) ? 0.15 : "middling".equals(standing) ? 0.05 : 0;
        for (CommitteeMember m : c.getMembers()) {
            if (CommitteeMember.PRESIDENT.equals(m.getRole())) {
                score += 0.05;
                break;
            }
        }
        score += balance(club).signum() >= 0 ? 0.05 : -0.05;
        score += GroundLease.COMMITTEE_MAN.equals(lease.getLandlordKind()) ? 0.2
                : GroundLease.PUBLICAN.equals(lease.getLandlordKind()) ? 0.05
                        : GroundLease.LANDOWNER.equals(lease.getLandlordKind()) ? -0.1 : 0;
        score += 0.1 * lease.getLeverage();
        return score;
    }

    /** @return the share of the rise the landlord keeps asking after a negotiation (0 waived .. 1 refused) */
    public static double yieldShare(double leaning) {
        return leaning >= 0.35 ? 0 : leaning >= 0.1 ? 0.5 : leaning >= -0.1 ? 0.75 : 1.0;
    }

    /** @return the bundle key of how the landlord leans, in words */
    public static String leaningKey(double leaning) {
        return leaning >= 0.35 ? "ground_rent_lean_waive" : leaning >= 0.1 ? "ground_rent_lean_half"
                : leaning >= -0.1 ? "ground_rent_lean_quarter" : "ground_rent_lean_refuse";
    }

    /** D46: the same lean as stars, as the secretary judges a man he cannot read to the bottom */
    public static PerceptionStars.Rating leaningStars(double leaning) {
        return PerceptionStars.around(leaning, LEAN_CUTS, LANDLORD_SPREAD);
    }

    /** @return the bundle key of why the notice cannot be answered now, or null when there is one to answer */
    public static String answerWhyNot(Club club) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        return lease == null || lease.getPendingRent() == null ? "ground_rent_no_notice" : null;
    }

    private static void settle(Club club, GroundLease lease, BigDecimal rent, String outcome, LocalDateTime now) {
        club.getStadium().setAnnualRent(rent);
        lease.setPendingRent(null);
        lease.setPendingWhy(null);
        lease.setAnswerBy(null);
        lease.setLeverage(0);
        lease.setLast(outcome, now, rent);
        if (lease.getRenewalOn() != null) {
            lease.setRenewalOn(lease.getRenewalOn().plusYears(1));
        }
    }

    /** Pay what is asked. @return false when no notice is out */
    public static boolean pay(Club club, LocalDateTime now) {
        return pay(club, now, "ground_rent_out_paid");
    }

    private static boolean pay(Club club, LocalDateTime now, String outcome) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        if (lease == null || lease.getPendingRent() == null) {
            return false;
        }
        settle(club, lease, lease.getPendingRent(), outcome, now);
        return true;
    }

    /** Negotiate: the landlord yields by {@link #yieldShare}. @return false when no notice is out */
    public static boolean negotiate(Club club, LocalDateTime now) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        if (lease == null || lease.getPendingRent() == null) {
            return false;
        }
        double lean = leaning(club, lease);
        BigDecimal rent = rent(club);
        BigDecimal rise = lease.getPendingRent().subtract(rent);
        BigDecimal agreed = rent.add(rise.multiply(BigDecimal.valueOf(yieldShare(lean)))).setScale(0, RoundingMode.HALF_UP);
        settle(club, lease, agreed, "ground_rent_out_" + (lean >= 0.35 ? "waived" : lean >= 0.1 ? "halved"
                : lean >= -0.1 ? "eased" : "refused"), now);
        return true;
    }

    // --------------------------------------------------------------------------------------------- the freehold

    /** @return the price of the freehold in pounds: years of the rent, by the landlord's kind (0 without a rent) */
    public static BigDecimal freeholdPrice(Club club) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        BigDecimal rent = rent(club);
        if (lease == null || rent.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        double kind = GroundLease.LANDOWNER.equals(lease.getLandlordKind()) ? LANDOWNER_PRICE
                : GroundLease.COMMITTEE_MAN.equals(lease.getLandlordKind()) ? FRIEND_PRICE : 1.0;
        return rent.multiply(BigDecimal.valueOf(FREEHOLD_YEARS * kind)).setScale(0, RoundingMode.HALF_UP);
    }

    /**
     * @return the pounds a patron would lend for the freehold (the shortfall and a tenth of the price over it), or
     *         null when the purse meets the price, the club is overdrawn, a patron is owed already or it is past the cap
     */
    public static BigDecimal patronLoan(Club club) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        BigDecimal price = freeholdPrice(club);
        if (lease == null || price.signum() <= 0 || lease.patronOwing() || balance(club).signum() < 0) {
            return null;
        }
        BigDecimal shortfall = price.subtract(balance(club));
        if (shortfall.signum() <= 0) {
            return null;
        }
        BigDecimal lend = shortfall.add(price.multiply(BigDecimal.valueOf(PATRON_RESERVE))).setScale(0, RoundingMode.CEILING);
        return lend.compareTo(BigDecimal.valueOf(PATRON_CAP_POUNDS)) <= 0 ? lend : null;
    }

    /** @return the bundle key of why the freehold cannot be bought from the purse, or null when it can */
    public static String buyWhyNot(Club club) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        if (lease == null || owned(club) || rent(club).signum() <= 0) {
            return owned(club) ? "ground_buy_owned" : "ground_buy_none";
        }
        return balance(club).compareTo(freeholdPrice(club)) >= 0 ? null : "ground_buy_money";
    }

    /** @return the bundle key of why a patron cannot be asked, or null when he would lend */
    public static String patronWhyNot(Club club) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        if (lease == null || owned(club) || rent(club).signum() <= 0) {
            return owned(club) ? "ground_buy_owned" : "ground_buy_none";
        }
        if (lease.patronOwing()) {
            return "ground_patron_owed";
        }
        if (buyWhyNot(club) == null) {
            return "ground_patron_not_needed";
        }
        return patronLoan(club) != null ? null : "ground_patron_declines";
    }

    /** Buys the freehold from the purse. @return false when it cannot be done ({@link #buyWhyNot}) */
    public static boolean buy(Club club, LocalDateTime now) {
        if (buyWhyNot(club) != null) {
            return false;
        }
        take(club, club.getCommittee().getGroundLease(), now);
        return true;
    }

    /** Buys the freehold with a patron's loan and his strings ({@link #TIE_SEAT} or {@link #TIE_SAY}). */
    public static boolean buyWithPatron(Club club, String tie, LocalDateTime now) {
        if (patronWhyNot(club) != null || !(TIE_SEAT.equals(tie) || TIE_SAY.equals(tie))) {
            return false;
        }
        GroundLease lease = club.getCommittee().getGroundLease();
        BigDecimal lend = patronLoan(club);
        Shortlists.receive(club, lend, now);
        lease.setPatronOwed(lend);
        lease.setPatronTie(tie);
        String patron = SURNAMES[(hash(club) / 7) % SURNAMES.length];
        lease.setPatronName(LanguageModLoader.getValue("form_of_address_title") + " " + patron); // FIX-ARGREV-01: Mr or Sr.
        if (TIE_SEAT.equals(tie)) {
            CommitteeMember m = new CommitteeMember();
            m.setName(LanguageModLoader.getValue("form_of_address_title"));
            m.setLastname(patron);
            m.setRole(CommitteeMember.MEMBER);
            m.setOccupation("merchant");
            m.setGenerosity(0.3); // he wants his money back
            m.setPatience(0.5);
            m.setBirthYear(1840);
            club.getCommittee().getMembers().add(m);
        }
        take(club, lease, now);
        return true;
    }

    private static void take(Club club, GroundLease lease, LocalDateTime now) {
        BigDecimal price = freeholdPrice(club);
        Shortlists.book(club, price.multiply(BigDecimal.valueOf(240)).intValue(), now);
        club.getStadium().setOwned(true);
        club.getStadium().setAnnualRent(BigDecimal.ZERO);
        lease.setLandlordKind(GroundLease.CLUB);
        lease.setLandlordName(null);
        lease.setRenewalOn(null);
        lease.setPendingRent(null);
        lease.setPendingWhy(null);
        lease.setAnswerBy(null);
        lease.setSearchOn(null);
        lease.setLast("ground_rent_out_bought", now, BigDecimal.ZERO);
    }

    /** @return true when the patron's say in signings holds the committee's wage band down */
    public static boolean patronSays(Club club) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        return lease != null && lease.patronOwing() && TIE_SAY.equals(lease.getPatronTie());
    }

    /**
     * Each home gate: {@link #PATRON_GATE_SHARE} of the takings goes to the patron until he is clear (booked as a
     * one-off cost); when clear, his seat on the committee goes and the strings with it.
     *
     * @return the pounds repaid
     */
    public static BigDecimal repayPatron(Club club, BigDecimal takings, LocalDateTime now) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        if (lease == null || !lease.patronOwing() || takings == null || takings.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        BigDecimal pay = takings.multiply(BigDecimal.valueOf(PATRON_GATE_SHARE)).setScale(2, RoundingMode.HALF_UP)
                .min(lease.getPatronOwed());
        if (pay.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        lease.setPatronOwed(lease.getPatronOwed().subtract(pay));
        Shortlists.book(club, pay.multiply(BigDecimal.valueOf(240)).setScale(0, RoundingMode.HALF_UP).intValue(), now);
        if (!lease.patronOwing()) {
            if (TIE_SEAT.equals(lease.getPatronTie())) {
                club.getCommittee().getMembers().removeIf(m -> lease.getPatronName() != null
                        && lease.getPatronName().equals(m.getFullName()));
            }
            lease.setPatronTie(null);
        }
        return pay;
    }

    // ----------------------------------------------------------------------------------------------- the search

    /** @return the bundle key of why a search for another ground cannot be opened, or null when it can */
    public static String seekWhyNot(Club club, LocalDateTime now) {
        GroundLease lease = club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
        if (lease == null || owned(club)) {
            return "ground_seek_owned";
        }
        if (lease.getSearchOn() != null) {
            return "ground_seek_open";
        }
        if (lease.getSearchEnded() != null && lease.getSearchEnded().plusDays(SEARCH_AGAIN_DAYS).isAfter(now)) {
            return "ground_seek_recent";
        }
        return balance(club).compareTo(Shortlists.pounds(SEARCH_PENCE)) >= 0 ? null : "motion_no_money";
    }

    /** Opens a search (a few pounds of advertising and letters). @return false when it cannot be opened */
    public static boolean seek(Club club, LocalDateTime now) {
        if (seekWhyNot(club, now) != null) {
            return false;
        }
        Shortlists.book(club, SEARCH_PENCE, now);
        club.getCommittee().getGroundLease().setSearchOn(now);
        return true;
    }

    /** @return the chance a search finds a ground: the committee's confidence and a healthy purse (placeholder) */
    public static double searchChance(Club club) {
        double p = 0.5 + (club.getCommittee().getConfidence() - 50) / 200.0 + (balance(club).signum() >= 0 ? 0.05 : -0.05);
        return Math.max(0.15, Math.min(0.85, p));
    }

    // ------------------------------------------------------------------------------------------------ each day

    /**
     * Each day, every club's lease: a search past its days ends (found or not); an unanswered notice past its days is
     * paid; a lease whose renewal day has come gets its notice (the player's club a letter, an AI club answers at once
     * by {@link #aiChoose}).
     *
     * @return the renewals, searches and late payments settled or opened today
     */
    public static int daily(SaveGame game, LocalDateTime now, RandomSource root, MessageManager messages) {
        if (game == null || now == null) {
            return 0;
        }
        int events = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            GroundLease lease = ensure(club, now);
            if (lease == null || GroundLease.CLUB.equals(lease.getLandlordKind())) {
                continue;
            }
            boolean mine = TeamSheets.isManaged(club, game);
            if (lease.getSearchOn() != null && !now.isBefore(lease.getSearchOn().plusDays(SEARCH_DAYS))) {
                events += endSearch(club, lease, now, root, mine ? messages : null, mine);
            }
            if (lease.getPendingRent() != null && lease.getAnswerBy() != null && !now.isBefore(lease.getAnswerBy())) {
                pay(club, now, "ground_rent_out_late");
                events++;
                continue;
            }
            if (lease.getPendingRent() == null && lease.getRenewalOn() != null && !now.isBefore(lease.getRenewalOn())
                    && !GroundMoves.underWay(club)) {
                events += renew(club, lease, now, mine, messages);
            }
        }
        events += GroundMoves.daily(game, now, messages); // GRD-03b: works done, the club moves
        events += LimitedCompanies.daily(game, now, messages); // GRD-03b: the annual meeting's company vote, the elections
        return events;
    }

    private static int endSearch(Club club, GroundLease lease, LocalDateTime now, RandomSource root, MessageManager messages,
            boolean mine) {
        RandomSource rng = root.fork("ground-search:" + key(club) + ":" + now.getYear() + "-" + now.getMonthValue());
        boolean found = rng.nextDouble() < searchChance(club);
        lease.endSearch(now, found);
        if (lease.getPendingRent() != null) { // a notice is out: the search leans on it at once
            if (found) {
                BigDecimal rent = rent(club);
                lease.setPendingRent(rent.add(lease.getPendingRent().subtract(rent).multiply(BigDecimal.valueOf(0.5)))
                        .setScale(0, RoundingMode.HALF_UP));
                lease.setPendingWhy("ground_rent_why_found");
            }
        } else {
            lease.setLeverage(found ? 1 : -1);
        }
        if (found && !mine) {
            GroundMoves.aiMove(club, now); // GRD-03b: an AI club may take the ground it found
        }
        if (messages != null) {
            messages.deliverMessage(letter(MSG_SEARCH, LanguageModLoader.getValue("ground_search_title"),
                    LanguageModLoader.getValue(found ? "ground_search_found" : "ground_search_failed"), now));
        }
        return 1;
    }

    private static int renew(Club club, GroundLease lease, LocalDateTime now, boolean mine, MessageManager messages) {
        if (rent(club).signum() <= 0) { // a free ground: nothing to ask
            lease.setRenewalOn(lease.getRenewalOn().plusYears(1));
            return 0;
        }
        Ask ask = ask(club, lease, now);
        lease.setPendingRent(ask.rent());
        lease.setPendingWhy(ask.why());
        lease.setAnswerBy(now.plusDays(lease.getNoticeDays()));
        if (mine) {
            if (messages != null) {
                messages.deliverMessage(letter(MSG_NOTICE, LanguageModLoader.getValue("ground_rent_notice_title"),
                        LanguageModLoader.format("ground_rent_notice_body", landlordText(lease), Money.format(ask.rent()),
                                Money.format(rent(club)), LanguageModLoader.getValue(ask.why()),
                                GameFormat.mediumDate(lease.getAnswerBy().toLocalDate())), now));
            }
        } else {
            aiChoose(club, lease, now);
        }
        return 1;
    }

    /**
     * D31: an AI club answers a notice by its money, its gates and its standing: with {@link #AI_PRICE_TIMES} times
     * the freehold price in hand it buys; a big rise (gates) that the landlord will not yield on makes it look for another
     * ground (when it can pay the search); a landlord who will yield at all is negotiated with; else it pays.
     */
    static void aiChoose(Club club, GroundLease lease, LocalDateTime now) {
        BigDecimal price = freeholdPrice(club);
        if (price.signum() > 0 && buyWhyNot(club) == null
                && balance(club).compareTo(price.multiply(BigDecimal.valueOf(AI_PRICE_TIMES))) >= 0) {
            buy(club, now);
            return;
        }
        double lean = leaning(club, lease);
        BigDecimal rent = rent(club);
        double rise = rent.signum() > 0 ? lease.getPendingRent().subtract(rent).divide(rent, 4, RoundingMode.HALF_UP).doubleValue() : 0;
        if (lean < -0.1 && rise >= AI_SEEK_RISE && seek(club, now)) {
            return; // the notice waits for the search; unanswered, it is paid when the days run out
        }
        if (lean >= -0.1) {
            negotiate(club, now);
        } else {
            pay(club, now);
        }
    }

    // ----------------------------------------------------------------------------------------------- the words

    /** @return the landlord in words: "Mr Ashworth, the brewer", "the club itself" */
    public static String landlordText(GroundLease lease) {
        if (lease == null || GroundLease.CLUB.equals(lease.getLandlordKind())) {
            return LanguageModLoader.getValue("ground_landlord_club");
        }
        String key = GroundLease.BREWER.equals(lease.getLandlordKind()) ? "ground_landlord_brewer"
                : GroundLease.PUBLICAN.equals(lease.getLandlordKind()) ? "ground_landlord_publican"
                        : GroundLease.LANDOWNER.equals(lease.getLandlordKind()) ? "ground_landlord_landowner"
                                : "ground_landlord_committee_man";
        return LanguageModLoader.format(key, lease.getLandlordName() != null ? lease.getLandlordName() : "");
    }

    static Message letter(String type, String title, String body, LocalDateTime now) {
        Message m = new Message();
        m.setCategory(MessageCategory.AUTHORITY);
        m.setMessageType(type);
        m.setSender(SENDER);
        m.setPriority(MessagePriority.NORMAL);
        m.setTitle(title);
        m.setPlainTextMessage(body);
        m.setMessageTime(now);
        m.setIsRead(false);
        m.setIsDeleted(false);
        return m;
    }
}
