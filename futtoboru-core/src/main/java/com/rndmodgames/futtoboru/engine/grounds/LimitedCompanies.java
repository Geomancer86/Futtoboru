package com.rndmodgames.futtoboru.engine.grounds;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.rndmodgames.futtoboru.data.AnnualMeetingRecord;
import com.rndmodgames.futtoboru.data.Club;
import com.rndmodgames.futtoboru.data.ClubCommittee;
import com.rndmodgames.futtoboru.data.CommitteeMember;
import com.rndmodgames.futtoboru.data.GroundLease;
import com.rndmodgames.futtoboru.data.LimitedCompany;
import com.rndmodgames.futtoboru.engine.contracts.ContractManager;
import com.rndmodgames.futtoboru.engine.finances.BudgetManager;
import com.rndmodgames.futtoboru.engine.finances.Money;
import com.rndmodgames.futtoboru.engine.messages.MessageManager;
import com.rndmodgames.futtoboru.engine.recruitment.Shortlists;
import com.rndmodgames.futtoboru.engine.team.TeamSheets;
import com.rndmodgames.futtoboru.system.SaveGame;
import com.rndmodgames.futtoboru.tables.recruitment.PerceptionStars;
import com.rndmodgames.localization.GameFormat;
import com.rndmodgames.localization.LanguageModLoader;

/**
 * GRD-03b: the limited company. At the annual meeting (the close season) a members' club may propose to become a
 * limited company (Small Heath was the first, 1888; here only a placeholder lean towards it, never forced, D17).
 * The members vote by a score the secretary can read first ({@link #support}: the committee's confidence, the
 * supporters' mood, the gates and the club's standing). Shares at a nominal price are then sold to members and
 * townsfolk: how many sell follows the mood, the gates and the confidence ({@link #takeUp}). The money goes to the
 * club's purse (for the ground or the debts); the committee become directors, the shareholders elect them each June,
 * and a big shareholder (the patron, else the landlord) takes a block and a seat. With limited liability the
 * committee men are no longer personally on the hook: the committee's weekly fear of debt eases by one step.
 * AI clubs choose by the same rules ({@link #aiYearly}: money need, then the vote; D31). Every number is a placeholder (D30).
 */
public final class LimitedCompanies {

    /** shares offered, and the nominal price in pence (240 = £1; placeholders) */
    public static final int SHARES_ISSUED = 1000;
    public static final int SHARE_PENCE = 240;
    /** the share of the issue the big shareholder takes (on top of what the public buys) */
    public static final double BIG_HOLDER_SHARE = 0.10;
    /** the vote carries from this support (0..100) */
    public static final int PASS_AT = 50;
    /** support: weights of confidence, mood; gates add up to {@link #GATES_MAX}; standing */
    static final double W_CONFIDENCE = 0.4;
    static final double W_MOOD = 0.3;
    static final double GATES_MAX = 20;
    /** pounds of gates of the last year that earn the whole {@link #GATES_MAX} */
    static final double GATES_FULL = 500;
    /** the Small Heath hook (1888): a placeholder lean in favour, never forced history */
    public static final String FIRST_CLUB = "small_heath";
    public static final int FIRST_YEAR = 1888;
    static final double FIRST_LEAN = 10;
    /** the annual meeting: the meeting months are the close season; AI clubs table their motion at the meeting itself (GRD-03c) */
    static final int ELECTION_DAY = 20;
    /** the shareholders vote a director off when the committee's confidence is below this */
    static final int VOTE_OFF_BELOW = 30;
    static final int MIN_DIRECTORS = 3;
    /** a lost vote (or a decision to stay a members' club) bars a new motion until the next year's meeting: this many days (GRD-03c) */
    public static final int AGAIN_DAYS = 300;
    /** the support cuts as stars (the members hear their own mood: exact stars) */
    public static final double[] SUPPORT_CUTS = { 20, 40, 60, 80 };
    public static final String MSG_COMPANY = "GROUND_COMPANY";

    private LimitedCompanies() {
    }

    private static BigDecimal balance(Club club) {
        return com.rndmodgames.futtoboru.engine.finances.BookMoney.balancePounds(club) /* ECO-06: weighed against pounds */;
    }

    /** @return true when the club is a limited company */
    public static boolean isCompany(Club club) {
        return club != null && club.getCommittee() != null && club.getCommittee().getCompany() != null
                && club.getCommittee().getCompany().getIncorporatedOn() != null;
    }

    /** @return the club's company or null for a members' club */
    public static LimitedCompany of(Club club) {
        return isCompany(club) ? club.getCommittee().getCompany() : null;
    }

    // ------------------------------------------------------------------------------------------------ the vote

    /** @return what the members think of the proposal, 0 to 100 (no draw; the secretary reads it first) */
    public static double support(Club club, LocalDateTime now) {
        ClubCommittee c = club.getCommittee();
        double mood = club.getSupporters() != null ? club.getSupporters().getMood() : 50;
        double gates = Math.min(GATES_MAX, GroundWorks.gatesLastYear(club, now).doubleValue() / GATES_FULL * GATES_MAX);
        String standing = c.getStanding();
        double s = W_CONFIDENCE * c.getConfidence() + W_MOOD * mood + gates
                + ("leading".equals(standing) ? 10 : "middling".equals(standing) ? 5 : 0);
        if (FIRST_CLUB.equals(club.getDataId()) && now.getYear() <= FIRST_YEAR + 1) {
            s += FIRST_LEAN;
        }
        return Math.max(0, Math.min(100, s));
    }

    public static PerceptionStars.Rating supportStars(double support) {
        return PerceptionStars.onScale(support, SUPPORT_CUTS);
    }

    public static String supportKey(double support) {
        int band = 0;
        for (double cut : SUPPORT_CUTS) {
            if (support >= cut) {
                band++;
            }
        }
        return "company_support_" + band;
    }

    /** @return the share of the issue the town takes up: the mood, the gates and the confidence (0.15 to 0.95) */
    public static double takeUp(Club club, LocalDateTime now) {
        double mood = club.getSupporters() != null ? club.getSupporters().getMood() : 50;
        double gates = Math.min(1.0, GroundWorks.gatesLastYear(club, now).doubleValue() / GATES_FULL);
        double f = 0.15 + 0.5 * mood / 100.0 + 0.2 * gates + 0.15 * club.getCommittee().getConfidence() / 100.0;
        return Math.max(0.15, Math.min(0.95, f));
    }

    /** @return the shares the public would buy now */
    public static int expectedShares(Club club, LocalDateTime now) {
        return (int) Math.round(SHARES_ISSUED * takeUp(club, now));
    }

    /** @return the bundle key of why the club cannot propose now, or null when it can */
    public static String proposeWhyNot(Club club, LocalDateTime now) {
        return whyNot(club, now, true);
    }

    private static String whyNot(Club club, LocalDateTime now, boolean closeSeasonOnly) {
        ClubCommittee c = club != null ? club.getCommittee() : null;
        if (c == null || now == null) {
            return "company_none";
        }
        if (isCompany(club)) {
            return "company_already";
        }
        if (closeSeasonOnly && !GroundWorks.closeSeason(club, now)) {
            return "company_season"; // proposed at the annual meeting, in the close season
        }
        LimitedCompany co = c.getCompany();
        if (co != null && co.getRefusedOn() != null && co.getRefusedOn().plusDays(AGAIN_DAYS).isAfter(now)) {
            return "company_recent";
        }
        if (standing(club)) {
            return "company_standing"; // GRD-03c: already on the agenda
        }
        return null;
    }

    /** @return true when a motion to become a limited company stands on the club's agenda (GRD-03c) */
    public static boolean standing(Club club) {
        return club != null && club.getCommittee() != null && club.getCommittee().getCompany() != null
                && club.getCommittee().getCompany().getMotionOn() != null && !isCompany(club);
    }

    /** @return the day the motion will be debated, or null when none stands */
    public static LocalDateTime motionMeeting(Club club) {
        return standing(club) ? club.getCommittee().getCompany().getMotionMeeting() : null;
    }

    /** @return the day of the club's next annual meeting (its league's), or null when none is called yet */
    public static LocalDateTime meetingDate(SaveGame game, Club club) {
        com.rndmodgames.futtoboru.data.League league = game != null && club != null
                ? com.rndmodgames.futtoboru.engine.season.Leagues.of(game, club) : null;
        return league != null ? com.rndmodgames.futtoboru.engine.season.ReElectionManager.pendingMeetingDate(league) : null;
    }

    /** @return the bundle key of why the motion cannot be put on the agenda now (no meeting called, or proposeWhyNot), else null */
    public static String tableWhyNot(Club club, LocalDateTime now, LocalDateTime meeting) {
        if (meeting == null) {
            return isCompany(club) ? "company_already" : "company_nomeeting"; // the meeting is called when the season ends
        }
        return whyNot(club, now, false);
    }

    /**
     * GRD-03c: the secretary puts the motion on the agenda of the meeting held on {@code meeting}. It is debated and
     * voted there ({@link #atMeeting}); until then it may be withdrawn ({@link #withdraw}).
     *
     * @return true when the motion now stands
     */
    public static boolean table(Club club, LocalDateTime now, LocalDateTime meeting) {
        if (tableWhyNot(club, now, meeting) != null) {
            return false;
        }
        LimitedCompany co = club.getCommittee().getCompany() != null ? club.getCommittee().getCompany() : new LimitedCompany();
        co.setMotion(now, meeting);
        club.getCommittee().setCompany(co);
        return true;
    }

    /** @return true when a standing motion was taken off the agenda */
    public static boolean withdraw(Club club) {
        if (!standing(club)) {
            return false;
        }
        club.getCommittee().getCompany().setMotion(null, null);
        return true;
    }

    /**
     * GRD-03c: the meeting debates the motion that stands (if any) with its other business and votes it by
     * {@link #support} (read first, no draw). Carried: the shares are sold, the money booked, the committee made
     * directors. Lost: noted, and no new motion until the next year's meeting.
     *
     * @return {@link AnnualMeetingRecord#MOTION_CARRIED}, {@link AnnualMeetingRecord#MOTION_LOST} or null (no motion)
     */
    public static String atMeeting(Club club, LocalDateTime now, int[] supportOut) {
        if (!standing(club)) {
            return null;
        }
        LimitedCompany co = club.getCommittee().getCompany();
        co.setMotion(null, null);
        double support = support(club, now);
        if (supportOut != null && supportOut.length > 0) {
            supportOut[0] = (int) Math.round(support);
        }
        if (support < PASS_AT) {
            co.setRefusedOn(now);
            return com.rndmodgames.futtoboru.data.AnnualMeetingRecord.MOTION_LOST;
        }
        incorporate(club, now);
        return com.rndmodgames.futtoboru.data.AnnualMeetingRecord.MOTION_CARRIED;
    }

    /**
     * The whole motion in one step (put on the agenda and voted the same day): what an AI club does at its meeting
     * and what the tests use. The player's motion goes through {@link #table} and {@link #atMeeting} instead.
     *
     * @return true when the club is now a limited company
     */
    static boolean propose(Club club, LocalDateTime now) {
        if (proposeWhyNot(club, now) != null || !table(club, now, now)) {
            return false;
        }
        return AnnualMeetingRecord.MOTION_CARRIED.equals(atMeeting(club, now, null));
    }

    private static void incorporate(Club club, LocalDateTime now) {
        ClubCommittee c = club.getCommittee();
        LimitedCompany co = new LimitedCompany();
        int sold = expectedShares(club, now);
        int block = (int) Math.round(SHARES_ISSUED * BIG_HOLDER_SHARE);
        String holder = bigHolder(club);
        co.setIncorporatedOn(now);
        co.setSharesIssued(SHARES_ISSUED);
        co.setPricePence(SHARE_PENCE);
        if (holder != null) {
            co.setBigHolderName(holder);
            co.setBigHolderShares(block);
            sold += block;
            seat(c, holder);
        }
        co.setSharesSold(sold);
        co.setRaisedPence((long) sold * SHARE_PENCE);
        co.setLastElection(now.getYear(), "company_election_first");
        c.setCompany(co);
        Shortlists.receive(club, Shortlists.pounds(sold * SHARE_PENCE), now);
    }

    /** @return the big shareholder: the patron (still owed or seated), else a brewer or a landowner landlord, else null */
    static String bigHolder(Club club) {
        GroundLease lease = club.getCommittee().getGroundLease();
        if (lease == null) {
            return null;
        }
        if (lease.getPatronName() != null) {
            return lease.getPatronName();
        }
        if ((GroundLease.BREWER.equals(lease.getLandlordKind()) || GroundLease.LANDOWNER.equals(lease.getLandlordKind()))
                && lease.getLandlordName() != null) {
            return LanguageModLoader.getValue("form_of_address_title") + " " + lease.getLandlordName();
        }
        return null;
    }

    /** a seat on the board for the big shareholder, unless he already sits there */
    private static void seat(ClubCommittee c, String name) {
        for (CommitteeMember m : c.getMembers()) {
            if (name.equals(m.getFullName())) {
                return;
            }
        }
        CommitteeMember m = new CommitteeMember();
        String[] parts = name.split(" ", 2);
        m.setName(parts.length > 1 ? parts[0] : LanguageModLoader.getValue("form_of_address_title"));
        m.setLastname(parts.length > 1 ? parts[1] : name);
        m.setRole(CommitteeMember.MEMBER);
        m.setOccupation("merchant");
        m.setGenerosity(0.5);
        m.setPatience(0.5);
        m.setBirthYear(1840);
        c.getMembers().add(m);
    }

    // ---------------------------------------------------------------------------------------- limited liability

    /** @return a week's debt weight eased by limited liability: one step less for a company (never below 0) */
    public static int easeDebt(Club club, int weight) {
        return isCompany(club) ? Math.max(0, weight - 1) : weight;
    }

    // ------------------------------------------------------------------------------------------------- yearly

    /**
     * Each day: on the election day in June every company's shareholders elect the directors; on the meeting day AI
     * clubs decide whether to propose.
     *
     * @return the votes and elections held today
     */
    public static int daily(SaveGame game, LocalDateTime now, MessageManager messages) {
        if (game == null || now == null || now.getMonthValue() != 6) {
            return 0;
        }
        int events = 0;
        for (Club club : ContractManager.uniqueClubs(game)) {
            if (club.getCommittee() == null) {
                continue;
            }
            boolean mine = TeamSheets.isManaged(club, game);
            LimitedCompany co = of(club);
            if (now.getDayOfMonth() == ELECTION_DAY && co != null && co.getLastElectionYear() < now.getYear()) {
                elect(club, co, now, mine ? messages : null);
                events++;
            }
        }
        return events;
    }

    /** the shareholders' yearly election: a committee that has lost their confidence loses a director */
    static String elect(Club club, LimitedCompany co, LocalDateTime now, MessageManager messages) {
        ClubCommittee c = club.getCommittee();
        String outcome = "company_election_returned";
        String gone = null;
        if (c.getConfidence() < VOTE_OFF_BELOW && c.getMembers().size() > MIN_DIRECTORS) {
            CommitteeMember worst = null;
            for (CommitteeMember m : c.getMembers()) {
                if (CommitteeMember.PRESIDENT.equals(m.getRole()) || m.getFullName().equals(co.getBigHolderName())) {
                    continue;
                }
                if (worst == null || m.getPatience() < worst.getPatience()) {
                    worst = m;
                }
            }
            if (worst != null) {
                c.getMembers().remove(worst);
                gone = worst.getFullName();
                outcome = "company_election_voted_off";
            }
        }
        co.setLastElection(now.getYear(), outcome);
        if (messages != null) {
            messages.deliverMessage(GroundLeases.letter(MSG_COMPANY, LanguageModLoader.getValue("company_election_title"),
                    LanguageModLoader.format("company_election_body", LanguageModLoader.format(outcome, gone != null ? gone : ""),
                            GameFormat.integer(co.getSharesSold())), now));
        }
        return outcome;
    }

    /**
     * D31, GRD-03c: an AI club's committee puts the motion on the agenda of its meeting by the same rules as the
     * player's: a club that needs money (in debt, or too short to buy its freehold) tables it; one with money in hand
     * stays a members' club. {@link #atMeeting} then votes it with the meeting's other business.
     *
     * @return true when the motion now stands
     */
    public static boolean aiMotion(Club club, LocalDateTime now, LocalDateTime meeting) {
        if (club.getCommittee() == null || tableWhyNot(club, now, meeting) != null) {
            return false;
        }
        GroundLease lease = club.getCommittee().getGroundLease();
        BigDecimal price = GroundLeases.freeholdPrice(club);
        boolean needs = BudgetManager.debtLevel(club) >= 1
                || (lease != null && !GroundLeases.owned(club) && price.signum() > 0 && balance(club).compareTo(price) < 0);
        return needs && table(club, now, meeting);
    }

    /** An AI club that has just become a company buys its freehold if the new money allows it twice over. */
    public static void aiAfterCarried(Club club, LocalDateTime now) {
        BigDecimal price = GroundLeases.freeholdPrice(club);
        if (price.signum() > 0 && GroundLeases.buyWhyNot(club) == null
                && balance(club).compareTo(price.multiply(BigDecimal.valueOf(GroundLeases.AI_PRICE_TIMES))) >= 0) {
            GroundLeases.buy(club, now);
        }
    }

    /** An AI club's whole meeting business in one step (the tests; the meeting itself calls the two halves). */
    static boolean aiYearly(Club club, LocalDateTime now) {
        if (!aiMotion(club, now, now)) {
            return false;
        }
        if (!AnnualMeetingRecord.MOTION_CARRIED.equals(atMeeting(club, now, null))) {
            return false;
        }
        aiAfterCarried(club, now);
        return true;
    }

    // ------------------------------------------------------------------------------------------------- the words

    /** @return the company in one line for the card: shares, raised, big holder */
    public static String line(LimitedCompany co) {
        String base = LanguageModLoader.format("company_line", GameFormat.integer(co.getSharesSold()),
                Money.format(Shortlists.pounds((int) Math.min(Integer.MAX_VALUE, co.getRaisedPence()))));
        return co.getBigHolderName() != null
                ? base + " " + LanguageModLoader.format("company_holder", co.getBigHolderName(),
                        GameFormat.integer(co.getBigHolderShares()))
                : base;
    }
}
