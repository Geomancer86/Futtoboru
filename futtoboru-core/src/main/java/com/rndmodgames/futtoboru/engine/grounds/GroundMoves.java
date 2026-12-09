package com.rndmodgames.futtoboru.engine.grounds;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.GroundLease;
import com.rndmodgames.futtoboru.data.GroundMove;
import com.rndmodgames.futtoboru.data.Stadium;
import com.rndmodgames.futtoboru.data.SupportersMood;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.fans.Supporters;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-03b: the move of ground. When GRD-03a's search found a ground (and not long ago), the secretary may take a
 * lease on it (a deposit of half the new rent and the cost of the move; a smaller ground at a dearer rent) or build a
 * new ground (dearer and slower, the club owns it, the old capacity). The old lease ends with notice: the club plays
 * at the old ground, paying its rent, until the works are done. Then the first weeks draw a novelty crowd that
 * settles, and the old supporters must travel (a loss of crowd that wears off, and a dip in mood). AI clubs choose by
 * money, mood and landlord trouble ({@link #aiMove}). Every number is a placeholder (D30).
 */
public final class GroundMoves {

    /** a found ground stays on offer this many days after the search ended */
    public static final int OFFER_DAYS = 120;
    /** moving house costs this, on top of a lease's deposit (pence) */
    public static final int MOVE_PENCE = 30 * 240;
    /** building a new ground costs this (pence) and takes this many weeks */
    public static final int BUILD_PENCE = 500 * 240;
    public static final int BUILD_WEEKS = 12;
    public static final int LEASE_WEEKS = 4;
    /** a lease's deposit in years of the new rent */
    public static final double DEPOSIT_YEARS = 0.5;
    /** the found ground's rent against the old, and its capacity against the old */
    public static final double LEASE_RENT = 1.1;
    public static final double LEASE_CAPACITY = 0.8;
    public static final int LEASE_MILES = 1;
    public static final int BUILD_MILES = 2;
    /** the novelty crowd at the first match, falling to nothing over this many days */
    public static final double NOVELTY = 0.20;
    public static final int NOVELTY_DAYS = 56;
    /** the crowd lost for each mile the loyal must walk, wearing off over this many days */
    public static final double TRAVEL_PER_MILE = 0.03;
    public static final int TRAVEL_DAYS = 180;
    /** the supporters' mood falls this many points a mile on the day of the move */
    public static final int MOOD_PER_MILE = 4;
    /** an AI club moves only with this many times the cost in hand (the AI debt guard), and not with a sour crowd */
    static final int AI_COST_TIMES = 3;
    static final int AI_MOOD_FLOOR = 35;
    public static final String MSG_MOVE = "GROUND_MOVE";

    private GroundMoves() {
    }

    private static BigDecimal balance(Club club) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club) /* ECO-06: weighed against pounds */;
    }

    private static GroundLease leaseOf(Club club) {
        return club != null && club.getCommittee() != null ? club.getCommittee().getGroundLease() : null;
    }

    /** @return true while a move's works run */
    public static boolean underWay(Club club) {
        GroundLease l = leaseOf(club);
        return l != null && l.getMove() != null && l.getMove().underWay();
    }

    // ------------------------------------------------------------------------------------------------ the offer

    /** @return the rent at a found ground (a tenth over the old one, at least a pound) */
    public static BigDecimal newRent(Club club) {
        return GroundLeases.rent(club).multiply(BigDecimal.valueOf(LEASE_RENT)).setScale(0, RoundingMode.HALF_UP)
                .max(BigDecimal.ONE);
    }

    /** @return the cost in pence of a path: a lease's deposit and the move, or the building */
    public static int costPence(Club club, String path) {
        if (GroundMove.BUILD.equals(path)) {
            return BUILD_PENCE;
        }
        return MOVE_PENCE + newRent(club).multiply(BigDecimal.valueOf(DEPOSIT_YEARS * 240)).intValue();
    }

    public static int weeks(String path) {
        return GroundMove.BUILD.equals(path) ? BUILD_WEEKS : LEASE_WEEKS;
    }

    public static int miles(String path) {
        return GroundMove.BUILD.equals(path) ? BUILD_MILES : LEASE_MILES;
    }

    /** @return the capacity the new ground would hold */
    public static int capacityAt(Club club, String path) {
        int now = club.getStadium().getCapacity() != null ? club.getStadium().getCapacity() : 0;
        return GroundMove.BUILD.equals(path) ? now : (int) Math.round(now * LEASE_CAPACITY);
    }

    /** @return the bundle key of why the club cannot take a found ground or build now, or null when it can */
    public static String whyNot(Club club, String path, LocalDateTime now) {
        GroundLease lease = leaseOf(club);
        Stadium ground = club != null ? club.getStadium() : null;
        if (lease == null || ground == null || ground.getCapacity() == null || GroundLeases.owned(club)) {
            return "ground_seek_owned";
        }
        if (underWay(club)) {
            return "ground_move_busy";
        }
        if (!lease.isSearchFound() || lease.getSearchEnded() == null
                || lease.getSearchEnded().plusDays(OFFER_DAYS).isBefore(now)) {
            return "ground_move_nofound";
        }
        if (GroundWorks.underWay(club) != null) {
            return "motion_ground_building";
        }
        return balance(club).compareTo(Shortlists.pounds(costPence(club, path))) >= 0 ? null : "motion_no_money";
    }

    /** Takes the lease on the found ground or builds anew: pays, ends the notice and puts the works under way. */
    public static boolean start(Club club, String path, LocalDateTime now) {
        if (!(GroundMove.LEASE.equals(path) || GroundMove.BUILD.equals(path)) || whyNot(club, path, now) != null) {
            return false;
        }
        GroundLease lease = leaseOf(club);
        GroundMove m = new GroundMove();
        m.setPath(path);
        m.setStartedOn(now);
        m.setReadyOn(now.plusWeeks(weeks(path)));
        m.setCostPence(costPence(club, path));
        m.setMiles(miles(path));
        m.setNewCapacity(capacityAt(club, path));
        if (GroundMove.LEASE.equals(path)) {
            m.setNewRent(newRent(club));
            m.setLandlordName(lease.getLandlordName());
        }
        Shortlists.book(club, m.getCostPence(), now);
        lease.setMove(m);
        lease.endSearch(lease.getSearchEnded(), false); // the found ground is taken
        lease.setPendingRent(null); // the old lease ends with notice: no new rent will be asked of it
        lease.setPendingWhy(null);
        lease.setAnswerBy(null);
        lease.setLeverage(0);
        lease.setLast("ground_rent_out_leaving", now, GroundLeases.rent(club));
        return true;
    }

    // ------------------------------------------------------------------------------------------------ each day

    /**
     * Each day: a move whose works are done takes the club to its new ground.
     *
     * @return the moves made today
     */
    public static int daily(SaveGame game, LocalDateTime now, MessageManager messages) {
        if (game == null || now == null) {
            return 0;
        }
        int moved = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            GroundLease lease = leaseOf(club);
            if (lease == null || !underWay(club) || now.isBefore(lease.getMove().getReadyOn())) {
                continue;
            }
            complete(club, lease, now);
            moved++;
            if (messages != null && TeamSheets.isManaged(club, game)) {
                GroundMove m = lease.getMove();
                messages.deliverMessage(GroundLeases.letter(MSG_MOVE, LanguageModLoader.getValue("ground_move_done_title"),
                        LanguageModLoader.format("ground_move_done_body", club.getStadium().getName(),
                                GameFormat.integer(m.getNewCapacity()), GameFormat.integer(m.getMiles()),
                                LanguageModLoader.getValue(GroundMove.BUILD.equals(m.getPath()) ? "ground_move_done_build"
                                        : "ground_move_done_lease")), now));
            }
        }
        return moved;
    }

    private static void complete(Club club, GroundLease lease, LocalDateTime now) {
        GroundMove m = lease.getMove();
        Stadium ground = club.getStadium();
        ground.setName(LanguageModLoader.format("ground_move_name", club.getName()));
        ground.setFullname(ground.getName());
        ground.setCapacity(m.getNewCapacity());
        ground.setBuiltYear(now.getYear());
        ground.getBuilt().clear();
        ground.setTurf(null);
        club.getCommittee().getGroundBuilt().clear();
        if (GroundMove.BUILD.equals(m.getPath())) {
            ground.setOwned(true);
            ground.setAnnualRent(BigDecimal.ZERO);
        } else {
            ground.setOwned(false);
            ground.setAnnualRent(m.getNewRent());
            lease.setLandlordKind(GroundLease.LANDOWNER);
            lease.setRenewalOn(LocalDateTime.of(now.getYear() + (now.getMonthValue() >= 6 ? 1 : 0), 6, 15, 4, 0));
        }
        m.setMovedOn(now);
        lease.setLast(GroundMove.BUILD.equals(m.getPath()) ? "ground_rent_out_built" : "ground_rent_out_moved", now,
                ground.getAnnualRent());
        SupportersMood mood = Supporters.of(club);
        mood.setMood(Math.max(0, mood.getMood() - MOOD_PER_MILE * m.getMiles()));
    }

    // -------------------------------------------------------------------------------------------- the gates

    /** @return days since the club moved, or -1 when it has not */
    private static long daysSince(Club club, LocalDateTime now) {
        GroundLease l = leaseOf(club);
        if (l == null || l.getMove() == null || l.getMove().getMovedOn() == null || now == null) {
            return -1;
        }
        return Math.max(0, ChronoUnit.DAYS.between(l.getMove().getMovedOn(), now));
    }

    /** @return the novelty crowd at the new ground on that day (0 to {@link #NOVELTY}), falling to nothing */
    public static double novelty(Club club, LocalDateTime now) {
        long d = daysSince(club, now);
        return d < 0 ? 0 : NOVELTY * Math.max(0, 1.0 - (double) d / NOVELTY_DAYS);
    }

    /** @return the crowd the old supporters' walk costs on that day, wearing off */
    public static double travel(Club club, LocalDateTime now) {
        long d = daysSince(club, now);
        return d < 0 ? 0 : TRAVEL_PER_MILE * leaseOf(club).getMove().getMiles() * Math.max(0, 1.0 - (double) d / TRAVEL_DAYS);
    }

    /** @return the share of the crowd the move brings on that day: 1.0 for no move, novelty less travel */
    public static double crowd(Club club, LocalDateTime now) {
        return daysSince(club, now) < 0 ? 1.0 : 1.0 + novelty(club, now) - travel(club, now);
    }

    /** @return the "why" line of the crowd at the new ground, or null when the move is long past */
    public static String crowdLine(Club club, LocalDateTime now) {
        long d = daysSince(club, now);
        if (d < 0 || d > TRAVEL_DAYS) {
            return null;
        }
        return LanguageModLoader.format("ground_move_crowd", GameFormat.integer((int) Math.round(novelty(club, now) * 100)),
                GameFormat.integer((int) Math.round(travel(club, now) * 100)));
    }

    // ------------------------------------------------------------------------------------------------ the AI

    /**
     * D31: an AI club whose search found a ground moves when it is in trouble with its landlord (a notice out, or the
     * last renewal refused), its supporters are not sour, and it can pay: it builds with {@link #AI_COST_TIMES} times
     * the building in hand, else leases with twice the lease's cost.
     *
     * @return true when it started a move
     */
    static boolean aiMove(Club club, LocalDateTime now) {
        GroundLease lease = leaseOf(club);
        if (lease == null || whyNotMoney(club, now) != null) {
            return false;
        }
        boolean trouble = lease.getPendingRent() != null || "ground_rent_out_refused".equals(lease.getLastOutcome());
        if (!trouble || Supporters.of(club).getMood() < AI_MOOD_FLOOR) {
            return false;
        }
        if (balance(club).compareTo(Shortlists.pounds(BUILD_PENCE).multiply(BigDecimal.valueOf(AI_COST_TIMES))) >= 0) {
            return start(club, GroundMove.BUILD, now);
        }
        if (balance(club).compareTo(Shortlists.pounds(costPence(club, GroundMove.LEASE)).multiply(BigDecimal.valueOf(2))) >= 0) {
            return start(club, GroundMove.LEASE, now);
        }
        return false;
    }

    /** the offer's own conditions, not the purse (the AI's guard is stricter) */
    private static String whyNotMoney(Club club, LocalDateTime now) {
        String why = whyNot(club, GroundMove.LEASE, now);
        return "motion_no_money".equals(why) ? null : why;
    }

    // ------------------------------------------------------------------------------------------------ the words

    /** @return the line for the card while a move's works run */
    public static String underWayLine(Club club) {
        GroundMove m = leaseOf(club).getMove();
        return LanguageModLoader.format("ground_move_under_way", LanguageModLoader.getValue(GroundMove.BUILD.equals(m.getPath()) ? "ground_move_path_build" : "ground_move_path_lease"),
                GameFormat.mediumDate(m.getReadyOn().toLocalDate()), Money.format(Shortlists.pounds(m.getCostPence())));
    }

    /** @return the move's price, its weeks, the ground it gives and the walk, as one line for the button */
    public static String offerLine(Club club, String path) {
        return LanguageModLoader.format(GroundMove.BUILD.equals(path) ? "ground_move_offer_build" : "ground_move_offer_lease", Money.format(Shortlists.pounds(costPence(club, path))),
                GameFormat.integer(weeks(path)), GameFormat.integer(capacityAt(club, path)), GameFormat.integer(miles(path)),
                Money.format(newRent(club)));
    }

    /** the chance words for the crowd of a move: (novelty%, travel%) as stars of the crowd's welcome, for the card */
    public static PerceptionStars.Rating welcome(Club club, LocalDateTime now) {
        return PerceptionStars.onScale((crowd(club, now) - 0.9) * 500, new double[] { 20, 40, 60, 80 });
    }
}
